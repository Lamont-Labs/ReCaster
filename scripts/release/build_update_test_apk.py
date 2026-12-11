#!/usr/bin/env python3
"""Build a private next-version APK to test same-signer update compatibility."""
import argparse
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tarfile
import tempfile

from release_tools import ROOT, inspect_apk, require, source_version


def build(output):
    version = source_version()
    test_version = {**version, 'version_code': version['version_code'] + 1}
    runner_temp = Path(os.environ['RUNNER_TEMP']).resolve()
    output = Path(output).resolve()
    output.parent.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(prefix='recaster-future-update-', dir=runner_temp) as directory:
        private = Path(directory)
        archive_path = private / 'source.tar'
        source = private / 'source'
        source.mkdir()
        with archive_path.open('wb') as archive_file:
            subprocess.run(
                ['git', '-C', str(ROOT), 'archive', '--format=tar', 'HEAD'],
                stdout=archive_file, check=True,
            )
        with tarfile.open(archive_path, 'r:') as archive:
            members = archive.getmembers()
            for member in members:
                target = (source / member.name).resolve()
                require(source == target or source in target.parents, 'Source archive contains an unsafe path')
                require(not member.issym() and not member.islnk(), 'Source archive contains an unexpected link')
            archive.extractall(source)

        gradle_file = source / 'app/build.gradle.kts'
        text = gradle_file.read_text()
        pattern = re.compile(r'(?m)(\bversionCode\s*=\s*)(\d+)\b')
        matches = list(pattern.finditer(text))
        require(len(matches) == 1 and int(matches[0].group(2)) == version['version_code'],
                'The test fixture source version differs from the release source')
        gradle_file.write_text(pattern.sub(
            lambda match: f'{match.group(1)}{test_version["version_code"]}', text, count=1
        ))

        result = subprocess.run(
            ['gradle', '--no-daemon', '--no-configuration-cache', '--console=plain',
             '--max-workers=2', '-p', str(source), ':app:assembleRelease'],
            env=os.environ.copy(), capture_output=True, text=True,
        )
        if result.returncode:
            tail = '\n'.join((result.stdout + '\n' + result.stderr).splitlines()[-100:])
            raise RuntimeError('Private future-update APK build failed:\n' + tail)

        test_apk = source / 'app/build/outputs/apk/release/app-release.apk'
        from public_gift import GIFT_VERSION, GIFT_ARCHIVE, add_public_gift
        if version['version_code'] == GIFT_VERSION:
            packed = private / 'future-update-gift.apk'
            add_public_gift(test_apk, Path(__file__).with_name('fixtures') / GIFT_ARCHIVE, packed)
            test_apk = packed
        checked, _, _ = inspect_apk(test_apk, test_version)
        shutil.copyfile(test_apk, output)
        report = {
            'test_only': True,
            'published': False,
            'application_id': checked['application_id'],
            'version_name': checked['version_name'],
            'version_code': checked['version_code'],
            'certificate_sha256': checked['certificate_sha256'],
            'apk_sha256': checked['apk_sha256'],
            'apk_size_bytes': checked['apk_size_bytes'],
        }
        print(json.dumps(report))


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    try:
        build(args.output)
    except (OSError, subprocess.SubprocessError, RuntimeError) as error:
        raise SystemExit(f'Future-update fixture failed: {error}')
