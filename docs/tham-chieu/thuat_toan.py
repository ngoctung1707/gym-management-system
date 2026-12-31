"""Bản tham chiếu chạy được của các thuật toán trong 05-thuat-toan.md.

Dùng để SINH đáp án cho thư mục ca-kiem-thu/, không phải mã sản phẩm.
Lớp Java tương ứng phải cho cùng kết quả với mọi ca trong ca-kiem-thu/*.json.
Quy ước: thứ trong tuần 1 = thứ Hai … 7 = Chủ nhật; ngày là datetime.date;
làm tròn nửa lên (HALF_UP), không dùng làm tròn chẵn của Python.
"""
import hashlib
import hmac
import math
from datetime import date, datetime, time, timedelta
from decimal import Decimal, ROUND_HALF_UP
from itertools import combinations
from urllib.parse import quote_plus

LEVELS = ["BEGINNER", "INTERMEDIATE", "ADVANCED"]
IMPACTS = ["LOW", "MODERATE", "HIGH"]


def round_half_up(x, digits=0):
    q = Decimal(1).scaleb(-digits)
    v = Decimal(str(round(x, 9))).quantize(q, rounding=ROUND_HALF_UP)
    return int(v) if digits == 0 else float(v)


def week_start(d):
    return d - timedelta(days=d.isoweekday() - 1)


# ------------------------------------------------ 1. SplitSchedulingService
def session_sequence(templates, n):
    return [templates[i % len(templates)] for i in range(n)]


def arrange_sessions(templates, n, available_days):
    """BR-22. Trả về danh sách thứ trong tuần, hoặc None nếu không xếp được."""
    seq = session_sequence(templates, n)
    best = None
    for days in combinations(sorted(available_days), n):
        gaps, ok = [], True
        for i in range(n):
            j = (i + 1) % n
            gap = (days[j] - days[i]) % 7 or 7
            gaps.append(gap)
            if gap == 1 and set(seq[i]["muscles"]) & set(seq[j]["muscles"]):
                ok = False
                break
        if ok and (best is None or (max(gaps), days) < best):
            best = (max(gaps), days)
    return list(best[1]) if best else None


def determine_split_options(goal, level, available_days, catalog, max_by_level, cap_override=None):
    """BR-21 → BR-23. cap_override dùng cho BR-08."""
    if catalog["goals"][goal]["requiresTrainer"]:
        return {"requiresTrainer": True, "sessionCount": None, "options": []}
    cap = min(len(set(available_days)), max_by_level[level])
    if cap_override is not None:
        cap = min(cap, cap_override)
    found = []
    for code, priority in sorted(catalog["goals"][goal]["splits"].items(), key=lambda x: x[1]):
        split = catalog["splits"][code]
        if not LEVELS.index(split["minLevel"]) <= LEVELS.index(level) <= LEVELS.index(split["maxLevel"]):
            continue
        for n in sorted(split["counts"], reverse=True):
            if n > cap:
                continue
            days = arrange_sessions(split["templates"], n, available_days)
            if days:
                found.append({"split": code, "priority": priority, "n": n, "days": days,
                              "sessions": [t["code"] for t in session_sequence(split["templates"], n)]})
                break
    if not found:
        raise ValueError("SPLIT_CATALOG_INVALID")        # chỉ xảy ra khi danh mục vi phạm BR-26(1)
    n_star = max(f["n"] for f in found)
    options = [f for f in found if f["n"] == n_star]
    return {"requiresTrainer": False, "sessionCount": n_star,
            "options": [{"split": o["split"], "recommended": i == 0, "days": o["days"], "sessions": o["sessions"]}
                        for i, o in enumerate(options)]}


def validate_catalog(catalog):
    """BR-26, gọi khi Admin lưu mục tiêu hoặc kiểu lịch. Trả về danh sách mã lỗi."""
    errors = []
    for code, g in catalog["goals"].items():
        if not g["requiresTrainer"] and not any(
                1 in catalog["splits"][s]["counts"] and catalog["splits"][s]["minLevel"] == "BEGINNER"
                and catalog["splits"][s]["maxLevel"] == "ADVANCED" for s in g["splits"]):
            errors.append(f"GOAL_WITHOUT_FALLBACK_SPLIT:{code}")
        if len(set(g["splits"].values())) != len(g["splits"]):
            errors.append(f"DUPLICATE_PRIORITY:{code}")
    for code, s in catalog["splits"].items():
        for n in s["counts"]:
            if n < 2:
                continue
            seq = session_sequence(s["templates"], n)
            shared = {bool(set(seq[i]["muscles"]) & set(seq[(i + 1) % n]["muscles"])) for i in range(n)}
            if len(shared) > 1:
                errors.append(f"MIXED_ADJACENCY:{code}:{n}")
    return errors


# --------------------------------------------------- 2. WeekShiftCalculator
def violates_recovery(sessions, next_monday=()):
    """BR-22, xét các buổi thật sự diễn ra trong tuần và nhóm cơ của buổi thứ Hai tuần sau (rỗng: không có buổi)."""
    s = sorted((x for x in sessions if x["status"] in ("PLANNED", "ATTENDED")), key=lambda x: x["date"])
    if any(x["date"].isoweekday() == 7 and set(x["muscles"]) & set(next_monday) for x in s):
        return True
    return any((b["date"] - a["date"]).days == 1 and set(a["muscles"]) & set(b["muscles"]) for a, b in zip(s, s[1:]))


def shift_week(sessions, missed_id, closures, reason, next_monday=()):
    """BR-12 → 15, BR-40. reason: MISSED_SHIFT | HOLIDAY.
    sessions: [{id, date, type, status, muscles}] của đúng một tuần.
    next_monday: nhóm cơ của buổi thứ Hai tuần sau, rỗng khi không có buổi, phòng nghỉ hoặc hết kế hoạch.
    Trả về (outcome, thay đổi). Không sửa đầu vào."""
    s = next(x for x in sessions if x["id"] == missed_id)
    assert s["type"] == "SELF" and s["status"] == "PLANNED"
    lost = ("MISSED", None) if reason == "MISSED_SHIFT" else ("SKIPPED", "HOLIDAY")
    sunday = week_start(s["date"]) + timedelta(days=6)
    chain = sorted((x for x in sessions if x["type"] == "SELF" and x["status"] == "PLANNED"
                    and s["date"] < x["date"] <= sunday and x["date"] not in closures), key=lambda x: x["date"])
    keep = {"outcome": "NOT_SHIFTED", "missed": {"id": s["id"], "status": lost[0], "statusReason": lost[1]},
            "moved": [], "created": None, "skipped": None}
    if not chain:
        return dict(keep, why="NO_TRAINING_DAY_LEFT")
    days = [x["date"] for x in chain]
    new_first = dict(s, id="NEW", date=days[0])
    moved = [dict(p, date=days[i + 1]) for i, p in enumerate(chain[:-1])]
    changed = {s["id"]} | {p["id"] for p in chain}
    after = [x for x in sessions if x["id"] not in changed] + [new_first] + moved
    if violates_recovery(after, next_monday):
        return dict(keep, why="RECOVERY_CONFLICT")
    return {"outcome": "SHIFTED",
            "missed": {"id": s["id"], "status": "RESCHEDULED", "statusReason": reason},
            "created": {"fromId": s["id"], "date": days[0]},
            "moved": [{"id": m["id"], "date": m["date"]} for m in moved],
            "skipped": {"id": chain[-1]["id"], "statusReason": reason}}


def apply_shift(sessions, result, new_id):
    out = [dict(x) for x in sessions]
    by = {x["id"]: x for x in out}
    by[result["missed"]["id"]].update(status=result["missed"]["status"], reason=result["missed"]["statusReason"])
    for m in result["moved"]:
        by[m["id"]]["date"] = m["date"]
    if result["skipped"]:
        by[result["skipped"]["id"]].update(status="SKIPPED", reason=result["skipped"]["statusReason"])
    if result["created"]:
        o = by[result["created"]["fromId"]]
        out.append(dict(o, id=new_id, date=result["created"]["date"], status="PLANNED", reason=None, **{"from": o["id"]}))
    return out


def generate_week(plan_sessions, monday, plan_start, plan_end, closures, appointments, next_monday=()):
    """BR-13, BR-15, BR-51. appointments: {date: appointmentId} đã CONFIRMED."""
    out = []
    for p in plan_sessions:
        d = monday + timedelta(days=p["day"] - 1)
        if d < plan_start or d > plan_end:
            continue
        appt = appointments.get(d)
        out.append({"id": f"S{p['order']}", "date": d, "type": "WITH_TRAINER" if appt else "SELF",
                    "status": "PLANNED", "reason": None, "muscles": p["muscles"], "from": None})
    for c in sorted(closures, reverse=True):         # ngày muộn trước, để các buổi đầu tuần được giữ lại
        hit = next((x for x in out if x["date"] == c and x["status"] == "PLANNED" and x["type"] == "SELF"), None)
        if hit:
            r = shift_week(out, hit["id"], closures, "HOLIDAY", next_monday)
            out = apply_shift(out, r, hit["id"] + "'")
    return sorted(out, key=lambda x: (x["date"], x["id"]))


# ----------------------------------------------------- 3. Chuyên cần
def days_absent(last_check_in, membership_start, as_of, closures):
    """BR-36, M-05."""
    anchor = max(d for d in (last_check_in, membership_start) if d)
    n, d = 0, anchor + timedelta(days=1)
    while d <= as_of:
        n += d not in closures
        d += timedelta(days=1)
    return n


def missed_streak(history):
    """BR-09. history: [(status, reason)] theo thứ tự thời gian. Tính lại từ dữ liệu, không cộng dồn."""
    n = 0
    for status, reason in history:
        if status == "ATTENDED":
            n = 0
        elif status == "MISSED" or (status == "RESCHEDULED" and reason == "MISSED_SHIFT"):
            n += 1
    return n


def self_session_result(has_check_in, streak_before):
    return ("ATTENDED", 0) if has_check_in else ("MISSED_OR_SHIFT", streak_before + 1)


def reminder_level(streak, level2_sent_this_week):
    if streak <= 0:
        return None
    if streak == 1:
        return 1
    return None if level2_sent_this_week else 2


NOT_COUNTED = {"HOLIDAY", "PLAN_REPLACED", "MEMBERSHIP_INACTIVE"}


def week_tally(sessions):
    """Dùng chung cho BR-08 và BR-45: mỗi buổi gốc tính một lần, theo kết quả cuối của chuỗi lùi lịch."""
    child = {s["from"]: s for s in sessions if s["from"]}
    counted = attended = 0
    for s in sessions:
        if s["from"]:
            continue
        end = s
        while end["id"] in child:
            end = child[end["id"]]
        if end["status"] == "SKIPPED" and end["reason"] in NOT_COUNTED:
            continue
        counted += 1
        attended += end["status"] == "ATTENDED"
    return counted, attended


def weekly_streak(counted, attended, streak_before):
    """BR-45."""
    if counted == 0:
        return {"required": 0, "result": "NEUTRAL", "streakAfter": streak_before}
    required = max(1, counted - 1)
    ok = attended >= required
    return {"required": required, "result": "ACHIEVED" if ok else "BROKEN", "streakAfter": streak_before + 1 if ok else 0}


def evaluate_low_attendance(weeks, low_ratio):
    """BR-08. weeks: [(counted, attended)] của đúng 2 tuần đã chốt gần nhất. Trả về cap mới hoặc None."""
    if len(weeks) < 2:
        return None
    counted, attended = sum(w[0] for w in weeks), sum(w[1] for w in weeks)
    if counted == 0 or attended / counted >= low_ratio:
        return None
    return max(1, math.ceil(attended / 2))


# ------------------------------------------------- 4. BodyAssessmentService
def pick_body_fat(metrics, today, valid_days):
    """BR-33. metrics: [{measuredOn, bodyFat, method}]"""
    m = sorted((x for x in metrics if x.get("bodyFat") is not None), key=lambda x: x["measuredOn"], reverse=True)
    fresh = [x for x in m if (today - x["measuredOn"]).days <= valid_days]
    for method in ("INBODY", "DEVICE"):
        for x in fresh:
            if x["method"] == method:
                return x
    return m[0] if m else None


def assess_body(gender, metrics, today, cfg):
    """BR-27, 28, 32, 33 và Phụ lục I.2 (đã bỏ phần phân đoạn)."""
    def latest(key):
        c = [x for x in metrics if x.get(key) is not None]
        return max(c, key=lambda x: x["measuredOn"]) if c else None

    base = max(metrics, key=lambda x: x["measuredOn"])
    bmi = base["weightKg"] / (base["heightCm"] / 100) ** 2
    impact, findings, goals, stale = "HIGH", [], set(), False

    def add(kind, value, threshold, basis, on):
        nonlocal stale
        findings.append({"type": kind, "measuredValue": round_half_up(value, 1), "thresholdValue": threshold,
                         "basis": basis, "measuredOn": on})

    def stricter(a, b):
        return a if IMPACTS.index(a) <= IMPACTS.index(b) else b

    if bmi >= cfg["bmiHigh"]:
        add("HIGH_BMI", bmi, cfg["bmiHigh"], "MEASURED", base["measuredOn"])
        impact = stricter(impact, "LOW")
        goals.add("FAT_LOSS")
    fat = pick_body_fat(metrics, today, cfg["validDays"])
    used = [base]
    if fat:
        used.append(fat)
        limit = cfg["fatHighMale"] if gender == "MALE" else cfg["fatHighFemale"]
        if fat["bodyFat"] >= limit:
            add("HIGH_BODY_FAT", fat["bodyFat"], limit, "ESTIMATED" if fat["method"] == "VISUAL_ESTIMATE" else "MEASURED",
                fat["measuredOn"])
            if bmi >= cfg["bmiModerate"]:
                impact = stricter(impact, "MODERATE")
                goals |= {"FAT_LOSS", "RECOMPOSITION"}
            else:
                goals.add("RECOMPOSITION")
    v = latest("visceralFat")
    if v:
        used.append(v)
        if v["visceralFat"] >= cfg["visceralHigh"]:
            add("HIGH_VISCERAL_FAT", v["visceralFat"], cfg["visceralHigh"], "MEASURED", v["measuredOn"])
            goals |= {"FAT_LOSS", "ENDURANCE"}
    m = latest("smmPercent")
    if m:
        used.append(m)
        if m["smmPercent"] < cfg["smmLow"]:
            add("LOW_MUSCLE_MASS", m["smmPercent"], cfg["smmLow"], "MEASURED", m["measuredOn"])
            goals |= {"MUSCLE_GAIN", "RECOMPOSITION"}
    stale = any((today - x["measuredOn"]).days > cfg["validDays"] for x in used)
    return {"bmi": round_half_up(bmi, 1), "maxImpactLevel": impact, "findings": findings,
            "suggestedGoals": sorted(goals), "suggestMeasure": stale or any(f["basis"] == "ESTIMATED" for f in findings)}


# --------------------------------------------- 5. Bài ứng viên và thời lượng
def is_candidate(ex, injured, max_impact):
    """BR-11, 16, 28."""
    return (ex["status"] == "PUBLISHED" and not ex.get("equipmentRemoved")
            and not set(ex["contra"]) & set(injured) and IMPACTS.index(ex["impact"]) <= IMPACTS.index(max_impact))


ALLOWED = {"STRENGTH": {"STRENGTH", "HYBRID"}, "CARDIO": {"CARDIO", "HYBRID"},
           "HYBRID": {"STRENGTH", "CARDIO", "HYBRID"}, "RECOVERY": {"RECOVERY"}}


def session_candidates(exercises, template, injured, max_impact, level):
    """BR-52, BR-53: điều kiện thêm, chỉ áp dụng khi hệ thống tự chọn bài."""
    return [e for e in exercises if is_candidate(e, injured, max_impact)
            and e["category"] in ALLOWED[template["category"]]
            and set(e["primary"]) <= set(template["muscles"])
            and not (level == "BEGINNER" and e["difficulty"] == "ADVANCED")]


def exercise_seconds(item, ex):
    """BR-41."""
    work = item["durationSeconds"] if item.get("durationSeconds") else 4 * item["repMax"]
    if ex.get("perSide"):
        work *= 2
    return 60 + item["sets"] * (work + item["restSeconds"])


def estimate_minutes(items, by_id):
    return round_half_up((300 + sum(exercise_seconds(i, by_id[i["exerciseId"]]) for i in items)) / 60)


# ----------------------------------------------------------- 6. PlanValidator
def validate_selection(selection, templates, candidates, focus, max_minutes, by_id):
    """BR-18, 30, 53, FR-PLAN-20. selection: danh sách buổi, mỗi buổi là danh sách bài theo thứ tự."""
    errors = []
    if len(selection) != len(templates):
        return [{"code": "SESSION_COUNT_MISMATCH"}]
    for i, items in enumerate(selection):
        allowed = {e["id"] for e in candidates[i]}
        ids = [x["exerciseId"] for x in items]
        for x in items:
            if x["exerciseId"] not in allowed:
                errors.append({"code": "EXERCISE_NOT_ALLOWED", "session": i + 1, "exerciseId": x["exerciseId"]})
                continue
            timed = by_id[x["exerciseId"]]["measurement"] == "DURATION"
            has_reps = x.get("repMin") is not None and x.get("repMax") is not None
            no_reps = x.get("repMin") is None and x.get("repMax") is None         # như ck_plan_exercise_target
            good = (x.get("durationSeconds") is not None and no_reps and 5 <= x["durationSeconds"] <= 7200) if timed \
                else (has_reps and x.get("durationSeconds") is None and 1 <= x["repMin"] <= x["repMax"] <= 100)
            if not good or not 1 <= x["sets"] <= 10 or not 0 <= x["restSeconds"] <= 600:
                errors.append({"code": "INVALID_TARGET", "session": i + 1, "exerciseId": x["exerciseId"]})
        if len(set(ids)) != len(ids):
            errors.append({"code": "DUPLICATE_EXERCISE", "session": i + 1})
        if not MIN_EXERCISES <= len(ids) <= MAX_EXERCISES:
            errors.append({"code": "EXERCISE_COUNT", "session": i + 1})
        bad = {"EXERCISE_NOT_ALLOWED", "INVALID_TARGET"}
        if not any(e["code"] in bad and e.get("session") == i + 1 for e in errors):
            if estimate_minutes(items, by_id) > max_minutes:
                errors.append({"code": "DURATION_EXCEEDED", "session": i + 1})
    for m in focus:
        where = [i for i, t in enumerate(templates) if m in t["muscles"] and any(m in e["primary"] for e in candidates[i])]
        if where and not any(m in by_id[x["exerciseId"]]["primary"] for i in where for x in selection[i]
                             if x["exerciseId"] in by_id):
            errors.append({"code": "FOCUS_NOT_COVERED", "muscle": m})
    return errors


# ----------------------------------------------- 7. RuleBasedExerciseSelector
MIN_EXERCISES, MAX_EXERCISES = 3, 10
MUSCLE_ORDER = ["QUADS", "BACK", "CHEST", "HAMSTRINGS", "GLUTES", "SHOULDERS", "CORE", "TRICEPS", "BICEPS", "CALVES", "CARDIO"]
#            compound: sets, repMin, repMax, rest | isolation: …
PRESCRIPTION = {
    "STRENGTH": ((4, 4, 6, 180), (3, 8, 10, 90)),
    "MUSCLE_GAIN": ((4, 6, 10, 120), (3, 10, 12, 75)),
    "RECOMPOSITION": ((3, 8, 10, 90), (3, 10, 12, 60)),
    "FAT_LOSS": ((3, 8, 12, 75), (3, 12, 15, 60)),
    "MAINTENANCE": ((3, 8, 12, 75), (2, 10, 15, 60)),
    "ENDURANCE": ((3, 12, 15, 45), (2, 15, 20, 45)),
    "MOBILITY": ((2, 8, 10, 30), (2, 8, 10, 30)),
}


def prescribe(ex, goal, level, max_minutes):
    if ex["measurement"] == "DURATION":
        if ex["category"] == "CARDIO":
            # chia đều thời gian cho 3 bài, bội số 60 giây, trong khoảng 5–15 phút
            secs = ((max_minutes * 60 - 300) // MIN_EXERCISES - 120) // 60 * 60
            return {"sets": 1, "durationSeconds": min(max(secs, 300), 900), "restSeconds": 60}
        if ex["category"] == "RECOVERY":
            return {"sets": 2, "durationSeconds": 30, "restSeconds": 15}
        return {"sets": 3, "durationSeconds": {"BEGINNER": 20, "INTERMEDIATE": 40, "ADVANCED": 60}[level], "restSeconds": 45}
    sets, lo, hi, rest = PRESCRIPTION[goal][0 if ex["mechanic"] == "COMPOUND" else 1]
    if level == "BEGINNER":
        sets = max(2, sets - 1)
    return {"sets": sets, "repMin": lo, "repMax": hi, "restSeconds": rest}


def rule_select(goal, level, templates, candidates, focus, favorites, max_minutes, by_id):
    """BR-46. Tất định: cùng đầu vào cho cùng kết quả. Trả về (selection, None) hoặc (None, mã lỗi)."""
    used, result = {}, []
    lv = LEVELS.index(level)
    pending_focus = [m for m in MUSCLE_ORDER if m in focus]
    for i, t in enumerate(templates):
        pool = candidates[i]
        order = [m for m in MUSCLE_ORDER if m in t["muscles"]]
        order.sort(key=lambda m: (m not in focus, m not in pending_focus))      # ổn định, giữ MUSCLE_ORDER
        chosen, covered, secs = [], set(), 300

        def rank(e):
            return (used.get(e["id"], 0), e["id"] not in favorites, e["mechanic"] != "COMPOUND",
                    abs(LEVELS.index(e["difficulty"]) - lv), e["id"])

        def try_add(m, sets_cap=None):
            nonlocal secs
            have = {c["exerciseId"] for c in chosen}
            for e in sorted((e for e in pool if m in e["primary"] and e["id"] not in have), key=rank):
                item = dict(exerciseId=e["id"], **prescribe(e, goal, level, max_minutes))
                if sets_cap:
                    item["sets"] = min(item["sets"], sets_cap)
                cost = exercise_seconds(item, e)
                if round_half_up((secs + cost) / 60) <= max_minutes:
                    chosen.append(item)
                    covered.update(e["primary"])
                    secs += cost
                    return True
            return False

        for m in order:                                    # vòng 1: mỗi nhóm cơ chưa có bài chính
            if m not in covered and len(chosen) < MAX_EXERCISES:
                try_add(m)
        progress = True
        while progress and len(chosen) < MAX_EXERCISES:    # vòng 2: thêm bài đến khi hết thời gian
            progress = False
            for m in order:
                if len(chosen) < MAX_EXERCISES and try_add(m):
                    progress = True
        if len(chosen) < MIN_EXERCISES:                    # vòng 3: giảm xuống 2 hiệp rồi thử lại một lần
            chosen, covered, secs = [], set(), 300
            progress = True
            while progress and len(chosen) < MIN_EXERCISES:
                progress = False
                for m in order:
                    if len(chosen) < MIN_EXERCISES and try_add(m, sets_cap=2):
                        progress = True
        if len(chosen) < MIN_EXERCISES:
            return None, "NOT_ENOUGH_EXERCISES" if len(pool) < MIN_EXERCISES else "CANNOT_FIT_DURATION"
        chosen.sort(key=lambda c: (not set(by_id[c["exerciseId"]]["primary"]) & set(focus),
                                   by_id[c["exerciseId"]]["mechanic"] != "COMPOUND"))
        for c in chosen:
            used[c["exerciseId"]] = used.get(c["exerciseId"], 0) + 1
            pending_focus = [m for m in pending_focus if m not in by_id[c["exerciseId"]]["primary"]]
        result.append(chosen)
    return result, None


# ----------------------------------------------------------- 8. SubstituteFinder
def find_substitutes(original, exercises, in_session, injured, max_impact, level, favorites, done):
    """BR-17, BR-20. Trả về danh sách mã bài đã sắp xếp."""
    lv = LEVELS.index(level)
    pool = [e for e in exercises if e["id"] != original["id"] and e["id"] not in in_session
            and is_candidate(e, injured, max_impact) and set(e["primary"]) & set(original["primary"])
            and e["measurement"] == original["measurement"]]
    base = set(original["primary"]) | set(original["secondary"])

    def key(e):
        overlap = len(base & (set(e["primary"]) | set(e["secondary"])))
        return (not (e["category"] == original["category"] and e["mechanic"] == original["mechanic"]),
                e["id"] not in favorites, e["id"] not in done, abs(LEVELS.index(e["difficulty"]) - lv), -overlap, e["id"])
    return [e["id"] for e in sorted(pool, key=key)]


def suggest_weight(sets, rep_max):
    """FR-PLAN-10. sets: [(kg, reps)] của lần tập gần nhất có bài này."""
    if not sets or any(w is None or w <= 0 for w, _ in sets):
        return None
    top = max(w for w, _ in sets)
    at_top = [r for w, r in sets if w == top]
    if min(at_top) >= rep_max and max(at_top) > rep_max:
        return math.ceil(round(top * 1.02 / 2.5, 6)) * 2.5
    return None


# --------------------------------------------------------- 9. NutritionCalculator
def activity_factor(sessions_per_week):
    return 1.375 if sessions_per_week <= 2 else 1.55 if sessions_per_week <= 5 else 1.725


def age_on(dob, today):
    return today.year - dob.year - ((today.month, today.day) < (dob.month, dob.day))


def nutrition(gender, age, weight, height, sessions, goal, inbody_bmr=None, target_override=None):
    """BR-47. goal: {kcalPercent, proteinPerKg}"""
    if inbody_bmr:
        bmr, source = inbody_bmr, "INBODY"
    else:
        bmr = round_half_up(10 * weight + 6.25 * height - 5 * age + (5 if gender == "MALE" else -161))
        source = "FORMULA"
    tdee = round_half_up(bmr * activity_factor(sessions))
    floor = max(bmr, 1500 if gender == "MALE" else 1200)
    if target_override is None:
        target = max(tdee * (1 + goal["kcalPercent"] / 100), tdee - 500)
        target = max(round_half_up(target), floor)
    else:
        target = target_override
    bmi = weight / (height / 100) ** 2
    ref = 25 * (height / 100) ** 2 if bmi >= 30 else weight
    protein = round_half_up(goal["proteinPerKg"] * ref)
    fat = round_half_up(target * 0.25 / 9)
    carb = max(0, round_half_up((target * 0.75 - 4 * protein) / 4))
    return {"bmrKcal": bmr, "bmrSource": source, "tdeeKcal": tdee, "floorKcal": floor, "targetKcal": target,
            "proteinG": protein, "fatG": fat, "carbG": carb}


def weekly_change_percent(logs, today):
    """BR-48. logs: [(date, kg)]. Trả về %/tuần, hoặc None nếu chưa đủ dữ liệu."""
    w = sorted(x for x in logs if 0 <= (today - x[0]).days <= 14)
    if len(w) < 2 or (w[-1][0] - w[0][0]).days < 6:
        return None
    (d0, k0), (d1, k1) = w[0], w[-1]
    return (k1 - k0) / k0 * 100 / (d1 - d0).days * 7


def adjust_target(current, change, goal, floor, tdee):
    if change is None:
        return current
    step = 150 if change < goal["weeklyMin"] else -150 if change > goal["weeklyMax"] else 0
    if step == 0:
        return current
    return min(max(current + step, floor), max(floor, round_half_up(tdee * 1.2)))


COST = ["LOW", "MEDIUM", "HIGH"]


def rule_select_foods(recommended, limited, foods, allergies, budget):
    """BR-46 cho dinh dưỡng. recommended, limited: mã theo thứ tự ưu tiên của mục tiêu."""
    by = {f["code"]: f for f in foods}
    ok = [c for c in recommended if not set(by[c]["allergens"]) & set(allergies)
          and COST.index(by[c]["cost"]) <= COST.index(budget)]
    return {"recommended": ok[:7], "limited": list(limited[:4])}


# ------------------------------------------------------------ 10. Gói tập
def membership_dates(today, current_end, duration_days):
    """BR-01, Phụ lục A. Tính lại tại thời điểm thanh toán thành công."""
    if current_end and current_end >= today:
        start = current_end + timedelta(days=1)
    else:
        start = today
    return {"startDate": start, "endDate": start + timedelta(days=duration_days - 1),
            "status": "UPCOMING" if start > today else "ACTIVE"}


# ------------------------------------------------------------ 11. Lịch PT
def free_slots(day, weekly, exceptions, booked, closed, slot_minutes, now):
    """FR-APPT-02. weekly/exceptions: [(start, end, available)]; booked: [(start, end)] dạng datetime."""
    if closed:
        return []
    windows = [(a, b) for a, b, ok in weekly if ok] + [(a, b) for a, b, ok in exceptions if ok]
    blocks = [(a, b) for a, b, ok in exceptions if not ok]
    step, out = timedelta(minutes=slot_minutes), set()
    for a, b in windows:
        s, end = datetime.combine(day, a), datetime.combine(day, b)
        while s + step <= end:
            e = s + step
            hit = any(datetime.combine(day, x) < e and s < datetime.combine(day, y) for x, y in blocks) \
                or any(x < e and s < y for x, y in booked)
            if not hit and s > now:
                out.add(s)
            s = e
    return sorted(out)


def cancel_result(starts_at, now, by, limit_hours):
    """BR-04, BR-44."""
    if now >= starts_at:
        return "NOT_ALLOWED"
    if by == "TRAINER" or starts_at - now >= timedelta(hours=limit_hours):
        return "CANCELLED"
    return "LATE_CANCELLED"


# ------------------------------------------------------------ 12. VNPay, QR
def vnpay_sign(params, secret):
    data = "&".join(f"{quote_plus(k)}={quote_plus(str(v))}" for k, v in sorted(params.items())
                    if v not in (None, "") and k not in ("vnp_SecureHash", "vnp_SecureHashType"))
    return data, hmac.new(secret.encode(), data.encode(), hashlib.sha512).hexdigest()


def ipn_decision(signature_ok, payment, amount_x100, gateway_ok, membership_status):
    """UC-PAY-01 bước 6–8. payment: None hoặc {status, amount}. Trả về (RspCode, việc cần làm)."""
    if not signature_ok:
        return "97", "NONE"
    if payment is None:
        return "01", "NONE"
    if payment["amount"] * 100 != amount_x100:
        return "04", "NONE"
    if payment["status"] in ("SUCCESS", "REFUNDED"):
        return "02", "NONE"
    if not gateway_ok:
        return ("02", "NONE") if payment["status"] == "FAILED" else ("00", "MARK_FAILED")
    if membership_status != "PENDING_PAYMENT":
        return "00", "MARK_SUCCESS_REFUND_REQUIRED"
    return "00", "MARK_SUCCESS_AND_ACTIVATE"


def qr_token(member_code, secret, epoch_seconds, step=30):
    w = epoch_seconds // step
    mac = hmac.new(secret.encode(), f"{member_code}.{w}".encode(), hashlib.sha256).hexdigest()[:16]
    return f"GYM1.{member_code}.{w}.{mac}"


def qr_valid(token, secret, epoch_seconds, step=30):
    try:
        prefix, code, w, mac = token.split(".")
        w = int(w)
    except ValueError:
        return False
    if prefix != "GYM1" or abs(epoch_seconds // step - w) > 1:
        return False
    return hmac.compare_digest(qr_token(code, secret, w * step), token)
