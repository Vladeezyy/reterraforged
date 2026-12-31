#!/usr/bin/env python3
"""The structures or natural spawns of mods in a ReTerraForged world against a vanilla one ("rtf modcompat", MODCOMPAT of
servertest.sh): comparemods.py <rtf file> <vanilla file>. Lists what is only in the vanilla world, much rarer, or placed worse."""
import re, sys


def load(path):
    out = {}
    for line in open(path):
        if line.startswith('#'):
            continue
        name, rest = line.split(' ', 1)
        out[name] = dict(re.findall(r'([a-z/]+)=(\S+)', rest))
    return out


def floating(d):
    m = re.match(r'(\d+)/(\d+)/(\d+)@', d.get('floating/buried/pieces', ''))
    return tuple(map(int, m.groups())) if m else None


rtf, van = load(sys.argv[1]), load(sys.argv[2])
structures = 'places' in next(iter(rtf.values()))
mods = {}
for name in sorted(rtf.keys() | van.keys()):
    a, b = rtf.get(name, {}), van.get(name, {})
    m = mods.setdefault(name.split(':')[0], [0] * 5)
    key = (lambda d: int(d.get('found', 0))) if structures else (lambda d: int(d.get('surface', 0)) + int(d.get('below', 0)))
    x, y = key(a), key(b)
    m[0] += 1; m[1] += x > 0; m[2] += y > 0; m[3] += x; m[4] += y
    notes = []
    if y and not x:
        notes.append('ONLY VANILLA')
    elif x and not y:
        notes.append('only rtf')
    elif y >= 8 and x < y / 3:
        notes.append('rarer')
    if structures:
        for d, who in ((a, 'rtf'), (b, 'vanilla')):
            f = floating(d)
            if f and max(f[:2]) > max(1, f[2] // 5):
                notes.append(f'{who} floating/buried {f[0]}/{f[1]} of {f[2]}')
            if d.get('errors', '0') != '0' or d.get('floating/buried/pieces', '').startswith('ERROR'):
                notes.append(f'{who} errors')
    elif a.get('error', '-') != '-':
        notes.append('error ' + a['error'])
    if notes:
        print(f'{name}: rtf {x}, vanilla {y}; {"; ".join(notes)}; rtf {a}; vanilla {b}' if '-v' in sys.argv else f'{name}: rtf {x}, vanilla {y}; {"; ".join(notes)}')
print('mod: kinds, in rtf, in vanilla, total rtf, total vanilla')
for mod, m in mods.items():
    print(f'  {mod}:', *m)
