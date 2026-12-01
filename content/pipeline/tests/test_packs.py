import json
import sqlite3
import zipfile

from learnjapanese_content import packs


def bundle(tmp_path, words=700):
    content = tmp_path / "content"
    (content / "audio").mkdir(parents=True)
    db = sqlite3.connect(content / "content.db")
    db.executescript("""
        CREATE TABLE word (id TEXT PRIMARY KEY, rank INTEGER);
        CREATE TABLE sentence (id TEXT PRIMARY KEY, slot INTEGER, audio TEXT, audio_slow TEXT);
        CREATE TABLE token (sentence_id TEXT, position INTEGER, word_id TEXT, entry_id TEXT);
        CREATE TABLE entry (id TEXT PRIMARY KEY, audio TEXT);
        CREATE TABLE episode (id TEXT PRIMARY KEY, position INTEGER);
        CREATE TABLE episode_line (episode_id TEXT, position INTEGER, audio TEXT);
        CREATE TABLE episode_token (episode_id TEXT, line INTEGER, position INTEGER, word_id TEXT, entry_id TEXT);
    """)
    for i in range(words):
        db.execute("INSERT INTO word VALUES (?, ?)", (f"w{i}", i))
        db.execute("INSERT INTO sentence VALUES (?, ?, ?, ?)", (f"s{i}", i, f"s{i}.opus", f"s{i}-slow.opus"))
        db.execute("INSERT INTO token VALUES (?, 0, ?, ?)", (f"s{i}", f"w{i}", f"e{i}"))
        db.execute("INSERT INTO entry VALUES (?, ?)", (f"e{i}", f"e{i}.opus"))
    db.execute("INSERT INTO entry VALUES ('unused', 'unused.opus')")
    db.execute("INSERT INTO episode VALUES ('ep01', 1), ('ep02', 2)")
    db.execute("INSERT INTO episode_line VALUES ('ep01', 0, 'ep01-00.opus'), ('ep02', 0, 'ep02-00.opus')")
    db.execute("INSERT INTO episode_token VALUES ('ep01', 0, 0, 'w10', 'e10'), ('ep02', 0, 0, 'w650', 'e650')")
    db.commit()
    db.close()
    for name in packs.assign(sqlite3.connect(content / "content.db")):
        (content / "audio" / name).write_bytes(name.encode())
    return content


def test_the_first_words_stay_in_the_apk_and_the_rest_goes_into_packs_by_path_position(tmp_path):
    content = bundle(tmp_path)

    manifest = packs.split(content, tmp_path / "zips")

    kept = {p.name for p in (content / "audio").iterdir()}
    assert {"s0.opus", "s299-slow.opus", "e299.opus", "ep01-00.opus"} <= kept
    assert "s300.opus" not in kept
    files = [set(p["files"]) for p in manifest["packs"]]
    assert files[0] >= {"s300.opus", "s599-slow.opus", "e300.opus"}
    assert files[1] >= {"s600.opus", "ep02-00.opus", "unused.opus"}
    assert json.loads((content / "audio-packs.json").read_text())["release"] == "audio-packs"
    for p in manifest["packs"]:
        with zipfile.ZipFile(tmp_path / "zips" / p["name"]) as z:
            assert sorted(z.namelist()) == p["files"]


def test_unchanged_audio_gives_the_same_pack_names(tmp_path):
    first = packs.split(bundle(tmp_path / "a"), tmp_path / "a" / "zips")
    second = packs.split(bundle(tmp_path / "b"), tmp_path / "b" / "zips")

    assert [p["name"] for p in first["packs"]] == [p["name"] for p in second["packs"]]
    assert [p["sha256"] for p in first["packs"]] == [p["sha256"] for p in second["packs"]]
