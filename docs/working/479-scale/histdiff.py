import sys, re
def load(p):
    d = {}
    for line in open(p):
        m = re.match(r'\s*(\d+)\s+([\d.]+) MB\s+(.+)$', line)
        if m: d[m.group(3)] = (int(m.group(1)), float(m.group(2)))
    return d
a, b = load(sys.argv[1]), load(sys.argv[2])
rows = []
for k in set(a) | set(b):
    ca, ma = a.get(k, (0, 0.0)); cb, mb = b.get(k, (0, 0.0))
    rows.append((mb - ma, cb - ca, ca, cb, k))
rows.sort(reverse=True)
for dm, dc, ca, cb, k in rows[:int(sys.argv[3])]:
    print(f"{dm:+7.2f} MB {dc:+8d}  ({ca} -> {cb})  {k}")
