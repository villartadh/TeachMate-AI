// The portable package runs from its own directory and never binds to a LAN address.
const fs = require('node:fs');
const path = require('node:path');

function start() {
  const version = Number(process.versions.node.split('.')[0]);
  const manifest = JSON.parse(fs.readFileSync(path.join(__dirname, 'package-manifest.json'), 'utf8'));
  if (version < manifest.minimumNodeMajor || manifest.platform !== process.platform || manifest.architecture !== process.arch) {
    throw new Error('This package requires a compatible Node.js version and matching operating system/architecture.');
  }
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
      'This package requires a compatible Node.js version and matching operating system/architecture.',
      'Could not read .env.local. Check its format without sharing its contents.',
      'TEACHMATE_PORT must be a valid TCP port (1–65535).',
    ];
    console.error(safeMessages.includes(error.message) ? error.message : 'TeachMate could not start. Check the package and Node.js installation.');
    process.exitCode = 1;
  }
}
