from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
SRC = ROOT / 'app/src/main/java/com/lamontlabs/recaster'

class SpellbookSpacingTest(unittest.TestCase):
    def test_gallery_pairs_share_a_measured_title_band_without_selective_subtitles(self):
        src = (SRC/'SpellbookDesign.kt').read_text()
        gallery = src.split('internal fun SpellGalleryTile(',1)[1].split('internal fun SpellDetailHero(',1)[0]
        self.assertNotIn('spellFolioPlate(name)?.second', gallery)
        self.assertIn('heightIn(min = footer.titleHeight)', gallery)
        self.assertIn('rememberTextMeasurer(',src)
        self.assertIn('footer.titleStyle',gallery)
        self.assertIn('measureSpellGalleryFooter(', (SRC/'MainActivity.kt').read_text())
    def test_large_type_smoke_exercises_the_spellbook_before_patronus(self):
        large = (ROOT/'scripts/release/upgrade_smoke.py').read_text().split('def verify_large_type',1)[1].split('def bounds',1)[0]
        self.assertIn("require_screen('Expelliarmus')",large)
        self.assertIn("snapshot('spellbook-large-type.png')",large)
