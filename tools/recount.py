"""Works out the numbers of the pages again from the raw sample data, sharing no code with the app. Run the tests first."""
import datetime, json, math, statistics as st, sys
J = json.load(open("build/numbers.json", encoding="utf8")); T, A, B, S, D = J["today"], J["from"], J["to"], J["shown"], J["data"]
days = {int(k): v for k, v in D["days"].items()}; tx = D["tx"]; docs = D["docs"]; date = lambda d: datetime.date(1970, 1, 1) + datetime.timedelta(d); wd = lambda d: date(d).isoweekday(); first = docs["meta"]["start"]
def goal(k, d, pre): 
    l = [c for c in docs["goals"].get(k, []) if c["d"] <= d]; return max(l, key=lambda c: c["d"])["v"] if l else pre
def slp(x): return ((x["wake"] - x["bed"]) % 1440) / 60 if "wake" in x and "bed" in x else None
def two(x, a, b): return None if a not in x and b not in x else (x.get(a, 0) + x.get(b, 0)) / 60
spent = {}; impulse = {}
for t in tx:
    if t["t"] == "Expense" and t["d"] <= T: spent[t["d"]] = spent.get(t["d"], 0) + t["a"]; impulse[t["d"]] = impulse.get(t["d"], 0) + (t["a"] if t["k"] == "Impulse" else 0)
active = {d for d in days} | {t["d"] for t in tx if t["t"] != "Adjust" and not t["id"].startswith(("sub-", "bnk-"))}
get = dict(STEPS=lambda d: days.get(d, {}).get("steps"), SLEEP=lambda d: slp(days.get(d, {})), MOOD=lambda d: days.get(d, {}).get("mood"), PROD=lambda d: days.get(d, {}).get("prod"), FOCUS=lambda d: days.get(d, {}).get("focus"), WATER=lambda d: days.get(d, {}).get("water"), SOCIAL=lambda d: days.get(d, {}).get("soc"), KCAL=lambda d: days.get(d, {}).get("kcal"), PROTEIN=lambda d: days.get(d, {}).get("prot"),
    SCREEN=lambda d: two(days.get(d, {}), "pc", "phone"), STUDY=lambda d: two(days.get(d, {}), "ss", "os"), BED=lambda d: (lambda b: None if b is None else b / 60 + (24 if b < 720 else 0))(days.get(d, {}).get("bed")), SPENT=lambda d: spent.get(d, 0.0) if d in active else None, IMPULSE=lambda d: impulse.get(d, 0.0) if d in active else None)
mine = {}
def vals(k, a, b): return [(d, v) for d in range(a, b + 1) for v in [get[k](d)] if v is not None]
for k in ("STEPS", "SLEEP", "SPENT", "MOOD", "SCREEN", "STUDY"):
    v = vals(k, A, B); y = [q for _, q in v]; mine["mean " + k] = st.mean(y); mine["sd " + k] = st.stdev(y); mine["tuesday " + k] = st.mean([q for d, q in v if wd(d) == 2]); n = B - A + 1; mine["before " + k] = st.mean([q for _, q in vals(k, A - n, A - 1)])
    mx = st.mean([d for d, _ in v]); my = st.mean(y); mine["drift " + k] = sum((d - mx) * (q - my) for d, q in v) / sum((d - mx) ** 2 for d, _ in v) * (n - 1)
mine["met STEPS"] = st.mean([v >= goal("steps", d, 10000) for d, v in vals("STEPS", A, B)]); mine["met SLEEP"] = st.mean([goal("sleepMin", d, 8) <= v + 1e-9 <= goal("sleepMax", d, 10) + 2e-9 for d, v in vals("SLEEP", A, B)]); mine["met SCREEN"] = st.mean([v <= goal("pc", d, 4) + goal("phone", d, 3) + 1e-9 for d, v in vals("SCREEN", A, B)])
for h in range(6):
    on = [d for d in range(first, T + 1) if d in active]; done = lambda d: h in days.get(d, {}).get("hab", []); mo = [d for d in on if d > T - 30]; mine[f"habit {h} month"] = st.mean([done(d) for d in mo])
    run = best = 0; runs = {}
    for d in range(first, T + 1): run = run + 1 if done(d) else 0; best = max(best, run); runs[d] = run
    mine[f"habit {h} streak"] = runs[T] if done(T) else runs[T - 1]; mine[f"habit {h} best"] = best; x = 0
    for d in on:
        if d < T or done(d): x += ((1 if done(d) else 0) - x) * .05
    mine[f"habit {h} strength"] = x * 100; mine[f"habit {h} monday"] = st.mean([done(d) for d in on if wd(d) == 1])
m0 = T - date(T).day + 1; dim = ((date(T).replace(day=28) + datetime.timedelta(4)).replace(day=1) - datetime.timedelta(1)).day; mon = [t for t in tx if m0 <= t["d"] <= T]; tot = lambda l: sum(t["a"] for t in l); ex = [t for t in mon if t["t"] == "Expense"]
mine["money spent"] = tot(ex); mine["money income"] = tot([t for t in mon if t["t"] == "Income"]); mine["money saved"] = tot([t for t in mon if t["t"] == "Saving"]); mine["money impulse"] = tot([t for t in ex if t["k"] == "Impulse"]) / tot(ex); mine["money rate"] = mine["money saved"] / mine["money income"] if mine["money income"] else None
bal = docs["meta"]["bal"]; subs = docs["subs"]["l"]; owes = docs["owes"]["l"]; nums = docs["nums"]
SIGN = {"Income": 1, "Expense": -1, "Saving": -1, "Withdraw": 1, "Adjust": 1, "Transfer": -1}
def wallet(p):
    x = nums.get("start" + p, 0)
    for t in tx:
        if bal <= t["d"] <= T:
            if t["p"] == p: x += SIGN[t["t"]] * t["a"]
            elif t["t"] == "Transfer": x += t["a"]
    for o in owes:
        if o["p"] == p:
            k = o["a"] if o["m"] else -o["a"]
            if bal <= o["d"] <= T: x += k
            if o.get("x") is not None and bal <= o["x"] <= T: x -= k
    return x
def due(s, a, b):
    """Every payment day of a subscription, found by trying each day in turn."""
    f = s.get("f"); out = []
    if f is None: return out
    for d in range(max(a, f), b + 1):
        x, y = date(f), date(d); months = (y.year - x.year) * 12 + y.month - x.month; end = (y + datetime.timedelta(1)).day == 1
        if s["e"] == "Weekly": ok = (d - f) % 7 == 0
        else: ok = months % {"Yearly": 12, "Every 3 months": 3}.get(s["e"], 1) == 0 and (y.day == x.day or end and x.day > y.day)
        if ok: out.append(d)
    return out
monthly = lambda s: s["a"] / 12 if s["e"] == "Yearly" else s["a"] / 3 if s["e"] == "Every 3 months" else s["a"] * 52 / 12 if s["e"] == "Weekly" else s["a"]
income = lambda s: s.get("t") == "Income"; live = [s for s in subs if s.get("on", True)]; filed = lambda s: s.get("c") or "Subscriptions"
names = {s["n"].strip().lower() for s in subs if not income(s)}; bill = lambda t: t["id"].startswith("sub-") or t.get("n", "").strip().lower() in names
coming = []
for s in live:
    for d in due(s, T, T + 62):
        if s.get("au") and d <= s.get("pd", -1): continue
        if d == T and any(t["d"] == T and (t["id"] == f"sub-{s['id']}-{d}" or t.get("n", "").lower() == s["n"].lower()) for t in tx): continue
        coming.append((d, s))
mine["money cash"] = wallet("Cash"); mine["money card"] = wallet("Card"); left = dim - date(T).day; mine["money bills"] = sum(s["a"] for d, s in coming if d < m0 + dim and not income(s)); usual = tot([t for t in tx if t["t"] == "Expense" and T - 29 <= t["d"] <= T and not bill(t)]) / 30; mine["money end"] = mine["money spent"] + usual * left + mine["money bills"]
def plan(c, m):
    q = [x for x in docs["budgets"].get(c, []) if x["d"] <= m]; return max(q, key=lambda x: x["d"])["v"] if q else None
def moved(c, m): return sum(x["v"] for x in docs["budgets"].get("+" + c, []) if x["d"] == m)
def limit(c):
    b = plan(c, m0)
    if b is None: return moved(c, m0) or None
    x = b + moved(c, m0); since = nums.get("roll:" + c)
    if since:
        m = date(int(since)).replace(day=1)
        while m < date(m0): n = (m.replace(day=28) + datetime.timedelta(4)).replace(day=1); a, b2 = (m - date(0)).days, (n - date(0)).days; x += (plan(c, a) or 0) + moved(c, a) - tot([t for t in tx if t["t"] == "Expense" and t["c"] == c and max(a, since) <= t["d"] < b2]); m = n
    return x
cats = docs["lists"]["cat"]; lim = {c: limit(c) for c in cats}; loose = sum(monthly(s) for s in live if not income(s) and s.get("f") is not None and s["f"] < m0 + dim and lim[filed(s)] is None); total = sum(v for v in lim.values() if v is not None) + loose
owed = sum(o["a"] * (-1 if o["m"] else 1) for o in owes if o.get("x") is None and o["d"] <= T); mine["money pots"] = tot([t for t in tx if t["t"] == "Saving"]) - tot([t for t in tx if t["t"] == "Withdraw"]); mine["money net"] = mine["money cash"] + mine["money card"] + mine["money pots"] + owed
put = plan("*save", m0) or 0; hold = max(0, put - mine["money saved"]); mine["money pool"] = min(total - mine["money spent"], mine["money cash"] + mine["money card"] - hold) - mine["money bills"]; mine["money safe"] = max(0, mine["money pool"]) / (left + 1)
mine["plan given"] = sum(plan(c, m0) or 0 for c in cats if lim[c] is not None) + loose; mine["plan left"] = plan("*income", m0) - put - mine["plan given"]
daily = mine["plan daily"] = usual; v = mine["money cash"] + mine["money card"]
for k in range(36): v += sum(s["a"] * (1 if income(s) else -1) for d, s in coming if d == T + k) - (daily if k else 0); mine[f"ahead {k}"] = v
for c in cats:
    if lim[c] is not None: mine["limit " + c] = lim[c]; mine["room " + c] = max(0, lim[c] - tot([t for t in ex if t["c"] == c]) - sum(s["a"] for d, s in coming if d < m0 + dim and not income(s) and filed(s) == c)) / (left + 1)
r = nums["round"]; mine["money change"] = sum((lambda u: 0 if u < .005 else u)(math.ceil(t["a"] / r - 1e-9) * r - t["a"]) for t in tx if t["t"] == "Expense" and t["p"] == "Card" and not t["id"].startswith("sub-") and nums["round_from"] <= t["d"] <= T)
for k in S:
    if k.startswith("budget "): mine[k] = tot([t for t in ex if t["c"] == k[7:]])
mine["money subs"] = sum(monthly(s) for s in live if not income(s))
R = [t for t in tx if A <= t["d"] <= B]; inc = tot([t for t in R if t["t"] in ("Income", "Withdraw")]); out = tot([t for t in R if t["t"] in ("Expense", "Saving")]); mine["flow in"] = max(inc, out)
for k in S:
    if k.startswith("flow ") and k != "flow in": n = k[5:]; mine[k] = inc - out if n == "Left over" else tot([t for t in R if (t["t"] == "Expense" and t["c"] == n) or (t["t"] == "Saving" and t["pot"] == n)])
# weekday-adjusted correlations. Days in events that are left out don't count
off = {d for e in docs["events"]["l"] if not e["i"] for d in range(e["s"], (e["e"] or 10**6) + 1) if d <= T}; use = [d for d in range(first, T + 1) if d in active and d not in off]
def adj(k): v = {d: get[k](d) for d in use if get[k](d) is not None}; w = {i: st.mean([x for d, x in v.items() if wd(d) == i]) for i in range(1, 8)}; return {d: x - w[wd(d)] for d, x in v.items()}
def corr(a, b, lag): p = [(a[d], b[d + lag]) for d in a if d + lag in b]; mx = st.mean(x for x, _ in p); my = st.mean(y for _, y in p); return sum((x - mx) * (y - my) for x, y in p) / math.sqrt(sum((x - mx) ** 2 for x, _ in p) * sum((y - my) ** 2 for _, y in p))
skip = []
for k in S:
    if k.startswith(("tie ", "next ")):
        _, a, b = k.split()
        if a in get and b in get: mine[k] = corr(adj(a), adj(b), 0 if k[0] == "t" else 1)
        else: skip.append(k)
for k in S:
    if k.startswith(("worth ", "luck ")):
        w, a, b = k.split()
        if a not in get or b not in get: skip.append(k); continue
        x, y = adj(a), adj(b); like = lambda v: min(.99, max(0, corr(v, v, 1))); q = like(x) * like(y); n = len(set(x) & set(y)); eff = n * (1 - q) / (1 + q); r = corr(x, y, 0)
        mine[k] = eff if w == "worth" else math.erfc(math.sqrt(eff - 9) * math.atanh(abs(r)) / math.sqrt(2))
mine["median STEPS"] = st.median([v for _, v in vals("STEPS", A, B)])
for k, f, pre in (("steps", "STEPS", 10000), ("water", "WATER", 2500), ("mood", "MOOD", 7)): mine["goal " + k] = sum(v >= goal(k, d, pre) - 1e-9 for d, v in vals(f, T - 29, T))
bad = 0
for k, v in S.items():
    if k in skip: continue
    if k not in mine: print("not recalculated:", k); continue
    m = mine[k]
    if (v is None) != (m is None) or v is not None and abs(v - m) > 1e-6 * max(1, abs(v)): bad += 1; print(f"DIFFERENT {k}: app {v}, by hand {m}")
print(f"{len(S) - len(skip)} numbers compared, {bad} different, {len(skip)} need scores and were skipped"); sys.exit(1 if bad else 0)
