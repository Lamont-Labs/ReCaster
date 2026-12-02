import base64
import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import release_tools as tools


class ReleasePolicyTests(unittest.TestCase):
    def version(self, code=3, name='0.2.1', app='com.lamontlabs.recaster'):
        return tools.source_version(f'applicationId = "{app}"; versionCode = {code}; versionName = "{name}"')

    def published(self, code=3, draft=False):
        return {'draft': draft, 'assets': [{'name': f'ReCaster-0.2.1-v{code}-permanent-signed.apk'}]}

    def test_initial_release_exceeds_all_known_code_two_deliveries(self):
        self.assertTrue(tools.release_plan(self.version(), [])['release_required'])

    def test_version_already_released_is_not_republished_for_ordinary_commits(self):
        self.assertFalse(tools.release_plan(self.version(), [self.published()])['release_required'])

    def test_explicit_release_cannot_reuse_a_version_code(self):
        with self.assertRaises(tools.ReleaseError):
            tools.release_plan(self.version(), [self.published()], explicit=True)

    def test_downgrade_is_rejected(self):
        with self.assertRaises(tools.ReleaseError):
            tools.release_plan(self.version(), [self.published(4)])

    def test_increment_is_eligible_without_manual_dispatch(self):
        self.assertTrue(tools.release_plan(self.version(4, '0.2.2'), [self.published()])['release_required'])

    def test_draft_does_not_consume_release_version(self):
        self.assertTrue(tools.release_plan(self.version(), [self.published(draft=True)])['release_required'])

    def test_unrecognized_distributed_apk_fails_closed(self):
        with self.assertRaises(tools.ReleaseError):
            tools.release_plan(self.version(), [{'assets': [{'name': 'unknown.apk'}]}])

    def test_changed_application_identity_is_rejected(self):
        with self.assertRaises(tools.ReleaseError):
            self.version(app='com.example.different')

    def test_ambiguous_version_declarations_are_rejected(self):
        with self.assertRaises(tools.ReleaseError):
            tools.source_version('applicationId="com.lamontlabs.recaster"; versionCode=3; versionCode=4; versionName="0.2.1"')

    def test_version_path_injection_is_rejected(self):
        with self.assertRaises(tools.ReleaseError):
            self.version(name='../../private-key')

    def test_pull_request_cannot_reach_signing(self):
        with self.assertRaises(tools.ReleaseError):
            tools.trusted_main({'GITHUB_REPOSITORY': tools.REPOSITORY, 'GITHUB_REF': 'refs/heads/main', 'GITHUB_EVENT_NAME': 'pull_request'})

    def test_other_branch_cannot_reach_signing(self):
        with self.assertRaises(tools.ReleaseError):
            tools.trusted_main({'GITHUB_REPOSITORY': tools.REPOSITORY, 'GITHUB_REF': 'refs/heads/feature', 'GITHUB_EVENT_NAME': 'push'})

    def test_fork_repository_cannot_reach_signing(self):
        with self.assertRaises(tools.ReleaseError):
            tools.trusted_main({'GITHUB_REPOSITORY': 'attacker/ReCaster', 'GITHUB_REF': 'refs/heads/main', 'GITHUB_EVENT_NAME': 'push'})

    def test_main_push_is_eligible(self):
        tools.trusted_main({'GITHUB_REPOSITORY': tools.REPOSITORY, 'GITHUB_REF': 'refs/heads/main', 'GITHUB_EVENT_NAME': 'push'})

    def test_missing_signer_fails_without_creating_a_key(self):
        env = {'GITHUB_REPOSITORY': tools.REPOSITORY, 'GITHUB_REF': 'refs/heads/main', 'GITHUB_EVENT_NAME': 'push'}
        with tempfile.TemporaryDirectory() as directory, mock.patch.dict(os.environ, {**env, 'RUNNER_TEMP': directory}, clear=True):
            with self.assertRaises(tools.ReleaseError):
                tools.restore_signer()
            self.assertEqual([], list(Path(directory).iterdir()))

    def test_malformed_signer_is_removed_on_failure(self):
        env = {'GITHUB_REPOSITORY': tools.REPOSITORY, 'GITHUB_REF': 'refs/heads/main', 'GITHUB_EVENT_NAME': 'push',
               'RECASTER_KEYSTORE_BASE64': 'invalid encoding!', 'RECASTER_STORE_PASSWORD': 'test-only',
               'RECASTER_KEY_PASSWORD': 'test-only', 'RECASTER_KEY_ALIAS': 'recaster'}
        with tempfile.TemporaryDirectory() as directory, mock.patch.dict(os.environ, {**env, 'RUNNER_TEMP': directory}, clear=True):
            with self.assertRaises(tools.ReleaseError):
                tools.restore_signer()
            self.assertEqual([], list(Path(directory).iterdir()))

    def test_cleanup_refuses_other_directories(self):
        with tempfile.TemporaryDirectory() as directory:
            innocent = Path(directory) / 'unrelated'
            innocent.mkdir()
            with mock.patch.dict(os.environ, {'RUNNER_TEMP': directory, 'RECASTER_SIGNING_DIRECTORY': str(innocent)}):
                with self.assertRaises(tools.ReleaseError):
                    tools.cleanup()
            self.assertTrue(innocent.exists())


if __name__ == '__main__':
    unittest.main()
