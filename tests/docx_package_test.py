import io
import subprocess
import unittest
import zipfile
import xml.etree.ElementTree as ET

class DocxPackageTest(unittest.TestCase):
    def test_independent_package_reader(self):
        script = r"""
const fs=require('node:fs'),vm=require('node:vm'),ts=require('typescript');
function load(path,deps={}) {
 const exports={};
 const js=ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
 vm.runInNewContext(js,{exports,TextEncoder,require:id=>{if(!(id in deps))throw Error(id);return deps[id]}});
 return exports;
}
const {lessonExportDocx}=load('lib/lesson-docx.ts',{'./lesson-plan':load('lib/lesson-plan.ts')});
const plan=Object.fromEntries(['learningCompetency','learnerContext','preLesson','learningExperience','guidedPractice','independentPractice','assessment','assignment','remediation','enrichment'].map(k=>[k,'marker-'+k]));
plan.objectives=['Layunin ñ & <tag>'];plan.materials=['Papel'];
process.stdout.write(Buffer.from(lessonExportDocx({gradeLevel:'Grade 5',subject:'Filipino',topic:'Pangngalan',format:'DLL',plan})));
"""
        raw = subprocess.check_output(["node", "-e", script], timeout=30)
        with zipfile.ZipFile(io.BytesIO(raw)) as archive:
            self.assertIsNone(archive.testzip())
            self.assertEqual(set(archive.namelist()), {"[Content_Types].xml", "_rels/.rels", "word/document.xml"})
            for name in archive.namelist():
                ET.fromstring(archive.read(name))
            doc = ET.fromstring(archive.read("word/document.xml"))
            ns = {"w": "http://schemas.openxmlformats.org/wordprocessingml/2006/main"}
            text = "\n".join(n.text or "" for n in doc.findall(".//w:t", ns))
            for value in ["Pangngalan", "Grade 5", "Filipino", "DLL", "Layunin ñ & <tag>", "Papel", "marker-assessment", "marker-enrichment"]:
                self.assertIn(value, text)
            size = doc.find(".//w:pgSz", ns)
            self.assertEqual(size.get("{"+ns["w"]+"}w"), "11906")
            self.assertEqual(size.get("{"+ns["w"]+"}h"), "16838")
