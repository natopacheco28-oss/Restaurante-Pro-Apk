import importlib.util
from pathlib import Path
import tempfile
import unittest

spec = importlib.util.spec_from_file_location("apk_distribution", Path(__file__).parents[2] / "tools/android/apk_distribution.py")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)


class DistributionTests(unittest.TestCase):
    def setUp(self):
        self.old = dict(package=module.PACKAGE, versionCode=1, versionName="0.1.0")
        self.new = dict(package=module.PACKAGE, versionCode=10001, versionName="1.0.1")

    def test_same_key_and_increasing_version_are_updatable(self):
        module.assert_upgrade(self.old, self.new, "certificate", "certificate")

    def test_different_key_is_not_an_update(self):
        with self.assertRaises(ValueError): module.assert_upgrade(self.old, self.new, "old", "new")

    def test_new_application_id_is_not_an_update(self):
        with self.assertRaises(ValueError): module.assert_upgrade(self.old, {**self.new, "package": "new.package"}, "a", "a")

    def test_same_code_cannot_be_delivered_as_upgrade(self):
        with self.assertRaises(ValueError): module.assert_upgrade(self.old, {**self.new, "versionCode": 1}, "a", "a")

    def test_visible_version_must_increase(self):
        with self.assertRaises(ValueError): module.assert_upgrade(self.new, {**self.new, "versionCode": 10002}, "a", "a")

    def test_version_file(self):
        name, code = module.version(Path(__file__).parents[2] / "android/version.properties")
        self.assertRegex(name, r"^[1-9][0-9]*\.[0-9]+\.[0-9]+$")
        self.assertGreater(code, 1)

    def test_blank_fingerprint_does_not_enable_production(self):
        with tempfile.TemporaryDirectory() as root:
            path = Path(root) / "cert.sha256"; path.write_text("# not configured\n")
            with self.assertRaises(ValueError): module.pinned_certificate(path)

    def test_public_certificate_fingerprint_normalized(self):
        with tempfile.TemporaryDirectory() as root:
            path = Path(root) / "cert.sha256"; path.write_text(":".join(["AB"] * 32))
            self.assertEqual(module.pinned_certificate(path), "ab" * 32)


if __name__ == "__main__": unittest.main()
