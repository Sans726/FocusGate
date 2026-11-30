#!/usr/bin/env python3
"""Regression checks for the FocusGate 1.2 server-side pass economy.

Loads the versioned engine and uses temporary SQLite fixtures.
An alternate local copy can be supplied with FOCUSGATE_FRICTION_PATH.
"""

import importlib.machinery
import importlib.util
import os
import sqlite3
import tempfile
import unittest
from pathlib import Path
from unittest import mock
from datetime import datetime
from zoneinfo import ZoneInfo


def load_friction():
    path = os.environ.get("FOCUSGATE_FRICTION_PATH", str(Path(__file__).resolve().parents[1] / "backend/server/friction"))
    loader = importlib.machinery.SourceFileLoader("focusgate_friction", path)
    spec = importlib.util.spec_from_loader("focusgate_friction", loader)
    module = importlib.util.module_from_spec(spec)
    loader.exec_module(module)
    return module


class PassPolicyTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.friction = load_friction()

    def setUp(self):
        self.database = tempfile.NamedTemporaryFile()
        connection = sqlite3.connect(self.database.name)
        connection.execute(
            """CREATE TABLE events(
                id INTEGER PRIMARY KEY,
                ts INTEGER,
                event TEXT,
                mode TEXT,
                categories TEXT,
                duration_minutes INTEGER,
                reason TEXT,
                details TEXT
            )"""
        )
        connection.execute("CREATE TABLE state(key TEXT PRIMARY KEY, value TEXT)")
        connection.commit()
        connection.close()
        self.env = {"STATE_DB": self.database.name}

    def tearDown(self):
        self.database.close()

    def timestamp(self, weekday_date, hour, minute=0):
        return int(datetime(*weekday_date, hour, minute, tzinfo=ZoneInfo("America/Mexico_City")).timestamp())

    def test_weekday_unlock_ladder_and_night_boundaries(self):
        friday = (2026, 8, 14)
        checks = [
            (5, 59, 0),
            (6, 0, 15),
            (8, 0, 30),
            (10, 0, 60),
            (14, 0, 120),
            (17, 29, 120),
            (17, 30, 180),
            (21, 59, 180),
            (22, 0, 0),
            (22, 29, 0),
            (22, 30, 0),
        ]
        for hour, minute, expected in checks:
            with self.subTest(hour=hour, minute=minute):
                actual = self.friction.earned_max_duration_minutes(
                    self.env,
                    self.timestamp(friday, hour, minute),
                )
                self.assertEqual(expected, actual)

    def test_intact_previous_day_grants_one_non_stacking_reserve_key(self):
        budget = self.friction.pass_budget(self.env, self.timestamp((2026, 8, 14), 12))
        self.assertEqual(2, budget["credits_total"])
        self.assertEqual(2, budget["credits_remaining"])
        self.assertTrue(budget["rollover_credit"])

    def test_weekend_benefits_require_an_available_manual_pass(self):
        budget = self.friction.pass_budget(self.env, self.timestamp((2026, 8, 15), 12))
        self.assertTrue(budget["unlimited"])
        self.assertIsNone(budget["credits_total"])
        self.assertEqual(960, budget["earned_max_minutes"])
        self.assertEqual(595, budget["normal_max_minutes"])
        self.assertTrue(budget["until_cutoff_allowed"])
        self.assertTrue(budget["available"])
        self.assertEqual("", budget["unavailable_reason"])
        self.assertEqual("weekend_end", budget["cutoff_kind"])

    def test_weekend_long_budget_shrinks_to_night_and_never_opens_at_night(self):
        for day in (15, 16):
            for hour, minute, maximum, available in (
                (5, 59, 0, False), (6, 0, 955, True), (12, 0, 595, True),
                (21, 50, 5, True), (21, 59, 0, False), (22, 0, 0, False),
                (23, 30, 0, False),
            ):
                with self.subTest(day=day, hour=hour, minute=minute):
                    at = self.timestamp((2026, 8, day), hour, minute)
                    budget = self.friction.pass_budget(self.env, at)
                    self.assertEqual(maximum, budget["normal_max_minutes"])
                    self.assertEqual(available, budget["available"])
                    self.assertEqual(self.timestamp((2026, 8, day), 22), budget["cutoff_at"])

    def test_duration_validation_rejects_over_budget_and_non_five_minute_steps(self):
        policy = self.friction.pass_policy(self.env, self.timestamp((2026, 8, 14), 12))
        with self.assertRaisesRegex(ValueError, "duration_above_budget"):
            self.friction.normalize_requested_duration(self.env, policy, 65, False)
        with self.assertRaisesRegex(ValueError, "invalid_duration_step"):
            self.friction.normalize_requested_duration(self.env, policy, 17, False)

    def test_dev_mode_bypasses_only_the_night_seal(self):
        self.env.update({
            "FOCUSGATE_DEV_MODE": "1",
            "FOCUSGATE_DEV_DURATION_MINUTES": "10",
        })
        late = self.timestamp((2026, 8, 14), 23, 30)
        policy = self.friction.pass_policy(self.env, late)

        self.assertFalse(policy["after_cutoff"])
        self.assertEqual("dev_window", policy["cutoff_kind"])
        self.assertTrue(policy["weekend"]["night_seal_suspended"])
        self.assertEqual(10, policy["budget"]["earned_max_minutes"])
        self.assertGreater(policy["cutoff_ts"], late)
        self.assertEqual(0, policy["budget"]["request_allowed_until"])
        self.assertTrue(policy["budget"]["available"])

    def test_cutoff_caps_a_valid_earned_duration_but_never_grants_unearned_minutes(self):
        at_ts = self.timestamp((2026, 8, 14), 21, 59)
        policy = self.friction.pass_policy(self.env, at_ts)
        self.assertEqual(25, policy["budget"]["normal_max_minutes"])
        duration, mode = self.friction.normalize_requested_duration(self.env, policy, 180, False)
        self.assertEqual((25, "capped_by_cutoff"), (duration, mode))
        with self.assertRaisesRegex(ValueError, "duration_above_budget"):
            self.friction.normalize_requested_duration(self.env, policy, 185, False)

    def test_exact_opener_is_detached_and_targets_requested_deadline(self):
        with mock.patch.object(self.friction.subprocess, "Popen") as popen:
            self.friction.schedule_pending_open(1_800_000_109)

        args, kwargs = popen.call_args
        self.assertEqual("open-at", args[0][2])
        self.assertEqual("1800000109", args[0][3])
        self.assertTrue(kwargs["start_new_session"])
        self.assertTrue(kwargs["close_fds"])

    def test_exact_opener_waits_only_until_deadline_then_expires(self):
        with (
            mock.patch.object(self.friction, "now_ts", return_value=100),
            mock.patch.object(self.friction.time, "sleep") as sleep,
            mock.patch.object(self.friction, "expire", return_value=0) as expire_pass,
        ):
            result = self.friction.open_at(109)

        sleep.assert_called_once_with(9)
        expire_pass.assert_called_once_with()
        self.assertEqual(0, result)


if __name__ == "__main__":
    unittest.main(verbosity=2)
