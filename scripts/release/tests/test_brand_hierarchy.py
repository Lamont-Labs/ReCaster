from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3] / "app/src/main"
CODE = ROOT / "java/com/lamontlabs/recaster"

class BrandHierarchyTest(unittest.TestCase):
    def test_decorative_and_reading_type_have_distinct_roles(self):
        opening = (CODE / "GrimoireOpening.kt").read_text()
        typography = (CODE / "ArcaneFinish.kt").read_text()
        theme = (CODE / "VisualIdentity.kt").read_text()
        self.assertIn("fontFamily = ReCasterWordmark", opening)
        self.assertIn("Font(R.font.cinzel_decorative_bold", typography)
        self.assertIn("Font(R.font.marcellus_regular", typography)
        self.assertIn("bodyMedium = TextStyle(fontFamily = ArcaneReading", theme)
        self.assertIn("labelLarge = TextStyle(fontFamily = ArcaneReading", theme)

    def test_brand_art_is_reused_only_as_decoration(self):
        brand = (CODE / "ReCasterBrand.kt").read_text() if (CODE / "ReCasterBrand.kt").exists() else ""
        self.assertIn("R.drawable.recaster_wandwake_foreground", brand)
        self.assertIn("contentDescription = null", brand)
        for screen in ("GrimoireOpening.kt", "PolishComponents.kt", "MainActivity.kt"):
            self.assertIn("ReCasterBrandMark(", (CODE / screen).read_text(), screen)

    def test_default_spellbook_also_exposes_the_brand(self):
        src = (CODE / "MainActivity.kt").read_text()
        masthead = src.split('if(page!="Spells" && page!="Profile") BrassMasthead',1)[1].split('var difficulty',1)[0]
        self.assertIn("ReCasterBrandMark(", masthead)
