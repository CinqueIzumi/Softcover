"""Minimal HPROF (J2SE format, after hprof-conv) parser.

Usage: python3 -I hprof_hist.py <dump.hprof> [top N] [--refs ClassSubstring]

Prints a per-class histogram (instance count, shallow bytes) of objects reachable
from GC roots. With --refs, also prints which classes/fields reference instances of
classes whose name contains the substring.
"""
import struct
import sys
from collections import defaultdict

BASIC = {2: 0, 4: 1, 5: 2, 6: 4, 7: 8, 8: 1, 9: 2, 10: 4, 11: 8}  # 2 = object (id size)
PRIM_NAME = {4: 'boolean[]', 5: 'char[]', 6: 'float[]', 7: 'double[]', 8: 'byte[]', 9: 'short[]', 10: 'int[]', 11: 'long[]'}


def main():
    path = sys.argv[1]
    top = int(sys.argv[2]) if len(sys.argv) > 2 and not sys.argv[2].startswith('--') else 40
    refs_of = sys.argv[sys.argv.index('--refs') + 1] if '--refs' in sys.argv else None

    data = open(path, 'rb').read()
    p = data.index(b'\0') + 1
    idsz = struct.unpack_from('>I', data, p)[0]
    p += 12
    BASIC[2] = idsz
    rid = (lambda o: struct.unpack_from('>I', data, o)[0]) if idsz == 4 else (lambda o: struct.unpack_from('>Q', data, o)[0])

    strings = {}
    class_name = {}  # class obj id -> name
    class_super = {}
    class_fields = {}  # class id -> [(name_id, type)]
    class_isize = {}
    objs = {}  # obj id -> (class id or pseudo-name, shallow size, refs list)
    roots = set()

    n = len(data)
    while p < n:
        tag = data[p]
        length = struct.unpack_from('>I', data, p + 5)[0]
        body = p + 9
        end = body + length
        if tag == 0x01:
            sid = rid(body)
            strings[sid] = data[body + idsz:end].decode('utf-8', 'replace')
        elif tag == 0x02:
            cid = rid(body + 4)
            nid = rid(body + 8 + idsz)
            class_name[cid] = nid
        elif tag in (0x0c, 0x1c):
            q = body
            while q < end:
                st = data[q]
                q += 1
                if st == 0xff:
                    roots.add(rid(q)); q += idsz
                elif st in (0x01,):
                    roots.add(rid(q)); q += 2 * idsz
                elif st in (0x02, 0x03):
                    roots.add(rid(q)); q += idsz + 8
                elif st == 0x04:
                    roots.add(rid(q)); q += idsz + 4
                elif st in (0x05, 0x07):
                    roots.add(rid(q)); q += idsz
                elif st == 0x06:
                    roots.add(rid(q)); q += idsz + 4
                elif st == 0x08:
                    roots.add(rid(q)); q += idsz + 8
                elif st == 0x20:
                    cid = rid(q); q += idsz + 4
                    sup = rid(q); q += idsz
                    q += idsz * 5
                    isize = struct.unpack_from('>I', data, q)[0]; q += 4
                    cp = struct.unpack_from('>H', data, q)[0]; q += 2
                    for _ in range(cp):
                        q += 2
                        t = data[q]; q += 1 + BASIC[t]
                    ns = struct.unpack_from('>H', data, q)[0]; q += 2
                    srefs = []
                    for _ in range(ns):
                        q += idsz
                        t = data[q]; q += 1
                        if t == 2:
                            srefs.append(rid(q))
                        q += BASIC[t]
                    ni = struct.unpack_from('>H', data, q)[0]; q += 2
                    fl = []
                    for _ in range(ni):
                        fn = rid(q); q += idsz
                        t = data[q]; q += 1
                        fl.append((fn, t))
                    class_super[cid] = sup
                    class_fields[cid] = fl
                    class_isize[cid] = isize
                    objs[cid] = ('<class>', 0, srefs)
                elif st == 0x21:
                    oid = rid(q); q += idsz + 4
                    cid = rid(q); q += idsz
                    ln = struct.unpack_from('>I', data, q)[0]; q += 4
                    objs[oid] = (cid, ln + 8, q)  # refs resolved lazily from field layout
                    q += ln
                elif st == 0x22:
                    oid = rid(q); q += idsz + 4
                    cnt = struct.unpack_from('>I', data, q)[0]; q += 4
                    acid = rid(q); q += idsz
                    elems = [rid(q + i * idsz) for i in range(cnt)]
                    q += cnt * idsz
                    objs[oid] = (('arr', acid), 16 + cnt * idsz, elems)
                elif st == 0x23:
                    oid = rid(q); q += idsz + 4
                    cnt = struct.unpack_from('>I', data, q)[0]; q += 4
                    t = data[q]; q += 1
                    sz = cnt * BASIC[t]
                    q += sz
                    objs[oid] = (('prim', t), 16 + sz, ())
                else:
                    raise SystemExit('unknown subtag %x at %d' % (st, q))
        p = end

    def cname(cid):
        if isinstance(cid, tuple):
            if cid[0] == 'prim':
                return PRIM_NAME[cid[1]]
            return cname(cid[1]).rstrip(';') + ' (array)' if cid[1] in class_name else 'Object[]'
        if cid == '<class>':
            return '<class>'
        return strings.get(class_name.get(cid), '?%x' % cid)

    layout_cache = {}

    def layout(cid):
        if cid in layout_cache:
            return layout_cache[cid]
        out = []
        c = cid
        while c and c in class_fields:
            out.extend(class_fields[c])
            c = class_super.get(c)
        layout_cache[cid] = out
        return out

    def refs(oid):
        cid, _, extra = objs[oid]
        if isinstance(cid, tuple) or cid == '<class>':
            return [(None, r) for r in extra]
        q = extra
        out = []
        for fn, t in layout(cid):
            if t == 2:
                out.append((fn, rid(q)))
            q += BASIC[t]
        return out

    # Reachability from roots.
    seen = set()
    stack = [r for r in roots if r in objs]
    while stack:
        o = stack.pop()
        if o in seen:
            continue
        seen.add(o)
        for _, r in refs(o):
            if r and r in objs and r not in seen:
                stack.append(r)

    hist = defaultdict(lambda: [0, 0])
    total = 0
    for o in seen:
        cid, sz, _ = objs[o]
        h = hist[cname(cid)]
        h[0] += 1
        h[1] += sz
        total += sz
    print('reachable objects %d, shallow bytes %.1f MB' % (len(seen), total / 1e6))
    for name, (c, b) in sorted(hist.items(), key=lambda kv: -kv[1][1])[:top]:
        print('%9d  %8.2f MB  %s' % (c, b / 1e6, name))

    if refs_of:
        print('\n-- referrers of *%s* (reachable) --' % refs_of)
        targets = {o for o in seen if refs_of in cname(objs[o][0])}
        by = defaultdict(int)
        for o in seen:
            for fn, r in refs(o):
                if r in targets:
                    by[(cname(objs[o][0]), strings.get(fn, '[]') if fn else '[]')] += 1
        for (k, f), v in sorted(by.items(), key=lambda kv: -kv[1])[:30]:
            print('%8d  %s.%s' % (v, k, f))


main()
