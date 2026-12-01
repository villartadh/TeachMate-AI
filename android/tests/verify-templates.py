#!/usr/bin/env python3
"""Inspect actual device SAF template files independently from Android code."""
import json,sys
from pathlib import Path
root=Path(sys.argv[1])
for name,kind,language in [('quiz','assessment','Filipino'),('worksheet','worksheet','English'),('reviewer','reviewer','Filipino'),('rubric','rubric','English'),('lesson','lesson','Filipino')]:
    raw=json.loads((root/f'template-{name}.json').read_text(encoding='utf-8'))
    assert set(raw)=={'schemaVersion','kind','language','draft'}
    assert (raw['schemaVersion'],raw['kind'],raw['language'])==(1,kind,language)
    d=raw['draft']
    if name=='lesson':
        assert (d['topic'],d['gradeLevel'],d['subject'],d['format'])==('Synthetic template lesson','Grade 6','Science','DLL')
        p=d['plan']
        assert len(p)==12 and p['learningCompetency']=='' and p['materials']==['']
        assert p['learnerContext']=='Mixed readiness; use picture cards.'
        assert len(p['objectives'])==2 and p['objectives'][0].startswith('Ipaliwanag')
        assert all(p[key] for key in ('preLesson','learningExperience','guidedPractice','independentPractice','assessment','assignment','remediation','enrichment'))
    else:
        assert d['title']==f'Synthetic template {name}'
        if name=='quiz':
            assert len(d['items'])==2 and len({i['question'] for i in d['items']})==2
            assert all(i['question'].startswith('Alin') and i['choices']==['']*4 and i['answer']==-1 for i in d['items'])
        elif name=='worksheet':
            assert len(d['items'])==2 and all(i['activity'] and i['answer']=='' for i in d['items'])
        elif name=='reviewer':
            assert len(d['items'])==2 and d['items'][0]['concept'].startswith('Kahulugan') and all(i['explanation']=='' for i in d['items'])
        else:
            assert d['levels']==['Excellent','Proficient','Developing','Beginning']
            assert len(d['criteria'])==2 and all(c['name'] and c['descriptors']==['']*4 for c in d['criteria'])
    assert '[teacher must complete]' not in json.dumps(d), 'Preview markers must not be stored'
print('PASS five actual private template JSONs: selected languages, incomplete answer/descriptor/competency fields, lesson context, no persisted review or preview markers')
