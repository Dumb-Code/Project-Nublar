"""Tests of the performance gate: python -m unittest, in this folder."""
import unittest

import perf_gate

LOG = """
[Test thread/INFO] Performance: settings of the regular world, FANCY: window 2560 x 1440, GUI scale 4; 12 processors; V-Sync off; render distance 16, simulation distance 12
[Test thread/INFO] Performance: 100 Gallimimus that walk about: 900 frames; ms as median / 95 % / 99 % / longest: frame 6.900 / 9.000 / 12.500 / 40.000 (142.3 fps), slowest 1 % mean 21.750, with no wait of 1.0 / 1.0 / 1.0 / 1.0; 98 of 100 walked; 600 server ticks; ms as median / 95 % / 99 % / longest: tick 11.0 / 16.0 / 20.0 / 35.0, 0 over 50 ms; at the pace of the game 20.0 ticks in a second, longest wait of an action 1.0 / 1.0 / 1.0 / 1.0
[Test thread/INFO] Performance: 36 on a journey: 900 frames; ms as median / 95 % / 99 % / longest: frame 1.600 / 2.100 / 3.000 / 5.500 (620.0 fps); 600 server ticks of 3.7 / 4.8 / 6.9 ms (median / 95 % / longest), 0 over 50 ms
"""


def record(**changes):
    return {"commit": "x", "tests": list(perf_gate.TESTS), "stages": perf_gate.stages_of(LOG), **changes}


def slow(name="8 vehicles drive by day", **changes):
    return {"name": name, "settings": "", "fps": 63.0, "slowest_1_percent_ms": 20.0, **changes}


class PerfGateTest(unittest.TestCase):
    def test_the_walk_scene_is_required_even_if_the_old_herd_scene_ran(self):
        tests = ["CrowdFlatWorldClientGameTest", "CrowdRegularWorldClientGameTest",
                 "VehiclePerformanceClientGameTest"]
        self.assertTrue(perf_gate.problems(record(tests=tests + ["HerdTravelCostClientGameTest"]), [])[0])
        self.assertEqual(([], []), perf_gate.problems(record(tests=tests + ["WalkCostClientGameTest"]), []))

    def test_reads_both_forms_of_the_server_ticks(self):
        crowd, herd = perf_gate.stages_of(LOG)
        self.assertEqual((142.3, 12.5, 20.0), (crowd["fps"], crowd["slowest_1_percent_ms"], crowd["ticks_in_a_second"]))
        self.assertEqual({"median": 11.0, "95_percent": 16.0, "longest": 35.0}, crowd["tick_ms"])
        self.assertIn("2560 x 1440, 16 chunks", crowd["settings"])
        self.assertEqual(21.75, crowd["slowest_1_percent_mean_ms"])
        self.assertNotIn("slowest_1_percent_mean_ms", herd)
        self.assertEqual({"median": 3.7, "95_percent": 4.8, "longest": 6.9}, herd["tick_ms"])

    def test_a_good_round_passes(self):
        self.assertEqual(([], []), perf_gate.problems(record(), []))

    def test_each_miss_stops_the_build(self):
        lag = slow(fps=150.0, ticks_in_a_second=15.0, tick_ms={"95_percent": 66.0})
        for changes in ({"stages": [slow()]}, {"stages": [lag]}, {"stages": []}, {"tests": ["CrowdFlatWorldClientGameTest"]}):
            self.assertTrue(perf_gate.problems(record(**changes), [])[0], changes)

    def test_a_change_after_the_round_stops_the_build(self):
        self.assertTrue(perf_gate.problems(record(), ["common/src/main/java/A.java"])[0])

    def test_the_stress_crowd_and_a_miss_that_the_lead_took_are_only_noted(self):
        stress = slow("140 Gallimimus that walk about")
        accepted = [{"stage": "8 vehicles drive by day", "lead": "fine for now, 2026-12-25"}]
        stops, notes = perf_gate.problems(record(stages=[stress, slow()], accepted=accepted), [])
        self.assertEqual(([], 2), (stops, len(notes)))

    def test_an_entry_with_no_word_of_the_lead_does_not_count(self):
        accepted = [{"stage": "8 vehicles drive by day", "lead": ""}]
        self.assertTrue(perf_gate.problems(record(stages=[slow()], accepted=accepted), [])[0])


if __name__ == "__main__":
    unittest.main()
