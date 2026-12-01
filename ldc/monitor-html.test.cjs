const {test}=require('node:test');
const assert=require('node:assert/strict');
const {renderHtml}=require('./monitor-html.cjs');
test('static monitor escapes evidence and never claims release readiness',()=>{const html=renderHtml({status:'PASS',version:'<script>alert(1)</script>',mode:'targeted',sessionId:'test',results:[{name:'api-regression',status:'PASS'}]});assert.ok(html.includes('&lt;script&gt;'));assert.ok(!html.includes('<script>'));assert.ok(html.includes('Release readiness: NOT ESTABLISHED'));assert.ok(html.includes('Content-Security-Policy'));});
