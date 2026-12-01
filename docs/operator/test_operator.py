from pathlib import Path
import json
from playwright.sync_api import sync_playwright
html=Path(__file__).with_name('operator-alpha16.html').read_text()
with sync_playwright() as p:
    browser=p.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
    context=browser.new_context(offline=True,accept_downloads=True)
    page=context.new_page()
    external=[]; errors=[]
    page.on('request',lambda r:external.append(r.url) if r.url.startswith(('http:','https:')) else None)
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.set_content(html)
    assert page.locator('select').count()==8
    assert 'Not run: 8' in page.locator('#summary').inner_text()
    for width in (320,390,1366):
        page.set_viewport_size({'width':width,'height':844})
        assert page.evaluate('document.documentElement.scrollWidth <= innerWidth'),width
    page.get_by_label('Package integrity',exact=True).select_option('OBSERVED_OK')
    page.get_by_label('Windows launch and shutdown').select_option('BLOCKED')
    page.get_by_label('Display readability').select_option('ISSUE_OBSERVED')
    assert 'Not run: 5' in page.locator('#summary').inner_text()
    with page.expect_download() as d:page.get_by_role('button',name='Download observations JSON').click()
    result=json.loads(Path(d.value.path()).read_text())
    assert list(result)==['schemaVersion','version','sourceCommit','dataScope','observations']
    assert result['schemaVersion']==1 and result['version']=='0.1.0-alpha.16' and result['dataScope']=='SYNTHETIC_ONLY'
    assert result['sourceCommit']=='96585322f8cf6f3b9b77ebd7e4bbb57a51ed20c8'
    assert result['observations']==[{'id':i,'status':s} for i,s in zip(['package-integrity','windows-launch','display-readability','manual-lesson','manual-toolkit','library-recovery','native-word','teacher-review'],['OBSERVED_OK','BLOCKED','ISSUE_OBSERVED']+['NOT_RUN']*5)]
    page.get_by_role('button',name='Reset selections').click();assert 'Not run: 8' in page.locator('#summary').inner_text()
    assert page.evaluate('document.activeElement.id')=='package-integrity'
    page.locator('#native-word').select_option('OBSERVED_OK');fresh=context.new_page();fresh.set_content(html);assert 'Not run: 8' in fresh.locator('#summary').inner_text()
    assert not external and not errors,(external,errors)
    assert 'localStorage' not in html and 'sessionStorage' not in html
    assert 'not established' in page.locator('main').inner_text()
    browser.close()
print('PASS offline Chromium: responsive widths, eight labels, all statuses, exact JSON, reset, fresh document, no external requests, no storage API, no script errors')
