import hashlib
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
        self.assertEqual((classic.tag, themed.tag), ('adaptive-icon', 'adaptive-icon'))
        self.assertEqual([n.tag for n in classic], ['background', 'foreground'])
        self.assertEqual([n.tag for n in themed], ['background', 'foreground', 'monochrome'])
        for layer, name in [('background', 'field'), ('foreground', 'relic'), ('monochrome', 'mono')]:
            self.assertEqual(themed.find(layer).get(ANDROID + 'drawable'), '@drawable/recaster_icon_' + name)
        vector = ET.parse(RES / 'drawable/recaster_icon_mono.xml').getroot()
        self.assertEqual(vector.get(ANDROID + 'viewportWidth'), '108')
        self.assertEqual(vector.get(ANDROID + 'viewportHeight'), '108')
        self.assertEqual(len(vector.findall('path')), 3)
        frame = ET.parse(RES / 'drawable/recaster_icon_relic.xml').getroot()
        self.assertEqual(frame.tag, 'inset')
        self.assertEqual(frame.get(ANDROID + 'inset'), '17dp')
        self.assertEqual(frame.get(ANDROID + 'drawable'), '@drawable/relic_launcher')
        self.verify_art('relic_launcher', 512)

    def verify_art(self, name, size):
        data = (RES / 'drawable-nodpi' / (name + '.webp')).read_bytes()
        self.assertEqual(data[8:16], b'WEBPVP8X')
        self.assertTrue(data[20] & 0x10, 'Background is not transparent for ' + name)
        self.assertEqual(int.from_bytes(data[24:27], 'little') + 1, size)
        self.assertEqual(int.from_bytes(data[27:30], 'little') + 1, size)
        return hashlib.sha256(data).hexdigest()

    def test_relic_artwork_uses_sixteen_different_assets_without_unused_roles(self):
        registry = (SRC / 'RelicArtwork.kt').read_text()
        shapes = dict(re.findall(r'^    ([A-Z]+)\(R.drawable.(relic_[a-z]+)\)', registry, re.M))
        self.assertEqual(len(shapes), 16)
        self.assertEqual(len(set(self.verify_art(name, 192) for name in shapes.values())), 16)
        self.assertTrue({'GRIMOIRE', 'DUEL', 'DEVICES', 'WIZARD', 'WAND', 'LIGHT', 'SPEAKER', 'TV',
                         'GRYFFINDOR', 'HUFFLEPUFF', 'RAVENCLAW', 'SLYTHERIN', 'PATRONUS',
                         'BRIDGE', 'BOX', 'TROPHY'}.issubset(shapes))
        self.assertEqual(set(shapes), self.used_roles('RelicArtwork'))

    def used_roles(self, family):
        usages = set()
        for source in SRC.glob('*.kt'):
            if source.name != family + '.kt':
                usages.update(re.findall(r'\b' + family + r'\.([A-Z_]+)\b', source.read_text()))
        return usages

    def test_compact_utility_roles_remain_legible_vector_controls(self):
        registry = (SRC / 'Insignia.kt').read_text()
        shapes = re.findall(r'^    ([A-Z_]+)\("([^"]*)"(?:,\s*"([^"]*)")?', registry, re.M)
        self.assertEqual(len(shapes), 15)
        self.assertEqual(len(shapes), len({(outline, accent) for _, outline, accent in shapes}))
        self.assertEqual({name for name, _, _ in shapes}, self.used_roles('Insignia'))
