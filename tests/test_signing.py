from pathlib import Path
import unittest
SCRIPT=(Path(__file__).resolve().parents[1]/"build.sh").read_text()
class Signing(unittest.TestCase):
    def test_release_requires_existing_private_key_and_password_file(self):
        self.assertIn('RELEASE_SIGNING', SCRIPT)
        self.assertIn('SIGNING_PASSWORD_FILE', SCRIPT)
        self.assertIn('test -s "$KEY" ||', SCRIPT)
        self.assertIn('test -s "$PASSFILE" ||', SCRIPT)
        self.assertIn('--ks-pass "file:$PASSFILE"', SCRIPT)
    def test_test_key_is_explicitly_separate(self):
        self.assertIn('ephemeral CI/test key', SCRIPT)
        self.assertIn('Wi-Fi Doctor Test Build', SCRIPT)
        self.assertIn('SIGNING_KEY_ALIAS', SCRIPT)
if __name__=='__main__': unittest.main()
