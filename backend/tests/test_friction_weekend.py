import importlib.util
import importlib.machinery
import sys
import unittest
from datetime import datetime
from pathlib import Path


MODULE_PATH = Path(__file__).resolve().parents[1] / "server" / "friction"
LOADER = importlib.machinery.SourceFileLoader("focusgate_friction", str(MODULE_PATH))
SPEC = importlib.util.spec_from_loader(LOADER.name, LOADER)
friction = importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name] = friction
SPEC.loader.exec_module(friction)


class WeekendCutoffTest(unittest.TestCase):
    def timestamp(self, year, month, day, hour=12):
        return int(datetime(year, month, day, hour, tzinfo=friction.FOCUSGATE_TIMEZONE).timestamp())

    def test_both_weekend_days_end_at_the_night_boundary(self):
        self.assertEqual(self.timestamp(2026, 9, 19, 22), friction.pass_cutoff_ts(self.timestamp(2026, 9, 19)))
        self.assertEqual(self.timestamp(2026, 9, 20, 22), friction.pass_cutoff_ts(self.timestamp(2026, 9, 20)))

    def test_weekend_never_opens_automatically(self):
        for day in (19, 20):
            for hour in range(24):
                at = self.timestamp(2026, 9, day, hour)
                with self.subTest(day=day, hour=hour):
                    policy = friction.weekend_policy(at)
                    self.assertFalse(policy["active"])
                    self.assertFalse(policy["automatic"])

    def test_manual_requests_follow_the_same_window_every_day(self):
        for day in (18, 19, 20):
            for hour, expected in (
                (5, False), (6, True), (12, True), (21, True),
                (22, False), (23, False),
            ):
                at = self.timestamp(2026, 9, day, hour)
                with self.subTest(day=day, hour=hour):
                    self.assertEqual(expected, friction.pass_request_allowed(at))

    def test_weekend_keeps_its_benefits_for_a_manual_pass(self):
        saturday = friction.weekend_policy(self.timestamp(2026, 9, 19, 12))
        monday = friction.weekend_policy(self.timestamp(2026, 9, 21, 12))
        self.assertTrue(saturday["day_active"])
        self.assertTrue(saturday["unlimited_duration"])
        self.assertTrue(saturday["unlimited_credits"])
        self.assertFalse(monday["day_active"])
        self.assertFalse(monday["unlimited_duration"])
        self.assertFalse(monday["unlimited_credits"])

    def test_sunday_after_22_is_past_cutoff(self):
        at_ts = self.timestamp(2026, 9, 20, 23)
        self.assertGreaterEqual(at_ts, friction.pass_cutoff_ts(at_ts))


if __name__ == "__main__":
    unittest.main()
