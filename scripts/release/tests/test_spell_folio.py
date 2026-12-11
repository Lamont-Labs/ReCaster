from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3] / 'app/src/main'
CODE = ROOT / 'java/com/lamontlabs/recaster'

class SpellFolioContractTest(unittest.TestCase):
    def test_index_and_detail_use_the_visual_plate(self):
        src=(CODE/'SpellbookDesign.kt').read_text()
        gallery=src.split('internal fun SpellGalleryTile(',1)[1].split('internal fun SpellDetailHero(',1)[0]
        detail=src.split('internal fun SpellDetailHero(',1)[1].split('private fun SpellStateSeal(',1)[0]
        for scope in (gallery,detail):
            self.assertIn('SpellFolioArt(',scope)
            self.assertIn('SpellGestureMark(name,',scope)
        self.assertIn('onClick = onOpen',gallery)
        self.assertIn('onClick = onBack',detail)

    def test_pilot_art_keeps_the_existing_artwork_fallback(self):
        src=(CODE/'SpellFolio.kt').read_text() if (CODE/'SpellFolio.kt').exists() else ''
        for name in ('lumos','nox'):
            self.assertIn(f'folio_{name}',src)
        self.assertIn('SpellIllustration(',src)
        self.assertIn('contentDescription = null',src)
