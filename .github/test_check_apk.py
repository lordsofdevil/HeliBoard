"""Makes sure check_apk.py really rejects bad APKs. Run: python3 .github/test_check_apk.py"""
import unittest

from check_apk import PACKAGE, find_problems


def manifest(permissions, package=PACKAGE, extra=""):
    ns = "http://schemas.android.com/apk/res/android"
    text = f'E: manifest (line=2)\n  A: package="{package}" (Raw: "{package}")\n'
    for tag, name in permissions:
        text += f'    E: {tag} (line=9)\n      A: {ns}:name(0x01010003)="{name}" (Raw: "{name}")\n'
    return text + f"    E: application (line=20)\n{extra}"


VIBRATE = ("uses-permission", "android.permission.VIBRATE")


class CheckApkTest(unittest.TestCase):
    def test_good_apk(self):
        self.assertEqual([], find_problems(manifest([VIBRATE])))

    def test_internet(self):
        self.assertTrue(find_problems(manifest([VIBRATE, ("uses-permission", "android.permission.INTERNET")])))
        self.assertTrue(find_problems(manifest([VIBRATE, ("uses-permission-sdk-23", "android.permission.INTERNET")])))

    def test_other_new_permission(self):
        self.assertTrue(find_problems(manifest([VIBRATE, ("uses-permission", "android.permission.CAMERA")])))

    def test_no_permissions_found(self):
        self.assertTrue(find_problems(manifest([])))

    def test_wrong_package(self):
        self.assertTrue(find_problems(manifest([VIBRATE], package="helium314.keyboard")))

    def test_debuggable(self):
        line = "      A: http://schemas.android.com/apk/res/android:debuggable(0x0101000f)=true\n"
        self.assertTrue(find_problems(manifest([VIBRATE], extra=line)))


if __name__ == "__main__":
    unittest.main()
