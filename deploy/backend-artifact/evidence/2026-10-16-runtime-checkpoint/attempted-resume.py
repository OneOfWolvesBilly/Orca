import importlib.util
spec=importlib.util.spec_from_file_location("proof", "/private/tmp/orca-audit-proof-20261015/run-proof.py")
p=importlib.util.module_from_spec(spec);spec.loader.exec_module(p)
globals().update({k:v for k,v in vars(p).items() if not k.startswith("__")})
commit=run(['git','-C',str(SRC),'rev-parse','HEAD'])
runtime=(ROOT/'java-version.txt').read_text().strip()
def sql(query):
    return run(['docker','exec',DB,'sh','-c','MYSQL_PWD="$MARIADB_PASSWORD" mariadb -u "$MARIADB_USER" "$MARIADB_DATABASE" --batch --skip-column-names -e "$1"','sh',query])
dbversion=sql('SELECT VERSION()')
assert sql('SHOW TABLES')==''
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
