#!/usr/bin/env python3
"""Install the original permanent APK, create data through its UI, and update it."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET

from release_tools import (APPLICATION_ID, BASELINE_SHA256, ROOT, ReleaseError,
                           inspect_apk, require, source_version)


def preferences(data):
    return {node.attrib['name']: (node.tag, node.attrib.get('value'), node.text)
            for node in ET.fromstring(data)}


def smoke(apk, output, evidence):
    version = source_version()
    checked, _, _ = inspect_apk(apk, version)
    baseline = ROOT / 'downloads/ReCaster-0.1.0-v1-permanent-signed.apk'
    require(hashlib.sha256(baseline.read_bytes()).hexdigest() == BASELINE_SHA256, 'Original permanent APK fixture changed')
    inspect_apk(baseline, {'version_code': 1, 'version_name': '0.1.0'})
    sdk = Path(os.environ.get('ANDROID_HOME') or os.environ['ANDROID_SDK_ROOT'])
    emulator = sdk / 'emulator/emulator'
    image = Path(os.environ.get('RECASTER_SYSTEM_IMAGE', str(sdk / 'system-images/android-30/default/x86_64')))
    require(emulator.is_file() and (image / 'system.img').is_file(), 'Android emulator or API 30 image is unavailable')
    evidence = Path(evidence)
    evidence.mkdir(parents=True, exist_ok=True)
    reuse = os.environ.get('RECASTER_SMOKE_STATE')
    if reuse:
        private = Path(reuse).resolve()
        require(private.is_dir() and private.name.startswith('recaster-upgrade-smoke-'), 'Invalid local smoke-test state')
    else:
        private = Path(tempfile.mkdtemp(prefix='recaster-upgrade-smoke-', dir=os.environ.get('RUNNER_TEMP')))
    avds = private / 'avds'
    avd = avds / 'ReCasterUpgrade.avd'
    avd.mkdir(parents=True, exist_ok=True)
    (avds / 'ReCasterUpgrade.ini').write_text(f'avd.ini.encoding=UTF-8\npath={avd}\ntarget=android-30\n')
    (avd / 'config.ini').write_text(
        'avd.ini.encoding=UTF-8\nabi.type=x86_64\nhw.cpu.arch=x86_64\nhw.cpu.ncore=2\n'
        'hw.ramSize=2048\nhw.lcd.width=720\nhw.lcd.height=1280\nhw.lcd.density=320\n'
        'hw.keyboard=yes\nhw.gpu.enabled=yes\nhw.gpu.mode=swiftshader\n'
        f'image.sysdir.1={image.resolve()}/\ndisk.dataPartition.size=1073741824\n'
        'showDeviceFrame=no\nfastboot.forceColdBoot=yes\nPlayStore.enabled=false\n')
    # Initialize a bounded test data volume; avoid the emulator's 6 GiB first-boot minimum.
    userdata = avd / 'userdata-qemu.img'
    if not userdata.exists():
        with userdata.open('wb') as stream:
            stream.truncate(1024 * 1024 * 1024)
        subprocess.run([str(sdk / 'emulator/bin64/mkfs.ext4'), '-F', '-L', 'data', str(userdata)],
                       capture_output=True, check=True)
    env = os.environ.copy()
    env.update(ANDROID_AVD_HOME=str(avds), ANDROID_HOME=str(sdk),
               ANDROID_SDK_ROOT=str(sdk), QT_QPA_PLATFORM='offscreen', ANDROID_I_WANT_MY_TCG='yes')
    accelerated = os.access('/dev/kvm', os.R_OK | os.W_OK)
    adb = str(sdk / 'platform-tools/adb')
    serial = 'emulator-5556'

    def command(args, timeout=120, save=None, tolerate=False):
        completed = subprocess.run([adb, '-s', serial, *args], env=env, stdin=subprocess.DEVNULL,
                                   capture_output=True, timeout=timeout)
        if save:
            (evidence / save).write_bytes(completed.stdout)
        if not tolerate:
            require(completed.returncode == 0, f'Emulator command failed: {args[0]}')
        return completed.stdout

    def shell(*args, **kwargs):
        return command(['shell', '-n', *args], **kwargs)

    def ui():
        for attempt in range(3):
            shell('uiautomator', 'dump', '/sdcard/recaster-upgrade-ui.xml', timeout=60)
            xml = command(['exec-out', 'cat', '/sdcard/recaster-upgrade-ui.xml'])
            (evidence / 'last-ui.xml').write_bytes(xml)
            tree = ET.fromstring(xml)
            labels = {node.attrib.get('text', '') for node in tree.iter('node')}
            if "System UI isn't responding" not in labels:
                return tree, xml
            wait = next((node for node in tree.iter('node') if node.attrib.get('text') == 'Wait'), None)
            require(wait is not None and bounds(wait), 'Emulator System UI stalled without a recovery control')
            box = bounds(wait)
            shell('input', 'tap', str((box[0] + box[2]) // 2), str((box[1] + box[3]) // 2))
            time.sleep(2)
        raise ReleaseError('Android System UI remained unresponsive')

    def bounds(node):
        values = re.findall(r'\d+', node.attrib.get('bounds', ''))
        return tuple(map(int, values)) if len(values) == 4 else None

    def click_text(text, scroll=False):
        for attempt in range(15 if scroll else 30):
            tree, xml = ui()
            matches = [node for node in tree.iter('node')
                       if node.attrib.get('text', '').strip() == text or node.attrib.get('content-desc', '').strip() == text]
            for node in matches:
                box = bounds(node)
                if box and box[3] - box[1] >= 24 and box[1] >= 48 and box[3] <= 1248:
                    shell('input', 'tap', str((box[0] + box[2]) // 2), str((box[1] + box[3]) // 2))
                    return xml
            if scroll:
                shell('input', 'swipe', '360', '1140', '360', '680', '400')
            else:
                time.sleep(1)
        raise ReleaseError(f'Baseline UI control is inaccessible: {text}')

    log_path = evidence / 'emulator.log'
    process = None
    started = time.monotonic()
    try:
        with log_path.open('w') as log:
            process = subprocess.Popen([str(emulator), '-avd', 'ReCasterUpgrade', '-port', '5556',
                '-no-window', '-no-audio', '-no-boot-anim', '-no-snapshot', '-no-metrics',
                '-accel', 'on' if accelerated else 'off', '-gpu', 'swiftshader',
                '-feature', '-Vulkan', '-cores', '2', '-memory', '2048'],
                env=env, stdout=log, stderr=subprocess.STDOUT)
        while time.monotonic() - started < 900:
            require(process.poll() is None, 'Android emulator exited before boot; inspect emulator.log')
            if command(['shell', '-n', 'getprop', 'sys.boot_completed'], timeout=20, tolerate=True).strip() == b'1':
                break
            time.sleep(5)
        else:
            raise ReleaseError('Android emulator boot timed out')
        command(['root'])
        command(['wait-for-device'])
        for name in ['window_animation_scale', 'transition_animation_scale', 'animator_duration_scale']:
            shell('settings', 'put', 'global', name, '0')
        shell('settings', 'put', 'system', 'screen_off_timeout', '2147483647')
        shell('input', 'keyevent', 'KEYCODE_WAKEUP')
        shell('wm', 'dismiss-keyguard')
        shell('input', 'keyevent', '82')
        require(b'Success' in command(['install', '-r', '--no-streaming', str(baseline)], save='baseline-install.txt', timeout=240), 'Original permanent APK installation failed')
        require(b'Status: ok' in shell('am', 'start', '-W', '-n', APPLICATION_ID + '/.MainActivity', save='baseline-launch.txt', timeout=240), 'Original permanent APK launch failed')
        click_text('Spells')
        tree, _ = ui()
        switches = [node for node in tree.iter('node') if node.attrib.get('checkable') == 'true']
        require(switches, 'Baseline playback preference control is missing')
        if switches[0].attrib.get('checked') != 'true':
            box = bounds(switches[0])
            require(box, 'Baseline preference control has no bounds')
            shell('input', 'tap', str((box[0] + box[2]) // 2), str((box[1] + box[3]) // 2))
        click_text('View details', scroll=True)
        click_text('Simulate successful cast', scroll=True)
        _, xml = ui()
        (evidence / 'baseline-practice-ui.xml').write_bytes(xml)
        require(b'Simulated practice: 1/1' in xml, 'Practice record was not created through the baseline UI')
        shell('am', 'force-stop', APPLICATION_ID)
        before = {}
        for filename in ['spell_progress_v1.xml', 'recaster_settings_v1.xml']:
            data = shell('cat', f'/data/user/0/{APPLICATION_ID}/shared_prefs/{filename}', save='before-' + filename)
            before[filename] = preferences(data)
        require(any(key.endswith(':attempts') and value[1] == '1' for key, value in before['spell_progress_v1.xml'].items()), 'Baseline practice storage is empty')
        require(before['recaster_settings_v1.xml'].get('auto_video', (None, None))[1] == 'true', 'Baseline preference was not saved')
        require(b'Success' in command(['install', '-r', '--no-streaming', str(apk)], save='upgrade-install.txt', timeout=240), 'In-place permanent update failed')
        require(b'Status: ok' in shell('am', 'start', '-W', '-n', APPLICATION_ID + '/.MainActivity', save='upgrade-launch.txt', timeout=240), 'Premium APK launch failed')
        package = shell('dumpsys', 'package', APPLICATION_ID, save='upgraded-package.txt').decode()
        require(f"versionCode={version['version_code']}" in package, 'Installed update has the wrong versionCode')
        preserved = {}
        for filename in before:
            data = shell('cat', f'/data/user/0/{APPLICATION_ID}/shared_prefs/{filename}', save='after-' + filename)
            after = preferences(data)
            preserved[filename] = all(after.get(key) == value for key, value in before[filename].items())
        require(all(preserved.values()), 'Existing application data changed or disappeared during update')
        crashes = command(['logcat', '-d', '-b', 'crash', '-v', 'threadtime'], save='crash-log.txt')
        require(APPLICATION_ID.encode() not in crashes, 'ReCaster crashed during the installation acceptance test')
        (evidence / 'premium-launch.png').write_bytes(command(['exec-out', 'screencap', '-p']))
        result = dict(passed=True, baseline_version_code=1, upgraded_version_code=version['version_code'],
                      baseline_apk_sha256=BASELINE_SHA256, upgraded_apk_sha256=checked['apk_sha256'],
                      android_api=30, acceleration='KVM' if accelerated else 'software TCG',
                      practice_created_through_ui=True, practice_preserved=preserved['spell_progress_v1.xml'],
                      preferences_preserved=preserved['recaster_settings_v1.xml'],
                      application_id=APPLICATION_ID, duration_seconds=round(time.monotonic() - started, 1))
        Path(output).write_text(json.dumps(result, indent=2) + '\n')
        print(json.dumps(result))
    except BaseException:
        if process is not None and process.poll() is None:
            try:
                command(['logcat', '-d', '-b', 'crash', '-v', 'threadtime'], save='failure-crash-log.txt', tolerate=True)
                (evidence / 'failure-screen.png').write_bytes(command(['exec-out', 'screencap', '-p'], tolerate=True))
            except Exception:
                pass
        raise
    finally:
        if process is not None and process.poll() is None:
            process.terminate()
            try:
                process.wait(timeout=20)
            except subprocess.TimeoutExpired:
                process.kill()


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--apk', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--evidence', type=Path, required=True)
    args = parser.parse_args()
    try:
        smoke(args.apk, args.output, args.evidence)
    except ReleaseError as error:
        raise SystemExit(f'Upgrade acceptance failed: {error}')
