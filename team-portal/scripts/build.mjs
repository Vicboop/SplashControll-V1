import { mkdirSync, readFileSync, writeFileSync, copyFileSync } from 'node:fs';
const project = JSON.parse(readFileSync('worker/firebase-project.json', 'utf8'));
const source = readFileSync('worker/index.js', 'utf8').replace('__FIREBASE_PROJECT_ID__', project.projectId).replace('__HTML__', () => JSON.stringify(readFileSync('worker/page.html', 'utf8')));
mkdirSync('dist/server', { recursive: true });
mkdirSync('dist/.openai', { recursive: true });
writeFileSync('dist/server/index.js', source);
copyFileSync('.openai/hosting.json', 'dist/.openai/hosting.json');
console.log('Built team portal');
