import struct
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
FONTS = ROOT / 'app/src/main/res/font'


class ReadingWeights(unittest.TestCase):
    def test_control_faces_have_real_distinct_static_weights(self):
        for name, weight in [('regular',400), ('medium',500), ('semibold',600), ('bold',700)]:
            with self.subTest(face=name):
                data = (FONTS / f'recaster_reading_{name}.ttf').read_bytes()
                count = struct.unpack_from('>H', data, 4)[0]
                table = {}
                for i in range(count):
                    tag, _, offset, length = struct.unpack_from('>4sIII', data, 12 + i*16)
                    table[tag] = data[offset:offset+length]
                self.assertNotIn(b'fvar', table, 'A control face must not depend on runtime axis selection')
                self.assertEqual(struct.unpack_from('>H', table[b'OS/2'], 4)[0], weight)
