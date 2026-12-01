#!/usr/bin/env python3
"""Independently check source drafts and student/teacher files actually saved via Android SAF."""
import json,sys
from pathlib import Path
root=Path(sys.argv[1])
terms=['Water','Air','Soil','Sunlight']
facts=['A liquid used by living things.','A mixture of gases.','Material that supports many plants.','Light from the sun.']
def read(name):
    return (root/name).read_text(encoding='utf-8')
for name,kind,language in [('quiz','assessment','Filipino'),('worksheet','worksheet','English'),('reviewer','reviewer','Filipino'),('rubric','rubric','English'),('lesson','lesson','Filipino')]:
    raw=json.loads(read(f'source-{name}.json'))
    assert set(raw)=={'schemaVersion','kind','language','draft'}
    assert (raw['schemaVersion'],raw['kind'],raw['language'])==(1,kind,language)
    d=raw['draft']
    if name=='lesson':
        assert (d['topic'],d['gradeLevel'],d['subject'],d['format'])==('Synthetic source lesson','Grade 6','Science','DLL')
        p=d['plan']
        assert len(p)==12 and p['learningCompetency']=='' and p['materials']==['']
        assert p['learnerContext']=='Mixed readiness.'
        assert p['objectives']==[f'Ipaliwanag ang {term} batay sa aralin.' for term in terms]
        assert p['learningExperience']=='\n'.join(f'{term}: {fact}' for term,fact in zip(terms,facts))
    else:
        assert d['title']==f'Synthetic source {name}'
        if name=='quiz':
            assert d['items']==[{'question':f'Ayon sa aralin, alin ang paglalarawan sa {term}?','choices':facts,'answer':i} for i,term in enumerate(terms)]
        elif name=='worksheet':
            assert d['items']==[{'activity':f'Explain {term} based on the lesson.','answer':fact} for term,fact in zip(terms,facts)]
        elif name=='reviewer':
            assert d['items']==[{'concept':term,'explanation':fact} for term,fact in zip(terms,facts)]
        else:
            assert d['levels']==['Excellent','Proficient','Developing','Beginning']
            assert d['criteria']==[{'name':n,'descriptors':[v,'','','']} for n,v in zip(
                ['Accuracy','Clarity','Completeness','Organization'],
                ['Explains each fact correctly.','Uses clear language.','Covers all supplied concepts.','Arranges ideas logically.'])]
    assert '[teacher must complete]' not in json.dumps(d)
student=read('source-student-quiz.txt')
teacher=read('source-teacher-quiz.txt')
expected='Synthetic source quiz\nPangalan: ____________________    Iskor: ______\n\nPiliin ang tamang sagot.\n\n'
expected+='\n'.join(f'{i+1}. Ayon sa aralin, alin ang paglalarawan sa {term}?\n'+''.join(f'   {chr(65+j)}. {fact}\n' for j,fact in enumerate(facts)) for i,term in enumerate(terms))
assert student==expected
assert 'Susi sa Pagwawasto' not in student
assert teacher==student+'\nSusi sa Pagwawasto\n1. A\n2. B\n3. C\n4. D'
print('PASS five actual source JSONs, exact supplied facts, separated student and teacher quiz text, no saved review or preview markers')
