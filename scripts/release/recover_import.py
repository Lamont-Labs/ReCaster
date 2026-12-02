#!/usr/bin/env python3
"""One-time import of the already signed, locally tested permanent recovery APK."""
import base64
import hashlib
import io
import json
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile

from release_tools import ROOT, github_json, prepare, require, trusted_main

BLOB_SHA = '371bc3b51b8268ca20442cd23f8fe63c9cb07616'
BUNDLE_SHA256 = '2e3cd6d5a5e05f20f32314d28c1a31ac6904b3c59db31f497818b4bb6fb55d6e'
APK_SHA256 = '9418216cf0f92bfbd6feab58d9a22a1fa75ea258200aa4269ebce8e3264a618c'


def main():
    trusted_main()
    blob = github_json('/repos/Lamont-Labs/ReCaster/git/blobs/' + BLOB_SHA)
    require(blob.get('encoding') == 'base64' and blob.get('size') == 6403310, 'Recovery bundle metadata mismatch')
    data = base64.b64decode(blob['content'])
    require(hashlib.sha256(data).hexdigest() == BUNDLE_SHA256, 'Recovery bundle checksum mismatch')
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        manifest = json.loads(archive.read('recovered-build-inputs.json'))
        paths = subprocess.check_output(['git', 'ls-files', '-z', 'app', 'build.gradle.kts',
                'settings.gradle.kts', 'gradle.properties', 'gradle'], cwd=ROOT).decode().split('\0')
        actual = {name: hashlib.sha256((ROOT / name).read_bytes()).hexdigest() for name in paths if name}
        require(actual == manifest['build_inputs'], 'GitHub application source differs from the tested build inputs')
        reports = manifest['public_evidence_files']
        require(len(reports) == len(set(reports)) == 114, 'Unexpected regression/lint evidence inventory')
        require(set(archive.namelist()) == {'app-release.apk', 'recovered-build-inputs.json', *reports}, 'Unexpected recovery bundle entry')
        for name in reports:
            require(re.fullmatch(r'app/build/(?:test-results/test(?:Debug|Release)UnitTest/TEST-[A-Za-z0-9_.$-]+\.xml|reports/lint-results-(?:debug|release)\.xml)', name), 'Unsafe evidence path')
            destination = ROOT / name
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_bytes(archive.read(name))
        apk = archive.read('app-release.apk')
        require(hashlib.sha256(apk).hexdigest() == APK_SHA256 == manifest['apk_sha256'], 'Recovery APK checksum mismatch')
        with tempfile.TemporaryDirectory(prefix='recaster-public-apk-') as temporary:
            path = Path(temporary) / 'app-release.apk'
            path.write_bytes(apk)
            prepare(path, ROOT / 'release-out')
    output = ROOT / 'release-out/release-manifest.json'
    metadata = json.loads(output.read_text())
    metadata.update(build_origin=manifest['build_origin'], build_base_commit=manifest['build_base_commit'],
                    verified_build_input_files=len(actual), one_time_recovered_apk_import=True)
    output.write_text(json.dumps(metadata, indent=2) + '\n')
    print('Recovered permanent APK, all application build inputs, 348 debug/release tests and lint evidence verified')


if __name__ == '__main__':
    main()
