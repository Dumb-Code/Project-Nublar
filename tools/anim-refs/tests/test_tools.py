import io
import json
from contextlib import contextmanager, redirect_stdout
from pathlib import Path
import sys
import unittest
from unittest.mock import patch
from urllib.error import HTTPError
from uuid import uuid4

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))

from build_library import build
from clip_stats import measure, rig
from lookup import coverage, ranked
from records import CLIPS, NOTES, read_records, seconds, source_link, validate
from refs_check import check_urls, probe


@contextmanager
def scratch():
    # Inherit the checkout permissions on Windows, including the sandbox account.
    directory = HERE / ("scratch-" + uuid4().hex)
    directory.mkdir()
    try:
        yield directory
    finally:
        for file in directory.iterdir():
            file.unlink()
        directory.rmdir()


def record(**changes):
    base = dict(id="films-jp1-rex-roar-01", clip_types=["roar"], species=["Tyrannosaurus"],
                subject="T. rex", family="film", source="Test film", title="Test scene",
                url="https://youtu.be/example", start="1:12", end="1:20",
                where_in_source="Courtyard scene", view="side", tier="A", verified="frames",
                beats=[{"t": 0, "what": "Head rises"}], take="Follow the head", avoid="", notes="")
    return base | changes


class RecordsTest(unittest.TestCase):
    def test_brief_ids(self):
        import re
        section = NOTES.joinpath("00_brief.md").read_text(encoding="utf-8").split("## Clip types")[1]
        ids = re.findall(r"`([a-z_]+)`", section.split("Any other behaviour:")[0])
        self.assertEqual(ids, CLIPS)

    def test_good_records(self):
        for r in [record(), record(clip_types=["proposal:wing_fold"], species=["all"]),
                  record(tier="B", start=None, end=None, beats=[]),
                  record(url="https://example.org/paper", verified="page", start=None, end=None, beats=[]),
                  record(verified="file", start=None, end=None, clip_name="misc.roar", length_s=3)]:
            with self.subTest(record=r):
                self.assertEqual(validate(r), [])

    def test_bad_records(self):
        for changes in [dict(id="INVALID"), dict(family="movie"), dict(tier="AA"), dict(verified="clip"),
                        dict(clip_types=["hatching"]), dict(clip_types=["proposal:../escape"]),
                        dict(species=["Rex"]), dict(species=["all", "Gallimimus"]), dict(species=[]),
                        dict(url="file:///a"), dict(url="http://["), dict(start="1:93"),
                        dict(end="0:09"), dict(start=None), dict(beats=[]), dict(beats=[{}]),
                        dict(beats=[{"t": -1, "what": "turn"}]), dict(verified="file", beats=[]),
                        dict(verified="page", url="https://example.org/clip.mp4", start=None),
                        dict(verified="file", clip_name="idle", length_s=True)]:
            with self.subTest(changes=changes):
                self.assertTrue(validate(record(**changes)))
        for key in record():
            r = record()
            del r[key]
            self.assertIn("missing " + key, validate(r))

    def test_time(self):
        for raw, expected in [(None, None), (0, 0), ("1.25", 1.25), ("72:30", 4350),
                              ("1:02:03.5", 3723.5)]:
            self.assertEqual(seconds(raw), expected)
        for raw in [True, -1, "1:60", "1:61:01", "nan", "inf", "1.2:03", "1:2:3:4", ""]:
            with self.subTest(raw=raw), self.assertRaises(ValueError):
                seconds(raw)

    def test_concurrent_tail_and_fault_locations(self):
        with scratch() as path:
            data = json.dumps(record()).encode()
            (path / "a.jsonl").write_bytes(data + b'\n{broken}\n{"subject":"\xf0\x9f')
            invalid = record(tier="X", url="https://example.org/other")
            (path / "b.jsonl").write_bytes(json.dumps(invalid).encode() + b"\n" + data)
            urls = set()
            records, faults = read_records(path, urls)
            self.assertEqual(records, [record()])
            self.assertEqual(urls, {record()["url"], invalid["url"]})
            self.assertTrue(any("a.jsonl:2" in e for e in faults))
            self.assertFalse(any("a.jsonl:3" in e for e in faults))
            self.assertTrue(any("b.jsonl:2: duplicate" in e for e in faults))

    def test_ranking(self):
        exact = record(id="zzz")
        standin = record(id="bbb", subject="Ostrich")
        general = record(id="ccc", species=["all"])
        file = record(verified="file")
        transcript = record(verified="transcript")
        page = record(verified="page")
        lower = record(tier="B")
        matches = [exact, standin, general, file, transcript, page, lower]
        records = [record(species=["Gallimimus"]), record(clip_types=["idle"]), *reversed(matches)]
        self.assertEqual(ranked(records, "Tyrannosaurus", "roar"), matches)
        self.assertEqual(ranked(records, "Tyrannosaurus", "roar", "B"), [lower])

    def test_coverage_and_library(self):
        rows = [dict(species=s, table="Animations", asset=s + " action", clip_type="roar")
                for s in ["Tyrannosaurus", "Velociraptor"]]
        refs = [record(title="<Motion>", clip_types=["roar", "proposal:wing_fold"]),
                record(id="general", species=["all"], tier="B"), record(tier="C")]
        grid = coverage(refs, rows, True)
        self.assertIn("| roar | 2 | 1 | 1 | 1 | 1 | 1 |", grid)
        self.assertIn("(1)", grid)
        self.assertIn("Velociraptor action", grid)
        self.assertNotIn("Tyrannosaurus action", grid)
        with scratch() as directory, redirect_stdout(io.StringIO()):
            build(refs, rows, directory)
            page = (directory / "index.html").read_text(encoding="utf-8")
            self.assertIn("&lt;Motion&gt;", page)
            self.assertIn("https://youtu.be/example?t=72", page)
            self.assertIn('data-species="all"', page)
            self.assertIn("prefers-color-scheme", page)
            for key in ("species", "clip", "tier", "family"):
                self.assertIn(f'<select id="{key}">', page)
            md = (directory / "proposal-wing_fold.md").read_text(encoding="utf-8")
            self.assertIn("| 0 | Head rises |", md)
            self.assertIn("1:12 – 1:20", md)

    def test_url_time(self):
        url = "https://www.youtube.com/watch?v=test&t=4#t=22"
        self.assertEqual(source_link(record(url=url)), "https://www.youtube.com/watch?v=test&t=72")
        self.assertEqual(source_link(record(url=url, start=None)), url)

    def test_url_checks_and_cache(self):
        url = "https://example.org/video"
        denied = HTTPError(url, 405, "HEAD refused", {}, None)
        with patch("refs_check.urlopen", side_effect=[denied, io.BytesIO(b"")]) as request:
            self.assertEqual(probe(url), "")
            self.assertEqual([c.args[0].method for c in request.call_args_list], ["HEAD", "GET"])
        with patch("refs_check.subprocess.run") as run:
            run.return_value.returncode = 0
            self.assertEqual(probe(record()["url"]), "")
            self.assertIn("--simulate", run.call_args.args[0])
        with scratch() as directory, patch("refs_check.probe", return_value="404") as check:
            path = directory / "status.json"
            self.assertEqual(check_urls({url}, path), {url: "404"})
            self.assertEqual(check_urls({url}, path), {url: "404"})
            check.assert_called_once_with(url)


class ClipStatsTest(unittest.TestCase):
    def test_key_forms(self):
        channels = {
            "neck1": {"rotation": {"0.2": [1, -8, 2], "0.5": {"vector": [3, "query.t", 1]},
                                   "1.2": {"pre": {"vector": [-12, 0, 0]}, "post": [4, 1, "x"],
                                           "lerp_mode": "catmullrom"}}},
            "head": {"rotation": {"vector": [0, -2, 1]}, "position": [20, 0, 0]},
            "tail1": {"rotation": "query.t"}, "empty": {}}
        c = measure({"animation_length": 2, "bones": channels}, {"neck1": "neck", "head": "head",
                                                                 "tail1": "tail"})
        self.assertEqual(c["bones_keyed"], ["neck1", "head", "tail1"])
        self.assertEqual((c["keys"], c["keys_per_second"]), (6, 3))
        self.assertEqual((c["first_key_s"], c["last_key_s"]), (0, 1.2))
        self.assertEqual(c["skipped_strings"], 3)
        self.assertEqual(c["peak_rotation_deg"], {"body/hips": None, "neck": 12, "head": 2,
                                                  "jaw": None, "tail": None})
        c = measure({"bones": channels}, {})
        self.assertTrue(c["length_from_last_key"])
        self.assertEqual(c["length_s"], 1.2)
        self.assertIsNone(measure({}, {})["keys_per_second"])

    def test_rig(self):
        bones = [dict(name="hips"), dict(name="neck1", parent="hips"),
                 dict(name="head", parent="neck1"), dict(name="jawLower1", parent="head"),
                 dict(name="neckFlap1", parent="neck1"), dict(name="tail1", parent="hips")]
        tree, groups = rig(bones, 1)
        self.assertEqual(tree, ["hips", "  neck1", "  tail1"])
        self.assertEqual(groups["jawLower1"], "jaw")
        self.assertNotIn("neckFlap1", groups)


if __name__ == "__main__":
    unittest.main()
