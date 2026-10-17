import importlib.util, sys
spec=importlib.util.spec_from_file_location('proof','/private/tmp/orca-audit-proof-20261015/run-proof.py')
p=importlib.util.module_from_spec(spec);spec.loader.exec_module(p)
phase=sys.argv[1]
args=['-f',str(p.SRC/'orca_backend/pom.xml'),'-Dmaven.repo.local='+str(p.ROOT/'build-cache'),'-Dtest=PasswordLoginUseCaseTest,PasswordLoginWebIntegrationTest','test']
if phase=='red':
    try: p.docker_maven(args,'precision-red.log')
    except RuntimeError:
        log=(p.ROOT/'precision-red.log').read_text()
        assert 'Failures: 3' in log and 'Errors: 0' in log
        print('RED confirmed: persisted precision, missing persisted result, exact HTTP expiry')
    else: raise AssertionError('Expected regression failures')
elif phase=='green':
    p.docker_maven(['-Dmaven.repo.local='+str(p.ROOT/'build-cache'),'test'],'precision-green-reactor.log')
    print('GREEN: full Java 21 reactor')
elif phase=='mariadb':
    p.run(['docker','run','--rm','--network',p.NET,'-v',str(p.ROOT)+':'+str(p.ROOT),'-v',str(p.SRC)+':'+str(p.SRC),'-w',str(p.SRC),'--env-file',str(p.ROOT/'consumer.env'),p.IMAGE,'mvn','-B','-ntp']+args,'precision-green-mariadb.log')
    print('GREEN: Java 21/MariaDB precision regression and login web tests (repository-local only)')
else: raise SystemExit('Unknown phase')
