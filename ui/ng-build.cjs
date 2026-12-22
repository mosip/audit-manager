const { spawnSync } = require('child_process');

// CI (mosip/kattu npm-build.yml) runs: npm run build -- --prod --base-href . --output-path=dist
// --output-path=dist overrides angular.json outputPath ({ base: "dist", browser: "" }), so the
// application builder writes to dist/browser/ and the Docker image serves nginx's default page.
// --base-href . overrides the /audit-manager-ui/ base href. Drop these flags (and their values).
const ignored = ['--prod', '--output-path', '--base-href'];
const args = process.argv.slice(2);
const extra = [];
for (let i = 0; i < args.length; i++) {
	const arg = args[i];
	const name = arg.split('=')[0];
	if (ignored.includes(name)) {
		if (name !== '--prod' && !arg.includes('=')) {
			i++; // skip the separate value, e.g. "--base-href ."
		}
		continue;
	}
	extra.push(arg);
}

const ng = require.resolve('@angular/cli/bin/ng.js');
const result = spawnSync(process.execPath, [ng, 'build', '--base-href', '/audit-manager-ui/', ...extra], {
	stdio: 'inherit'
});
process.exit(result.status === null ? 1 : result.status);
