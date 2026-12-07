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
        for doc in (classic, themed):
            for layer in doc:
                target = layer.get(ANDROID + "drawable")
                self.assertTrue(target.startswith("@drawable/"))
                resource = ET.parse(RES / "drawable" / (target.rsplit("/", 1)[-1] + ".xml")).getroot()
                if layer.tag == "foreground":
                    self.assertEqual(resource.tag, "inset")
                    self.assertEqual(resource.get(ANDROID + "inset"), "17dp")
                    self.assertEqual(resource.get(ANDROID + "drawable"), "@drawable/relic_launcher")
                else:
                    self.assertEqual(resource.tag, "vector")
                    self.assertEqual(resource.get(ANDROID + "width"), "108dp")
                    self.assertEqual(resource.get(ANDROID + "height"), "108dp")

    def test_brand_theme_keeps_same_dark_startup_background(self):
        classic = ET.parse(RES / "values/recaster_identity.xml")
        modern = ET.parse(RES / "values-v31/recaster_identity.xml")
        self.assertEqual(classic.find(".//item[@name='android:windowBackground']").text,
                         modern.find(".//item[@name='android:windowSplashScreenBackground']").text)
        self.assertEqual(modern.find(".//item[@name='android:windowSplashScreenAnimatedIcon']").text,
                         "@mipmap/recaster_launcher")
