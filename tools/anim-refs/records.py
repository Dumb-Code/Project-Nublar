"""Read a snapshot of the research records and check the shared brief's format."""
import json
import math
import re
import sys
from pathlib import Path
from urllib.parse import parse_qsl, urlencode, urlsplit, urlunsplit

from inventory import ROOT, SPECIES

HERE = Path(__file__).resolve().parent
NOTES = ROOT / "research_notes/Animation clip references"
CLIPS = """guard_nest hatch yawn sneeze startled limp shake_body call sleep turn idle
jump rest_idle sit rest_down get_up scratch death roar threat_display frill eat
ground_peck rear_feed crouch_leap curious injured_flinch shake_head sniff_ground
sniff_air speak swim stalk sentry attack drink look walk run""".split()
FAMILIES = """film series documentary game minecraft mod bedrock_addon datapack
paper live_animal fan_animation craft""".split()
VERIFIED = ["frames", "file", "transcript", "page"]
REQUIRED = """id clip_types species subject family source title url start end
where_in_source view tier verified beats take avoid notes""".split()


def seconds(value):
    """Read seconds, mm:ss or h:mm:ss. Only the last component may be fractional."""
    if value is None:
        return None
    parts = str(value).strip().split(":")
    if (len(parts) > 3 or not all(re.fullmatch(r"[0-9]+", p) for p in parts[:-1])
            or not re.fullmatch(r"[0-9]+(?:\.[0-9]+)?", parts[-1])):
        raise ValueError("expected seconds, mm:ss or h:mm:ss")
    total = 0.0
    for index, part in enumerate(parts):
        number = float(part)
        if index and number >= 60:
            raise ValueError("minutes and seconds after a colon must be below 60")
        total = total * 60 + number
    if not math.isfinite(total):
        raise ValueError("timestamp too large")
    return total


def is_youtube(host):
    return host == "youtu.be" or host == "youtube.com" or host.endswith(".youtube.com")


def source_link(record):
    url = record["url"]
    parts = urlsplit(url)
    if record["start"] is None or not is_youtube(parts.hostname or ""):
        return url
    query = [(k, v) for k, v in parse_qsl(parts.query) if k not in ("t", "start", "time_continue")]
    key = "start" if parts.path.startswith("/embed/") else "t"
    query.append((key, str(int(seconds(record["start"])))))
    fragment = "" if parts.fragment.startswith("t=") else parts.fragment
    return urlunsplit(parts._replace(query=urlencode(query), fragment=fragment))


def valid_clip(value):
    return isinstance(value, str) and (value in CLIPS or
        bool(re.fullmatch(r"proposal:[a-z0-9]+(?:[_-][a-z0-9]+)*", value)))


def is_number(value):
    return type(value) in (int, float) and 0 <= value < math.inf


def http_parts(url):
    if not isinstance(url, str) or re.search(r"[\s\x00-\x1f]", url):
        raise ValueError("invalid URL")
    parts = urlsplit(url)
    if parts.scheme not in ("http", "https") or not parts.hostname:
        raise ValueError("invalid URL")
    return parts


def validate(record):
    if not isinstance(record, dict):
        return ["expected a JSON object"]
    faults = ["missing " + k for k in REQUIRED if k not in record]
    get = record.get
    for key in ("id", "subject", "source", "title", "url", "where_in_source", "view",
                "take", "avoid", "notes"):
        if key in record and not isinstance(get(key), str):
            faults.append(key + " must be text")
    for key in ("subject", "source", "title", "take"):
        if isinstance(get(key), str) and not get(key).strip():
            faults.append(key + " is empty")
    if isinstance(get("id"), str) and not re.fullmatch(r"(?:[a-z0-9]+-){4,}[0-9]{2}", get("id")):
        faults.append("id must follow workstream-source-subject-clip-nn")
    for key, choices in (("family", FAMILIES), ("verified", VERIFIED), ("tier", ["A", "B", "C"])):
        if key in record and get(key) not in choices:
            faults.append("unknown " + key)
    clips, species = get("clip_types"), get("species")
    if not isinstance(clips, list) or not clips or not all(valid_clip(c) for c in clips):
        faults.append("invalid clip_types")
    if (not isinstance(species, list) or not species or
            (species != ["all"] and any(s not in SPECIES for s in species))):
        faults.append("invalid species")
    times = {}
    for key in ("start", "end"):
        try:
            times[key] = seconds(get(key))
        except ValueError as exc:
            faults.append(f"{key}: {exc}")
    if all(times.get(k) is not None for k in ("start", "end")) and times["end"] <= times["start"]:
        faults.append("end must follow start")

    url = get("url")
    video_url = False
    try:
        parts = http_parts(url)
        host = parts.hostname
        video_url = (is_youtube(host) or host in ("vimeo.com", "player.vimeo.com", "www.vimeo.com")
                     or parts.path.lower().endswith((".mp4", ".mov", ".webm", ".mkv")))
    except ValueError:
        faults.append("url must be an absolute HTTP(S) URL")
    file_ref = get("verified") == "file"
    video = video_url or get("verified") in ("frames", "transcript") or get("start") is not None
    tier_a_video = get("tier") == "A" and video and not file_ref
    if tier_a_video and get("start") is None:
        faults.append("tier A video needs a start time")
    beats = get("beats")
    if not isinstance(beats, list) or ((tier_a_video or file_ref) and not beats):
        faults.append("beats must be a list with entries for tier A videos and files")
    else:
        for i, beat in enumerate(beats, 1):
            if (not isinstance(beat, dict) or not is_number(beat.get("t"))
                    or not isinstance(beat.get("what"), str) or not beat["what"].strip()):
                faults.append(f"beat {i} needs nonnegative seconds and a motion description")
    if get("timing_checked"):
        # A re-timed video record: beats count from action_start, a time in the source video.
        try:
            zero = seconds(get("action_start"))
            first, last = seconds(get("start")), seconds(get("end"))
            if zero is None or first is None or last is None or not first <= zero <= last:
                faults.append("timing_checked needs action_start between start and end")
            elif isinstance(beats, list):
                for i, beat in enumerate(beats, 1):
                    if isinstance(beat, dict) and is_number(beat.get("t")) and zero + beat["t"] > last + 0.5:
                        faults.append(f"beat {i} falls after end")
        except (TypeError, ValueError):
            faults.append("timing_checked needs a readable action_start")
    if file_ref:
        if not isinstance(get("clip_name"), str) or not get("clip_name").strip():
            faults.append("file needs clip_name")
        if not is_number(get("length_s")):
            faults.append("file needs nonnegative length_s")
    return faults


def json_lines(directory=None):
    """Snapshot each file so that a mid-read append cannot split a record in two."""
    for path in sorted((directory or HERE / "refs").glob("*.jsonl")):
        for line_no, line in enumerate(path.read_bytes().splitlines(keepends=True), 1):
            if not line.strip():
                continue
            where = f"{path.name}:{line_no}"
            try:
                record = json.loads(line.decode("utf-8-sig"))
            except (UnicodeError, ValueError) as exc:
                if line.endswith((b"\n", b"\r")):
                    yield where, None, str(exc)
                continue
            yield where, record, None


def read_records(directory=None, urls=None):
    """Keep valid records. Collect checkable URLs even when other fields are invalid."""
    records, faults, seen = [], [], set()
    for where, record, error in json_lines(directory):
        if error:
            faults.append(f"{where}: {error}")
            continue
        errors = validate(record)
        if urls is not None and isinstance(record, dict):
            try:
                http_parts(record.get("url"))
            except ValueError:
                pass
            else:
                urls.add(record["url"])
        rid = record.get("id") if isinstance(record, dict) else None
        if isinstance(rid, str):
            if rid in seen:
                errors.append("duplicate id " + rid)
            seen.add(rid)
        faults.extend(f"{where}: {error}" for error in errors)
        if not errors:
            records.append(record)
    return records, faults


def load_records():
    records, faults = read_records()
    for fault in faults:
        print(fault, file=sys.stderr)
    return records
