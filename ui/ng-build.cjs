const { spawnSync } = require('child_process');
const extra = process.argv.slice(2).filter((arg) => arg !== '--prod');
const ng = require.resolve('@angular/cli/bin/ng.js');
const result = spawnSync(process.execPath, [ng, 'build', '--base-href', '/audit-manager-ui/', ...extra], {
	stdio: 'inherit'
});
process.exit(result.status === null ? 1 : result.status);
