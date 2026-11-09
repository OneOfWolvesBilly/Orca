import os
from pathlib import Path
import subprocess,json
r=Path(os.environ['ORCA_PROOF_ROOT'])
image='eclipse-temurin@sha256:2a996a534890f1bee252fab23a0c01e773e9e1dc0e4700e8f0f6a2697c6cbf76'
base=['docker','run','--rm','--network','none','-v',str(r/'candidate')+':/candidate:ro',image]
version=subprocess.check_output(base+['java','-version'],stderr=subprocess.STDOUT,text=True)
cmd=base+['java','-cp','/candidate/io/github/oneofwolvesbilly/orca/0.1.0/orca-0.1.0.jar','io.github.oneofwolvesbilly.orca.referencecore.application.AuditActorId']
result=subprocess.run(cmd,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
assert result.returncode!=0 and 'UnsupportedClassVersionError' in result.stdout
(r/'unsupported-java-result.json').write_text(json.dumps({'image':image,'runtime':version,'command':cmd,'exitCode':result.returncode,'output':result.stdout,'expectedRejection':True},indent=2)+'\n')
print('PASS: Java 17 rejects staged Java 21 bytecode')
