import sqlite3

from learnjapanese_content.build import reusable, voice_index, with_voices
from learnjapanese_content.bundle import BundleSentence
from learnjapanese_content.voicevox import LEGACY_VOICES, VOICES


def sentence(sid: str) -> BundleSentence:
    return BundleSentence(id=sid, slot=0, japanese="水です", translation_en="x", translation_es="x", tokens=[],
                          audio=f"{sid}.opus", audio_slow=f"{sid}.slow.opus")


def test_every_sentence_names_its_voice_and_the_course_uses_them_all():
    voiced = with_voices([sentence(f"w{n}-1") for n in range(200)])
    names = [name for name, _ in VOICES]
    assert all(s.voice in names for s in voiced)
    assert {s.voice for s in voiced} == set(names)


def test_a_bundle_made_before_voices_were_named_reports_the_legacy_voice(tmp_path):
    db = sqlite3.connect(tmp_path / "content.db")
    db.execute("CREATE TABLE sentence (id TEXT, japanese TEXT)")
    db.execute("INSERT INTO sentence VALUES ('w1-1', '水です')")
    db.commit()
    db.close()

    sentences, _ = reusable(tmp_path)
    assert sentences["w1-1"] == ("水です", LEGACY_VOICES[voice_index("w1-1", len(LEGACY_VOICES))][0])
