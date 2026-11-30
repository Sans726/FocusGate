import json
import os
import sys
import tempfile
import time
import unittest
import uuid
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "api"))
IMPORT_BASE = tempfile.mkdtemp()
os.environ["FOCUSGATE_BASE"] = IMPORT_BASE
import main
from account_store import AccountDataError, load_users


class Headers(dict):
    def get(self, key, default=None):
        return super().get(key, default)


class MobileAccountsTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.base = Path(self.temp.name)
        (self.base / "data" / "profiles").mkdir(parents=True)
        self.account_id = str(uuid.uuid4())
        self.users_path = self.base / "data" / "users.json"
        self.sessions_path = self.base / "data" / "sessions.json"
        self.profile_path = self.base / "data" / "profiles" / f"{self.account_id}.json"
        self.password = "correct horse battery staple"
        self.user = {
            "account_id": self.account_id,
            "username": "DemoUser",
            "display_name": "Demo Profile",
            "enabled": True,
            "role": "user",
            "password_hash": main.hash_password(self.password, iterations=1000),
            "profile_path": f"profiles/{self.account_id}.json",
        }
        self._write(self.users_path, {"schema_version": 2, "users": {self.account_id: self.user}})
        self._write(self.sessions_path, {"schema_version": 2, "sessions": {}})
        self._write(self.profile_path, {"display_name": "Demo Profile"})
        self.original = (main.BASE, main.USERS_FILE, main.SESSIONS_FILE, main.PROFILE, main.mobile_status_payload)
        main.BASE = self.base
        main.USERS_FILE = self.users_path
        main.SESSIONS_FILE = self.sessions_path
        main.PROFILE = self.profile_path
        main.mobile_status_payload = lambda user=None: {"ok": True}

    def tearDown(self):
        main.BASE, main.USERS_FILE, main.SESSIONS_FILE, main.PROFILE, main.mobile_status_payload = self.original
        self.temp.cleanup()

    @staticmethod
    def _write(path, value):
        path.write_text(json.dumps(value) + "\n", encoding="utf-8")

    def login(self):
        status, payload = main.mobile_login_payload({"username": "dEmOuSeR", "password": self.password, "client_app": "focusgate"})
        self.assertEqual(200, status)
        return payload

    def test_login_resolves_casefold_username_and_returns_account_id(self):
        payload = self.login()
        self.assertEqual(self.account_id, payload["user"]["account_id"])
        self.assertEqual("DemoUser", payload["user"]["username"])
        self.assertNotIn("id", payload["user"])

    def test_new_session_uses_account_id(self):
        payload = self.login()
        stored = json.loads(self.sessions_path.read_text())["sessions"][payload["token"]]
        self.assertEqual(self.account_id, stored["account_id"])
        self.assertNotIn("user_id", stored)

    def test_bearer_survives_username_change_without_session_rekey(self):
        payload = self.login()
        token = payload["token"]
        before = self.sessions_path.read_bytes()
        status, changed = main.mobile_username_payload(
            self.user,
            {"username": "NewDemoUser", "current_password": self.password},
        )
        self.assertEqual(200, status)
        self.assertEqual(self.account_id, changed["account_id"])
        self.assertEqual(before, self.sessions_path.read_bytes())
        resolved = main.user_from_bearer(Headers(Authorization=f"Bearer {token}"))
        self.assertEqual(self.account_id, resolved["account_id"])
        self.assertEqual("NewDemoUser", resolved["username"])

    def test_account_and_me_identity_are_explicit(self):
        status, account = main.mobile_account_payload(self.user)
        self.assertEqual(200, status)
        self.assertEqual(self.account_id, account["account"]["account_id"])
        self.assertEqual("DemoUser", account["account"]["username"])
        public = main.user_public(self.user, {"display_name": "Demo Profile"})
        self.assertEqual(self.account_id, public["account_id"])
        self.assertEqual("DemoUser", public["username"])

    def test_account_security_sessions_resolve_by_account_id(self):
        payload = self.login()
        status, sessions = main.mobile_security_sessions_payload(
            self.user, Headers(Authorization=f"Bearer {payload['token']}")
        )
        self.assertEqual(200, status)
        self.assertEqual(1, len(sessions["sessions"]))
        self.assertTrue(sessions["sessions"][0]["current"])

    def test_corrupt_session_store_fails_instead_of_emptying(self):
        self.sessions_path.write_text("{")
        with self.assertRaises(AccountDataError):
            main.read_sessions()


if __name__ == "__main__":
    unittest.main()
