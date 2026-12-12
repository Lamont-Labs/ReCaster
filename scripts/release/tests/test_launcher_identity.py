from pathlib import Path
import unittest
from xml.etree import ElementTree as ET

ANDROID = "{http://schemas.android.com/apk/res/android}"
PROJECT = Path(__file__).resolve().parents[3]
RES = PROJECT / "app/src/main/res"


class LauncherIdentityTest(unittest.TestCase):
    def test_launcher_and_round_icon_use_the_adaptive_asset(self):
        app = ET.parse(PROJECT / "app/src/main/AndroidManifest.xml").find("application")
        self.assertIsNotNone(app)
        self.assertEqual(app.get(ANDROID + "label"), "@string/app_name")
        self.assertEqual(app.get(ANDROID + "icon"), "@mipmap/recaster_launcher")
        self.assertEqual(app.get(ANDROID + "roundIcon"), app.get(ANDROID + "icon"))
        self.assertEqual(app.get(ANDROID + "theme"), "@style/Theme.ReCaster")

    def test_supported_android_versions_have_correct_icon_layers(self):
        classic = ET.parse(RES / "mipmap-anydpi-v26/recaster_launcher.xml").getroot()
        themed = ET.parse(RES / "mipmap-anydpi-v33/recaster_launcher.xml").getroot()
        self.assertEqual(classic.tag, "adaptive-icon")
        self.assertEqual(themed.tag, "adaptive-icon")
        self.assertIsNone(classic.find("monochrome"))
        self.assertIsNotNone(themed.find("monochrome"))
        refs = {
            "background": "@drawable/recaster_wandwake_field",
            "foreground": "@drawable/recaster_wandwake_foreground",
            "monochrome": "@drawable/recaster_wandwake_monochrome",
        }
        for doc in (classic, themed):
            for layer in doc:
                self.assertEqual(layer.get(ANDROID + "drawable"), refs[layer.tag])
        rgba = (RES / "drawable-nodpi/recaster_wandwake_foreground.png").read_bytes()
        self.assertEqual(rgba[:8], b"\x89PNG\r\n\x1a\n")
        self.assertEqual(int.from_bytes(rgba[16:20], "big"), 432)
        self.assertEqual(int.from_bytes(rgba[20:24], "big"), 432)
        self.assertEqual(rgba[25], 6, "adaptive foreground must keep separate alpha")
        mono = ET.parse(RES / "drawable/recaster_wandwake_monochrome.xml").getroot()
        self.assertEqual(mono.get(ANDROID + "viewportWidth"), "108")
        self.assertEqual(mono.get(ANDROID + "viewportHeight"), "108")

    def test_brand_theme_keeps_same_dark_startup_background(self):
        classic = ET.parse(RES / "values/recaster_identity.xml")
        modern = ET.parse(RES / "values-v31/recaster_identity.xml")
        self.assertEqual(classic.find(".//item[@name='android:windowBackground']").text,
                         modern.find(".//item[@name='android:windowSplashScreenBackground']").text)
        self.assertEqual(modern.find(".//item[@name='android:windowSplashScreenAnimatedIcon']").text,
                         "@mipmap/recaster_splash_brand")
        for os in ("mipmap-anydpi-v26", "mipmap-anydpi-v33"):
            startup = ET.parse(RES / os / "recaster_splash_brand.xml").getroot()
            self.assertEqual(startup.find("background").get(ANDROID + "drawable"),
                             "@drawable/recaster_icon_field")
            self.assertEqual(startup.find("foreground").get(ANDROID + "drawable"),
                             "@drawable/recaster_icon_relic")
