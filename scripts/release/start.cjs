// The portable package runs from its own directory and never binds to a LAN address.
const fs = require('node:fs');
const INTEGRITY_ERROR='Package integrity check failed. Re-extract a verified ZIP into a new folder; preserve your backups and private settings.';
const RUNTIME_ERROR='This package requires a compatible Node.js version and matching operating system/architecture.';

function start() {
  const args=process.argv.slice(2);
  if(args.length && (args.length!==1 || args[0]!=='--verify'))throw Error('Usage: node start.cjs [--verify]');
  let verifyPackage;
  try { ({verifyPackage}=require('./verify.cjs')); }
  catch { throw Error(INTEGRITY_ERROR); }
  const manifest=verifyPackage(__dirname);
  console.log('Integrity check PASS: '+Object.keys(manifest.files).length+' files | '+manifest.version+' | '+manifest.sourceCommit);
  if(manifest.sourceDirty)console.log('Warning: supplemental dirty-source build; not an exact-source distribution candidate.');
  if(args[0]==='--verify')return;
  process.chdir(__dirname);
  if (fs.existsSync('.env.local')) {
    try { process.loadEnvFile('.env.local'); }
    catch { throw new Error('Could not read .env.local. Check its format without sharing its contents.'); }
  }
  const port = process.env.TEACHMATE_PORT || '3100';
  if (!/^[0-9]{1,5}$/.test(port) || Number(port) < 1 || Number(port) > 65535) {
    throw new Error('TEACHMATE_PORT must be a valid TCP port (1–65535).');
  }
  process.env.HOSTNAME = '127.0.0.1';
  process.env.PORT = port;
  process.env.NODE_ENV = 'production';
  process.env.NEXT_TELEMETRY_DISABLED = '1';
  console.log('TeachMate AI — local candidate');
  console.log('Open http://127.0.0.1:' + port + ' in your browser. Press Ctrl+C to stop.');
  require('./server.js');
}

if (require.main === module) {
  try { start(); }
  catch (error) {
    // Do not print stack traces, environment variables or credentials.
    const safeMessages = [
      RUNTIME_ERROR, INTEGRITY_ERROR, 'Usage: node start.cjs [--verify]',
      'Could not read .env.local. Check its format without sharing its contents.',
      'TEACHMATE_PORT must be a valid TCP port (1–65535).',
    ];
    console.error(safeMessages.includes(error.message) ? error.message : 'TeachMate could not start. Check the package and Node.js installation.');
    process.exitCode = 1;
  }
}
