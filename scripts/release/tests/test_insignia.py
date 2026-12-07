import re
import unittest
from pathlib import Path
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parents[3]
RES = ROOT / 'app/src/main/res'
ANDROID = '{http://schemas.android.com/apk/res/android}'
SRC = ROOT / 'app/src/main/java/com/lamontlabs/recaster'


class InsigniaContractTest(unittest.TestCase):
    def test_launcher_adapts_to_masks_and_uses_a_dedicated_themed_layer(self):
        manifest = ET.parse(ROOT / 'app/src/main/AndroidManifest.xml').getroot().find('application')
        for key in ('icon', 'roundIcon'):
            self.assertEqual(manifest.get(ANDROID + key), '@mipmap/recaster_launcher')
        classic = ET.parse(RES / 'mipmap-anydpi-v26/recaster_launcher.xml').getroot()
        themed = ET.parse(RES / 'mipmap-anydpi-v33/recaster_launcher.xml').getroot()
        self.assertEqual(classic.tag, 'adaptive-icon')
        self.assertEqual(themed.tag, 'adaptive-icon')
        self.assertEqual([n.tag for n in classic], ['background', 'foreground'])
        self.assertEqual([n.tag for n in themed], ['background', 'foreground', 'monochrome'])
        for layer, name in [('background', 'field'), ('foreground', 'sigil'), ('monochrome', 'mono')]:
            self.assertEqual(themed.find(layer).get(ANDROID + 'drawable'), '@drawable/recaster_icon_' + name)
            vector = ET.parse(RES / f'drawable/recaster_icon_{name}.xml').getroot()
            self.assertEqual(vector.tag, 'vector')
            self.assertEqual(vector.get(ANDROID + 'viewportWidth'), '108')
            self.assertEqual(vector.get(ANDROID + 'viewportHeight'), '108')
            self.assertGreaterEqual(len(vector.findall('path')), 3)

    def test_named_vector_roles_are_meaningfully_distinct(self):
        registry = (SRC / 'Insignia.kt').read_text()
        shapes = re.findall(r'^    ([A-Z_]+)\("([^"]*)"(?:,\s*"([^"]*)")?', registry, re.M)
        self.assertGreaterEqual(len(shapes), 30)
        self.assertEqual(len(shapes), len({(outline, accent) for _, outline, accent in shapes}))
        actual = {name for name, _, _ in shapes}
        self.assertTrue({'GRIMOIRE', 'DUEL', 'DEVICES', 'WIZARD', 'WAND_READY', 'WAND_OFF',
                         'LION', 'BADGER', 'EAGLE', 'SERPENT', 'PATRONUS', 'LOCK', 'MASTERY',
                         'LIGHT', 'SPEAKER', 'TV', 'BRIDGE', 'BOX'}.issubset(actual))
        usages = set()
        for source in SRC.glob('*.kt'):
            if source.name != 'Insignia.kt':
                usages.update(re.findall(r'\bInsignia\.([A-Z_]+)\b', source.read_text()))
        self.assertEqual(actual, usages)
