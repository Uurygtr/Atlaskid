import sqlite3
import time
import pytest
from parent_console.reward_engine import RewardEngine
from parent_console.safety_center import safety_snapshot

def test_safety_status_is_truthful_for_missing_and_stale_reports():
    empty=safety_snapshot({},1000)
    assert empty["connection"]=="Çevrimdışı" and empty["owner"]=="Bilinmiyor"
    assert empty["battery"]=="Cihazdan bildirilmedi" and empty["location"]=="Henüz kullanılamıyor"
    stale=safety_snapshot({"last_seen":900,"remaining_ms":0,"capabilities":{"device_owner":"available","managed_enabled":False}},1000,"en")
    assert stale["connection"]=="Offline" and stale["stale"]
    assert stale["remaining"]=="0.0 min" and stale["owner"]=="Yes" and stale["managed"]=="No"
    assert safety_snapshot({"last_seen":999},1000)["connection"]=="Çevrimiçi"
    assert safety_snapshot({"last_seen":1001},1000)["connection"]=="Çevrimdışı"

def test_parent_cannot_approve_multiple_pending_attempts_past_daily_limit(tmp_path):
    e=RewardEngine(tmp_path/"rewards.db")
    task=e.configure("device",{"id":"reading_limit","title":"Kitap oku","category":"okuma","minutes":5,"maxRewardsPerDay":1})
    first=e.begin("device","boot1","child",task["id"])
    e.submit("device","boot1",first["attemptId"],{"declaration":"ok"})
    second=e.begin("device","boot2","child",task["id"])
    e.submit("device","boot2",second["attemptId"],{"declaration":"ok"})
    e.decide("device",first["attemptId"],True)
    with pytest.raises(ValueError,match="sınırına"):e.decide("device",second["attemptId"],True)
    assert e.progress("device")=={"completed":1,"minutes_earned":5}
    assert e.pending("device")[0]["id"]==second["attemptId"]
    e.decide("device",second["attemptId"],False);e.db.close()

def test_reward_limit_counts_issue_date_for_old_pending_attempt(tmp_path):
    e=RewardEngine(tmp_path/"rewards.db");attempt=e.begin("device","boot","child","reading")
    e.submit("device","boot",attempt["attemptId"],{"declaration":"ok"})
    with e.db:e.db.execute("UPDATE attempts SET created=? WHERE id=?",(time.time()-86400,attempt["attemptId"]))
    e.decide("device",attempt["attemptId"],True)
    with pytest.raises(ValueError,match="sınırına"):e.begin("device","boot","child","reading")
    e.db.close()

def test_legacy_reward_database_migrates_without_losing_data(tmp_path):
    path=tmp_path/"legacy.db";db=sqlite3.connect(path)
    db.execute("CREATE TABLE rewards(id TEXT PRIMARY KEY, attempt TEXT UNIQUE NOT NULL, device TEXT NOT NULL, minutes INTEGER NOT NULL, delivered INTEGER NOT NULL DEFAULT 0)")
    db.execute("INSERT INTO rewards VALUES('r','a','device',3,0)");db.commit();db.close()
    engine=RewardEngine(path)
    assert engine.progress("device")=={"completed":1,"minutes_earned":3}
    assert "issued" in {r[1] for r in engine.db.execute("PRAGMA table_info(rewards)")}
    engine.db.close()
