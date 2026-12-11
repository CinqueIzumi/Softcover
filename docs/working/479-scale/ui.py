"""Usage: python3 -I ui.py <uiautomator dump.xml> [text]  — lists labelled nodes, or prints the centre of the first matching one."""
import re, sys, xml.etree.ElementTree as ET
nodes = []
for n in ET.parse(sys.argv[1]).iter('node'):
    label = n.get('text') or n.get('content-desc') or ''
    if label:
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', n.get('bounds')))
        nodes.append((label, (x1 + x2) // 2, (y1 + y2) // 2))
if len(sys.argv) > 2:
    hit = next((n for n in nodes if sys.argv[2].lower() in n[0].lower()), None)
    print(f'{hit[1]} {hit[2]}' if hit else '')
else:
    for label, x, y in nodes:
        print(f'{x:5} {y:5}  {label[:70]!r}')
