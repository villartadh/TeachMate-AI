#!/usr/bin/env python3
"""Independent exact-content and closed-package checks on the seven real Android Word exports."""
import json
from pathlib import Path
import sys
from xml.etree import ElementTree as ET
from zipfile import ZipFile

W="{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"
R="{http://schemas.openxmlformats.org/package/2006/relationships}"
CT="{http://schemas.openxmlformats.org/package/2006/content-types}"
OFFICE="http://schemas.openxmlformats.org/officeDocument/2006/relationships/"
PARTS={"[Content_Types].xml","_rels/.rels","word/document.xml","word/styles.xml","word/_rels/document.xml.rels"}
root=Path(sys.argv[1])

def ptext(p):
    pieces=[]
    for n in p.iter():
        if n.tag==W+"t": pieces.append(n.text or "")
        elif n.tag==W+"br": pieces.append("\n")
        elif n.tag==W+"tab": pieces.append("\t")
    return "".join(pieces)

def verify_package(name,key=False):
    with ZipFile(root/name) as z:
        assert len(z.namelist())==5 and set(z.namelist())==PARTS and z.testzip() is None
        all_bytes={n:z.read(n) for n in PARTS}
        assert all(b"<!DOCTYPE" not in b and b"<!ENTITY" not in b for b in all_bytes.values())
        parts={n:ET.fromstring(b) for n,b in all_bytes.items()}
    types=parts["[Content_Types].xml"]
    assert {(x.attrib["PartName"],x.attrib["ContentType"]) for x in types.findall(CT+"Override")}=={
        ("/word/document.xml","application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"),
        ("/word/styles.xml","application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml")}
    for path,target,typ in [("_rels/.rels","word/document.xml","officeDocument"),("word/_rels/document.xml.rels","styles.xml","styles")]:
        rels=parts[path].findall(R+"Relationship")
        assert len(rels)==1 and rels[0].attrib=={"Id":"rId1","Type":OFFICE+typ,"Target":target}
    b=parts["word/document.xml"].find(W+"body")
    assert b is not None
    style=parts["word/styles.xml"]
    styles={st.attrib[W+"styleId"]:st for st in style.findall(W+"style")}
    assert "Title" in styles and "Normal" in styles
    assert ("AnswerHeading" in styles)==key
    if key: assert styles["AnswerHeading"].find(W+"pPr/"+W+"pageBreakBefore") is not None
    assert b.find(W+"sectPr/"+W+"pgSz").attrib=={W+"w":"12240",W+"h":"15840"}
    assert b.find(W+"p/"+W+"pPr/"+W+"pStyle").attrib[W+"val"]=="Title"
    assert all(x.tag in (W+"p",W+"tbl",W+"sectPr") for x in b)
    return b,all_bytes

def draft(kind):
    return json.loads((root/("teachmate-"+kind+"-draft.json")).read_text(encoding="utf-8"))["draft"]

def paragraphs(body):
    return [ptext(p) for p in body.findall(W+"p")]

for kind in ("quiz","worksheet"):
    d=draft(kind); stem="teachmate-"
    qs=kind=="quiz"
    name="Name: ____________________    Score: ______" if qs else "Pangalan: ____________________    Iskor: ______"
    expected=[d["title"],name,"Choose the correct answer." if qs else d["instructions"]]
    answers=[]
    for i,item in enumerate(d["items"],1):
        expected.append(f"{i}. {item['question' if qs else 'activity']}")
        if qs:
            expected.extend(f"{c}. {v}" for c,v in zip("ABCD",item["choices"]))
            answers.append(f"{i}. {'ABCD'[item['answer']]}")
        else:
            expected.append("________________________________________")
            answers.append(f"{i}. {item['answer']}")
    student,student_parts=verify_package(stem+"student-"+kind+".docx")
    teacher,teacher_parts=verify_package(stem+"teacher-"+kind+".docx",True)
    assert paragraphs(student)==expected
    key="Answer Key" if qs else "Susi sa Pagwawasto"
    assert paragraphs(teacher)==expected+[key]+answers
    assert not student.findall(W+"tbl") and not teacher.findall(W+"tbl")
    assert all(b"AnswerHeading" not in b and b"Answer Key" not in b and b"Susi sa Pagwawasto" not in b for b in student_parts.values())
    if not qs:
        for item in d["items"]:
            assert all(item["answer"].encode() not in b for b in student_parts.values())
    print(f"PASS actual {kind} student and teacher Word: exact paragraphs, separate answer key, closed package")

d=draft("reviewer");b,_=verify_package("teachmate-reviewer.docx")
expected=[d["title"],d["overview"]]
for i,item in enumerate(d["items"],1): expected.extend([f"{i}. {item['concept']}",item["explanation"]])
assert paragraphs(b)==expected and not b.findall(W+"tbl")
print("PASS actual reviewer Word: title, overview and all concept/explanation paragraphs")

d=draft("rubric");b,_=verify_package("teachmate-rubric.docx")
total=4*len(d["criteria"]);expected=[d["title"],f"Name: ______________________________    Total score: ____ / {total}",d["instructions"]]
for i,c in enumerate(d["criteria"],1): expected.extend([f"Criterion {i}: {c['name']}","Score: ____ / 4"])
expected.append(f"Total score: ____ / {total}")
assert paragraphs(b)==expected
tables=b.findall(W+"tbl");assert len(tables)==len(d["criteria"])
for table,criterion in zip(tables,d["criteria"]):
    rows=table.findall(W+"tr")
    assert rows[0].find(W+"trPr/"+W+"tblHeader") is not None
    actual=[[ptext(cell) for cell in row.findall(W+"tc")] for row in rows]
    assert actual==[["Points","Level","Descriptor"]]+[[str(score),level,desc] for score,level,desc in zip([4,3,2,1],d["levels"],criterion["descriptors"])]
    assert sum(int(col.attrib[W+"w"]) for col in table.findall(W+"tblGrid/"+W+"gridCol"))==9360
    assert table.find(W+"tblPr/"+W+"tblLayout").attrib[W+"type"]=="fixed"
print("PASS actual rubric Word: exact criteria, repeated table headers, score rows 4–1, blank scores, exact maximum")

d=draft("lesson");b,_=verify_package("teachmate-lesson.docx")
labels=["Learning Competency","Learning Objectives","Learner Context","Learning Materials","Pre-Lesson Activity","Learning Experience",
        "Guided Practice","Independent Practice","Assessment","Assignment","Remediation","Enrichment"]
keys=["learningCompetency","objectives","learnerContext","materials","preLesson","learningExperience","guidedPractice","independentPractice","assessment","assignment","remediation","enrichment"]
expected=[d["topic"]," · ".join(d[x] for x in ["gradeLevel","subject","format"])]
lines=list(expected)
for key,label in zip(keys,labels):
    value=d["plan"][key]
    chunks=["• "+x for x in value] if isinstance(value,list) else [value]
    expected.extend([label,*chunks])
    lines.extend(["",label,*chunks])
assert paragraphs(b)==expected and not b.findall(W+"tbl")
assert (root/"teachmate-lesson.txt").read_text(encoding="utf-8")=="\n".join(lines)+"\n"
print("PASS actual lesson text and Word: same twelve sections, list items, grade, subject and format")
