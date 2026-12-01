"""Independent inspection of actual emulator-generated PDF files, not model fixtures."""
import pathlib, subprocess, re, sys, xml.etree.ElementTree as ET, json, unicodedata
root=pathlib.Path(sys.argv[1])
def run(*args):
    return subprocess.check_output(args,text=True,encoding="utf-8")
def flat(text):
    return " ".join(unicodedata.normalize("NFKC",text).split())
def load(name,width=612,height=792):
    f=root/(name+".pdf")
    assert f.read_bytes().startswith(b"%PDF-"),name
    info=run("pdfinfo",str(f))
    assert re.search(rf"Page size:\s+{width} x {height} pts",info),info
    assert re.search(r"Encrypted:\s+no",info),info
    count=int(re.search(r"Pages:\s+(\d+)",info).group(1))
    assert 0<count<=150 and f.stat().st_size<24*1024*1024
    pages=[flat(run("pdftotext","-f",str(i),"-l",str(i),"-layout",str(f),"-")) for i in range(1,count+1)]
    tree=ET.fromstring(run("pdftotext","-bbox",str(f),"-"))
    ns={"p":"http://www.w3.org/1999/xhtml"}
    for page in tree.findall(".//p:page",ns):
        for w in page.findall(".//p:word",ns):
            assert 50<=float(w.attrib["xMin"])<=float(w.attrib["xMax"])<=width-48,(name,w.text,w.attrib)
            assert 48<=float(w.attrib["yMin"])<=float(w.attrib["yMax"])<=height-48,(name,w.text,w.attrib)
    return pages
def contains(text,*values):
    for value in values: assert flat(value) in text,(value,text)
def draft(tool):return json.loads((root/f"teachmate-{tool}-draft.json").read_text())["draft"]
for tool in ("quiz","worksheet"):
    d=draft(tool);s=load("teachmate-student-"+tool);t=load("teachmate-teacher-"+tool)
    assert len(t)>len(s)
    for i,page in enumerate(s):
        assert re.sub(r"Page \d+ / \d+$","",page)==re.sub(r"Page \d+ / \d+$","",t[i]),(s,t)
    head="Answer Key" if tool=="quiz" else "Susi sa Pagwawasto"
    assert head not in " ".join(s)
    assert t[len(s)].startswith(head),t
    contains(" ".join(s),d["title"])
    for i,item in enumerate(d["items"],1):
        if tool=="quiz":
            contains(" ".join(s),item["question"],*item["choices"])
            contains(" ".join(t[len(s):]),str(i)+". "+"ABCD"[item["answer"]])
        else:
            contains(" ".join(s),item["activity"],d["instructions"],"Pangalan:")
            assert item["answer"] not in " ".join(s)
            contains(" ".join(t[len(s):]),item["answer"])
for tool in ("reviewer","rubric","lesson"):
    d=draft(tool);t=" ".join(load("teachmate-"+tool))
    if tool=="reviewer":
        contains(t,d["title"],d["overview"])
        for item in d["items"]:contains(t,item["concept"],item["explanation"])
    if tool=="rubric":
        contains(t,d["title"],d["instructions"],"Total score: ____ / 8",*d["levels"])
        for c in d["criteria"]:contains(t,c["name"],*c["descriptors"])
    if tool=="lesson":
        contains(t,d["topic"],d["gradeLevel"],d["subject"],d["format"])
        for value in d["plan"].values():contains(t,*(value if isinstance(value,list) else [value]))
full=load("pagination-full");selected=load("pagination-range")
assert len(full)>2 and len(selected)==1 and selected[0]==full[1],(full,selected)
alltext=flat(" ".join(re.sub(r"Page \d+ / \d+$","",page) for page in full))
for i in range(72):
    contains(alltext,"Section 5 unique line "+str(i)+" with words to wrap safely across the available width. MMMMMMMMMMMMMMMMMMM.")
assert len(re.findall(r"Section 5 unique line \d+ ",alltext))==72
print("PASS seven actual local PDFs: all five tools, localized private keys on separate pages, words inside Letter margins; 72 wrapped lines and exact requested page range")

# Two actual saves from the local preview screen, with their selected media.
student=load("teachmate-student-quiz-a4-landscape",842,596)
teacher=load("teachmate-teacher-quiz-legal-portrait",612,1008)
assert len(student)==1 and len(teacher)==2, (student,teacher)
d=draft("quiz")
for item in d["items"]:
    contains(student[0],item["question"],*item["choices"])
    contains(teacher[0],item["question"],*item["choices"])
assert "Answer Key" not in student[0] and "Answer Key" not in teacher[0]
assert teacher[1].startswith("Answer Key")
for i,item in enumerate(d["items"],1):contains(teacher[1],f"{i}. "+"ABCD"[item["answer"]])
# All six combinations preserve all wrapped source segments and do not lose content across page breaks.
def body(pages):return flat(" ".join(re.sub(r"Page \d+ / \d+$","",page) for page in pages))
reference=body(full)
for name,w,h in (("letter",612,792),("a4",596,842),("legal",612,1008)):
    for suffix,sw,sh in (("portrait",w,h),("landscape",h,w)):
        variant=load("paper-stress-"+name+"-"+suffix,sw,sh)
        assert len(variant)>1
        assert body(variant)==reference,(name,suffix)
assert "1 point — Beginning" in " ".join(load("teachmate-rubric"))
print("PASS two preview SAF saves with selected paper, all six real paper/orientation stress renders, complete text and bounded margins, rubric point labels")
