#!/usr/bin/env bash
# Generates docs/maven-modules.puml (C4-PlantUML) from the REAL Maven dependency graph,
# then renders it to docs/maven-modules.png. Re-run after changing any pom.xml.
set -euo pipefail
cd "$(dirname "$0")/.."

# 1) ask Maven: one DOT file per module, keeping only our own artifacts (groupId victor.training)
#    'package' in the same call lets dependency:tree resolve sibling modules from the reactor
mvn -q -DskipTests package dependency:tree \
    -Dincludes=victor.training -DoutputType=dot -DoutputFile=target/maven-deps.dot

# 2) turn the edges of all those DOT files into a C4 diagram
python3 - docs/maven-modules.puml $(find . -path '*/target/maven-deps.dot' -not -path './target/*' | sort) <<'EOF'
import re, sys
out, dots = sys.argv[1], sys.argv[2:]
edges, modules = set(), set()
art = lambda s: s.split(':')[1]  # "victor.training:order-impl:jar:1.0:compile" -> "order-impl"
for f in dots:
    for a, b in re.findall(r'"([^"]+)"\s*->\s*"([^"]+)"', open(f).read()):
        edges.add((art(a), art(b)))
    root = re.search(r'digraph\s+"([^"]+)"', open(f).read())
    if root: modules.add(art(root.group(1)))
modules |= {m for e in edges for m in e}
# hidden, as they only clutter the picture:
# - 'app' just assembles all -impl jars into the runnable application
# - 'shared' is used by (almost) everyone
HIDDEN = {'app', 'shared'}
edges = {(a, b) for a, b in edges if a not in HIDDEN and b not in HIDDEN}
modules -= HIDDEN

alias = lambda m: m.replace('-', '_')
groups = {}  # catalog-api, catalog-impl -> boundary "catalog"
for m in sorted(modules):
    g = re.sub(r'-(api|impl)$', '', m)
    groups.setdefault(g, []).append(m)

lines = ['@startuml', '!include <C4/C4_Component>', '',
         'title Maven modules, without app and shared (generated from mvn dependency:tree by docs/generate-maven-modules-diagram.sh)', '',
         'LAYOUT_TOP_DOWN()', '']
for g, ms in groups.items():
    if len(ms) == 1 and ms[0] == g:  # a module without -api/-impl split
        lines.append(f'Component({alias(g)}, "{g}", "jar")')
    else:
        lines.append(f'Container_Boundary({alias(g)}_folder, "{g}/") {{')
        for m in ms:
            kind = 'API: interfaces, events, DTOs' if m.endswith('-api') else 'implementation'
            lines.append(f'  Component({alias(m)}, "{m}", "jar", "{kind}")')
        lines.append('}')
lines.append('')
for a, b in sorted(edges):
    lines.append(f'Rel({alias(a)}, {alias(b)}, "depends on")')
lines += ['', '@enduml', '']
open(out, 'w').write('\n'.join(lines))
print(f'{out}: {len(modules)} modules, {len(edges)} dependencies')
EOF

# 3) render
plantuml -tpng docs/maven-modules.puml
echo "docs/maven-modules.png"
