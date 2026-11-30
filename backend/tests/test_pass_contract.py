"""HTTP -> production API -> friction CLI -> temporary SQLite integration.

Only external effects (Gravity, notifications and detached timers) are stubbed.
No real users, sessions, configuration, Pi-hole database or network services.
"""
import contextlib
import io
import json
import sqlite3
import threading
import unittest
import urllib.error
import urllib.request
from datetime import datetime
from unittest.mock import patch

import test_mobile_accounts as fixtures
from test_friction_weekend import friction

main = fixtures.main


class PassContractTest(unittest.TestCase):
    _write = staticmethod(fixtures.MobileAccountsTest._write)

    def setUp(self):
        fixtures.MobileAccountsTest.setUp(self)
        self.addCleanup(lambda: fixtures.MobileAccountsTest.tearDown(self))
        self.stack = contextlib.ExitStack()
        self.addCleanup(self.stack.close)
        self.at = int(datetime(2026, 10, 26, 12, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
        self.env = {"STATE_DB": str(self.base / "state.sqlite"),
                    "PIHOLE_GRAVITY": str(self.base / "gravity.sqlite"), "PASS_DELAY_SECONDS": "109"}
        with contextlib.closing(sqlite3.connect(self.env["STATE_DB"])) as db, db:
            db.execute("CREATE TABLE state(key TEXT PRIMARY KEY, value TEXT)")
            db.execute("CREATE TABLE events(id INTEGER PRIMARY KEY, ts INTEGER, event TEXT, mode TEXT, categories TEXT, duration_minutes INTEGER, reason TEXT, details TEXT)")
            friction.state_set(db, "mode", "locked")
        comments = ["social media", "nsfw", "FocusGate - Streaming", "FocusGate - Gaming", "FocusGate - Shopping"]
        with contextlib.closing(sqlite3.connect(self.env["PIHOLE_GRAVITY"])) as db, db:
            db.execute("CREATE TABLE adlist(id INTEGER PRIMARY KEY, enabled INTEGER, comment TEXT, date_modified INTEGER)")
            for index, (category, comment) in enumerate(zip(friction.PASS_CATEGORY_ORDER, comments), 1):
                self.env[f"ADLIST_{category.upper()}_ID"] = str(index)
                db.execute("INSERT INTO adlist VALUES (?,1,?,0)", (index, comment))
        original_datetime = friction.focusgate_datetime
        self.stack.enter_context(patch.object(friction, "focusgate_datetime",
            side_effect=lambda at_ts=None: original_datetime(self.at if at_ts is None else at_ts)))
        self.stack.enter_context(patch.object(friction, "load_env", return_value=self.env))
        self.stack.enter_context(patch.object(friction, "LOCK_PATH", str(self.base / "lock")))
        for name in ("run_gravity", "notify", "schedule_pending_open"):
            self.stack.enter_context(patch.object(friction, name))
        self.stack.enter_context(patch.object(main, "run", side_effect=self.run_friction))
        self.stack.enter_context(patch.object(main, "mobile_status_payload", self.original[-1]))
        self.stack.enter_context(patch.object(main, "read_mobile_key", return_value=""))
        self.stack.enter_context(patch.object(main, "focusgate_dev_payload", return_value={"enabled": False}))
        self.token = main.issue_session(self.account_id, "focusgate")

        class QuietHandler(main.Handler):
            def log_message(self, *args):
                pass

        self.server = main.ThreadingHTTPServer(("127.0.0.1", 0), QuietHandler)
        self.thread = threading.Thread(target=self.server.serve_forever, kwargs={"poll_interval": .01}, daemon=True)
        self.thread.start()
        self.addCleanup(self.close_server)

    def close_server(self):
        self.server.shutdown()
        self.server.server_close()
        self.thread.join(timeout=2)

    def run_friction(self, command):
        self.assertEqual(main.FRICTION_BIN, command[0])
        output = io.StringIO()
        with patch.object(friction.sys, "argv", command), contextlib.redirect_stdout(output):
            code = friction.main()
        return code, output.getvalue()

    def request(self, path, body=None, token=True):
        req = urllib.request.Request(f"http://127.0.0.1:{self.server.server_port}{path}",
            data=json.dumps(body).encode() if body is not None else None,
            headers={"Content-Type": "application/json", **({"Authorization": f"Bearer {self.token}"} if token else {})})
        try:
            response = urllib.request.urlopen(req, timeout=3)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            return response.status, json.load(response)

    def events(self):
        with contextlib.closing(sqlite3.connect(self.env["STATE_DB"])) as db:
            return db.execute("SELECT categories FROM events WHERE event='pass_requested'").fetchall()

    def test_exact_multi_category_lease_opens_expires_and_retries_once(self):
        body = {"categories": ["gaming", "social"], "reason": "one match", "duration_minutes": 15,
                "until_cutoff": False, "request_id": "integration-retry"}
        status, payload = self.request("/api/mobile/pass", body)
        self.assertEqual(200, status)
        self.assertEqual(2, payload["state"]["api_contract_version"])
        self.assertEqual("pending", payload["state"]["status"]["mode"])
        self.assertEqual(["social", "gaming"], payload["state"]["status"]["categories"])
        self.assertEqual(200, self.request("/api/mobile/pass", body)[0])
        self.assertEqual([("social,gaming",)], self.events())
        self.assertEqual(409, self.request("/api/mobile/pass", {**body, "request_id": "other"})[0])
        state = friction.read_state(self.env["STATE_DB"])
        self.at = int(state["pass_opens_at"])
        with contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(0, friction.expire())
        with contextlib.closing(sqlite3.connect(self.env["PIHOLE_GRAVITY"])) as db:
            self.assertEqual([(1, 0), (2, 1), (3, 1), (4, 0), (5, 1)], db.execute("SELECT id, enabled FROM adlist ORDER BY id").fetchall())
        self.at = int(state["pass_expires_at"])
        with contextlib.redirect_stdout(io.StringIO()):
            friction.expire()
        self.assertEqual("locked", friction.read_state(self.env["STATE_DB"])["mode"])

    def test_single_and_all_category_requests_use_the_same_contract(self):
        for categories in (["streaming"], friction.PASS_CATEGORY_ORDER):
            status, payload = self.request("/api/mobile/pass", {"categories": categories, "reason": "planned", "duration_minutes": 15})
            self.assertEqual(200, status)
            self.assertEqual(categories, payload["state"]["status"]["categories"])
            with contextlib.redirect_stdout(io.StringIO()):
                friction.seal()

    def test_invalid_contract_cannot_consume_keys_or_open_any_category(self):
        for body in ({"kind": "streaming"}, {"categories": None}, {"categories": []},
                     {"categories": ["total"]}, {"categories": ["social", "social"]},
                     {"categories": ["Social"]}, ["social"]):
            self.assertEqual(400, self.request("/api/mobile/pass", body)[0])
        self.assertEqual([], self.events())
        self.assertEqual("locked", friction.read_state(self.env["STATE_DB"])["mode"])

    def test_duration_conflict_and_night_denial_leave_keys_intact(self):
        body = {"categories": ["social"], "duration_minutes": 15, "until_cutoff": True}
        self.assertEqual(422, self.request("/api/mobile/pass", body)[0])
        for duration in (True, 15.5, "15"):
            self.assertEqual(422, self.request("/api/mobile/pass", {**body, "duration_minutes": duration, "until_cutoff": False})[0])
        self.assertEqual(422, self.request("/api/mobile/pass", {**body, "until_cutoff": "false"})[0])
        self.at += 10 * 3600
        status, result = self.request("/api/mobile/pass", {**body, "until_cutoff": False})
        self.assertEqual(409, status)
        self.assertEqual("night_restriction", result["error_code"])
        self.assertEqual([], self.events())

    def test_dev_mode_can_request_a_pass_after_the_normal_night_deadline(self):
        self.env.update(FOCUSGATE_DEV_MODE="1", FOCUSGATE_DEV_DURATION_MINUTES="10", FOCUSGATE_DEV_DELAY_SECONDS="3")
        self.at += 11 * 3600
        status, payload = self.request("/api/mobile/pass", {"categories": ["streaming"], "duration_minutes": 10})
        self.assertEqual(200, status)
        self.assertEqual(0, payload["state"]["status"]["pass_budget"]["request_allowed_until"])

    def test_login_requires_new_client_contract_and_status_declares_version(self):
        body = {"username": "DemoUser", "password": self.password}
        self.assertEqual(400, self.request("/api/mobile/login", body, token=False)[0])
        status, result = self.request("/api/mobile/login", {**body, "client_app": "focusgate"}, token=False)
        self.assertEqual(200, status)
        self.assertEqual("focusgate", result["client_app"])
        self.assertEqual(2, result["state"]["api_contract_version"])
        self.assertEqual(401, self.request("/api/mobile/status", token=False)[0])

    def test_weekend_requires_a_manual_pass_and_expires_normally(self):
        self.at = int(datetime(2026, 10, 24, 10, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
        with contextlib.redirect_stdout(io.StringIO()):
            friction.expire()
        self.assertEqual("locked", friction.read_state(self.env["STATE_DB"])["mode"])
        self.assertEqual([], self.events())

        status, payload = self.request(
            "/api/mobile/pass",
            {
                "categories": ["streaming"],
                "reason": "weekend manual",
                "duration_minutes": 15,
                "until_cutoff": False,
                "request_id": "weekend-manual",
            },
        )
        self.assertEqual(200, status)
        self.assertEqual("pending", payload["state"]["status"]["mode"])
        state = friction.read_state(self.env["STATE_DB"])
        self.at = int(state["pass_opens_at"])
        with contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(0, friction.expire())
        self.assertEqual("open", friction.read_state(self.env["STATE_DB"])["mode"])

        self.at = int(state["pass_expires_at"])
        with contextlib.redirect_stdout(io.StringIO()):
            friction.expire()
        self.assertEqual("locked", friction.read_state(self.env["STATE_DB"])["mode"])
        self.assertEqual([("streaming",)], self.events())

    def test_upgrade_seals_legacy_automatic_access_without_spending_a_key(self):
        self.at = int(datetime(2026, 10, 24, 10, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
        with contextlib.closing(sqlite3.connect(self.env["STATE_DB"])) as db, db:
            for key, value in {"mode": "open", "categories": ",".join(friction.PASS_CATEGORY_ORDER),
                               "weekend_auto": "1", "pass_started_at": str(self.at),
                               "pass_expires_at": str(self.at + 3600)}.items():
                friction.state_set(db, key, value)
        with contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(0, friction.expire())
            self.assertEqual(0, friction.expire())  # An old detached timer is harmless.
        state = friction.read_state(self.env["STATE_DB"])
        self.assertEqual("locked", state["mode"])
        self.assertEqual("0", state["weekend_auto"])
        self.assertEqual([], self.events())
        with contextlib.closing(sqlite3.connect(self.env["PIHOLE_GRAVITY"])) as db:
            self.assertEqual([(1,)] * 5, db.execute("SELECT enabled FROM adlist").fetchall())

    def test_sunday_manual_pass_is_idempotent_and_stays_sealed_after_expiry(self):
        self.at = int(datetime(2026, 10, 25, 10, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
        body = {"categories": friction.PASS_CATEGORY_ORDER, "duration_minutes": 15,
                "reason": "planned weekend total pass",
                "until_cutoff": False, "request_id": "sunday-manual"}
        self.assertEqual(200, self.request("/api/mobile/pass", body)[0])
        self.assertEqual(200, self.request("/api/mobile/pass", body)[0])
        self.assertEqual([(",".join(friction.PASS_CATEGORY_ORDER),)], self.events())
        state = friction.read_state(self.env["STATE_DB"])
        self.at = int(state["pass_opens_at"])
        with contextlib.redirect_stdout(io.StringIO()):
            friction.expire()
        self.assertEqual("open", friction.read_state(self.env["STATE_DB"])["mode"])
        self.at = int(state["pass_expires_at"])
        with contextlib.redirect_stdout(io.StringIO()):
            friction.expire()
            friction.expire()
        self.assertEqual("locked", friction.read_state(self.env["STATE_DB"])["mode"])

    def test_twelve_hour_manual_weekend_passes_are_accepted_and_sealed_at_night(self):
        for day in (24, 25):
            with self.subTest(day=day):
                self.at = int(datetime(2026, 10, day, 6, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
                status, payload = self.request("/api/mobile/pass", {
                    "categories": ["social"], "reason": "planned long weekend",
                    "duration_minutes": 720, "request_id": f"twelve-hours-{day}",
                })
                self.assertEqual(200, status, payload)
                state = friction.read_state(self.env["STATE_DB"])
                self.assertEqual(720 * 60, int(state["pass_expires_at"]) - int(state["pass_opens_at"]))
                cutoff = int(datetime(2026, 10, day, 22, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
                self.assertLessEqual(int(state["pass_expires_at"]), cutoff)
                self.at = int(state["pass_opens_at"])
                with contextlib.redirect_stdout(io.StringIO()):
                    friction.expire()
                self.assertEqual("open", friction.read_state(self.env["STATE_DB"])["mode"])
                self.at = cutoff
                with contextlib.redirect_stdout(io.StringIO()):
                    friction.expire()
                    friction.expire()
                self.assertEqual("locked", friction.read_state(self.env["STATE_DB"])["mode"])

    def test_weekend_until_cutoff_is_manual_and_never_covers_the_following_night(self):
        for day in (24, 25):
            with self.subTest(day=day):
                self.at = int(datetime(2026, 10, day, 6, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
                with contextlib.redirect_stdout(io.StringIO()):
                    friction.expire()
                self.assertEqual("locked", friction.read_state(self.env["STATE_DB"])["mode"])
                status, payload = self.request("/api/mobile/pass", {
                    "categories": ["streaming"], "until_cutoff": True,
                    "request_id": f"until-tonight-{day}",
                })
                self.assertEqual(200, status, payload)
                state = friction.read_state(self.env["STATE_DB"])
                cutoff = int(datetime(2026, 10, day, 22, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
                self.assertEqual(cutoff, int(state["pass_expires_at"]))
                self.assertGreater(int(state["pass_expires_at"]) - int(state["pass_opens_at"]), 15 * 3600)
                self.at = int(state["pass_opens_at"])
                with contextlib.redirect_stdout(io.StringIO()):
                    friction.expire()
                self.assertEqual("open", friction.read_state(self.env["STATE_DB"])["mode"])
                for at in (cutoff, cutoff + 4 * 3600):
                    self.at = at
                    with contextlib.redirect_stdout(io.StringIO()):
                        friction.expire()
                    self.assertEqual("locked", friction.read_state(self.env["STATE_DB"])["mode"])

    def test_late_weekend_long_request_is_capped_and_new_night_requests_are_rejected(self):
        for day in (24, 25):
            with self.subTest(day=day):
                self.at = int(datetime(2026, 10, day, 21, 50, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
                body = {"categories": ["social"], "duration_minutes": 960,
                        "request_id": f"late-long-{day}"}
                status, payload = self.request("/api/mobile/pass", body)
                self.assertEqual(200, status, payload)
                state = friction.read_state(self.env["STATE_DB"])
                cutoff = int(datetime(2026, 10, day, 22, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
                self.assertLessEqual(int(state["pass_expires_at"]), cutoff)
                self.assertEqual(5 * 60, int(state["pass_expires_at"]) - int(state["pass_opens_at"]))
                self.at = cutoff
                with contextlib.redirect_stdout(io.StringIO()):
                    friction.expire()
                status, payload = self.request("/api/mobile/pass", {**body, "request_id": f"night-{day}"})
                self.assertEqual(409, status, payload)
                self.assertEqual("locked", friction.read_state(self.env["STATE_DB"])["mode"])

    def test_client_disconnect_does_not_send_another_response(self):
        handler = object.__new__(main.Handler)
        handler.send_response = lambda status: None
        handler.send_header = lambda *args: None
        handler.end_headers = lambda: None
        class DisconnectedWriter:
            def write(self, body):
                raise BrokenPipeError()
        handler.wfile = DisconnectedWriter()
        handler.send_json({"ok": True})
        self.assertTrue(handler.close_connection)
