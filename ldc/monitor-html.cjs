const {summarize}=require('./monitor.cjs');
const {readSession}=require('./archive.cjs');
const path=require('node:path');
const fs=require('node:fs');
const escape=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
function renderHtml(s){
const rows=s.results.map(r=>'<tr><td>'+escape(r.name)+'</td><td>'+escape(r.status)+'</td></tr>').join('');
return '<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta http-equiv="Content-Security-Policy" content="default-src \'none\'; style-src \'unsafe-inline\'"><title>TeachMate Diagnostic Monitor</title><style>body{font:16px system-ui;max-width:800px;margin:40px auto;padding:20px;background:#101827;color:#eef2ff}section{background:#1e293b;padding:24px;border-radius:16px}table{width:100%;border-collapse:collapse}td,th{text-align:left;padding:12px;border-bottom:1px solid #475569}small{color:#cbd5e1}</style><main><h1>TeachMate Diagnostic Monitor</h1><section><h2>'+escape(s.status)+'</h2><p>Version '+escape(s.version)+' · '+escape(s.mode)+'</p><small>Session '+escape(s.sessionId)+'</small><table><thead><tr><th>Check</th><th>Result</th></tr></thead><tbody>'+rows+'</tbody></table><p>Manual acceptance: NOT RUN</p><p>Live provider: NOT RUN</p><p>Release readiness: NOT ESTABLISHED</p></section></main></html>';
}
module.exports={renderHtml};
if(require.main===module){try{if(process.argv.length!==4)throw Error();const s=summarize(readSession(path.resolve(__dirname,'../docs/evidence'),process.argv[2]));fs.writeFileSync(process.argv[3],renderHtml(s),{flag:'wx'});}catch{console.error('Monitor export blocked: invalid evidence or output');process.exitCode=1;}}
