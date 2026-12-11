#!/usr/bin/env python3
"""Fail-closed release operations for the enrolled ReCaster Android identity."""
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import urllib.request
import xml.etree.ElementTree as ET

REPOSITORY = 'Lamont-Labs/ReCaster'
APPLICATION_ID = 'com.lamontlabs.recaster'
CERTIFICATE_SHA256 = '63E3B500C99BA3BB14583504050965B636A58FF91B52B9C74E909EA6412D99B0'
PREVIOUS_DISTRIBUTED_CODE = 2
SIGNING_SECRET_NAMES = (
    'RECASTER_KEYSTORE_BASE64',
    'RECASTER_STORE_PASSWORD',
    'RECASTER_KEY_ALIAS',
    'RECASTER_KEY_PASSWORD',
)
ROOT = Path(__file__).resolve().parents[2]


class ReleaseError(RuntimeError):
    pass


def require(condition, message):
    if not condition:
        raise ReleaseError(message)


def run(args, *, env=None, binary=False):
    result = subprocess.run(args, env=env, capture_output=True, text=not binary)
    require(result.returncode == 0, f'Command failed: {Path(args[0]).name}; signing or release verification stopped')
    return result.stdout


def source_version(text=None):
    text = text if text is not None else (ROOT / 'app/build.gradle.kts').read_text()
    result = {}
    for key, pattern in {
        'application_id': r'applicationId\s*=\s*"([^"\n]+)"',
        'version_name': r'versionName\s*=\s*"([^"\n]+)"',
        'version_code': r'versionCode\s*=\s*(\d+)\b',
    }.items():
        matches = re.findall(pattern, text)
        require(len(matches) == 1, f'Expected exactly one literal {key} declaration')
        result[key] = matches[0]
    result['version_code'] = int(result['version_code'])
    require(result['application_id'] == APPLICATION_ID, 'Application ID must never change')
    require(result['version_code'] > 0, 'versionCode must be positive')
    require(re.fullmatch(r'\d+\.\d+\.\d+(?:[-+][A-Za-z0-9.-]+)?', result['version_name']), 'Unsafe or invalid versionName')
    result['tag'] = f"v{result['version_name']}-v{result['version_code']}"
    result['apk_name'] = f"ReCaster-{result['version_name']}-v{result['version_code']}-permanent-signed.apk"
    return result


def trusted_main(env=None):
    env = os.environ if env is None else env
    require(env.get('GITHUB_REPOSITORY') == REPOSITORY, 'Release repository mismatch')
    require(env.get('GITHUB_REF') == 'refs/heads/main', 'Signing is restricted to main')
    require(env.get('GITHUB_EVENT_NAME') in ['push', 'workflow_dispatch'], 'Pull requests and untrusted events cannot sign releases')


def signing_secret_preflight(env=None):
    env = os.environ if env is None else env
    missing = [name for name in SIGNING_SECRET_NAMES if not env.get(name, '').strip()]
    require(not missing, 'Missing GitHub signing environment secrets: ' + ', '.join(missing))
    require(env['RECASTER_KEY_ALIAS'] == 'recaster', 'Unexpected signing alias; expected recaster')
    print('All four permanent signing secrets are present; secret values were not displayed.')


def github_json(path):
    require(path.startswith(f'/repos/{REPOSITORY}/'), 'Unexpected GitHub API destination')
    headers = {'Accept': 'application/vnd.github+json', 'X-GitHub-Api-Version': '2022-11-28'}
    token = os.environ.get('GH_TOKEN') or os.environ.get('GITHUB_TOKEN')
    if token:
        headers['Authorization'] = 'Bearer ' + token
    with urllib.request.urlopen(urllib.request.Request('https://api.github.com' + path, headers=headers), timeout=60) as response:
        return json.load(response)


def releases():
    result = []
    for page in range(1, 101):
        batch = github_json(f'/repos/{REPOSITORY}/releases?per_page=100&page={page}')
        require(isinstance(batch, list), 'Invalid release inventory')
        result.extend(batch)
        if len(batch) < 100:
            return result
    raise ReleaseError('Release pagination exceeded safety limit')


def release_plan(version, inventory, explicit=False):
    maximum = PREVIOUS_DISTRIBUTED_CODE
    for release in inventory:
        if release.get('draft'):
            continue
        for asset in release.get('assets', []):
            name = asset.get('name', '')
            if name.endswith('.apk'):
                match = re.fullmatch(r'ReCaster-[A-Za-z0-9.+-]+-v(\d+)-permanent-signed\.apk', name)
                require(match, 'Published APK has an unrecognized version code; review release inventory')
                maximum = max(maximum, int(match.group(1)))
    code = version['version_code']
    require(code >= maximum, 'Source versionCode is lower than a previously distributed APK')
    if code == maximum:
        require(not explicit, 'An explicit release requires increasing versionCode')
        return {**version, 'release_required': False, 'previous_maximum_code': maximum}
    return {**version, 'release_required': True, 'previous_maximum_code': maximum}


def plan():
    trusted_main()
    result = release_plan(source_version(), releases(), os.environ.get('RELEASE_EXPLICIT') == 'true')
    output = os.environ.get('GITHUB_OUTPUT')
    if output:
        with open(output, 'a') as stream:
            for key in ['release_required', 'version_code', 'version_name', 'tag', 'apk_name']:
                value = str(result[key]).lower() if isinstance(result[key], bool) else str(result[key])
                stream.write(f'{key}={value}\n')
    print(json.dumps(result))


def restore_signer():
    trusted_main()
    signing_secret_preflight()
    parent = Path(os.environ['RUNNER_TEMP']).resolve()
    private = Path(tempfile.mkdtemp(prefix='recaster-signing-', dir=parent))
    private.chmod(0o700)
    try:
        key = private / 'recaster-release.p12'
        try:
            decoded = base64.b64decode(os.environ['RECASTER_KEYSTORE_BASE64'], validate=True)
        except ValueError as error:
            raise ReleaseError('Encoded signing secret is malformed') from error
        require(0 < len(decoded) <= 48 * 1024, 'Unexpected signing keystore size')
        key.write_bytes(decoded)
        key.chmod(0o600)
        certificate = private / 'certificate.der'
        try:
            run(['keytool', '-J-XX:+PerfDisableSharedMem', '-exportcert', '-storetype', 'PKCS12',
                 '-keystore', str(key), '-alias', 'recaster', '-storepass:env', 'RECASTER_STORE_PASSWORD',
                 '-file', str(certificate)])
        except ReleaseError:
            raise ReleaseError('Could not open the permanent PKCS12 keystore with alias recaster; verify the store password and encrypted backup.') from None
        require(hashlib.sha256(certificate.read_bytes()).hexdigest().upper() == CERTIFICATE_SHA256,
                'Recovered signing secret does not match the permanent certificate')
        probe = private / 'SignerKeyProbe.java'
        probe.write_text("""import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Key;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.Signature;

public class SignerKeyProbe {
    public static void main(String[] args) throws Exception {
        char[] storePassword = System.getenv("RECASTER_STORE_PASSWORD").toCharArray();
        char[] keyPassword = System.getenv("RECASTER_KEY_PASSWORD").toCharArray();
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream input = Files.newInputStream(Path.of(args[0]))) {
            store.load(input, storePassword);
        }
        Key key = store.getKey("recaster", keyPassword);
        if (!(key instanceof PrivateKey)) {
            throw new IllegalStateException("Signer alias does not contain a private key");
        }
        Signature signature = Signature.getInstance("SHA256withRSA");
        byte[] challenge = "ReCaster permanent signer verification".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        signature.initSign((PrivateKey) key);
        signature.update(challenge);
        byte[] proof = signature.sign();
        signature.initVerify(store.getCertificate("recaster"));
        signature.update(challenge);
        if (!signature.verify(proof)) {
            throw new IllegalStateException("Signer challenge did not verify");
        }
        System.out.println("Permanent private-key challenge passed.");
    }
}
""")
        probe.chmod(0o600)
        try:
            result = subprocess.run(
                ['java', '--source', '17', str(probe), str(key)],
                capture_output=True,
                text=True,
            )
            require(result.returncode == 0 and 'Permanent private-key challenge passed.' in result.stdout,
                    'The permanent key alias or key password could not sign a verification challenge.')
        finally:
            probe.unlink(missing_ok=True)
        with open(os.environ['GITHUB_ENV'], 'a') as stream:
            stream.write(f'RECASTER_KEYSTORE={key}\nRECASTER_SIGNING_DIRECTORY={private}\n')
        print('Permanent certificate and private-key access verified.')
        return {'certificate_sha256': CERTIFICATE_SHA256, 'alias': 'recaster'}
    except BaseException:
        shutil.rmtree(private, ignore_errors=True)
        raise


def verify_signer(output):
    identity = restore_signer()
    result = {
        'verified': True,
        'repository': REPOSITORY,
        'ref': os.environ['GITHUB_REF'],
        'source_commit': os.environ['GITHUB_SHA'],
        'workflow_run_id': os.environ['GITHUB_RUN_ID'],
        'workflow_run_attempt': os.environ['GITHUB_RUN_ATTEMPT'],
        'workflow_job': os.environ.get('GITHUB_JOB'),
        'runner_name': os.environ.get('RUNNER_NAME'),
        'runner_os': os.environ.get('RUNNER_OS'),
        'runner_arch': os.environ.get('RUNNER_ARCH'),
        'verification_runner': os.environ.get('SIGNER_VERIFICATION_RUNNER'),
        'certificate_sha256': identity['certificate_sha256'],
        'key_alias': identity['alias'],
        'private_key_challenge': 'SHA256withRSA sign/verify passed',
        'apk_built': False,
        'release_published': False,
    }
    report = Path(output)
    report.write_text(json.dumps(result, indent=2) + '\n')
    summary = os.environ.get('GITHUB_STEP_SUMMARY')
    if summary:
        with open(summary, 'a') as stream:
            stream.write(
                '## ReCaster permanent signer verification\n\n'
                '- Certificate fingerprint matched the pinned SHA-256.\n'
                '- Permanent private key signed and verified an in-memory challenge.\n'
                '- No APK was built and no release was published.\n'
                f'- Evidence: `{report.name}`.\n'
            )
    print('Permanent signer verified on this runner; no APK was built or published.')


def cleanup():
    value = os.environ.get('RECASTER_SIGNING_DIRECTORY')
    if not value:
        return
    directory = Path(value).resolve()
    parent = Path(os.environ['RUNNER_TEMP']).resolve()
    require(directory.parent == parent and directory.name.startswith('recaster-signing-'), 'Unsafe cleanup path')
    shutil.rmtree(directory, ignore_errors=False)
    print('Temporary signing material removed')


def build_tools():
    sdk = Path(os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT', ''))
    candidates = list((sdk / 'build-tools').glob('*'))
    candidates = [p for p in candidates if all((p / name).is_file() for name in ['apksigner', 'aapt2', 'zipalign'])]
    require(candidates, 'Android verification tools are unavailable')
    return sorted(candidates, key=lambda p: tuple(int(x) for x in re.findall(r'\d+', p.name)), reverse=True)[0]


def inspect_apk(apk, version):
    apk = Path(apk)
    require(apk.is_file(), 'APK file is missing')
    tools = build_tools()
    signature = run([str(tools / 'apksigner'), 'verify', '--verbose', '--print-certs', str(apk)])
    match = re.search(r'certificate SHA-256 digest:\s*([0-9a-fA-F]+)', signature)
    require(match and match.group(1).upper() == CERTIFICATE_SHA256, 'APK certificate differs from the permanent signing identity')
    require('Number of signers: 1' in signature, 'APK must have exactly one signer')
    badging = run([str(tools / 'aapt2'), 'dump', 'badging', str(apk)])
    package = re.search(r"package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging)
    require(package and package.groups() == (APPLICATION_ID, str(version['version_code']), version['version_name']), 'Packaged application ID or version mismatch')
    require('application-debuggable' not in badging, 'Debug APKs cannot be permanent releases')
    require("launchable-activity: name='com.lamontlabs.recaster.MainActivity'" in badging, 'Launcher activity mismatch')
    run([str(tools / 'zipalign'), '-c', '-P', '16', '4', str(apk)])
    minimum = re.search(r"(?:minSdkVersion|sdkVersion):'([0-9]+)'", badging)
    target = re.search(r"targetSdkVersion:'([0-9]+)'", badging)
    require(minimum and target, 'APK SDK metadata is missing')
    result = dict(application_id=APPLICATION_ID, version_code=version['version_code'],
                  version_name=version['version_name'], certificate_sha256=CERTIFICATE_SHA256,
                  apk_sha256=hashlib.sha256(apk.read_bytes()).hexdigest(), apk_size_bytes=apk.stat().st_size,
                  min_sdk=int(minimum.group(1)), target_sdk=int(target.group(1)), debuggable=False)
    return result, signature, badging


def regression_results():
    results = {}
    for variant in ['debug', 'release']:
        folder = ROOT / f'app/build/test-results/test{variant.title()}UnitTest'
        suites = [ET.parse(path).getroot() for path in folder.glob('TEST-*.xml')]
        values = {name: sum(int(s.attrib.get(name, 0)) for s in suites) for name in ['tests', 'failures', 'errors', 'skipped']}
        require(values['tests'] > 0 and all(values[n] == 0 for n in ['failures', 'errors', 'skipped']), f'{variant} regression suite did not pass completely')
        values['suites'] = len(suites)
        issues = ET.parse(ROOT / f'app/build/reports/lint-results-{variant}.xml').getroot().findall('issue')
        severities = {}
        for issue in issues:
            severity = issue.attrib['severity']
            severities[severity] = severities.get(severity, 0) + 1
        require(not severities.get('Error') and not severities.get('Fatal'), f'{variant} lint has release-blocking findings')
        results[variant] = dict(regression=values, lint=severities)
    return results


def public_gift_apk(apk, version_code, output):
    from public_gift import GIFT_VERSION, GIFT_ARCHIVE, add_public_gift
    if version_code != GIFT_VERSION:
        return apk
    import tempfile
    with tempfile.TemporaryDirectory(prefix='recaster-gift-proof-', dir=output.parent) as temp:
        packed = Path(temp) / 'checked-gift.apk'
        add_public_gift(Path(apk), Path(__file__).with_name('fixtures') / GIFT_ARCHIVE, packed)
        shutil.copyfile(packed, output)
    return output


def prepare(apk, destination):
    version = source_version()
    destination = Path(destination)
    destination.mkdir(parents=True, exist_ok=True)
    output = destination / version['apk_name']
    apk = public_gift_apk(apk, version['version_code'], output)
    metadata, signature, badging = inspect_apk(apk, version)
    metadata['checks'] = regression_results()
    metadata['source_commit'] = run(['git', '-C', str(ROOT), 'rev-parse', 'HEAD']).strip()
    metadata['repository'] = REPOSITORY
    metadata['tag'] = version['tag']
    metadata['apk_name'] = version['apk_name']
    if os.environ.get('GITHUB_ACTIONS') == 'true':
        trusted_main()
        require(metadata['source_commit'] == os.environ.get('GITHUB_SHA'), 'Built source differs from the trusted workflow source')
        run(['git', '-C', str(ROOT), 'diff', '--quiet'])
        run(['git', '-C', str(ROOT), 'diff', '--cached', '--quiet'])
        metadata['workflow_run'] = f"https://github.com/{REPOSITORY}/actions/runs/{os.environ['GITHUB_RUN_ID']}"
    if Path(apk).resolve() != output.resolve():
        shutil.copyfile(apk, output)
    (destination / (version['apk_name'] + '.sha256')).write_text(f"{metadata['apk_sha256']}  {version['apk_name']}\n")
    (destination / 'signature-verification.txt').write_text(signature)
    (destination / 'apk-manifest.txt').write_text(badging)
    (destination / 'release-manifest.json').write_text(json.dumps(metadata, indent=2) + '\n')
    print(json.dumps(metadata))


def verify_upgrade_evidence(smoke, metadata, version):
    require(smoke.get('passed') is True, 'Fresh-install and future-update acceptance is missing')
    from public_gift import GIFT_VERSION
    if version['version_code'] == GIFT_VERSION:
        require(smoke.get('bundled_gift_without_handwriting') is True,
                'The packaged gift was not verified to open without a handwritten signature')
        require(smoke.get('woodland_wrapping_layout_and_replay') is True,
                'The top-left gift tag and scissors-only first-open/replay were not verified')
        require(smoke.get('spacious_ceremony_controls_passed') is True,
                'The larger visual stages and quiet, searchable Patronus picker were not verified')
    require(smoke.get('release_apk_sha256') == metadata['apk_sha256'],
            'Fresh-install evidence belongs to a different release APK')
    require(smoke.get('release_version_code') == version['version_code'],
            'Fresh-install evidence has the wrong release version')
    require(smoke.get('future_update_version_code') == version['version_code'] + 1,
            'Future-update fixture did not use the next test-only version code')
    require(smoke.get('release_certificate_sha256') == CERTIFICATE_SHA256
            and smoke.get('future_update_certificate_sha256') == CERTIFICATE_SHA256,
            'Fresh release and future-update fixture do not share the pinned certificate')
    require(smoke.get('future_update_apk_sha256') and smoke.get('future_update_passed') is True,
            'Same-signer future update was not verified')
    require(smoke.get('fresh_install_after_identity_reset') is True,
            'The release APK was not installed fresh after the signing-identity reset')
    require(smoke.get('practice_preserved') is True and smoke.get('preferences_preserved') is True,
            'Application data was not preserved across the same-signer update')


def gh(args, *, input_text=None, check=True):
    completed = subprocess.run(['gh', *args], input=input_text, capture_output=True, text=True)
    if check:
        require(completed.returncode == 0, 'Authenticated GitHub release operation failed')
    return completed


def release_notes(version, metadata):
    return (f"ReCaster {version['version_name']} (versionCode {version['version_code']}), signed with the owner's new permanent key.\n\n"
            f"Application ID: `{APPLICATION_ID}`\n\nSource: `{metadata['source_commit']}`\n\n"
            f"APK SHA-256: `{metadata['apk_sha256']}`\n\nCertificate SHA-256: `{CERTIFICATE_SHA256}`\n\n"
            f"Debug and release regression and lint passed. The v{version['version_name']} APK was installed fresh, then a separate test-only build with the same signer updated it in place; practice data and preferences were preserved.\n\n"
            "**One-time signing reset:** installations signed with the previous key, including v0.2.1, must be uninstalled before installing this APK. Uninstalling removes local app data; back up anything needed first. Future releases signed with this new key can update in place.\n\n"
            "This public release is for the owner's personal use. Physical wand and presentation-box compatibility remains untested. Signing keys and passwords are excluded.\n")


def publish(directory):
    trusted_main()
    directory = Path(directory).resolve()
    metadata = json.loads((directory / 'release-manifest.json').read_text())
    version = source_version()
    require(metadata['source_commit'] == os.environ['GITHUB_SHA'], 'Release artifact has a different source commit')
    require(metadata['application_id'] == APPLICATION_ID and metadata['certificate_sha256'] == CERTIFICATE_SHA256, 'Release identity metadata mismatch')
    checked, _, _ = inspect_apk(directory / version['apk_name'], version)
    require(checked['apk_sha256'] == metadata['apk_sha256'], 'Release artifact checksum mismatch')
    smoke = json.loads((directory / 'upgrade-verification.json').read_text())
    verify_upgrade_evidence(smoke, metadata, version)
    for path in directory.iterdir():
        require(path.is_file() and path.name in [version['apk_name'], version['apk_name'] + '.sha256',
                'release-manifest.json', 'upgrade-verification.json', 'signature-verification.txt', 'apk-manifest.txt'], 'Unexpected file in public release output')
    inventory = releases()
    published = next((item for item in inventory if item.get('tag_name') == version['tag'] and not item.get('draft')), None)
    if not published:
        require(release_plan(version, inventory)['release_required'], 'Release versionCode must increase')
    existing = next((item for item in inventory if item.get('tag_name') == version['tag']), None)
    notes = release_notes(version, metadata)
    if not existing:
        body = dict(tag_name=version['tag'], target_commitish=metadata['source_commit'],
                    name=f"ReCaster {version['version_name']} — permanent release (v{version['version_code']})",
                    body=notes, draft=True, prerelease=False)
        created = gh(['api', '--method', 'POST', f'repos/{REPOSITORY}/releases', '--input', '-'], input_text=json.dumps(body))
        existing = json.loads(created.stdout)
    require(existing.get('target_commitish') == metadata['source_commit'], 'Existing release targets a different source commit')
    assets = sorted(path for path in directory.iterdir() if path.is_file())
    if existing.get('draft'):
        gh(['release', 'upload', version['tag'], '--repo', REPOSITORY, '--clobber', *map(str, assets)])
    with tempfile.TemporaryDirectory(prefix='recaster-release-download-') as temp:
        for name in [version['apk_name'], version['apk_name'] + '.sha256']:
            gh(['release', 'download', version['tag'], '--repo', REPOSITORY, '--dir', temp, '--pattern', name, '--clobber'])
        remote, _, _ = inspect_apk(Path(temp) / version['apk_name'], version)
        require(remote['apk_sha256'] == metadata['apk_sha256'], 'Uploaded release APK checksum mismatch')
        require((Path(temp) / (version['apk_name'] + '.sha256')).read_bytes() == (directory / (version['apk_name'] + '.sha256')).read_bytes(), 'Uploaded checksum file mismatch')
    if existing.get('draft'):
        gh(['api', '--method', 'PATCH', f"repos/{REPOSITORY}/releases/{existing['id']}", '--input', '-'], input_text=json.dumps({'draft': False, 'make_latest': 'true'}))
    url = f"https://github.com/{REPOSITORY}/releases/download/{version['tag']}/{version['apk_name']}"
    with urllib.request.urlopen(url, timeout=90) as response:
        require(hashlib.sha256(response.read()).hexdigest() == metadata['apk_sha256'], 'Public release download checksum mismatch')
    print(json.dumps({'published': True, 'release_page': f"https://github.com/{REPOSITORY}/releases/tag/{version['tag']}", 'apk_url': url, 'sha256': metadata['apk_sha256']}))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest='command', required=True)
    for name in ['plan', 'preflight', 'restore', 'cleanup']:
        commands.add_parser(name)
    verify = commands.add_parser('prepare')
    verify.add_argument('--apk', type=Path, required=True)
    verify.add_argument('--output', type=Path, required=True)
    signer_check = commands.add_parser('verify-signer')
    signer_check.add_argument('--output', type=Path, required=True)
    publication = commands.add_parser('publish')
    publication.add_argument('--directory', type=Path, required=True)
    args = parser.parse_args()
    if args.command == 'plan':
        plan()
    elif args.command == 'preflight':
        signing_secret_preflight()
    elif args.command == 'restore':
        restore_signer()
    elif args.command == 'cleanup':
        cleanup()
    elif args.command == 'prepare':
        prepare(args.apk, args.output)
    elif args.command == 'verify-signer':
        verify_signer(args.output)
    elif args.command == 'publish':
        publish(args.directory)


if __name__ == '__main__':
    try:
        main()
    except ReleaseError as error:
        raise SystemExit(f'Release stopped: {error}')
