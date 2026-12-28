#!/usr/bin/env python3
"""Query public OSV advisories for the resolved runtime dependencies; uploads coordinates only."""
from pathlib import Path
from urllib.request import Request, urlopen
import json
import sys

root = Path(__file__).resolve().parents[1]
source = root / '.build/runtime-dependencies.txt'
if not source.exists():
    sys.exit('Generate .build/runtime-dependencies.txt with Maven dependency:list -DincludeScope=runtime -DoutputFile=.build/runtime-dependencies.txt first.')
packages = []
for line in source.read_text().splitlines():
    fields = line.strip().split(' -- ')[0].split(':')
    if len(fields) in (5, 6) and fields[2] == 'jar' and fields[-1].strip() in ('compile', 'runtime'):
        packages.append({'ecosystem': 'Maven', 'name': fields[0] + ':' + fields[1], 'version': fields[-2]})
packages += json.loads((root / 'config/vendor-dependencies.json').read_text())
if not packages:
    sys.exit('No runtime dependencies were parsed; audit not performed.')
queries = [{'package': {'ecosystem': p['ecosystem'], 'name': p['name']}, 'version': p['version']} for p in packages]
request = Request('https://api.osv.dev/v1/querybatch', data=json.dumps({'queries': queries}).encode(), headers={'Content-Type': 'application/json'})
try:
    with urlopen(request, timeout=45) as response:
        results = json.load(response)['results']
    if len(results) != len(packages):
        raise ValueError('Incomplete OSV response')
    findings = [{'package': package, 'advisories': result.get('vulns', [])} for package, result in zip(packages, results) if result.get('vulns')]
    report = {'source': 'https://api.osv.dev/v1/querybatch', 'scope': 'Resolved Maven runtime JARs and declared vendored npm package versions; not a complete embedded JavaScript SBOM', 'packages_checked': len(packages), 'packages': packages, 'findings': findings}
    destination = root / 'target/dependency-audit.json'
    destination.parent.mkdir(exist_ok=True)
    destination.write_text(json.dumps(report, indent=2) + '\n')
except Exception as error:
    sys.exit('Dependency audit could not complete: ' + str(error))
print('OSV audit:', len(packages), 'runtime packages checked;', len(findings), 'package(s) with known advisories.')
for finding in findings:
    p = finding['package']
    print(p['name'], p['version'], ', '.join(v['id'] for v in finding['advisories']))
sys.exit(1 if findings else 0)
