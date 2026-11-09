import os
from pathlib import Path
import subprocess,json
r=Path(os.environ['ORCA_PROOF_ROOT'])
s=Path(os.environ['ORCA_SOURCE_ROOT'])
image='maven@sha256:c3c9d3ac4ce8431a3995c0318b8d390f448e693dd4fabc16e9b68d2e1f3d7b46'
def run(args): return subprocess.check_output(args,stderr=subprocess.STDOUT,text=True).strip()
run(['docker','run','--rm','--network','none','-v',str(s)+':/source:ro',image,'java','/source/deploy/backend-artifact/bin/ConsumerSourceBoundary.java','/source/deploy/backend-artifact/consumer-fixture/src'])
query='SELECT installed_rank,version,description,type,script,checksum,success FROM flyway_schema_history ORDER BY installed_rank'
history=run(['docker','exec','orca-audit-proof-db-20261108','sh','-c','MYSQL_PWD="$MARIADB_PASSWORD" mariadb -u "$MARIADB_USER" "$MARIADB_DATABASE" --batch --skip-column-names -e "$1"','sh',query])
assert history==(r/'migration-history-1.txt').read_text().strip()
(r/'migration-history-final.txt').write_text(history+'\n')
run(['docker','stop','orca-audit-proof-db-20261108'])
run(['docker','rm','-v','orca-audit-proof-db-20261108'])
run(['docker','network','rm','orca-audit-proof-20261108'])
for name in ('database.env','consumer.env'): (r/name).unlink()
(r/'cleanup-result.json').write_text(json.dumps({'java21SourceGuard':'passed','finalMigrationHistoryUnchanged':True,'dedicatedContainerRemoved':True,'dedicatedNetworkRemoved':True,'temporaryCredentialFilesRemoved':True,'existingContainersAndVolumesUntouched':True},indent=2)+'\n')
print('PASS: final Java21 source guard and migration history; dedicated runtime removed')
