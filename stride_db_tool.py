#!/usr/bin/env python3
# Seed or inspect the Stride database on a phone over adb
# Needs a debuggable build of the app and python 3 plus adb on the path
#   python stride_db_tool.py seed      adds sample activities
#   python stride_db_tool.py dump      shows the last activities and checks their data
#   python stride_db_tool.py reset     removes the sample activities again

import math
import os
import sqlite3
import subprocess
import sys
import tempfile
import time
from datetime import datetime

PKG = "com.stride.app"
DB = "databases/stride.db"
SAMPLE_TITLE = "Sample "
START_LAT = 26.6610
START_LON = 87.2790


def adb(*args, data=None):
    result = subprocess.run(["adb", *args], input=data, capture_output=True)
    if result.returncode != 0:
        sys.exit("adb failed: " + result.stderr.decode(errors="ignore"))
    return result.stdout


def run_as_cat(path):
    return adb("exec-out", "run-as", PKG, "cat", path)


def pull(workdir):
    adb("shell", "am", "force-stop", PKG)
    local = os.path.join(workdir, "stride.db")
    with open(local, "wb") as f:
        f.write(run_as_cat(DB))
    # The log file holds recent writes so it is merged in below
    for suffix in ("-wal", "-shm"):
        try:
            data = run_as_cat(DB + suffix)
        except SystemExit:
            data = b""
        if data:
            with open(local + suffix, "wb") as f:
                f.write(data)
    con = sqlite3.connect(local)
    con.execute("PRAGMA wal_checkpoint(TRUNCATE)")
    con.close()
    for suffix in ("-wal", "-shm"):
        if os.path.exists(local + suffix):
            os.remove(local + suffix)
    return local


def push(local):
    adb("shell", "run-as", PKG, "rm", "-f", DB + "-wal", DB + "-shm")
    with open(local, "rb") as f:
        adb("exec-in", "run-as", PKG, "sh", "-c", "cat > " + DB, data=f.read())
    print("Database pushed. Open the app now.")


def meters(a_lat, a_lon, b_lat, b_lon):
    r = 6371000.0
    p1, p2 = math.radians(a_lat), math.radians(b_lat)
    dphi = p2 - p1
    dl = math.radians(b_lon - a_lon)
    h = math.sin(dphi / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
    return 2 * r * math.asin(math.sqrt(h))


def make_route(count, speed_mps, step_s, with_altitude=True, hours_ago=2):
    start = int((time.time() - hours_ago * 3600) * 1000)
    points = []
    # Short routes get a small loop so the speed stays believable
    size = min(1.0, count / 100.0)
    for i in range(count):
        angle = i / count * 2 * math.pi
        lat = START_LAT + 0.0030 * size * math.sin(angle)
        lon = START_LON + 0.0040 * size * (1 - math.cos(angle))
        alt = 90.0 + 12.0 * math.sin(angle * 2) if with_altitude else None
        points.append((lat, lon, start + i * step_s * 1000, alt, speed_mps))
    return start, points


def insert_activity(con, kind, title, points, start, with_end=True):
    distance = 0.0
    moving = 0
    gain = 0.0
    top_speed = 0.0
    for a, b in zip(points, points[1:]):
        d = meters(a[0], a[1], b[0], b[1])
        dt = (b[2] - a[2]) / 1000.0
        distance += d
        if dt > 0 and d / dt >= 0.4:
            moving += int(dt * 1000)
            top_speed = max(top_speed, d / dt)
        if a[3] is not None and b[3] is not None and b[3] > a[3]:
            gain += b[3] - a[3]
    # A finished activity always has an end time even without points
    end = (points[-1][2] if points else start + 60000) if with_end else None
    ad = datetime.fromtimestamp(start / 1000).strftime("%Y-%m-%d")
    cur = con.execute(
        "INSERT INTO walk_sessions (startTime,endTime,distanceMeters,adDate,bsDate,type,title,"
        "pausedAt,pausedTotalMillis,movingTimeMillis,elevationGainMeters,maxSpeedMps,caloriesKcal) "
        "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
        (start, end, distance, ad, "", kind, SAMPLE_TITLE + title, None, 0, moving, gain,
         top_speed, int(distance / 1000 * 60)),
    )
    sid = cur.lastrowid
    con.executemany(
        "INSERT INTO route_points (sessionId,latitude,longitude,timestamp,altitude,speed) VALUES (?,?,?,?,?,?)",
        [(sid, p[0], p[1], p[2], p[3], p[4]) for p in points],
    )
    print("added", title, "id", sid, "points", len(points), "distance", round(distance))


def seed(con):
    s, p = make_route(400, 1.4, 5)
    insert_activity(con, "WALK", "walk", p, s)
    s, p = make_route(500, 3.0, 4, hours_ago=5)
    insert_activity(con, "RUN", "run", p, s)
    s, p = make_route(600, 7.0, 3, hours_ago=8)
    insert_activity(con, "RIDE", "ride", p, s)
    # Edge cases that real recordings can produce
    s, p = make_route(300, 1.4, 5, with_altitude=False, hours_ago=11)
    insert_activity(con, "HIKE", "no altitude", p, s)
    s, p = make_route(2, 1.4, 5, hours_ago=14)
    insert_activity(con, "WALK", "two points", p, s)
    s, p = make_route(1, 1.4, 5, hours_ago=15)
    insert_activity(con, "WALK", "one point", p, s)
    insert_activity(con, "RUN", "no points", [], int((time.time() - 16 * 3600) * 1000))


def dump(con):
    rows = con.execute("SELECT * FROM walk_sessions ORDER BY id DESC LIMIT 5").fetchall()
    names = [d[0] for d in con.execute("SELECT * FROM walk_sessions LIMIT 0").description]
    for row in rows:
        item = dict(zip(names, row))
        sid = item["id"]
        print("ACTIVITY", item)
        pts = con.execute(
            "SELECT latitude,longitude,timestamp,altitude,speed FROM route_points WHERE sessionId=? ORDER BY id",
            (sid,),
        ).fetchall()
        bad = [p for p in pts if any(v is not None and (v != v or abs(v) == float("inf")) for v in p)]
        gaps = sum(1 for a, b in zip(pts, pts[1:]) if b[2] - a[2] <= 0)
        print("  points", len(pts), "bad numbers", len(bad), "non increasing time", gaps)
        for key in ("distanceMeters", "elevationGainMeters", "maxSpeedMps"):
            v = item[key]
            if v is None or v != v or abs(v) == float("inf"):
                print("  PROBLEM", key, v)


def main():
    if len(sys.argv) != 2 or sys.argv[1] not in ("seed", "dump", "reset"):
        sys.exit(__doc__)
    with tempfile.TemporaryDirectory() as tmp:
        local = pull(tmp)
        con = sqlite3.connect(local)
        if sys.argv[1] == "dump":
            dump(con)
            return
        if sys.argv[1] == "seed":
            seed(con)
        else:
            con.execute("DELETE FROM walk_sessions WHERE title LIKE ?", (SAMPLE_TITLE + "%",))
            print("sample activities removed")
        con.commit()
        con.execute("PRAGMA wal_checkpoint(TRUNCATE)")
        con.close()
        push(local)


if __name__ == "__main__":
    main()