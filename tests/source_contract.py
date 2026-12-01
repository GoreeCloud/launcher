import pathlib
import unittest
import xml.etree.ElementTree as ET
ROOT = pathlib.Path(__file__).resolve().parents[1]
NS = "{http://schemas.android.com/apk/res/android}"
class ManifestTests(unittest.TestCase):
    def setUp(self):
        self.m = ET.parse(ROOT / "app/src/main/AndroidManifest.xml").getroot()
    def test_no_permissions_or_services(self):
        self.assertFalse(self.m.findall("uses-permission"))
        self.assertFalse(self.m.findall("./application/service"))
        self.assertEqual(self.m.find("application").get(NS+"allowBackup"), "false")
    def test_home_role(self):
        filters = self.m.findall("./application/activity/intent-filter")
        self.assertTrue(any("android.intent.category.HOME" in {x.get(NS+"name") for x in f.findall("category")} and "android.intent.category.DEFAULT" in {x.get(NS+"name") for x in f.findall("category")} for f in filters))
    def test_narrow_package_visibility(self):
        q = self.m.find("queries")
        self.assertEqual(len(q), 1)
        self.assertEqual(q.find("./intent/category").get(NS+"name"), "android.intent.category.LAUNCHER")
    def test_launcher_icon_packaged(self):
        self.assertEqual(self.m.find("application").get(NS+"icon"), "@drawable/ic_launcher")
        self.assertTrue((ROOT/"app/src/main/res/drawable/ic_launcher.xml").is_file())
if __name__ == "__main__":
    unittest.main()
