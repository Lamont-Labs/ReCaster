import base64
import os
from pathlib import Path
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import release_tools as tools
import upgrade_smoke as smoke_tools


class ReleasePolicyTests(unittest.TestCase):
    def version(self, code=3, name='0.2.1', app='com.lamontlabs.recaster'):
        return tools.source_version(f'applicationId = "{app}"; versionCode = {code}; versionName = "{name}"')

    def published(self, code=3, draft=False):
        return {'draft': draft, 'assets': [{'name': f'ReCaster-0.2.1-v{code}-permanent-signed.apk'}]}

    def test_nina_gift_remains_on_the_current_main_build(self):
        from public_gift import GIFT_ARCHIVE, GIFT_VERSION
        root = Path(__file__).resolve().parents[3]
        build = tools.source_version((root / 'app' / 'build.gradle.kts').read_text())
        self.assertEqual(build['version_code'], GIFT_VERSION)
        self.assertTrue((root / 'scripts' / 'release' / 'fixtures' / GIFT_ARCHIVE).is_file())

    def test_sorting_emblem_must_be_centered_and_below_the_hat_brim(self):
        hall = 'Great Hall with the Sorting Hat on its stool'
        emblem = 'Gryffindor house emblem'
        for rect, succeeds in (('[175,610][545,980]', True), ('[94,610][464,980]', False),
                               ('[175,450][545,820]', False), ('[245,610][475,840]', False)):
            tree = ET.fromstring(
                f'<hierarchy><node content-desc="{hall}" bounds="[0,0][720,1280]"/>'
                f'<node content-desc="{emblem}" bounds="{rect}"/></hierarchy>')
            if succeeds:
                smoke_tools.require_centered_sorting_emblem(tree, emblem)
            else:
                with self.assertRaises(tools.ReleaseError):
                    smoke_tools.require_centered_sorting_emblem(tree, emblem)

    def test_fixed_ceremony_rejects_hidden_name_and_vertical_scroller(self):
        def viewport(name=True, extra_scroll=False):
            name_node = '<node text="Wizard name" bounds="[20,976][700,1088]"/>' if name else ''
            extra = '<node scrollable="true" bounds="[20,200][700,1000]"/>' if extra_scroll else ''
            return ET.fromstring('<hierarchy><node bounds="[0,0][720,1280]">'
                '<node scrollable="true" bounds="[24,208][696,808]"/>'
                '<node text="Choose this house" bounds="[175,860][545,904]"/>'
                '<node text="Back" bounds="[32,1120][150,1190]"/>'
                '<node text="Continue" bounds="[160,1120][560,1190]"/>'
                + name_node + extra + '</node></hierarchy>')
        labels = ('Wizard name', 'Choose this house', 'Back', 'Continue')
        smoke_tools.require_fixed_ceremony_viewport(viewport(), labels)
        with self.assertRaisesRegex(tools.ReleaseError, 'clipped: Wizard name'):
            smoke_tools.require_fixed_ceremony_viewport(viewport(name=False), labels)
        with self.assertRaisesRegex(tools.ReleaseError, 'vertical scroll container'):
            smoke_tools.require_fixed_ceremony_viewport(viewport(extra_scroll=True), labels)

    def test_clean_install_smoke_completes_first_run_onboarding(self):
        clicks = []
        completed = smoke_tools.complete_first_run_if_present(
            {'CHAPTER 1 OF 3', 'Enter'},
            lambda control, scroll=False: clicks.append((control, scroll)))
        self.assertTrue(completed)
        self.assertEqual(clicks, [
            ('Enter', True), ('Continue', True), ('Explore without a wand', True)
        ])

    def test_clean_install_smoke_completes_current_welcome_onboarding(self):
        clicks = []
        completed = smoke_tools.complete_first_run_if_present(
            {'WELCOME • STEP 1 OF 3', 'Enter'},
            lambda control, scroll=False: clicks.append((control, scroll)))
        self.assertTrue(completed)
        self.assertEqual(clicks, [
            ('Enter', True), ('Continue', True), ('Explore without a wand', True)
        ])

    def test_clean_install_smoke_completes_latest_four_step_welcome_onboarding(self):
        clicks = []
        completed = smoke_tools.complete_first_run_if_present(
            {'WELCOME • STEP 1 OF 4'},
            lambda control, scroll=False: clicks.append((control, scroll)))
        self.assertTrue(completed)
        self.assertEqual(clicks, [
            ('Enter', True), ('Continue', True), ('Choose later', True),
            ('Explore without a wand', True)
        ])

    def test_clean_install_smoke_enters_the_cinematic_grimoire(self):
        clicks = []
        completed = smoke_tools.complete_first_run_if_present(
            {'ReCaster', 'Enter'},
            lambda control, scroll=False: clicks.append((control, scroll)))
        self.assertTrue(completed)
        self.assertEqual(clicks, [
            ('Enter', True), ('Continue', True), ('Choose later', True),
            ('Explore without a wand', True)
        ])

    def test_smoke_walks_all_three_interactive_ceremonies(self):
        seen = []
        clicks = []
        self.assertTrue(smoke_tools.complete_first_run_if_present(
            {'ReCaster','Enter'}, lambda control, scroll=False: clicks.append(control), seen.append))
        self.assertEqual(seen,['Choose your Hogwarts House','Choose your Magic Caster Wand','Choose your Patronus'])
        self.assertEqual(clicks,['Enter','Continue','Continue','Continue','Explore without a wand'])

    def test_smoke_skips_onboarding_for_an_already_completed_install(self):
        clicks = []
        completed = smoke_tools.complete_first_run_if_present(
            {'Spells', 'Home'},
            lambda control, scroll=False: clicks.append((control, scroll)))
        self.assertFalse(completed)
        self.assertEqual(clicks, [])

    def test_smoke_opens_more_tools_before_settings(self):
        clicks = []
        smoke_tools.open_settings_from_home(
            lambda control, scroll=False: clicks.append((control, scroll)))
        self.assertEqual(clicks, [('More tools', True), ('Settings', True)])

    def test_smoke_opens_spell_study_checks_back_and_reopens(self):
        clicks = []
        smoke_tools.open_spell_and_verify_back(
            lambda control, scroll=False: clicks.append((control, scroll)), 'Lumos')
        self.assertEqual(clicks, [('Lumos', True), ('Back to Spellbook', False), ('Lumos', True)])

    def test_smoke_restarts_scrolled_gallery_before_verifying_expelliarmus(self):
        events = []
        smoke_tools.open_expelliarmus_from_gallery_top(
            lambda control, **kwargs: events.append(('tap', control, kwargs)),
            lambda screen: events.append(('screen', screen)),
        )
        self.assertEqual(events, [
            ('tap', 'Duel', {}),
            ('screen', 'Duelling Club'),
            ('tap', 'Spells', {}),
            ('screen', 'Spellbook'),
            ('tap', 'Expelliarmus', {'scroll': True, 'short_scroll': True}),
            ('screen', 'Expelliarmus'),
        ])

    def test_release_smoke_captures_gallery_detail_and_movement_study(self):
        smoke = (tools.ROOT / 'scripts/release/upgrade_smoke.py').read_text()
        for filename in ('welcome.png', 'spellbook.png', 'wizard-profile.png', 'house-chooser.png', 'patronus-chooser.png', 'patronus-preview.png', 'devices.png', 'device-speaker-icons.png', 'muggle-lights.png', 'duel.png', 'wifi-duel.png', 'spell-detail.png', 'movement-study.png'):
            self.assertIn(f"save='{filename}'", smoke)
        self.assertIn("open_spell_and_verify_back(click_text, 'Lumos')", smoke)
        self.assertIn("click_text('Follow the wand path', scroll=True)", smoke)
        self.assertIn("ui_screenshots=['installed-launcher-icon.png', 'welcome.png', 'warm-launch-opening.png', 'opening-large-type.png', 'spellbook-large-type.png', 'spellbook.png', 'wizard-profile.png', 'house-chooser.png', 'patronus-chooser.png', 'patronus-preview.png', 'patronus-large-type.png', 'patronus-preview-large-type.png', 'devices.png', 'device-speaker-icons.png', 'muggle-lights.png', 'lumos-lesson.png', 'first-cast.png', 'first-cast-rehearsal.png', 'tv-companion.png', 'lifx.png', 'hue.png', 'duel.png', 'wifi-duel.png', 'home-chapters.png', 'casting-chamber.png', 'spell-detail.png', 'movement-study.png', 'expelliarmus-hd.png']", smoke)

    def test_large_type_walks_the_picker_and_uses_both_exit_actions(self):
        events = []
        smoke_tools.verify_large_type(
            lambda label, **kw: events.append(('tap', label, kw)),
            lambda label: events.append(('screen', label)),
            lambda name: events.append(('image', name)),
        )
        self.assertIn(('tap', 'Choose Patronus', {'scroll': True}), events)
        self.assertIn(('image', 'opening-large-type.png'), events)
        self.assertIn(('image', 'patronus-large-type.png'), events)
        self.assertIn(('screen', 'Choose this Patronus'), events)
        self.assertIn(('image', 'patronus-preview-large-type.png'), events)
        self.assertIn(('tap', 'Choose a different Patronus', {}), events)
        self.assertEqual(events[-1], ('tap', 'Close', {}))

    def test_emulator_can_tap_the_new_edge_to_edge_dock(self):
        ui = ET.fromstring(
            '<hierarchy><node bounds="[0,0][720,1280]">'
            '<node content-desc="Spells" enabled="true" bounds="[68,1164][214,1260]"/>'
            '<node content-desc="Hidden" enabled="true" bounds="[68,1274][214,1370]"/>'
            '<node content-desc="Disabled" enabled="false" bounds="[68,1164][214,1260]"/>'
            '</node></hierarchy>'
        )
        nodes = list(ui.iter('node'))[1:]
        self.assertEqual(smoke_tools.visible_tap_point(ui, nodes[0]), (141, 1212))
        self.assertIsNone(smoke_tools.visible_tap_point(ui, nodes[1]))
        self.assertIsNone(smoke_tools.visible_tap_point(ui, nodes[2]))

    def test_spellbook_swipes_begin_inside_the_grid_above_the_fixed_sort_bar(self):
        ui = ET.fromstring('<hierarchy><node bounds="[0,0][720,1280]">'
                           '<node scrollable="true" bounds="[32,140][688,1000]"/>'
                           '<node scrollable="true" bounds="[60,1032][651,1120]"/>'
                           '</node></hierarchy>')
        x0, y0, x1, y1, duration = map(int, smoke_tools.vertical_scroll_gesture(ui))
        self.assertEqual((x0, x1, duration), (360, 360, 400))
        self.assertTrue(140 < y1 < y0 < 1000)
        _, short0, _, short1, short_duration = map(
            int, smoke_tools.vertical_scroll_gesture(ui, short=True, reverse=True))
        self.assertTrue(140 < short0 < short1 < 1000)
        self.assertEqual(short_duration, 460)

    def test_scroll_gesture_clips_to_live_screen_bounds(self):
        ui = ET.fromstring('<hierarchy><node bounds="[0,24][384,700]">'
                           '<node scrollable="true" bounds="[16,80][368,900]"/>'
                           '</node></hierarchy>')
        self.assertEqual(smoke_tools.vertical_scroll_gesture(ui), ('192', '607', '192', '241', '400'))

    def test_smoke_targets_playback_switch_by_its_label(self):
        tree = ET.fromstring(
            '<hierarchy><node>'
            '<node text="Other option" checkable="true" checked="false" bounds="[20,100][70,140]" />'
            '<node text="Automatic payoff videos" bounds="[120,196][430,236]" />'
            '<node text="" checkable="true" checked="false" bounds="[20,192][72,240]" />'
            '</node></hierarchy>'
        )
        target = smoke_tools.checkable_for_label(tree, 'Automatic payoff videos')
        self.assertEqual(target.attrib['bounds'], '[20,192][72,240]')

    def test_smoke_rejects_unrelated_control_when_playback_switch_is_missing(self):
        tree = ET.fromstring(
            '<hierarchy><node>'
            '<node text="Automatic payoff videos" bounds="[120,196][430,236]" />'
            '<node text="Other option" checkable="true" checked="false" bounds="[20,100][70,140]" />'
            '</node></hierarchy>'
        )
        with self.assertRaisesRegex(tools.ReleaseError, 'not aligned'):
            smoke_tools.checkable_for_label(tree, 'Automatic payoff videos')

    def test_playback_taps_exact_switch_only_after_it_clears_dock(self):
        def ui(top, bottom, checked=False):
            return ET.fromstring(
                '<hierarchy><node bounds="[0,0][720,1280]">'
                '<node scrollable="true" bounds="[32,180][688,1142]">'
                '<node checkable="true" clickable="true" checked="false" bounds="[32,837][128,933]"/>'
                f'<node content-desc="Play spell scenes automatically" checkable="true" clickable="true" '
                f'checked="{str(checked).lower()}" bounds="[584,{top}][688,{bottom}]"/>'
                '</node><node bounds="[68,1164][214,1260]"/></node></hierarchy>'
            )

        clipped = ui(1118, 1190)
        target = smoke_tools.playback_control(clipped)
        self.assertIsNone(smoke_tools.fully_visible_tap_point(clipped, target))
        readings = iter([clipped, ui(768, 840), ui(768, 840, checked=True)])
        actions = []
        smoke_tools.enable_playback_via_ui(lambda: next(readings), lambda *point: actions.append(point),
                                           lambda: actions.append('reveal'))
        self.assertEqual(actions, ['reveal', (636, 804)])

    def test_playback_fails_if_toggle_does_not_persist_in_ui(self):
        tree = ET.fromstring(
            '<hierarchy><node bounds="[0,0][720,1280]">'
            '<node content-desc="Play spell scenes automatically" checkable="true" clickable="true" '
            'checked="false" bounds="[584,768][688,840]"/>'
            '</node></hierarchy>'
        )
        with self.assertRaisesRegex(tools.ReleaseError, 'could not be enabled'):
            smoke_tools.enable_playback_via_ui(lambda: tree, lambda *_: None, lambda: None)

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

    def test_signing_preflight_reports_missing_secret_names_without_values(self):
        env = {
            'RECASTER_KEYSTORE_BASE64': '',
            'RECASTER_STORE_PASSWORD': 'store-value-must-not-appear',
            'RECASTER_KEY_ALIAS': 'recaster',
            'RECASTER_KEY_PASSWORD': '',
        }
        with self.assertRaisesRegex(tools.ReleaseError, 'RECASTER_KEYSTORE_BASE64, RECASTER_KEY_PASSWORD') as error:
            tools.signing_secret_preflight(env)
        self.assertNotIn('store-value-must-not-appear', str(error.exception))

    def test_signing_preflight_rejects_wrong_alias(self):
        env = {
            'RECASTER_KEYSTORE_BASE64': 'present',
            'RECASTER_STORE_PASSWORD': 'present',
            'RECASTER_KEY_ALIAS': 'not-recaster',
            'RECASTER_KEY_PASSWORD': 'present',
        }
        with self.assertRaisesRegex(tools.ReleaseError, 'expected recaster'):
            tools.signing_secret_preflight(env)

    def test_signing_preflight_accepts_all_required_names(self):
        env = {
            'RECASTER_KEYSTORE_BASE64': 'test-only-placeholder',
            'RECASTER_STORE_PASSWORD': 'test-only-placeholder',
            'RECASTER_KEY_ALIAS': 'recaster',
            'RECASTER_KEY_PASSWORD': 'test-only-placeholder',
        }
        tools.signing_secret_preflight(env)

    def test_release_workflow_preflights_before_android_setup_and_signer_restore(self):
        workflow = (tools.ROOT / '.github/workflows/release.yml').read_text()
        preflight = workflow.index('Check permanent signing secrets before Android setup')
        java_setup = workflow.index('actions/setup-java@')
        signer_restore = workflow.index('Restore and verify the permanent signer')
        gradle_setup = workflow.index('gradle/actions/setup-gradle@')
        android_setup = workflow.index('android-actions/setup-android@')
        self.assertLess(preflight, java_setup)
        self.assertLess(java_setup, signer_restore)
        self.assertLess(signer_restore, gradle_setup)
        self.assertLess(signer_restore, android_setup)

    def test_release_smoke_uses_the_same_rootable_api30_image(self):
        workflow = (tools.ROOT / '.github/workflows/release.yml').read_text()
        smoke = (tools.ROOT / 'scripts/release/upgrade_smoke.py').read_text()
        self.assertIn('system-images;android-30;google_apis;x86_64', workflow)
        self.assertIn('system-images/android-30/google_apis/x86_64', smoke)

    def test_release_uses_private_code_five_fixture_for_same_signer_upgrade(self):
        workflow = (tools.ROOT / '.github/workflows/release.yml').read_text()
        future_build = workflow.index('Build private same-signer future-update fixture')
        signer_cleanup = workflow.index('Remove temporary signing material')
        emulator = workflow.index('Verify fresh install and same-signer future update')
        self.assertLess(future_build, signer_cleanup)
        self.assertLess(signer_cleanup, emulator)
        self.assertIn('build_update_test_apk.py', workflow)
        self.assertIn('--output "$RUNNER_TEMP/recaster-future-update-test.apk"', workflow)
        self.assertIn('--update-apk "$RUNNER_TEMP/recaster-future-update-test.apk"', workflow)

    def test_signer_verification_workflow_is_main_only_and_non_publishing(self):
        workflow = (tools.ROOT / '.github/workflows/signing-verify.yml').read_text()
        self.assertIn('workflow_dispatch:', workflow)
        self.assertIn("github.ref == 'refs/heads/main'", workflow)
        self.assertIn('environment: recaster-release', workflow)
        self.assertIn('verify-signer --output signer-verification.json', workflow)
        self.assertIn('runner_instance: [1, 2]', workflow)
        self.assertIn('RUNNER_NAME', (tools.ROOT / 'scripts/release/release_tools.py').read_text())
        self.assertNotIn('assembleRelease', workflow)
        self.assertNotIn('release_tools.py publish', workflow)

    def test_replacement_certificate_is_pinned(self):
        self.assertEqual(
            '63E3B500C99BA3BB14583504050965B636A58FF91B52B9C74E909EA6412D99B0',
            tools.CERTIFICATE_SHA256,
        )
        self.assertNotEqual(
            'D5FA68130A3CB6CF4E5C159438578833100DAA419CD072C89F5B88EB1330FBB6',
            tools.CERTIFICATE_SHA256,
        )

    def test_publish_requires_fresh_install_and_same_signer_update_evidence(self):
        version = self.version(4, '0.2.2')
        metadata = {'apk_sha256': 'release-hash'}
        evidence = {
            'passed': True,
            'fresh_install_after_identity_reset': True,
            'release_apk_sha256': 'release-hash',
            'release_version_code': 4,
            'future_update_version_code': 5,
            'future_update_apk_sha256': 'test-only-hash',
            'release_certificate_sha256': tools.CERTIFICATE_SHA256,
            'future_update_certificate_sha256': tools.CERTIFICATE_SHA256,
            'future_update_passed': True,
            'practice_preserved': True,
            'preferences_preserved': True,
        }
        tools.verify_upgrade_evidence(evidence, metadata, version)
        evidence['future_update_certificate_sha256'] = 'wrong-certificate'
        with self.assertRaisesRegex(tools.ReleaseError, 'do not share the pinned certificate'):
            tools.verify_upgrade_evidence(evidence, metadata, version)

    def test_release_notes_name_the_current_tested_version(self):
        notes = tools.release_notes(
            self.version(5, '0.2.3'),
            {'source_commit': 'source-sha', 'apk_sha256': 'apk-sha'},
        )
        self.assertIn('The v0.2.3 APK was installed fresh', notes)
        self.assertNotIn('The v0.2.2 APK was installed fresh', notes)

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
