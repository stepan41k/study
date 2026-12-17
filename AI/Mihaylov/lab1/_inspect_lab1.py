import json, sys
sys.stdout.reconfigure(encoding='utf-8')
p = r'D:\Code\go\go1.22.2\src\sandbox\study_2\AI\Mihaylov\lab1\lab1_variant4_rukzak.ipynb'
nb = json.load(open(p, encoding='utf-8'))
for i, c in enumerate(nb['cells']):
    src = ''.join(c.get('source', []))
    if 2 <= i <= 15:
        print('=== CELL', i, c['cell_type'], '===')
        print(src)
        print()
