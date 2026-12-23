import hashlib, json, os, pathlib, shutil, sys, zipfile, warnings
from pathlib import Path
sys.path.insert(0, 'deploy/backend-artifact/bin')
import verify_artifact as v
root=Path(os.environ['D'])
ev=root/'evidence'
version=os.environ['VERSION']
manifest=root/'candidate/orca-release-evidence.json'
repo=root/'controls'
base=repo/'io/github/oneofwolvesbilly/orca'
original=root/'empty-resolved'/version
target=base/version
expected=v.read_manifest(manifest,version)
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest()
assert expected['sourceCommit']=='b68b9631b74158c110bd18dad5b6618f44d73cdd'
assert expected['evidenceLevel']=='staged'
inventory={}
for suffix,ext in [('.jar','.class'),('-sources.jar','.java'),('-javadoc.jar','.html')]:
    with zipfile.ZipFile(original/('orca-'+version+suffix)) as jar:
        members=set(jar.namelist())
        inventory[suffix]=sorted(x.replace('.','/')+ext for x in v.PUBLIC_API)
        assert len(inventory[suffix])==16 and set(inventory[suffix])<=members
        if suffix=='.jar':
            inventory['migrations']={n:hashlib.sha256(jar.read(n)).hexdigest() for n in sorted(members) if n.startswith('db/migration/') and n.endswith('.sql')}
            assert len(inventory['migrations'])==8
            assert all(sha(Path('orca_backend/src/main/resources')/name)==digest for name,digest in inventory['migrations'].items())
inventory['migrations']=[dict(path=name,sha256=value) for name,value in inventory['migrations'].items()]
(ev/'inventory.json').write_text(json.dumps(inventory,indent=2)+'\n')
cases=['control','missing-component','corrupt-jar','wrong-pom','duplicate-entry','multiple-versions','wrong-origin','wrong-source','wrong-runtime','wrong-hash','missing-auth','missing-audit','missing-access-binary','missing-access-source','missing-access-doc','leaked-fixture','bad-api']
results={}
for case in cases:
    if repo.exists(): shutil.rmtree(repo)
    shutil.copytree(original,target)
    jar=target/f'orca-{version}.jar'
    check=manifest
    data=json.loads(manifest.read_text())
    if case=='missing-component': jar.unlink()
    elif case=='corrupt-jar': jar.write_bytes(b'corrupt')
    elif case=='wrong-pom':
        pom=jar.with_suffix('.pom')
        prev=pom.read_text()
        changed=prev.replace(f'<version>{version}</version>','<version>0.0.9876</version>')
        assert changed!=prev
        pom.write_text(changed)
    elif case=='duplicate-entry':
        with zipfile.ZipFile(jar,'a') as z: z.writestr('META-INF/MANIFEST.MF','duplicate')
    elif case=='multiple-versions': (base/'0.0.9876').mkdir()
    elif case=='wrong-origin': (target/'_remote.repositories').write_text(jar.name+'>central=\n')
    elif case=='wrong-source': data['sourceCommit']='0'*40
    elif case=='wrong-runtime': data['compatibility']['java.verified-runtimes']='unverified'
    elif case=='wrong-hash': data['sha256'][jar.name]='0'*64
    elif case!='control':
        if case=='missing-access-source': jar=target/f'orca-{version}-sources.jar'
        if case=='missing-access-doc': jar=target/f'orca-{version}-javadoc.jar'
        with zipfile.ZipFile(jar) as z: entries={name:z.read(name) for name in z.namelist()}
        if case=='leaked-fixture': entries['io/github/oneofwolvesbilly/accessfixture/Recorder.class']=b'test'
        elif case=='bad-api':
            value=data['compatibility']['access.public-api']
            entries[v.METADATA]=entries[v.METADATA].replace(value.encode(),b'wrong')
            data['compatibility']['access.public-api']='wrong'
        else:
            name={'missing-auth':'AuthenticatedActor.class','missing-audit':'AuditRecord.class','missing-access-binary':'AccessGate.class','missing-access-source':'AccessGate.java','missing-access-doc':'AccessGate.html'}[case]
            del entries[next(k for k in entries if k.endswith("/" + name) and "/class-use/" not in k)]
        with zipfile.ZipFile(jar,'w') as z:
            for name,content in entries.items(): z.writestr(name,content)
        data['sha256'][jar.name]=sha(jar)
    if data!=expected:
        check=repo/'test-manifest.json'
        check.write_text(json.dumps(data))
    try: v.verify(repo,version,check)
    except (ValueError,zipfile.BadZipFile) as e:
        assert case!='control'
        results[case]=str(e)
    else:
        assert case=='control',case
        results[case]='accepted'
(ev/'negative-components.json').write_text(json.dumps(results,indent=2)+'\n')
print('Positive control accepted and',len(results)-1,'altered copies rejected')
