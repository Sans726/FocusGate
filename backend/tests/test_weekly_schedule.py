"""Authenticated HTTP schedule contract and real SQLite/Pi-hole reconciliation."""
import contextlib
import io
import json
import sqlite3
import unittest
from pathlib import Path
from datetime import datetime
from unittest.mock import patch

from test_pass_contract import PassContractTest as Fixture, friction, main
real_schedule_pending_open = friction.schedule_pending_open


class WeeklyScheduleTest(unittest.TestCase):
    # Reuse the isolated HTTP + real database fixture, without rerunning pass tests.
    _write = staticmethod(Fixture._write)
    close_server = Fixture.close_server
    run_friction = Fixture.run_friction
    request = Fixture.request
    events = Fixture.events

    def setUp(self, fixture=Fixture):
        fixture.setUp(self)
        # The live service creates its shared lock before administration.
        Path(friction.LOCK_PATH).touch()

    def schedule(self, enabled=False, categories=None, start=660, end=780, day=1):
        return {"version": 1, "enabled": enabled, "windows": [
            {"id": "saved-window", "day": day, "start": start, "end": end,
             "categories": categories or ["social"]}]}

    def save(self, schedule, bootstrap=False):
        return self.request("/api/mobile/schedule" + ("/bootstrap" if bootstrap else ""), schedule)

    def activate(self):
        with patch.object(friction.os, "geteuid", return_value=0), contextlib.redirect_stdout(io.StringIO()):
            return friction.activate_weekly_schedule_once()

    def reconcile(self):
        with contextlib.redirect_stdout(io.StringIO()):
            return friction.expire()

    def adlists(self):
        with contextlib.closing(sqlite3.connect(self.env["PIHOLE_GRAVITY"])) as db:
            return [row[0] for row in db.execute("SELECT enabled FROM adlist ORDER BY id")]

    def test_bootstrap_is_disabled_create_only_and_authenticated(self):
        self.assertEqual(401, self.request("/api/mobile/schedule/bootstrap", self.schedule(), token=False)[0])
        self.assertEqual(400, self.save(self.schedule(True), True)[0])
        status, payload = self.save(self.schedule(), True)
        self.assertEqual(200, status, payload)
        self.assertEqual(1, payload["state"]["status"]["weekly_schedule_revision"])
        self.assertEqual(200, self.save(self.schedule(categories=["gaming"]), True)[0])
        stored = friction.weekly_schedule_from_state(friction.read_state(self.env["STATE_DB"]))
        self.assertEqual(self.schedule(), stored)
        self.assertEqual([], self.events())
        self.assertEqual([1] * 5, self.adlists())

    def test_root_activation_is_once_only_and_consumes_no_pass(self):
        self.assertNotEqual(0, self.activate())  # Missing draft does not burn the exception.
        self.assertEqual(200, self.save(self.schedule(), True)[0])
        with patch.object(friction.os, "geteuid", return_value=1000), contextlib.redirect_stdout(io.StringIO()):
            self.assertNotEqual(0, friction.activate_weekly_schedule_once())
        self.assertEqual(0, self.activate())
        self.assertEqual([0, 1, 1, 1, 1], self.adlists())
        self.assertEqual([], self.events())
        self.assertEqual("locked", friction.read_state(self.env["STATE_DB"])["mode"])
        self.assertEqual(0, self.activate())  # Retry verifies the existing activation.
        with contextlib.closing(sqlite3.connect(self.env["STATE_DB"])) as db:
            self.assertEqual(1, db.execute("SELECT count(*) FROM events WHERE event='schedule_admin_activated'").fetchone()[0])
        self.assertEqual(200, self.save(self.schedule(False))[0])
        self.assertNotEqual(0, self.activate())
        self.assertEqual(403, self.save(self.schedule(True))[0])

    def test_root_activation_opens_existing_service_lock_without_creation_flags(self):
        self.save(self.schedule(), True)
        real_open = open
        def guarded_open(path, mode="r", **kwargs):
            if str(path) == friction.LOCK_PATH:
                self.assertEqual("r", mode, "Root must not use O_CREAT on a service-owned /tmp lock")
            return real_open(path, mode, **kwargs)
        with patch("builtins.open", side_effect=guarded_open):
            self.assertEqual(0, self.activate())

    def test_schedule_boundaries_open_close_and_arm_exact_timer(self):
        self.save(self.schedule(), True)
        self.activate()
        boundary = int(datetime(2026, 10, 26, 13, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
        self.assertEqual((boundary,), friction.schedule_pending_open.call_args.args)
        metadata = Path(friction.LOCK_PATH).stat()
        self.assertEqual((metadata.st_uid, metadata.st_gid), friction.schedule_pending_open.call_args.kwargs['owner'])
        self.at = boundary
        self.reconcile()
        self.assertEqual([1] * 5, self.adlists())
        self.assertEqual([], self.events())

    def test_pending_pass_expiry_and_manual_seal_preserve_only_scheduled_access(self):
        self.save(self.schedule(), True)
        self.activate()
        self.assertEqual(200, self.request("/api/mobile/pass", {"categories": ["gaming"], "duration_minutes": 15})[0])
        self.reconcile()
        self.assertEqual([0, 1, 1, 1, 1], self.adlists())
        state = friction.read_state(self.env["STATE_DB"])
        self.at = int(state["pass_opens_at"])
        self.reconcile()
        self.assertEqual([0, 1, 1, 0, 1], self.adlists())
        self.at = int(state["pass_expires_at"])
        self.reconcile()
        self.assertEqual([0, 1, 1, 1, 1], self.adlists())
        with contextlib.redirect_stdout(io.StringIO()):
            friction.seal()
        self.assertEqual([0, 1, 1, 1, 1], self.adlists())

    def test_relaxation_requires_active_pass_for_exact_categories_and_other_requires_total(self):
        self.assertEqual(403, self.save(self.schedule(True))[0])
        self.assertEqual(200, self.request("/api/mobile/pass", {"categories": ["social"], "duration_minutes": 15})[0])
        self.assertEqual(403, self.save(self.schedule(True))[0])
        state = friction.read_state(self.env["STATE_DB"])
        self.at = int(state["pass_opens_at"])
        self.reconcile()
        self.assertEqual(200, self.save(self.schedule(True))[0])
        self.assertEqual(403, self.save(self.schedule(True, ["gaming"]))[0])
        self.assertEqual(403, self.save(self.schedule(True, ["other"]))[0])
        # Narrowing is free; an expired pass never authorizes widening again.
        self.assertEqual(200, self.save(self.schedule(False))[0])
        self.at = int(state["pass_expires_at"])
        self.assertEqual(403, self.save(self.schedule(True))[0])
        self.reconcile()
        self.at += 86400  # Next day's allowance; no fabricated credit balance.
        status, payload = self.request("/api/mobile/pass", {"categories": friction.PASS_CATEGORY_ORDER,
            "duration_minutes": 15, "reason": "planned total access"})
        self.assertEqual(200, status, payload)
        self.at = int(friction.read_state(self.env["STATE_DB"])["pass_opens_at"])
        self.reconcile()
        self.assertEqual(200, self.save(self.schedule(True, ["other"]))[0])

    def test_sunday_overnight_full_day_and_invalid_inputs(self):
        overnight = self.schedule(True, start=1380, end=60, day=7)
        self.assertEqual({"social"}, friction.scheduled_categories(overnight,
            int(datetime(2026, 10, 26, 0, 59, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())))
        self.assertEqual(set(), friction.scheduled_categories(overnight,
            int(datetime(2026, 10, 26, 1, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())))
        self.assertEqual(1440, len(friction.schedule_slots(self.schedule(True, start=0, end=1440))["social"]))
        for payload in ([1], {**self.schedule(), "version": True},
                        {**self.schedule(), "windows": self.schedule()["windows"] * 2},
                        self.schedule(categories=["total"]), self.schedule(start=660, end=660)):
            self.assertEqual(400, self.save(payload)[0])
        self.assertEqual([], self.events())

    def test_failed_gravity_retries_even_after_database_already_changed(self):
        self.save(self.schedule(), True)
        with patch.object(friction, "run_gravity", side_effect=RuntimeError("test failure")):
            with self.assertRaises(RuntimeError):
                self.activate()
        self.assertEqual("1", friction.read_state(self.env["STATE_DB"])["network_reconcile_pending"])
        with patch.object(friction, "run_gravity") as gravity:
            self.reconcile()
            gravity.assert_called_once()
        self.assertEqual("0", friction.read_state(self.env["STATE_DB"])["network_reconcile_pending"])

    def test_cli_activates_saved_draft_and_checks_status(self):
        self.save(self.schedule(), True)
        with patch.object(friction.os, "geteuid", return_value=0):
            code, _ = self.run_friction([main.FRICTION_BIN, "schedule-activate-once"])
        self.assertEqual(0, code)
        code, output = self.run_friction([main.FRICTION_BIN, "json"])
        self.assertEqual(0, code)
        self.assertTrue(json.loads(output)["weekly_schedule"]["enabled"])
        self.assertEqual([], self.events())

    def test_admin_boundary_timer_runs_as_service_owner(self):
        with patch.object(friction.subprocess, "Popen") as popen:
            real_schedule_pending_open(12345, owner=(1234, 4321))
        self.assertEqual(1234, popen.call_args.kwargs['user'])
        self.assertEqual(4321, popen.call_args.kwargs['group'])
        self.assertEqual([], popen.call_args.kwargs['extra_groups'])

    def test_status_grants_only_current_scope_until_next_boundary_without_spending_a_pass(self):
        self.save(self.schedule(), True)
        self.activate()
        status, payload = self.request("/api/mobile/status")
        self.assertEqual(200, status)
        state = payload['status']
        deadline = int(datetime(2026, 10, 26, 13, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
        self.assertEqual({'revision': 2, 'categories': ['social'], 'expires_at': deadline},
                         state['weekly_schedule_access'])
        self.at = deadline
        state = self.request("/api/mobile/status")[1]['status']
        self.assertEqual({'revision': 2, 'categories': [], 'expires_at': 0}, state['weekly_schedule_access'])
        self.assertEqual([], self.events())

    def test_schedule_lease_never_authorizes_future_overnight_or_overlapping_scope(self):
        schedule = self.schedule(True, start=1380, end=60, day=7)
        at = int(datetime(2026, 10, 26, 0, 59, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
        self.assertEqual(at + 60, friction.schedule_access_lease(schedule, 8, at, 'locked')['expires_at'])
        for mode in ('unknown', 'offline'):
            self.assertEqual(0, friction.schedule_access_lease(schedule, 8, at, mode)['expires_at'])
        schedule = self.schedule(True)
        schedule['windows'].append({'id': 'gaming-later', 'day': 1, 'start': 750, 'end': 840,
                                    'categories': ['gaming']})
        deadline = int(datetime(2026, 10, 26, 12, 30, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())
        self.assertEqual({'revision': 9, 'categories': ['social'], 'expires_at': deadline},
                         friction.schedule_access_lease(schedule, 9, self.at, 'locked'))

del Fixture
