import os
from pathlib import Path
import subprocess,json
root=Path(os.environ['ORCA_PROOF_ROOT'])
cache=root/'missing-artifact-cache'; cache.mkdir(); assert not list(cache.iterdir())
image='maven@sha256:c3c9d3ac4ce8431a3995c0318b8d390f448e693dd4fabc16e9b68d2e1f3d7b46'
cmd=['docker','run','--rm','-v',str(root)+':'+str(root),'-w',str(root/'consumer-3'),image,'mvn','-B','-ntp','-C','-Dmaven.repo.local='+str(cache),'-Dorca.version=0.0.20261109','-Dorca.repository.url=file://'+str(root/'candidate'),'test-compile']
(root/'missing-artifact-command.json').write_text(json.dumps(cmd,indent=2)+'\n')
with (root/'missing-artifact.log').open('w') as out: result=subprocess.run(cmd,stdout=out,stderr=subprocess.STDOUT,timeout=900)
log=(root/'missing-artifact.log').read_text()
assert result.returncode!=0 and 'Could not find artifact io.github.oneofwolvesbilly:orca:' in log and '0.0.20261109' in log
(root/'missing-artifact-result.json').write_text(json.dumps({'expectedRejection':True,'version':'0.0.20261109','freshMavenRepository':True,'exitCode':result.returncode,'publishedProof':False},indent=2)+'\n')
print('PASS: absent staged coordinate rejected with a fresh repository')
