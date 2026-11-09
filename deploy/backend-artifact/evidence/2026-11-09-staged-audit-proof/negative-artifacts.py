import os
from pathlib import Path
import shutil, importlib.util, json, zipfile
ROOT=Path(os.environ['ORCA_PROOF_ROOT'])
spec=importlib.util.spec_from_file_location('verify',str(Path(os.environ['ORCA_SOURCE_ROOT'])/'deploy/backend-artifact/bin/verify_artifact.py'))
v=importlib.util.module_from_spec(spec); spec.loader.exec_module(v)
version='0.1.0'; manifest=ROOT/'candidate/orca-release-evidence.json'
original=ROOT/'consumer-cache-1/io/github/oneofwolvesbilly/orca/0.1.0'
cases=['missing-component','corrupt-jar','changed-pom','missing-audit-class','duplicate-archive-entry','conflicting-version','wrong-origin','wrong-source','wrong-runtime','wrong-hash']
results=[]
for name in cases:
    repo=ROOT/'negative-artifacts'/name; dest=repo/'io/github/oneofwolvesbilly/orca/0.1.0'
    shutil.copytree(original,dest)
    jar=dest/'orca-0.1.0.jar'; expected=manifest
    if name=='missing-component': jar.unlink()
    elif name=='corrupt-jar': jar.write_bytes(b'not a zip file')
    elif name=='changed-pom':
        pom=dest/'orca-0.1.0.pom'; pom.write_text(pom.read_text().replace('<version>0.1.0</version>','<version>0.1.1</version>'))
    elif name=='missing-audit-class':
        with zipfile.ZipFile(jar) as z: contents={n:z.read(n) for n in z.namelist() if not n.endswith('/AuditActorId.class')}
        with zipfile.ZipFile(jar,'w') as z:
            for n,b in contents.items(): z.writestr(n,b)
    elif name=='duplicate-archive-entry':
        with zipfile.ZipFile(jar,'a') as z: z.writestr('META-INF/MANIFEST.MF',b'duplicate')
    elif name=='conflicting-version': (dest.parent/'0.1.1').mkdir()
    elif name=='wrong-origin': (dest/'_remote.repositories').write_text('orca-0.1.0.jar>=\n')
    else:
        data=json.loads(manifest.read_text())
        if name=='wrong-source': data['sourceCommit']='0'*40
        elif name=='wrong-runtime': data['compatibility']['java.verified-runtimes']='UNVERIFIED'
        else: data['sha256']['orca-0.1.0.jar']='0'*64
        expected=repo/'mutated-expectation.json'; expected.write_text(json.dumps(data))
    try: v.verify(repo,version,expected)
    except Exception as e: results.append({'case':name,'rejected':True,'reason':str(e)})
    else: raise AssertionError(name+' incorrectly accepted')
(ROOT/'negative-artifact-results.json').write_text(json.dumps(results,indent=2)+'\n')
print('PASS: all 10 actual-component negative controls rejected')
