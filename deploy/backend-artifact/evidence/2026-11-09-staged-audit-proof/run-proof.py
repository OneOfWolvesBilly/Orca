import os, subprocess, pathlib, json, secrets, shutil, hashlib, xml.etree.ElementTree as ET
os.umask(0o077)
ROOT=pathlib.Path(os.environ['ORCA_PROOF_ROOT'])
SRC=pathlib.Path(os.environ['ORCA_SOURCE_ROOT'])
IMAGE='maven@sha256:c3c9d3ac4ce8431a3995c0318b8d390f448e693dd4fabc16e9b68d2e1f3d7b46'
DBIMAGE='mariadb@sha256:ae6119716edac6998ae85508431b3d2e666530ddf4e94c61a10710caec9b0f71'
NET='orca-audit-proof-20261108'
DB='orca-audit-proof-db-20261108'
VERSION='0.1.0'
def run(args, log=None, env=None, timeout=1800):
    with (ROOT/"commands.jsonl").open("a") as transcript:
        transcript.write(json.dumps({"args":args,"log":log})+"\n")
    if log:
        with (ROOT/log).open('w') as out:
            result=subprocess.run(args,stdout=out,stderr=subprocess.STDOUT,env=env,timeout=timeout)
        if result.returncode: raise RuntimeError('Failed stage: '+log)
        return ''
    return subprocess.check_output(args,stderr=subprocess.STDOUT,env=env,timeout=timeout,text=True).strip()
def docker_maven(args, phase, database=False):
    command=['docker','run','--rm','--network',NET,'-v',str(ROOT)+':'+str(ROOT)]
    if not database: command+=['-v',str(SRC)+':'+str(SRC),'-w',str(SRC)]
    else: command+=['-w',str(pathlib.Path(args[args.index('-f')+1]).parent)]
    if database: command+=['--env-file',str(ROOT/'consumer.env')]
    command+=[IMAGE,'mvn','-B','-ntp']+args
    run(command,phase)
def reports(path):
    return [{k:r.get(k) for k in ('name','tests','failures','errors','skipped')} for p in sorted(path.glob('TEST-*.xml')) for r in [ET.parse(p).getroot()]]
def main():
    commit=run(['git','-C',str(SRC),'rev-parse','HEAD'])
    assert commit=='f60772e357ac5086ecd40d7b8bf3b2c194e445a8'
    assert not run(['git','-C',str(SRC),'status','--porcelain'])
    info=json.loads(run(['docker','image','inspect',IMAGE]))[0]
    runtime=run(['docker','run','--rm','--network','none',IMAGE,'java','-version'])
    assert 'version "21.' in runtime
    (ROOT/'java-version.txt').write_text(runtime+'\n')
    (ROOT/'image.json').write_text(json.dumps({'mavenImage':info['Id'],'mavenDigests':info['RepoDigests'],'databaseImage':DBIMAGE},indent=2)+'\n')
    print('Java 21 image and committed source confirmed',flush=True)
    run(['docker','network','create',NET])
    secret=secrets.token_hex(24)
    (ROOT/'database.env').write_text('MARIADB_ROOT_PASSWORD='+secret+'\nMARIADB_DATABASE=orca_proof\nMARIADB_USER=orca_proof\nMARIADB_PASSWORD='+secret+'\n')
    (ROOT/'consumer.env').write_text('SPRING_DATASOURCE_URL=jdbc:mariadb://'+DB+':3306/orca_proof\nSPRING_DATASOURCE_DRIVER_CLASS_NAME=org.mariadb.jdbc.Driver\nSPRING_DATASOURCE_USERNAME=orca_proof\nSPRING_DATASOURCE_PASSWORD='+secret+'\n')
    for name in ('database.env','consumer.env'): (ROOT/name).chmod(0o600)
    run(['docker','run','-d','--name',DB,'--network',NET,'--env-file',str(ROOT/'database.env'),'--tmpfs','/var/lib/mysql',DBIMAGE])
    import time
    for attempt in range(60):
        try:
            run(['docker','exec',DB,'healthcheck.sh','--connect','--innodb_initialized'],timeout=10);break
        except subprocess.CalledProcessError: time.sleep(1)
    else: raise RuntimeError('Database readiness timeout')
    def sql(query):
        return run(['docker','exec',DB,'sh','-c','MYSQL_PWD="$MARIADB_PASSWORD" mariadb -u "$MARIADB_USER" "$MARIADB_DATABASE" --batch --skip-column-names -e "$1"','sh',query])
    dbversion=sql('SELECT VERSION()')
    assert dbversion.startswith('11.8.3-')
    assert sql('SHOW TABLES')==''
    (ROOT/'database-before.txt').write_text('version='+dbversion+'\ntable-count=0\n')
    print('MariaDB '+dbversion+' ready; empty disposable schema confirmed',flush=True)
    docker_maven(['-Dmaven.repo.local='+str(ROOT/'build-cache'),'test'],'reactor.log')
    (ROOT/'reactor-results.json').write_text(json.dumps(reports(SRC/'orca_backend/target/surefire-reports')+reports(SRC/'minimal_consumer_fixture/target/surefire-reports'),indent=2)+'\n')
    print('Java 21 reactor tests passed',flush=True)
    # The committed guarded builder invokes Maven in the isolated Java 21 image.
    wrapper=ROOT/'maven-build.sh'
    wrapper.write_text('#!/bin/sh\nexec docker run --rm --network '+NET+' -v '+str(ROOT)+':'+str(ROOT)+' -v '+str(SRC)+':'+str(SRC)+' -w '+str(SRC)+' '+IMAGE+' mvn -B -ntp -Dmaven.repo.local='+str(ROOT/'build-cache')+' "$@"\n')
    wrapper.chmod(0o700)
    env=os.environ.copy();env.update(ORCA_RELEASE_MAVEN_COMMAND=str(wrapper),ORCA_RELEASE_VERIFIED_JAVA_RUNTIMES=runtime.splitlines()[0],ORCA_RELEASE_VERIFIED_DATABASE_VERSIONS='MariaDB '+dbversion)
    run(['sh',str(SRC/'deploy/backend-artifact/bin/build-release-candidate.sh'),VERSION,str(ROOT/'candidate')],'build.log',env)
    print('Committed candidate built; manifest retained',flush=True)
    checks=SRC/'deploy/backend-artifact/bin/verify_artifact.py'
    manifest=ROOT/'candidate/orca-release-evidence.json'
    snapshots=[]
    for iteration in (1,2):
        consumer=ROOT/('consumer-'+str(iteration)); cache=ROOT/('consumer-cache-'+str(iteration))
        assert not consumer.exists() and not cache.exists()
        shutil.copytree(SRC/'deploy/backend-artifact/consumer-fixture',consumer,ignore=shutil.ignore_patterns('target','*.class','*.jar'))
        cache.mkdir()
        assert not list(cache.iterdir())
        run(['docker','run','--rm','--network','none','-v',str(ROOT)+':'+str(ROOT),'-v',str(SRC)+':'+str(SRC),IMAGE,'java',str(SRC/'deploy/backend-artifact/bin/ConsumerSourceBoundary.java'),str(consumer/'src')],'source-guard-'+str(iteration)+'.log')
        docker_maven(['-C','-f',str(consumer/'pom.xml'),'-Dmaven.repo.local='+str(cache),'-Dorca.version='+VERSION,'-Dorca.repository.url=file://'+str(ROOT/'candidate'),'test'],'consumer-'+str(iteration)+'.log',database=True)
        run(['python3',str(checks),'verify',str(cache),VERSION,str(manifest)],'inventory-'+str(iteration)+'.log')
        run(['python3',str(checks),'check-results',str(consumer),str(manifest),str(ROOT/('consumer-result-'+str(iteration)+'.json'))],'reports-'+str(iteration)+'.log')
        history=sql('SELECT installed_rank,version,description,type,script,checksum,success FROM flyway_schema_history ORDER BY installed_rank')
        snapshots.append(history)
        (ROOT/('migration-history-'+str(iteration)+'.txt')).write_text(history+'\n')
        print('Independent consumer '+str(iteration)+' passed: audit 6, compilation 3, auth/migration 4',flush=True)
    assert snapshots[0]==snapshots[1]
    assert len(snapshots[0].splitlines())==8
    (ROOT/'runtime-result.json').write_text(json.dumps({'evidenceLevel':'staged','sourceCommit':commit,'version':VERSION,'java':runtime,'database':dbversion,'springBoot':'4.0.1','emptySchemaBeforeFirstStartup':True,'independentApplicationStarts':2,'freshMavenRepositories':2,'unchangedMigrationHistory':True,'migrationCount':8,'published':False},indent=2)+'\n')
    print('PASS: staged Java 21/MariaDB matrix; two real application starts; migration history unchanged',flush=True)
if __name__=='__main__':
    try: main()
    except Exception as error:
        print(type(error).__name__+': stage failed; inspect protected logs locally',flush=True)
        raise SystemExit(1)
