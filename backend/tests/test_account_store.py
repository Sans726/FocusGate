import json
import os
import sys
import tempfile
import unittest
import uuid
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "api"))
from account_store import AccountDataError, atomic_write_json, load_sessions, load_users, migrate_documents, validate_users


def legacy():
    return ({"users": {"DemoUser": {"id": "DemoUser", "display_name": "DemoUser", "enabled": True, "profile_path": "profile.json"}}},
            {"sessions": {"secret-token": {"user_id": "DemoUser", "created_at": 1, "expires_at": 2}}})


class AccountStoreTest(unittest.TestCase):
    def test_legacy_migration_and_idempotence(self):
        users, sessions, mapping = migrate_documents(*legacy())
        account_id = mapping["DemoUser"]
        self.assertEqual(account_id, users["users"][account_id]["account_id"])
        self.assertEqual(account_id, sessions["sessions"]["secret-token"]["account_id"])
        again_users, again_sessions, again_mapping = migrate_documents(users, sessions)
        self.assertEqual(users, again_users)
        self.assertEqual(sessions, again_sessions)
        self.assertEqual({}, again_mapping)

    def test_case_insensitive_duplicate_username_rejected(self):
        first, second = str(uuid.uuid4()), str(uuid.uuid4())
        with self.assertRaises(AccountDataError):
            validate_users({"schema_version": 2, "users": {first: {"account_id": first, "username": "DemoUser"}, second: {"account_id": second, "username": "demouser"}}})

    def test_invalid_and_mismatched_account_id_rejected(self):
        account_id = str(uuid.uuid4())
        with self.assertRaises(AccountDataError):
            validate_users({"schema_version": 2, "users": {"bad": {"account_id": "bad", "username": "x"}}})
        with self.assertRaises(AccountDataError):
            validate_users({"schema_version": 2, "users": {account_id: {"account_id": str(uuid.uuid4()), "username": "x"}}})

    def test_corrupt_documents_fail_explicitly(self):
        with tempfile.TemporaryDirectory() as temp:
            users, sessions = Path(temp) / "users.json", Path(temp) / "sessions.json"
            users.write_text("{")
            sessions.write_text("{")
            with self.assertRaises(AccountDataError): load_users(users)
            with self.assertRaises(AccountDataError): load_sessions(sessions)

    def test_duplicate_account_id_json_key_is_rejected(self):
        account_id = str(uuid.uuid4())
        raw = '{"schema_version":2,"users":{"%s":{},"%s":{}}}' % (account_id, account_id)
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "users.json"
            path.write_text(raw)
            with self.assertRaises(AccountDataError): load_users(path)

    def test_failed_atomic_replace_keeps_previous_file(self):
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "users.json"
            path.write_text('{"old": true}\n')
            with mock.patch("os.replace", side_effect=OSError("simulated")):
                with self.assertRaises(OSError): atomic_write_json(path, {"new": True})
            self.assertEqual({"old": True}, json.loads(path.read_text()))


if __name__ == "__main__":
    unittest.main()
