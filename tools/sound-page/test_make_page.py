"""Tests of the listening page: python -m unittest, in this folder."""
import tempfile
import unittest
from pathlib import Path

import make_page

LIST = """# Candidates

## The arm <swings> out
- Group: Incubator
- Event: block.incubator.arm_swing
- Today: mod/arm.ogg
- Room: 1.75
- Loop: no
- Note: In 1.75 s.

| File | Sounds like | Length | Source |
| --- | --- | --- | --- |
| swing_1.ogg | Electric motor | 1.50 s | Freesound 804931 |
| swing_2.ogg | Rollers | 1.5 s | asset repo |

## The printer prints
- Group: Egg Printer
- Event: block.egg_printer.print
- Today: none
- Loop: yes

| File | Sounds like | Length | Source |
| --- | --- | --- | --- |
| print_a.ogg | Longer | 1.50 s | Sound Files |
"""


class MakePageTest(unittest.TestCase):
    def setUp(self):
        holder = tempfile.TemporaryDirectory()
        self.addCleanup(holder.cleanup)
        self.folder = Path(holder.name)
        (self.folder / "mod").mkdir()
        for name in ("mod/arm.ogg", "swing_1.ogg", "swing_2.ogg", "print_a.ogg"):
            (self.folder / name).write_bytes(name.encode())
        self.write(LIST)

    def write(self, text):
        (self.folder / "candidates.md").write_text(text, encoding="utf-8")

    def read(self, length=1.5):
        return make_page.read(self.folder, self.folder, lambda path: length)

    def test_reads_each_row_with_its_candidates(self):
        swing, prints = self.read()
        self.assertEqual(("The arm <swings> out", 1.75, False), (swing["title"], swing["room"], swing["loop"]))
        self.assertEqual(["swing_1.ogg", "swing_2.ogg"], [c["path"].name for c in swing["candidates"]])
        self.assertEqual((None, None, True), (prints["today"], prints["room"], prints["loop"]))

    def test_a_row_with_no_file_stops_the_page(self):
        for name in ("swing_2.ogg", "mod/arm.ogg"):
            with self.subTest(name):
                path = self.folder / name
                path.unlink()
                with self.assertRaises(FileNotFoundError):
                    self.read()
                path.write_bytes(b"x")

    def test_a_wrong_length_stops_the_page(self):
        with self.assertRaisesRegex(ValueError, "the list says"):
            self.read(1.6)

    def test_a_sound_longer_than_its_room_stops_the_page(self):
        self.write(LIST.replace("Room: 1.75", "Room: 1.4"))
        with self.assertRaisesRegex(ValueError, "the room is"):
            self.read()

    def test_a_bad_list_stops_the_page(self):
        for old, new in (("- Loop: no\n", ""), ("- Loop: no", "- Loop: maybe"), ("- Room", "- Rom"),
                         ("| Source |\n", "| From |\n"), (LIST, "# Candidates\n")):
            with self.subTest(old), self.assertRaises(ValueError):
                self.write(LIST.replace(old, new, 1))
                self.read()

    def test_the_page_holds_every_sound_and_needs_no_network(self):
        text = make_page.page(self.read())
        for key in ("1-today", "1-1", "1-2", "2-1"):
            self.assertIn(f'"{key}": "', text)
        self.assertNotIn('"2-today"', text)
        for outside in ("http:", "https:", "src=", "href=", "fetch("):
            self.assertNotIn(outside, text)

    def test_only_a_loop_gets_the_three_repeats_and_the_minute(self):
        swing, prints = make_page.page(self.read()).split("<section")[1:3]
        self.assertNotIn("60 s", swing)
        self.assertIn('data-mode="three"', prints)
        self.assertIn('data-mode="minute"', prints)

    def test_each_row_has_one_pick_and_can_keep_today(self):
        for number, row in enumerate(make_page.page(self.read()).split("<section")[1:], 1):
            self.assertEqual(1, row.count(f'name="row{number}" value="today"'))
        self.assertIn("The arm &lt;swings&gt; out", row_text := make_page.page(self.read()))
        self.assertNotIn("<swings>", row_text)


if __name__ == "__main__":
    unittest.main()
