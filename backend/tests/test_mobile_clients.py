"""Client provenance contract; all accounts and sessions are temporary fixtures."""
import json
import time
import unittest
from unittest.mock import patch

import test_mobile_accounts as fixtures
from account_store import AccountDataError, validate_sessions

main = fixtures.main


class MobileClientsTest(unittest.TestCase):
    def setUp(self):
        fixtures.MobileAccountsTest.setUp(self)
        # No machine credentials may participate in these tests.
        key = patch.object(main, "read_mobile_key", return_value="")
        key.start()
        self.addCleanup(key.stop)

    tearDown = fixtures.MobileAccountsTest.tearDown
    _write = staticmethod(fixtures.MobileAccountsTest._write)

    def login(self, client):
        status, result = main.mobile_login_payload({
            "username": "DemoUser", "password": self.password, "client_app": client,
        })
        self.assertEqual(200, status)
        return result

    def handler(self, token=None, path="/api/mobile/me", body=None):
        handler = object.__new__(main.Handler)
        handler.path = path
        handler.headers = fixtures.Headers(Authorization=f"Bearer {token}" if token else "")
        handler.responses = []
        handler.send_json = lambda data, status=200: handler.responses.append((status, data))
        handler.log_error = lambda *args: None
        handler.read_body = lambda: body if body is not None else {}
        return handler

    def post(self, path, body, token=None):
        handler = self.handler(token, path, body)
        handler.do_POST()
        return handler.responses.pop()

    def assert_session_client(self, client):
        result = self.login(client)
        stored = json.loads(self.sessions_path.read_text())["sessions"][result["token"]]
        self.assertEqual(client, stored["client_app"])
        self.assertEqual(client, result["client_app"])
        self.assertEqual(self.account_id, stored["account_id"])
        self.assertEqual(main.SESSION_TTL_SECONDS, stored["expires_at"] - stored["created_at"])

    def test_focusgate_login_persists_client(self):
        self.assert_session_client("focusgate")

    def test_compass_login_persists_client(self):
        self.assert_session_client("compass")

    def test_invalid_or_missing_client_never_creates_a_session(self):
        before = self.sessions_path.read_bytes()
        for value in ("unknown", "Compass", " focusgate ", "", None, [], {}, True, 1):
            with self.subTest(client=value):
                status, result = main.mobile_login_payload({
                    "username": "DemoUser", "password": self.password, "client_app": value,
                })
                self.assertEqual(400, status)
                self.assertEqual("invalid_client_app", result["error_code"])
                with self.assertRaises(AccountDataError):
                    main.issue_session(self.account_id, value)
                with self.assertRaises(AccountDataError):
                    validate_sessions({"schema_version": 2, "sessions": {"fixture": {
                        "account_id": self.account_id, "client_app": value,
                        "created_at": 1, "expires_at": 2,
                    }}})
        status, result = main.mobile_login_payload({"username": "DemoUser", "password": self.password})
        self.assertEqual(400, status)
        self.assertEqual("client_app_required", result["error_code"])
        self.assertEqual(before, self.sessions_path.read_bytes())

    def test_me_accepts_both_apps(self):
        for client in ("focusgate", "compass"):
            with self.subTest(client=client):
                handler = self.handler(self.login(client)["token"])
                handler.do_GET()
                status, result = handler.responses.pop()
                self.assertEqual(200, status)
                self.assertEqual(client, result["client_app"])
                self.assertEqual(self.account_id, result["user"]["account_id"])

    def test_logout_revokes_only_presented_session(self):
        for client, other in (("focusgate", "compass"), ("compass", "focusgate")):
            with self.subTest(client=client):
                first = self.login(client)["token"]
                second = self.login(other)["token"]
                self.assertNotEqual(first, second)
                self.assertEqual(200, self.post("/api/mobile/logout", {}, first)[0])
                self.assertIsNone(main.user_from_bearer(self.handler(first).headers))
                self.assertEqual(self.account_id, main.user_from_bearer(self.handler(second).headers)["account_id"])
                self.assertEqual(401, self.post("/api/mobile/logout", {}, first)[0])
                self.assertEqual(200, self.post("/api/mobile/logout", {}, second)[0])
                self.assertEqual({}, main.read_sessions()["sessions"])

    def test_login_route_still_requires_credentials_and_totp_for_both_clients(self):
        secret = "JBSWY3DPEHPK3PXP"  # Public test fixture, never a real account secret.
        self.user.update(totp_enabled=True, totp_secret=secret)
        self._write(self.users_path, {"schema_version": 2, "users": {self.account_id: self.user}})
        with patch.object(main.time, "time", return_value=1_800_000_000):
            valid = main.hotp_code(secret, 1_800_000_000 // main.TOTP_PERIOD_SECONDS)
            invalid = next(f"{n:06d}" for n in range(10) if not main.verify_totp_code(secret, f"{n:06d}"))
            for client in ("focusgate", "compass"):
                with self.subTest(client=client):
                    before = self.sessions_path.read_bytes()
                    body = {"username": "DemoUser", "password": "incorrect", "client_app": client}
                    self.assertEqual(401, self.post("/api/mobile/login", body)[0])
                    body["password"] = self.password
                    for code in (None, invalid):
                        if code is not None:
                            body["totp_code"] = code
                        status, result = self.post("/api/mobile/login", body)
                        self.assertEqual(401, status)
                        self.assertTrue(result["two_factor_required"])
                        self.assertEqual(before, self.sessions_path.read_bytes())
                    body["totp_code"] = valid
                    status, result = self.post("/api/mobile/login", body)
                    self.assertEqual(200, status)
                    self.assertEqual(client, result["client_app"])
                    self.assertEqual(self.account_id, result["user"]["account_id"])
                    self.assertEqual(200, self.post("/api/mobile/logout", {}, result["token"])[0])

    def test_shared_session_listing_and_targeted_revocation_across_apps(self):
        for client, other in (("focusgate", "compass"), ("compass", "focusgate")):
            with self.subTest(client=client):
                first = self.login(client)["token"]
                second = self.login(other)["token"]
                handler = self.handler(first, "/api/mobile/security/sessions")
                handler.do_GET()
                status, result = handler.responses.pop()
                self.assertEqual(200, status)
                self.assertEqual({client, other}, {s["client_app"] for s in result["sessions"]})
                self.assertEqual([True, False], [s["current"] for s in result["sessions"]])
                self.assertNotIn(first, json.dumps(result))
                self.assertNotIn(second, json.dumps(result))
                path = "/api/mobile/security/sessions/revoke"
                self.assertEqual(400, self.post(path, {"session_id": main.session_public_id(first)}, first)[0])
                self.assertEqual(200, self.post(path, {"session_id": main.session_public_id(second)}, first)[0])
                denied = self.handler(second)
                denied.do_GET()
                self.assertEqual(401, denied.responses.pop()[0])
                self.assertFalse(denied.require_client(other))
                self.assertEqual(401, denied.responses.pop()[0])
                self.assertTrue(self.handler(first).require_client(client))
                self.post("/api/mobile/logout", {}, first)

    def test_expiry_boundary_applies_to_shared_and_restricted_endpoints(self):
        for client in ("focusgate", "compass"):
            with self.subTest(client=client):
                with patch.object(main.time, "time", return_value=1_800_000_000):
                    token = self.login(client)["token"]
                expires = 1_800_000_000 + main.SESSION_TTL_SECONDS
                with patch.object(main.time, "time", return_value=expires - 1):
                    self.assertTrue(self.handler(token).require_client(client))
                with patch.object(main.time, "time", return_value=expires):
                    handler = self.handler(token)
                    handler.do_GET()
                    self.assertEqual(401, handler.responses.pop()[0])
                    self.assertFalse(handler.require_client(client))
                    self.assertEqual(401, handler.responses.pop()[0])
                    self.assertEqual(401, self.post("/api/mobile/logout", {}, token)[0])
                    self.assertNotIn(token, main.read_sessions()["sessions"])

    def test_corrupt_client_provenance_fails_explicitly_without_rewriting(self):
        token = self.login("compass")["token"]
        sessions = main.read_sessions()
        sessions["sessions"][token]["client_app"] = "unknown"
        self._write(self.sessions_path, sessions)
        before = self.sessions_path.read_bytes()
        with self.assertRaises(AccountDataError):
            main.identity_from_bearer(self.handler(token).headers)
        handler = self.handler(token)
        handler.do_GET()
        self.assertEqual(503, handler.responses.pop()[0])
        self.assertEqual(before, self.sessions_path.read_bytes())

    def test_client_guard_uses_authenticated_persisted_provenance(self):
        for client, other in (("compass", "focusgate"), ("focusgate", "compass")):
            handler = self.handler(self.login(client)["token"])
            self.assertTrue(handler.require_client(client))
            handler.headers["client_app"] = other
            handler.headers["X-Client-App"] = other
            self.assertFalse(handler.require_client(other))
            self.assertEqual(403, handler.responses.pop()[0])
        with patch.object(main, "read_mobile_key", return_value="fixture-key"):
            handler = self.handler()
            self.assertFalse(handler.require_client("compass"))
            self.assertEqual(401, handler.responses.pop()[0])
            handler.headers["X-FocusGate-Mobile-Key"] = "fixture-key"
            self.assertFalse(handler.require_client("compass"))
            self.assertEqual(403, handler.responses.pop()[0])
            token = self.login("compass")["token"]
            sessions = main.read_sessions()
            sessions["sessions"][token]["expires_at"] = int(time.time()) - 1
            self._write(self.sessions_path, sessions)
            handler = self.handler(token)
            self.assertFalse(handler.require_client("compass"))
            self.assertEqual(401, handler.responses.pop()[0])

    def test_shared_key_compatibility_never_satisfies_client_authorization(self):
        with patch.object(main, "read_mobile_key", return_value="fixture-key"):
            handler = self.handler()
            handler.headers["X-FocusGate-Mobile-Key"] = "fixture-key"
            handler.do_GET()
            status, result = handler.responses.pop()
            self.assertEqual(200, status)
            self.assertTrue(result["legacy_key"])
            self.assertIsNone(result["user"])
            for client in ("focusgate", "compass"):
                self.assertFalse(handler.require_client(client))
                self.assertEqual(403, handler.responses.pop()[0])

    def test_client_guard_reauthenticates_and_rejects_unsupported_requirements(self):
        handler = self.handler(self.login("compass")["token"])
        self.assertTrue(handler.require_client("compass"))
        self.user["enabled"] = False
        self._write(self.users_path, {"schema_version": 2, "users": {self.account_id: self.user}})
        self.assertFalse(handler.require_client("compass"))
        self.assertIsNone(handler.current_session)
        self.assertEqual(401, handler.responses.pop()[0])
        with self.assertRaises(ValueError):
            handler.require_client("unknown")

    def test_legacy_session_remains_unattributed_without_rewrite(self):
        token = self.login("focusgate")["token"]
        sessions = main.read_sessions()
        del sessions["sessions"][token]["client_app"]
        self._write(self.sessions_path, sessions)
        before = self.sessions_path.read_bytes()
        handler = self.handler(token)
        handler.do_GET()
        status, result = handler.responses.pop()
        self.assertEqual(200, status)
        self.assertIsNone(result["client_app"])
        for client in ("focusgate", "compass"):
            self.assertFalse(handler.require_client(client))
            self.assertEqual(403, handler.responses.pop()[0])
        self.assertEqual(before, self.sessions_path.read_bytes())
        new_token = self.login("compass")["token"]
        stored = main.read_sessions()["sessions"]
        self.assertNotIn("client_app", stored[token])
        self.assertEqual("compass", stored[new_token]["client_app"])
        handler.path = "/api/mobile/logout"
        handler.do_POST()
        self.assertEqual(200, handler.responses.pop()[0])
        self.assertEqual({new_token}, set(main.read_sessions()["sessions"]))


if __name__ == "__main__":
    unittest.main()
