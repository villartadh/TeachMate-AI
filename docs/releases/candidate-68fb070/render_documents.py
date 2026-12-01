"""Generate candidate documents from reviewed, version-controlled plain text."""
import argparse
import json
from pathlib import Path
import shutil
import subprocess
import tempfile
from docx import Document
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor

NAMES = ('TeachMate-AI-Operator-Manual', 'TeachMate-AI-Engineering-Report')
STATIC = ('README.md', 'acceptance-checklist.md', 'candidate.json')


def render(source, output):
    candidate = json.loads((source / 'candidate.json').read_text(encoding='utf-8'))
    if candidate['status'] != 'ENGINEERING_PASS_NOT_PROMOTED':
        raise ValueError('Unexpected candidate status')
    stamp = f"{candidate['version']} | Source {candidate['sourceCommit'][:7]} | {candidate['verificationDate']}"
    output.mkdir(parents=True, exist_ok=False)
    for name in STATIC:
        shutil.copyfile(source / name, output / name)
    for name in NAMES:
        lines = (source / (name + '.txt')).read_text(encoding='utf-8').splitlines()
        if not lines or not lines[0].startswith('# '):
            raise ValueError('Missing document title')
        doc = Document()
        doc.core_properties.author = 'TeachMate AI'
        doc.core_properties.title = lines[0][2:]
        sec = doc.sections[0]
        sec.page_width, sec.page_height = Inches(8.5), Inches(11)
        sec.top_margin = sec.bottom_margin = Inches(.75)
        sec.left_margin = sec.right_margin = Inches(.85)
        normal = doc.styles['Normal']
        normal.font.name = 'Liberation Sans'
        normal.font.size = Pt(11)
        normal.paragraph_format.space_after = Pt(7)
        normal.paragraph_format.line_spacing = 1.13
        for style in ('Title', 'Subtitle', 'Heading 1'):
            doc.styles[style].font.name = 'Liberation Sans'
            doc.styles[style].font.color.rgb = RGBColor.from_string('000000')
        doc.styles['Title'].font.size = Pt(25)
        # Remove the stock Word title rule to keep headings clean in DOCX and PDF.
        for style_name in ('Title', 'Subtitle'):
            for border in list(doc.styles[style_name]._element.iter(qn('w:pBdr'))):
                border.getparent().remove(border)
        doc.styles['Heading 1'].font.size = Pt(16)
        sec.footer.paragraphs[0].text = 'TeachMate AI | ' + candidate['version'] + ' | Engineering candidate'
        doc.add_paragraph(lines[0][2:], 'Title')
        doc.add_paragraph(stamp, 'Subtitle')
        for line in lines[1:]:
            if not line.strip():
                continue
            if line == '[[PAGE]]':
                doc.add_page_break()
            elif line.startswith('## '):
                doc.add_heading(line[3:], 1)
            else:
                doc.add_paragraph(line)
        word = output / (name + '.docx')
        doc.save(word)
        with tempfile.TemporaryDirectory() as profile:
            subprocess.run(['libreoffice', '-env:UserInstallation=' + Path(profile).as_uri(),
                            '--headless', '--convert-to', 'pdf', '--outdir', str(output), str(word)],
                           check=True, timeout=90, capture_output=True)
        pdf = output / (name + '.pdf')
        extracted = subprocess.check_output(['pdftotext', str(pdf), '-'], text=True, timeout=30)
        for marker in (candidate['version'], candidate['sourceCommit'][:7], lines[0][2:]):
            if marker not in extracted.replace('\n', ' '):
                raise ValueError('Rendered PDF missing identity or title')
        pages = sum(bool(p.strip()) for p in extracted.split('\f'))
        if not 1 <= pages <= 6:
            raise ValueError('Unexpected rendered page count')
        print(f'PASS {name}: {pages} nonempty PDF pages; identity present')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    render(args.source.resolve(), args.output.resolve())
