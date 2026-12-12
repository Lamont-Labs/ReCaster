#!/usr/bin/env python3
"""Install the current release fresh, then verify a same-signer update preserves app data."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET

from release_tools import APPLICATION_ID, ReleaseError, inspect_apk, require, source_version


def preferences(data):
    return {node.attrib['name']: (node.tag, node.attrib.get('value'), node.text)
            for node in ET.fromstring(data)}


SIMULATED_SUCCESS = 'Simulator: 1 successes in 1 attempts • no learning credit'


def wait_for_simulated_success(read_ui, reveal_above, attempts=5):
    """Require the actual one-cast result above the simulator button."""
    for attempt in range(attempts):
        tree, xml = read_ui()
        if any(node.get('text') == SIMULATED_SUCCESS for node in tree.iter('node')):
            return xml
        if attempt + 1 < attempts:
            reveal_above()
    raise ReleaseError('The baseline UI never reported exactly one simulated success and no learning credit')


def require_lumos_simulated_record(saved):
    require(all(saved.get(f'SIMULATED:Lumos:{field}') == ('int', '1', None)
                for field in ('attempts', 'successes')),
            'One successful Lumos simulation was not persisted before the upgrade')


def complete_first_run_if_present(labels, click_text, ceremony_check=None):
    if ceremony_check is not None and {'ReCaster', 'Enter'} <= labels:
        click_text('Enter', scroll=True)
        for title in ('Choose your Hogwarts House', 'Choose your Magic Caster Wand', 'Choose your Patronus'):
            ceremony_check(title)
            click_text('Continue', scroll=True)
        click_text('Explore without a wand', scroll=True)
        return True
    current_four_step = 'WELCOME • STEP 1 OF 4'
    if current_four_step in labels or {'ReCaster', 'Enter'} <= labels:
        for control in ('Enter', 'Continue', 'Choose later', 'Explore without a wand'):
            click_text(control, scroll=True)
        return True
    first_run_markers = {'CHAPTER 1 OF 3', 'WELCOME • STEP 1 OF 3'}
    if not first_run_markers.intersection(labels) or 'Enter' not in labels:
        return False
    for control in ('Enter', 'Continue', 'Explore without a wand'):
        click_text(control, scroll=True)
    return True


def open_settings_from_home(click_text):
    click_text('More tools', scroll=True)
    click_text('Settings', scroll=True)


def open_spell_and_verify_back(click_text, spell_name):
    click_text(spell_name, scroll=True)
    click_text('Back to Spellbook')
    click_text(spell_name, scroll=True)


def open_expelliarmus_from_gallery_top(click_text, require_screen):
    """Reset the remembered gallery scroll before looking for the next spell."""
    click_text('Duel')
    require_screen('Duelling Club')
    click_text('Spells')
    require_screen('Spellbook')
    click_text('Expelliarmus', scroll=True, short_scroll=True)
    require_screen('Expelliarmus')


def verify_large_type(click_text, require_screen, snapshot):
    """Exercise the same navigation and modal actions with the larger Android type setting."""
    require_screen('ReCaster')
    require_screen('Enter')
    snapshot('opening-large-type.png')
    click_text('Enter')
    click_text('Spells')
    require_screen('Spellbook')
    require_screen('Expelliarmus')
    snapshot('spellbook-large-type.png')
    click_text('Expelliarmus', scroll=True, short_scroll=True)
    require_screen('Back to Spellbook')
    require_screen('Expelliarmus')
    click_text('Back to Spellbook')
    click_text('Wizard')
    click_text('Choose Patronus', scroll=True)
    require_screen('Choose your Patronus')
    require_screen('Find an animal')
    require_screen('Wolf')
    snapshot('patronus-large-type.png')
    click_text('Wolf')
    require_screen('Choose this Patronus')
    snapshot('patronus-preview-large-type.png')
    click_text('Choose a different Patronus')
    require_screen('Find an animal')
    click_text('Close')


def bounds(node):
    values = re.findall(r'-?\d+', node.attrib.get('bounds', ''))
    return tuple(map(int, values)) if len(values) == 4 else None


def require_centered_label(tree, label):
    """Measure the accessible Compose object against the phone's centerline."""
    frame = bounds(next(tree.iter('node')))
    matches = [bounds(node) for node in tree.iter('node') if node.get('text') == label]
    require(frame is not None and any(rect is not None and
            abs((rect[0]+rect[2])-(frame[0]+frame[2])) <= 8 and rect[3] > rect[1]
            for rect in matches), f'Onboarding label is off-center or clipped: {label}')


def require_fixed_ceremony_viewport(tree, controls):
    """Fail when a user needs a vertical gesture to find an onboarding control."""
    frame = bounds(next(tree.iter('node')))
    require(frame is not None, 'Onboarding has no measured viewport')
    nodes = list(tree.iter('node'))
    rects = {}
    for label in controls:
        hits = [node for node in nodes if label in
                ((node.get('text') or '') + '\n' + (node.get('content-desc') or '')).splitlines()
                and visible_tap_point(tree, node)]
        require(hits, f'Onboarding control requires scrolling or is clipped: {label}')
        rects[label] = bounds(hits[0])
    footer_top = min(rects['Back'][1], rects['Continue'][1])
    for label in controls:
        if label not in ('Back', 'Continue'):
            require(rects[label][3] < footer_top, f'Onboarding footer overlaps {label}')
    if 'Wizard name' in rects:
        require(rects['Choose this house'][3] < rects['Wizard name'][1],
                'The house chooser overlaps Wizard name')
    # Compose HorizontalPager exposes itself as a horizontal scroll container.
    # A second scrollable ancestry is an unwanted vertical list.
    scrollable = [node for node in nodes if node.get('scrollable') == 'true']
    require(len(scrollable) <= 1, 'Ceremony onboarding still contains a vertical scroll container')


def require_centered_sorting_emblem(tree, description):
    """The emblem aligns with the house label, below the visible brim of the embedded hat."""
    nodes = {node.get('content-desc'): bounds(node) for node in tree.iter('node')}
    frame = nodes.get('Great Hall with the Sorting Hat on its stool')
    emblem = nodes.get(description)
    require(frame and emblem and emblem[2] > emblem[0] and emblem[3] > emblem[1],
            'Great Hall scene or emblem has invalid bounds')
    require(abs((emblem[0] + emblem[2]) - (frame[0] + frame[2])) <= 8,
            f'House emblem is not centered: {description}')
    width = frame[2] - frame[0]
    require(emblem[2] - emblem[0] >= width * .46 and emblem[3] - emblem[1] >= width * .46,
            f'House emblem is too small or clipped: {description}')
    height = frame[3] - frame[1]
    drawn_height = max(height, (frame[2] - frame[0]) * 1749 / 899)
    brim_bottom = frame[1] + height * (.5 - .027) + drawn_height * ((.46 - .5) * 1.085)
    # On a short display there is not enough space to put the entire oversize
    # centered shield below the photo's rightmost brim. Keep its visual center
    # below the brim; the tall layout still keeps the entire shield below it.
    if height >= 2.02 * width:
        require(emblem[1] >= brim_bottom, f'House emblem covers the Sorting Hat: {description}')
    else:
        require(emblem[1] >= brim_bottom - height * .06, f'House emblem sits too high: {description}')


def visible_tap_point(tree, node):
    """Use the actual app viewport, including valid edge-to-edge dock bounds."""
    root = next(tree.iter('node'), None)
    frame = bounds(root) if root is not None else None
    box = bounds(node)
    if frame is None or box is None or node.get('enabled') == 'false':
        return None
    left, top = max(box[0], frame[0]), max(box[1], frame[1])
    right, bottom = min(box[2], frame[2]), min(box[3], frame[3])
    if bottom - top < 24 or right - left < 24:
        return None
    return (left + right) // 2, (top + bottom) // 2


def vertical_scroll_gesture(tree, short=False, reverse=False):
    """Start and end inside the current vertical scroll viewport, not over a fixed footer."""
    root = next(tree.iter('node'), None)
    frame = bounds(root) if root is not None else None
    require(frame is not None, 'Release app viewport has no bounds')
    left, top, right, bottom = frame
    candidates = []
    for node in tree.iter('node'):
        if node.get('scrollable') != 'true' or node.get('enabled') == 'false':
            continue
        rect = bounds(node)
        if rect is None:
            continue
        x0, y0, x1, y1 = (max(left, rect[0]), max(top, rect[1]),
                          min(right, rect[2]), min(bottom, rect[3]))
        width, height = x1 - x0, y1 - y0
        # Compact chip strips can also report scrollable, but only horizontally.
        if height >= 160 and width >= 120:
            candidates.append((height, width, x0, y0, x1))
    if candidates:
        height, _, left, top, right = max(candidates)
    else:
        height = bottom - top
    require(height >= 100 and right - left >= 100, 'Release app scroll viewport is too small')
    x = (left + right) // 2
    low = top + round(height * (.80 if short else .85))
    high = top + round(height * (.55 if short else .26))
    y0, y1 = (high, low) if reverse else (low, high)
    return tuple(map(str, (x, y0, x, y1, 460 if short else 400)))


PLAYBACK_SWITCH = 'Play spell scenes automatically'


def playback_control(tree):
    matches = [node for node in tree.iter('node') if node.get('content-desc') == PLAYBACK_SWITCH]
    require(len(matches) <= 1, 'Multiple playback switches were exposed')
    if not matches:
        return None
    switch = matches[0]
    require(switch.get('checkable') == 'true' and switch.get('clickable') == 'true'
            and switch.get('enabled') != 'false', 'The playback control is not an interactive switch')
    return switch


def fully_visible_tap_point(tree, node):
    """A scroll item's bounds may extend under the fixed navigation dock."""
    box = bounds(node)
    frame = bounds(next(tree.iter('node')))
    if box is None or frame is None or visible_tap_point(tree, node) is None:
        return None
    parents = {child: parent for parent in tree.iter() for child in parent}
    left, top, right, bottom = frame
    ancestor = parents.get(node)
    while ancestor is not None:
        clip = bounds(ancestor) if ancestor.get('scrollable') == 'true' else None
        if clip is not None:
            left, top, right, bottom = max(left, clip[0]), max(top, clip[1]), min(right, clip[2]), min(bottom, clip[3])
        ancestor = parents.get(ancestor)
    if box[0] < left or box[1] < top or box[2] > right or box[3] > bottom:
        return None
    return (box[0] + box[2]) // 2, (box[1] + box[3]) // 2


def enable_playback_via_ui(read_tree, tap, reveal):
    for _ in range(15):
        tree = read_tree()
        target = playback_control(tree)
        point = fully_visible_tap_point(tree, target) if target is not None else None
        if point is None:
            reveal()
            continue
        if target.get('checked') != 'true':
            tap(*point)
        for _ in range(5):
            checked = playback_control(read_tree())
            if checked is not None and checked.get('checked') == 'true':
                return
        raise ReleaseError('Baseline playback preference could not be enabled through Settings')
    raise ReleaseError('The playback switch could not be fully revealed in Settings')


def checkable_for_label(tree, label):
    def node_bounds(node):
        values = re.findall(r'\d+', node.attrib.get('bounds', ''))
        return tuple(map(int, values)) if len(values) == 4 else None

    label_node = next((node for node in tree.iter('node')
                       if node.attrib.get('text', '').strip() == label
                       or node.attrib.get('content-desc', '').strip() == label), None)
    require(label_node is not None, f'Release UI setting label is inaccessible: {label}')
    label_box = node_bounds(label_node)
    require(label_box is not None, f'Release UI setting label has no bounds: {label}')
    controls = [node for node in tree.iter('node')
                if node.attrib.get('checkable') == 'true' and node_bounds(node)]
    require(controls, f'Release UI setting control is missing: {label}')
    label_center = (label_box[1] + label_box[3]) // 2
    control = min(controls, key=lambda node: abs(
        (node_bounds(node)[1] + node_bounds(node)[3]) // 2 - label_center))
    control_box = node_bounds(control)
    control_center = (control_box[1] + control_box[3]) // 2
    require(abs(control_center - label_center) <= max(48, label_box[3] - label_box[1]),
            f'Release UI setting control is not aligned with: {label}')
    return control


def smoke(apk, update_apk, output, evidence):
    version = source_version()
    release_checked, _, _ = inspect_apk(apk, version)
    update_version = {**version, 'version_code': version['version_code'] + 1}
    update_checked, _, _ = inspect_apk(update_apk, update_version)
    sdk = Path(os.environ.get('ANDROID_HOME') or os.environ['ANDROID_SDK_ROOT'])
    emulator = sdk / 'emulator/emulator'
    image = Path(os.environ.get('RECASTER_SYSTEM_IMAGE', str(sdk / 'system-images/android-30/google_apis/x86_64')))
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
        if not tolerate and completed.returncode != 0:
            detail = (completed.stderr or completed.stdout).decode(errors='replace').strip()
            suffix = f': {detail[-400:]}' if detail else ''
            require(False, f'Emulator command failed: {args[0]}{suffix}')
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

    def swipe_in_current_view(short=False, reverse=False):
        tree, _ = ui()
        shell('input', 'swipe', *vertical_scroll_gesture(tree, short=short, reverse=reverse))

    def click_text(text, scroll=False, short_scroll=False):
        for attempt in range(20 if short_scroll else (15 if scroll else 30)):
            tree, xml = ui()
            matches = [node for node in tree.iter('node')
                       if node.attrib.get('text', '').strip() == text or node.attrib.get('content-desc', '').strip() == text]
            for node in matches:
                point = visible_tap_point(tree, node)
                if point is not None:
                    shell('input', 'tap', str(point[0]), str(point[1]))
                    return xml
            if scroll:
                shell('input', 'swipe', *vertical_scroll_gesture(tree, short=short_scroll))
            else:
                time.sleep(1)
        raise ReleaseError(f'Release UI control is inaccessible: {text}')

    def require_screen(label):
        for _ in range(8):
            tree, _ = ui()
            if any(label in (node.get('text'), node.get('content-desc')) for node in tree.iter('node')):
                return
            time.sleep(1)
        raise ReleaseError(f'New screen did not open: {label}')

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
        prior_package = command(['shell', '-n', 'pm', 'path', APPLICATION_ID], tolerate=True)
        removed_old_identity = bool(b'package:' in prior_package)
        if removed_old_identity:
            require(b'Success' in command(['uninstall', APPLICATION_ID], save='previous-identity-uninstall.txt', timeout=120),
                    'The prior signing identity could not be removed from the clean test emulator')
        require(b'Success' in command(['install', '--no-streaming', str(apk)], save='release-fresh-install.txt', timeout=240),
                'The release APK did not install fresh after the signing-identity reset')
        require(b'Status: ok' in shell('am', 'start', '-W',
                '-a', 'android.settings.APPLICATION_DETAILS_SETTINGS', '-d', 'package:' + APPLICATION_ID,
                save='launcher-icon-app-info.txt', timeout=90), 'Android could not open the installed app information')
        require_screen('ReCaster')
        command(['exec-out', 'screencap', '-p'], save='installed-launcher-icon.png')
        require(b'Status: ok' in shell('am', 'start', '-W', '-n', APPLICATION_ID + '/.MainActivity', save='release-launch.txt', timeout=240),
                'The fresh release APK did not launch')
        from public_gift import GIFT_VERSION
        bundled_public_gift = version['version_code'] == GIFT_VERSION
        def require_public_note_without_signature():
            require_screen('For you, always.')
            note_ui, _ = ui()
            require(not any('Handwritten signature' == node.get('content-desc') for node in note_ui.iter('node')),
                    'The unsigned gift rendered an unexpected handwritten signature')
            require_screen('Continue')
        def cut_gift_ribbon(check_layout=False):
            require_screen('Cut ribbon to open gift')
            tree, _ = ui()
            nodes = list(tree.iter('node'))
            wrap = next((n for n in nodes if (n.get('content-desc') or '') == 'Cut ribbon to open gift'), None)
            require(wrap is not None and bounds(wrap), 'Scissors are missing from the wrapped gift')
            box = bounds(wrap)
            if check_layout:
                frame = bounds(next(tree.iter('node')))
                require(frame is not None and box[2]-box[0] >= (frame[2]-frame[0])*.58,
                        'Gift scissors did not scale up across the center ribbon')
                recipient = next((n for n in nodes if (n.get('text') or '').replace('\u00a0', ' ').startswith('To ')), None)
                sender = next((n for n in nodes if (n.get('text') or '').replace('\u00a0', ' ').startswith('From ')), None)
                require(recipient is not None and sender is not None and bounds(recipient) and bounds(sender),
                        'Gift address is missing or offscreen')
                address = bounds(recipient)
                send_bounds = bounds(sender)
                require(not any((n.get('text') or '').strip().lower() == 'tap' for n in nodes),
                        'The gift-wrap screen still displays a generic Tap prompt')
                if 'Mister' in (sender.get('text') or ''):
                    require(re.search(r'Mister\s*♥$', sender.get('text'))
                            and send_bounds[3] - address[1] <= (frame[3] - frame[1]) * .14,
                            'Gift tag is not compact or the heart is not inline after Mister')
                require(address[2] <= box[2] and address[3] < box[1], 'Gift tag did not sit in the upper-left above the scissors')
                shell('input', 'tap', str((address[0]+address[2])//2), str((address[1]+address[3])//2))
                require_screen('Cut ribbon to open gift')
                command(['exec-out', 'screencap', '-p'], save='gift-wrapping-first-open.png')
            shell('input', 'tap', str((box[0]+box[2])//2), str((box[1]+box[3])//2))
        if bundled_public_gift:
            cut_gift_ribbon(check_layout=True)
            require_public_note_without_signature()
            command(['exec-out', 'screencap', '-p'], save='dedication-first-open.png')
            click_text('Continue', scroll=True)
            require_screen('Enter')
        tree, _ = ui()
        labels = {node.attrib.get('text', '').strip() for node in tree.iter('node')}
        command(['exec-out', 'screencap', '-p'], save='welcome.png')
        def capture_intro_ceremony(title):
            require_screen(title)
            require_screen('Continue')
            name = title.split()[-1].lower()
            if bundled_public_gift:
                heading, counter = {
                    'house': ('The Sorting Ceremony', '1 of 4'),
                    'wand': ('Ollivanders', '1 of 4'),
                    'patronus': ('Choose your Patronus', '1 of 75')
                }[name]
                require_screen(heading)
                require_screen(counter)
                current, _ = ui()
                for label in (heading, title, counter, 'Continue'):
                    require_centered_label(current, label)
            if bundled_public_gift and title.endswith('Hogwarts House'):
                require_screen('Great Hall with the Sorting Hat on its stool')
                def verify_house_viewport(suffix=''):
                    houses = ('Gryffindor', 'Hufflepuff', 'Ravenclaw', 'Slytherin')
                    for page, house in enumerate(houses, 1):
                        require_screen(f'{house} house emblem')
                        require_screen(f'{page} of 4')
                        tree, _ = ui()
                        require_fixed_ceremony_viewport(tree, ('Wizard name', 'Choose this house', 'Continue', 'Back'))
                        require_centered_sorting_emblem(tree, f'{house} house emblem')
                        footer = [bounds(n) for n in tree.iter('node') if n.get('text') in ('Continue', 'Back') and bounds(n)]
                        choose = [n for n in tree.iter('node') if 'Choose this house' in
                                  ((n.get('text') or '') + '\n' + (n.get('content-desc') or '')).splitlines()
                                  and visible_tap_point(tree, n) is not None and bounds(n)]
                        require(len(footer) >= 2 and any(bounds(n)[3] < min(f[1] for f in footer) for n in choose),
                                f'Chooser or fixed footer is clipped for {house}{suffix}')
                        command(['exec-out', 'screencap', '-p'], save=f'onboarding-house-{house.lower()}{suffix}.png')
                        if page < len(houses):
                            click_text('Next')
                    for house in reversed(houses[:-1]):
                        click_text('Previous')
                        require_screen(f'{house} house emblem')
                    require_screen('1 of 4')

                verify_house_viewport()
                # Also replicate the proportions of the owner's taller Android
                # screenshot, then return to the unmodified upgrade fixture.
                try:
                    shell('wm', 'size', '945x2048')
                    shell('wm', 'density', '384')
                    require_screen('The Sorting Ceremony')
                    tall, _ = ui()
                    frame = bounds(next(tall.iter('node')))
                    require(frame and frame[3] - frame[1] >= (frame[2] - frame[0]) * 2,
                            'Tall Android viewport override was not applied')
                    verify_house_viewport('-tall')
                finally:
                    shell('wm', 'density', 'reset')
                    shell('wm', 'size', 'reset')
                require_screen('The Sorting Ceremony')
            if bundled_public_gift and title.endswith('Magic Caster Wand'):
                def verify_wand_viewport(suffix=''):
                    seen = set()
                    for page in range(4):
                        tree, _ = ui()
                        require_fixed_ceremony_viewport(tree, ('Choose this wand', 'Continue', 'Back'))
                        label = next((n.get('content-desc') for n in tree.iter('node')
                                      if (n.get('content-desc') or '').endswith('upright Magic Caster Wand')), None)
                        require(label is not None and label not in seen, 'A real upright wand did not render on its carousel page')
                        seen.add(label)
                        command(['exec-out', 'screencap', '-p'], save=f'onboarding-wand-{page+1}{suffix}.png')
                        if page < 3:
                            click_text('Next')
                            require_screen(f'{page+2} of 4')
                    require(seen == {f'{name} upright Magic Caster Wand' for name in
                                    ('Defiant', 'Heroic', 'Honourable', 'Loyal')},
                            'The carousel did not render all four published wand designs')
                    for _ in range(3):
                        click_text('Previous')
                    require_screen('1 of 4')

                verify_wand_viewport()
                try:
                    shell('wm', 'size', '945x2048')
                    shell('wm', 'density', '384')
                    require_screen('Ollivanders')
                    verify_wand_viewport('-tall')
                finally:
                    shell('wm', 'density', 'reset')
                    shell('wm', 'size', 'reset')
                require_screen('Ollivanders')
            command(['exec-out', 'screencap', '-p'], save='onboarding-' + name + '.png')
            if bundled_public_gift and title.endswith('Patronus'):
                initial, _ = ui()
                require_fixed_ceremony_viewport(initial, ('Choose this Patronus', 'Find an animal', 'Random Patronus', 'Continue', 'Back'))
                require(not any(n.get('text') == 'Search animals' for n in initial.iter('node')),
                        'Patronus search appeared before being requested')
                click_text('Find an animal', scroll=True)
                require_screen('Search animals')
                click_text('Hide search')
                require_screen('Continue')
                try:
                    shell('wm', 'size', '945x2048')
                    shell('wm', 'density', '384')
                    require_screen('Choose your Patronus')
                    tall, _ = ui()
                    require_fixed_ceremony_viewport(tall, ('Choose this Patronus', 'Find an animal', 'Random Patronus', 'Continue', 'Back'))
                    command(['exec-out', 'screencap', '-p'], save='onboarding-patronus-tall.png')
                finally:
                    shell('wm', 'density', 'reset')
                    shell('wm', 'size', 'reset')

        complete_first_run_if_present(labels, click_text, ceremony_check=capture_intro_ceremony)
        click_text('Spells')
        require_screen('Spellbook')
        command(['exec-out', 'screencap', '-p'], save='spellbook.png')
        shell('input', 'keyevent', 'KEYCODE_HOME')
        # Fresh and enlarged-text launches exercise reduced motion. This same
        # install also has to navigate with the visual reveal enabled.
        shell('settings', 'put', 'global', 'animator_duration_scale', '1')
        try:
            require(shell('settings', 'get', 'global', 'animator_duration_scale').strip() in (b'1', b'1.0'),
                    'Could not enable Android motion for the warm launch')
            shell('am', 'start', '-W', '-a', 'android.intent.action.MAIN',
                  '-c', 'android.intent.category.LAUNCHER', '-f', '0x10200000',
                  '-n', APPLICATION_ID + '/.MainActivity', save='warm-launch.txt', timeout=240)
            require_screen('ReCaster')
            require_screen('Enter')
            command(['exec-out', 'screencap', '-p'], save='warm-launch-opening.png')
            click_text('Enter')
            require_screen('Spellbook')
        finally:
            shell('settings', 'put', 'global', 'animator_duration_scale', '0')
        click_text('Wizard')
        require_screen('Your Wand')
        command(['exec-out', 'screencap', '-p'], save='wizard-profile.png')
        click_text('Choose House', scroll=True)
        require_screen('Choose your Hogwarts House')
        command(['exec-out', 'screencap', '-p'], save='house-chooser.png')
        click_text('Close')
        click_text('Choose Patronus', scroll=True)
        require_screen('Choose your Patronus')
        require_screen('Find an animal')
        require_screen('Wolf')
        require_screen('Arctic Fox')
        command(['exec-out', 'screencap', '-p'], save='patronus-chooser.png')
        click_text('Find an animal')
        shell('input', 'text', 'Arctic')
        require_screen('Clear search')
        require_screen('Arctic Fox')
        filtered, _ = ui()
        require(not any('Wolf' in (node.get('text'), node.get('content-desc'))
                        for node in filtered.iter('node')), 'Patronus search did not filter unrelated animals')
        click_text('Clear search')
        require_screen('Wolf')
        click_text('Wolf')
        require_screen('PATRONUS PREVIEW')
        require_screen('Choose this Patronus')
        command(['exec-out', 'screencap', '-p'], save='patronus-preview.png')
        click_text('Choose a different Patronus')
        require_screen('Choose your Patronus')
        click_text('Close')
        click_text('Devices')
        require_screen('Muggle Devices')
        require_screen('Wand')
        require_screen('Lights')
        require_screen('Speakers')
        require_screen('TV')
        command(['exec-out', 'screencap', '-p'], save='devices.png')
        click_text('Speakers')
        require_screen('Connect Bluetooth speaker')
        command(['exec-out', 'screencap', '-p'], save='device-speaker-icons.png')
        click_text('Wand')
        require_screen('Add a Wand')
        click_text('Open the wand ceremony', scroll=True)
        require_screen('Meet your wand')
        click_text('Continue', scroll=True)
        require_screen('Give it a wave')
        click_text('Continue', scroll=True)
        require_screen('Try a little wiggle')
        click_text('Learn Lumos', scroll=True)
        require_screen('Your first spell: Lumos')
        require_screen('Study the movement now; connect your wand to finish.')
        command(['exec-out', 'screencap', '-p'], save='lumos-lesson.png')
        click_text('Devices')
        click_text('First Cast', scroll=True)
        require_screen('WAND CEREMONY')
        require_screen('Bluetooth permission is needed to find your wand.')
        command(['exec-out', 'screencap', '-p'], save='first-cast.png')
        progress_file = f'/data/user/0/{APPLICATION_ID}/shared_prefs/spell_progress_v1.xml'
        progress_before_demo = shell('cat', progress_file, tolerate=True)
        click_text('Rehearse without a wand', scroll=True)
        require_screen('Demo only')
        click_text('Simulate finding the wand', scroll=True)
        click_text('Simulate grip ready', scroll=True)
        click_text('Preview Lumos cast', scroll=True)
        require_screen('Demo Lumos complete')
        command(['exec-out', 'screencap', '-p'], save='first-cast-rehearsal.png')
        click_text('Replay demo', scroll=True)
        require_screen('Simulate finding the wand')
        click_text('Back to First Cast', scroll=True)
        require_screen('Bluetooth permission is needed to find your wand.')
        require(shell('cat', progress_file, tolerate=True) == progress_before_demo,
                'Rehearsing Lumos changed real practice or mastery data')
        click_text('Devices')
        click_text('TV')
        click_text('Open TV companion', scroll=True)
        require_screen('ReCaster TV')
        require_screen('Start TV session')
        command(['exec-out', 'screencap', '-p'], save='tv-companion.png')
        click_text('Devices')
        click_text('Lights')
        require_screen('Connect Philips Hue')
        require_screen('Find LIFX color bulbs')
        command(['exec-out', 'screencap', '-p'], save='muggle-lights.png')
        click_text('Find LIFX color bulbs', scroll=True)
        require_screen('LIFX color bulbs')
        require_screen('Find LIFX bulbs')
        command(['exec-out', 'screencap', '-p'], save='lifx.png')
        click_text('Devices')
        click_text('Connect Philips Hue', scroll=True)
        require_screen('Philips Hue')
        require_screen('Bridge IP address')
        require_screen('Verify Hue Bridge')
        command(['exec-out', 'screencap', '-p'], save='hue.png')
        click_text('Duel')
        require_screen('Duelling Club')
        command(['exec-out', 'screencap', '-p'], save='duel.png')
        require_screen('Host Duel')
        require_screen('Join Duel')
        click_text('How to play', scroll=True)
        require_screen('How to play')
        click_text('Got it')
        click_text('Host Duel', scroll=True)
        require_screen('Duel with a Friend')
        require_screen('Pair your wand')
        command(['exec-out', 'screencap', '-p'], save='wifi-duel.png')
        click_text('Home')
        require_screen('Begin the lesson')
        command(['exec-out', 'screencap', '-p'], save='home-chapters.png')
        click_text('More tools', scroll=True)
        click_text('Casting', scroll=True)
        require_screen('Live casting')
        require_screen('Wand offline')
        command(['exec-out', 'screencap', '-p'], save='casting-chamber.png')
        click_text('Home')
        open_settings_from_home(click_text)
        enable_playback_via_ui(
            lambda: ui()[0],
            lambda x, y: shell('input', 'tap', str(x), str(y)),
            lambda: swipe_in_current_view(short=True),
        )
        click_text('Spells')
        open_spell_and_verify_back(click_text, 'Lumos')
        require_screen('Spell mastery')
        command(['exec-out', 'screencap', '-p'], save='spell-detail.png')
        click_text('Follow the wand path', scroll=True)
        command(['exec-out', 'screencap', '-p'], save='movement-study.png')
        click_text('Simulate successful cast', scroll=True)
        xml = wait_for_simulated_success(
            ui, lambda: swipe_in_current_view(short=True, reverse=True))
        (evidence / 'release-practice-ui.xml').write_bytes(xml)
        shell('input', 'keyevent', '4')
        open_expelliarmus_from_gallery_top(click_text, require_screen)
        command(['exec-out', 'screencap', '-p'], save='expelliarmus-hd.png')
        original_scale = shell('settings', 'get', 'system', 'font_scale').decode().strip()
        try:
            shell('am', 'force-stop', APPLICATION_ID)
            shell('settings', 'put', 'system', 'font_scale', '1.35')
            require(shell('settings', 'get', 'system', 'font_scale').strip() == b'1.35',
                    'Could not enable Android large type')
            require(b'Status: ok' in shell('am', 'start', '-W', '-n', APPLICATION_ID + '/.MainActivity',
                    save='large-type-launch.txt', timeout=240), 'ReCaster failed to launch with Android large type')
            verify_large_type(click_text, require_screen,
                              lambda filename: command(['exec-out', 'screencap', '-p'], save=filename))
        finally:
            shell('am', 'force-stop', APPLICATION_ID)
            if original_scale in ('', 'null'):
                shell('settings', 'delete', 'system', 'font_scale')
            else:
                shell('settings', 'put', 'system', 'font_scale', original_scale)
        if not bundled_public_gift:
            # Synthetic imagery only. No actual gift assets ever enter the release runner.
            fixture = Path(__file__).with_name('fixtures') / 'dedication-smoke.recaster-gift'
            app_data = f'/data/user/0/{APPLICATION_ID}'
            gift_target = f'{app_data}/no_backup/gift-dedication.recaster-gift'
            command(['push', str(fixture), '/data/local/tmp/recaster-gift-smoke'])
            owner = shell('stat', '-c', '%u:%g', app_data).decode().strip()
            require(re.fullmatch(r'[0-9]+:[0-9]+', owner) is not None, 'Could not read emulator app UID')
            shell('cp', '/data/local/tmp/recaster-gift-smoke', gift_target)
            shell('chown', owner, gift_target)
            shell('chmod', '600', gift_target)
            shell('restorecon', gift_target)
            require(b'Status: ok' in shell('am', 'start', '-W', '-n', APPLICATION_ID + '/.MainActivity',
                    timeout=240), 'The gift fixture did not launch')
            wrap = None
            for _ in range(8):
                wrapped_ui, _ = ui()
                wrap = next((n for n in wrapped_ui.iter('node')
                             if 'Cut ribbon to open gift' in (n.get('text') or '')
                             or 'Cut ribbon to open gift' in (n.get('content-desc') or '')), None)
                if wrap is not None:
                    break
            require(wrap is not None and bounds(wrap), 'The gift wrapping did not open')
            command(['exec-out', 'screencap', '-p'], save='gift-wrapping-first-open.png')
            box = bounds(wrap)
            shell('input', 'tap', str((box[0]+box[2])//2), str((box[1]+box[3])//2))
            require_screen('A test dedication')
            require_screen('Continue')
            command(['exec-out', 'screencap', '-p'], save='dedication-first-open.png')
            click_text('Continue', scroll=True)
            require_screen('Enter')
            click_text('Enter')
            require_screen('Spellbook')
        shell('am', 'force-stop', APPLICATION_ID)
        require(b'Status: ok' in shell('am', 'start', '-W', '-n', APPLICATION_ID + '/.MainActivity',
                timeout=240), 'ReCaster did not relaunch after the dedication')
        require_screen('Enter')
        click_text('Enter')
        click_text('Home')
        open_settings_from_home(click_text)
        click_text('View dedication', scroll=True)
        if bundled_public_gift:
            require_public_note_without_signature()
        else:
            require_screen('A test dedication')
        command(['exec-out', 'screencap', '-p'], save='dedication-settings-replay.png')
        click_text('Continue', scroll=True)
        if bundled_public_gift:
            require_screen('Journey & magic library')
            click_text('Replay gift wrapping', scroll=True)
            require_screen('Cut ribbon to open gift')
            command(['exec-out', 'screencap', '-p'], save='gift-wrapping-settings-replay.png')
            cut_gift_ribbon()
            require_public_note_without_signature()
            click_text('Continue', scroll=True)
        require_screen('Journey & magic library')
        before = {}
        for filename in ['spell_progress_v1.xml', 'recaster_settings_v1.xml']:
            data = shell('cat', f'/data/user/0/{APPLICATION_ID}/shared_prefs/{filename}', save='before-' + filename)
            before[filename] = preferences(data)
        require_lumos_simulated_record(before['spell_progress_v1.xml'])
        require(before['recaster_settings_v1.xml'].get('auto_video', (None, None))[1] == 'true', 'Baseline preference was not saved')
        shell('am', 'force-stop', APPLICATION_ID)
        require(b'Success' in command(['install', '-r', '--no-streaming', str(update_apk)], save='future-update-install.txt', timeout=240),
                'The same-signer future update did not install in place')
        require(b'Status: ok' in shell('am', 'start', '-W', '-n', APPLICATION_ID + '/.MainActivity', save='future-update-launch.txt', timeout=240),
                'The future-update APK did not launch')
        require_screen('ReCaster')
        require_screen('Enter')
        command(['exec-out', 'screencap', '-p'], save='upgrade-opening.png')
        click_text('Enter')
        require_screen('Spellbook')
        package = shell('dumpsys', 'package', APPLICATION_ID, save='upgraded-package.txt').decode()
        require(f"versionCode={update_version['version_code']}" in package, 'Installed future update has the wrong versionCode')
        preserved = {}
        for filename in before:
            data = shell('cat', f'/data/user/0/{APPLICATION_ID}/shared_prefs/{filename}', save='after-' + filename)
            after = preferences(data)
            preserved[filename] = all(after.get(key) == value for key, value in before[filename].items())
        require(all(preserved.values()), 'Existing application data changed or disappeared during update')
        click_text('Home')
        open_settings_from_home(click_text)
        click_text('View dedication', scroll=True)
        if bundled_public_gift:
            require_public_note_without_signature()
        else:
            require_screen('A test dedication')
        click_text('Continue', scroll=True)
        require_screen('Journey & magic library')
        crashes = command(['logcat', '-d', '-b', 'crash', '-v', 'threadtime'], save='crash-log.txt')
        require(APPLICATION_ID.encode() not in crashes, 'ReCaster crashed during the installation acceptance test')
        (evidence / 'premium-launch.png').write_bytes(command(['exec-out', 'screencap', '-p']))
        result = dict(passed=True, fresh_install_after_identity_reset=True,
                      previous_identity_removed_from_emulator=removed_old_identity,
                      release_version_code=version['version_code'],
                      future_update_version_code=update_version['version_code'],
                      release_apk_sha256=release_checked['apk_sha256'],
                      future_update_apk_sha256=update_checked['apk_sha256'],
                      release_certificate_sha256=release_checked['certificate_sha256'],
                      future_update_certificate_sha256=update_checked['certificate_sha256'],
                      future_update_passed=True, opening_on_warm_launcher=True, opening_after_upgrade=True,
                      opening_with_motion_and_reduced_motion=True,
                      ui_screenshots=['installed-launcher-icon.png', 'welcome.png', 'warm-launch-opening.png', 'opening-large-type.png', 'spellbook-large-type.png', 'spellbook.png', 'wizard-profile.png', 'house-chooser.png', 'patronus-chooser.png', 'patronus-preview.png', 'patronus-large-type.png', 'patronus-preview-large-type.png', 'devices.png', 'device-speaker-icons.png', 'muggle-lights.png', 'lumos-lesson.png', 'first-cast.png', 'first-cast-rehearsal.png', 'tv-companion.png', 'lifx.png', 'hue.png', 'duel.png', 'wifi-duel.png', 'home-chapters.png', 'casting-chamber.png', 'spell-detail.png', 'movement-study.png', 'expelliarmus-hd.png'],
                      android_api=30, large_type_font_scale=1.35, large_type_patronus_passed=True, acceleration='KVM' if accelerated else 'software TCG',
                      bundled_gift_without_handwriting=bundled_public_gift,
                      woodland_wrapping_layout_and_replay=bundled_public_gift,
                      spacious_ceremony_controls_passed=bundled_public_gift,
                      wrapped_gift_first_open_passed=True,
                      private_dedication_first_open_passed=True, private_dedication_replay_passed=True,
                      private_dedication_preserved_after_upgrade=True,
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
    parser.add_argument('--update-apk', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--evidence', type=Path, required=True)
    args = parser.parse_args()
    try:
        smoke(args.apk, args.update_apk, args.output, args.evidence)
    except ReleaseError as error:
        raise SystemExit(f'Upgrade acceptance failed: {error}')
