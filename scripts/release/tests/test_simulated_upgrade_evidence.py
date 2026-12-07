import unittest
import xml.etree.ElementTree as ET
from xml.sax.saxutils import quoteattr

import upgrade_smoke as smoke
from release_tools import ReleaseError


def screen(label):
    xml = ('<hierarchy><node text=' + quoteattr(label) + '/></hierarchy>').encode()
    return ET.fromstring(xml), xml


class TestSimulatedUpgradeEvidence(unittest.TestCase):
    def test_current_counter_is_found_after_reveal(self):
        observations = iter([screen('Simulate successful cast'), screen(smoke.SIMULATED_SUCCESS)])
        swipes = []
        xml = smoke.wait_for_simulated_success(lambda: next(observations), lambda: swipes.append(True))
        self.assertIn(smoke.SIMULATED_SUCCESS.encode(), xml)
        self.assertEqual(swipes, [True])

    def test_stale_or_unrelated_counters_do_not_pass(self):
        for label in ['Simulated practice: 1/1', 'Simulator: 0 successes in 1 attempts • no learning credit',
                      'Simulator: 2 successes in 2 attempts • no learning credit']:
            with self.subTest(label=label), self.assertRaises(ReleaseError):
                smoke.wait_for_simulated_success(lambda: screen(label), lambda: None, attempts=2)

    def test_persistence_is_exact_and_simulated(self):
        record = {f'SIMULATED:Lumos:{name}': ('int', '1', None) for name in ('attempts', 'successes')}
        smoke.require_lumos_simulated_record(record)
        for bad in [dict(), {k.replace('SIMULATED', 'PHYSICAL'): v for k, v in record.items()},
                    {**record, 'SIMULATED:Lumos:successes': ('int', '0', None)}]:
            with self.assertRaises(ReleaseError):
                smoke.require_lumos_simulated_record(bad)
