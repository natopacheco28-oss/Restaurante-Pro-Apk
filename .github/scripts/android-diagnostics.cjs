// Publish non-sensitive build evidence through the GitHub API when artifact storage
// cannot be reached from the development sandbox. Never read env secrets or DBs.
module.exports = async ({github, context, stage}) => {
  const fs = require('fs');
  const path = require('path');
  const root = process.env.GITHUB_WORKSPACE;
  const read = p => fs.existsSync(p) ? fs.readFileSync(p, 'utf8') : '';
  const walk = dir => !fs.existsSync(dir) ? [] : fs.readdirSync(dir, {withFileTypes:true})
    .flatMap(e => e.isDirectory() ? walk(path.join(dir,e.name)) : [path.join(dir,e.name)]);
  const post = async (name, summary, text) => github.rest.checks.create({
    owner:context.repo.owner, repo:context.repo.repo, head_sha:context.sha,
    name, status:'completed', conclusion:'neutral',
    output:{title:name, summary, text:text.slice(0,62000)}
  });
  const logs = stage === 'build' ? ['android-sdk.log','android-build.log'] : ['android-device-tests.log'];
  const log = logs.map(f => `\n--- ${f} ---\n${read(path.join(root,f))}`).join('');
  // Keep the beginning for compiler errors and the end for the failure stacktrace.
  const excerpt = log.length > 58000 ? log.slice(0,28000)+'\n[...truncado...]\n'+log.slice(-30000) : log;
  await post(`Android ${stage} diagnostics`, 'Salida real de herramientas; este check neutral no certifica que las pruebas hayan pasado.', '```text\n'+excerpt+'\n```');
  const dirs = stage === 'build' ? ['android/core/build/test-results','android/app/build/test-results'] : ['android/app/build/outputs/androidTest-results'];
  const xml = dirs.flatMap(d=>walk(path.join(root,d))).filter(p=>p.endsWith('.xml'));
  const text = xml.map(p=>`### ${path.relative(root,p)}\n\n\`\`\`xml\n${read(p)}\n\`\`\``).join('\n');
  await post(`Android ${stage} test evidence`, xml.length ? `${xml.length} archivos JUnit generados. Revisar tests/failures/errors/skipped; no contar archivos como pruebas.` : 'No se generaron XML de pruebas.', text || 'Sin resultados. La preparación o compilación puede haber fallado antes.');
  if (stage === 'instrumented') {
    const report = read(path.join(root,'android/app/build/reports/update/update-result.json'));
    await post('Android in-place update evidence', report ? 'Reemplazo real en emulador, sin desinstalar entre versiones. Clave de pruebas del job; no prueba compatibilidad con certificados históricos distribuidos.' : 'No se completó el escenario de actualización.', report || 'Sin resultado de actualización.');
  }
  if (stage === 'build') {
    for (const p of walk(path.join(root,'android/app/schemas')).filter(p=>p.endsWith('.json'))) {
      const schema = read(p);
      for (let i=0;i<schema.length;i+=45000) {
        await post(`Room schema ${path.relative(path.join(root,'android/app/schemas'),p)} part ${i/45000+1}`, 'Esquema generado por Room/KSP. No contiene datos del negocio.', schema.slice(i,i+45000));
      }
    }
  }
};
