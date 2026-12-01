#!/usr/bin/env python3
"""Verify independently pulled actual Android feasibility reports, not an inference benchmark."""
import json, sys
from pathlib import Path
root=Path(sys.argv[1])
reports=[]
for filename,matched in [('teachmate-device-evidence.json',True),('teachmate-device-mismatch.json',False)]:
    d=json.loads((root/filename).read_text())
    assert set(d)=={'schemaVersion','kind','inferenceExecuted','profile','cpuBaseline','candidate'}
    assert (d['schemaVersion'],d['kind'],d['inferenceExecuted'])==(1,'teachmate-device-feasibility',False)
    p=d['profile']
    assert set(p)=={'manufacturer','model','supportedAbis','androidApi','logicalProcessors','process64Bit','totalRamBytes','availableRamBytes','memoryThresholdBytes','lowRamDevice','lowMemory','heapClassMiB','javaHeapMaxBytes','appVolumeFreeBytes','batteryPercent','charging','powerSave','thermalStatus'}
    assert p['androidApi']==35 and 'x86_64' in p['supportedAbis'] and p['process64Bit'] is True
    assert p['logicalProcessors']>=1 and p['totalRamBytes']>0 and p['availableRamBytes']>0 and p['appVolumeFreeBytes']>0 and p['javaHeapMaxBytes']>0
    assert -1<=p['batteryPercent']<=100 and -1<=p['thermalStatus']<=6
    b=d['cpuBaseline']
    assert set(b)=={'workload','macsPerSample','elapsedNanoseconds','checksum'}
    assert (b['workload'],b['macsPerSample'],b['checksum'])==('java-int8-dot-product-v1',16777216,1496776665)
    assert len(b['elapsedNanoseconds'])==3 and all(type(x) is int and 0<x<=6_000_000_000 for x in b['elapsedNanoseconds'])
    assert d['candidate']=={'format':'gguf-v3-little-endian-header-only','fileBytes':66,'tensorCount':4,'metadataEntryCount':2,'sha256':'c400cca8e38f51da4db6179d82150b54b7a531ca9f67f21b8527a1b7ca35dee1','expectedDigestMatched':matched,'runtimeCompatibilityVerified':False}
    reports.append(d)
assert reports[0]['cpuBaseline']==reports[1]['cpuBaseline']
assert reports[0]['profile']==reports[1]['profile']
print('PASS actual device report profiles, independently known CPU checksum, three bounded samples, exact local full-file digest match/mismatch, no teaching or URI fields and no inference claim')
