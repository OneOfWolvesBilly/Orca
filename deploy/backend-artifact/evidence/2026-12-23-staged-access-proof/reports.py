from pathlib import Path
import sys,json,xml.etree.ElementTree as ET
out=Path(sys.argv[1])
suites={}
for directory in sys.argv[2:]:
    for file in sorted(Path(directory).glob('TEST-*.xml')):
        r=ET.parse(file).getroot()
        name=r.get('name')
        assert name not in suites
        counts={k:int(r.get(k)) for k in ['tests','failures','errors','skipped']}
        cases=[c.get('name') for c in r.findall('testcase')]
        assert counts['tests']==len(cases) and not any(counts[k] for k in ['errors','skipped','failures'])
        suites[name]=dict(**counts,cases=cases)
assert suites
out.write_text(json.dumps(suites,indent=2)+'\n')
print(len(suites),sum(s['tests'] for s in suites.values()))
