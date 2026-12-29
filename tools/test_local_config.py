import tempfile
from pathlib import Path
import unittest
from local_config import local_settings


class LocalConfigTests(unittest.TestCase):
    def test_missing_optional_file(self):
        with tempfile.TemporaryDirectory() as folder:
            self.assertEqual({}, local_settings(folder, {}))

    def test_only_allowed_keys_and_environment_overrides(self):
        with tempfile.TemporaryDirectory() as folder:
            Path(folder, ".env").write_text("ADB_DEVICE=example:1234\nUNKNOWN=ignored\nADB_EXPECTED_MODEL=Example TV\n")
            self.assertEqual({"ADB_DEVICE": "override:5678", "ADB_EXPECTED_MODEL": "Example TV"},
                             local_settings(folder, {"ADB_DEVICE": "override:5678", "UNRELATED": "ignored"}))

    def test_values_are_literal_not_shell_code(self):
        with tempfile.TemporaryDirectory() as folder:
            marker = Path(folder, "must-not-exist")
            literal = f"$(touch {marker}) `touch {marker}` $HOME"
            Path(folder, ".env").write_text("TV_LAUNCHER_TOOLCHAIN=" + literal + "\n")
            self.assertEqual(literal, local_settings(folder, {})["TV_LAUNCHER_TOOLCHAIN"])
            self.assertFalse(marker.exists())

    def test_empty_environment_value_overrides_file(self):
        with tempfile.TemporaryDirectory() as folder:
            Path(folder, ".env").write_text("ADB_DEVICE=example:1234\n")
            self.assertEqual("", local_settings(folder, {"ADB_DEVICE": ""})["ADB_DEVICE"])


if __name__ == "__main__":
    unittest.main()
