import { test } from 'node:test';
import assert from 'node:assert/strict';
import { DatabaseSync } from 'node:sqlite';
import { readFileSync } from 'node:fs';
import worker, { sanitizeSnapshot, authenticatedCoach } from '../dist/server/index.js';

function database() {
 const db=new DatabaseSync(':memory:');db.exec(readFileSync('drizzle/0000_team_sharing.sql','utf8'));db.exec(readFileSync('drizzle/0001_share_scope.sql','utf8'));db.exec(readFileSync('drizzle/0002_group_share.sql','utf8'));
 return {raw:db,prepare(sql){let values=[];const q={bind(...v){values=v;return q;},async first(){return db.prepare(sql).get(...values)||null;},async run(){return db.prepare(sql).run(...values);}};return q;},async batch(queries){db.exec('BEGIN');try{const out=[];for(const q of queries)out.push(await q.run());db.exec('COMMIT');return out;}catch(e){db.exec('ROLLBACK');throw e;}}};
}
const token=uid=>'x.'+Buffer.from(JSON.stringify({sub:uid})).toString('base64url')+'.y';
const sample={athletes:[{id:'a',name:'Ana',email:'private@example.com',photoBase64:'PRIVATE_PHOTO',bpm:'170',times:[{kind:'training',style:'Freestyle',distance:'100m',time:'1:20.00',title:'Série',comment:'Boa viragem',password:'SECRET'},{kind:'race',style:'Medley',distance:'200m',time:'2:30.00'}]}]};
async function invoke(db,path,method='GET',input,headers={}) {
 const waits=[];const req=new Request('https://team.test'+path,{method,headers:{...(input?{'Content-Type':'application/json'}:{}),...headers},...(input?{body:JSON.stringify(input)}:{})});
 const r=await worker.fetch(req,{DB:db},{waitUntil:p=>waits.push(p)});await Promise.all(waits);return r;
}
function fakeFirebase() {const original=globalThis.fetch;globalThis.fetch=async(url,options)=>{if(!String(url).startsWith('https://firestore.googleapis.com/'))throw Error('unexpected network');const auth=options.headers.Authorization;if(auth===`Bearer ${token('coach')}`)return Response.json({fields:{accountType:{stringValue:'coach'}}});if(auth===`Bearer ${token('athlete')}`)return Response.json({fields:{accountType:{stringValue:'athlete'}}});return new Response('{}',{status:403});};return()=>{globalThis.fetch=original;};}
const owner={Authorization:'Bearer '+token('coach')};
async function create(db,password='a-strong-password'){const r=await invoke(db,'/api/manage','POST',{title:'Equipa',password,groupId:'g',snapshot:{...sample,group:{id:'g',name:'Grupo',athleteIds:['a']}}},owner);assert.equal(r.status,200);return await r.json();}
async function login(db,id,password='a-strong-password'){const r=await invoke(db,`/api/team/${id}/login`,'POST',{password},{'CF-Connecting-IP':'127.0.0.1'});return {response:r,cookie:r.headers.get('Set-Cookie')?.split(';')[0]};}

test('snapshot is an explicit allowlist, excluding profiles and credentials',()=>{const s=JSON.stringify(sanitizeSnapshot(sample));for(const secret of ['private@example.com','PRIVATE_PHOTO','SECRET','bpm','email'])assert.ok(!s.includes(secret));assert.ok(s.includes('Boa viragem'));assert.equal(JSON.parse(s).athletes[0].times.length,2);});
test('Firebase rejects forged tokens and non-coach accounts',async()=>{const restore=fakeFirebase();try{await assert.rejects(()=>authenticatedCoach(new Request('https://team.test',{headers:{Authorization:'Bearer '+token('forged')}})),e=>e.status===401);await assert.rejects(()=>authenticatedCoach(new Request('https://team.test',{headers:{Authorization:'Bearer '+token('athlete')}})),e=>e.status===403);}finally{restore();}});
test('no credentials, wrong password, correct password and logout',async()=>{const restore=fakeFirebase(),db=database();try{assert.equal((await invoke(db,'/api/manage')).status,401);const team=await create(db);const path=`/api/team/${team.id}/data`;assert.equal((await invoke(db,path)).status,401);const wrong=await login(db,team.id,'wrong');assert.equal(wrong.response.status,401);assert.equal(wrong.cookie,undefined);const good=await login(db,team.id);assert.equal(good.response.status,200);assert.match(good.response.headers.get('Set-Cookie'),/HttpOnly; Secure; SameSite=Strict/);const data=await invoke(db,path,'GET',undefined,{Cookie:good.cookie});assert.equal(data.status,200);assert.equal(data.headers.get('Cache-Control'),'no-store');assert.equal((await data.json()).athletes[0].name,'Ana');await invoke(db,`/api/team/${team.id}/logout`,'POST',undefined,{Cookie:good.cookie});assert.equal((await invoke(db,path,'GET',undefined,{Cookie:good.cookie})).status,401);}finally{restore();db.raw.close();}});
test('rotation revokes old sessions and password; disabled link blocks everyone',async()=>{const restore=fakeFirebase(),db=database();try{const team=await create(db),session=await login(db,team.id);const changed=await create(db,'new-strong-password');assert.equal(changed.id,team.id);assert.equal((await invoke(db,`/api/team/${team.id}/data`,'GET',undefined,{Cookie:session.cookie})).status,401);assert.equal((await login(db,team.id)).response.status,401);const next=await login(db,team.id,'new-strong-password');assert.equal(next.response.status,200);await invoke(db,'/api/manage','DELETE',undefined,owner);assert.equal((await invoke(db,`/api/team/${team.id}/data`,'GET',undefined,{Cookie:next.cookie})).status,404);assert.equal(db.raw.prepare('SELECT snapshot FROM teams').get().snapshot,'{"athletes":[]}');}finally{restore();db.raw.close();}});
test('rate limits persist across attempts; cross-origin login is denied',async()=>{const restore=fakeFirebase(),db=database();try{const team=await create(db);assert.equal((await invoke(db,`/api/team/${team.id}/login`,'POST',{password:'a-strong-password'},{Origin:'https://evil.test'})).status,403);for(let i=0;i<8;i++)assert.equal((await login(db,team.id,'bad')).response.status,401);assert.equal((await login(db,team.id)).response.status,429);}finally{restore();db.raw.close();}});
test('viewer cannot write; session for another team and expired sessions fail',async()=>{const restore=fakeFirebase(),db=database();try{const team=await create(db),session=await login(db,team.id);assert.equal((await invoke(db,`/api/team/${team.id}/data`,'PUT',{athletes:[]},{Cookie:session.cookie})).status,405);const other='a'.repeat(64),row=db.raw.prepare('SELECT * FROM teams').get();db.raw.prepare('INSERT INTO teams(id,coach_id,title,password_hash,salt,snapshot,updated_at) VALUES (?,?,?,?,?,?,?)').run(other,'other','Other',row.password_hash,row.salt,row.snapshot,Date.now());assert.equal((await invoke(db,`/api/team/${other}/data`,'GET',undefined,{Cookie:session.cookie})).status,401);db.raw.prepare('UPDATE sessions SET expires_at=0').run();assert.equal((await invoke(db,`/api/team/${team.id}/data`,'GET',undefined,{Cookie:session.cookie})).status,401);}finally{restore();db.raw.close();}});
test('invalid configuration does not change a working link',async()=>{const restore=fakeFirebase(),db=database();try{const team=await create(db);assert.equal((await invoke(db,'/api/manage','POST',{password:'short',snapshot:sample},owner)).status,400);assert.equal((await login(db,team.id)).response.status,200);}finally{restore();db.raw.close();}});

const twoAthletes={athletes:[...sample.athletes,{id:'b',name:'Bia',times:[{kind:'training',style:'Butterfly',distance:'50m',time:'40.00'}]}]};
async function scopedTeam(db,athleteId,snapshot=twoAthletes){return invoke(db,'/api/manage','POST',{title:'Tempos',password:'a-strong-password',athleteId,groupId:athleteId===null?'g':null,snapshot:athleteId===null?{...snapshot,group:{id:'g',name:'Grupo',athleteIds:snapshot.athletes.map(a=>a.id)}}:snapshot},owner);}
test('individual link stores and returns only the chosen athlete',async()=>{const restore=fakeFirebase(),db=database();try{
 const response=await scopedTeam(db,'a');assert.equal(response.status,200);const team=await response.json();assert.equal(team.athleteId,'a');
 const stored=JSON.parse(db.raw.prepare('SELECT snapshot FROM teams').get().snapshot);assert.deepEqual(stored.athletes.map(a=>a.id),['a']);
 const session=await login(db,team.id);const data=await (await invoke(db,`/api/team/${team.id}/data`,'GET',undefined,{Cookie:session.cookie})).json();assert.equal(data.scope,'athlete');assert.deepEqual(data.athletes.map(a=>a.id),['a']);
 const info=await (await invoke(db,'/api/manage','GET',undefined,owner)).json();assert.equal(info.athleteId,'a');
}finally{restore();db.raw.close();}});
test('background sync cannot broaden an individual link even when sent the full team',async()=>{const restore=fakeFirebase(),db=database();try{
 const team=await (await scopedTeam(db,'a')).json();
 const sync=await invoke(db,'/api/manage','PUT',{snapshot:twoAthletes,athleteId:null},owner);assert.equal(sync.status,200);assert.equal((await sync.json()).athleteId,'a');
 assert.deepEqual(JSON.parse(db.raw.prepare('SELECT snapshot FROM teams').get().snapshot).athletes.map(a=>a.id),['a']);
 // A deleted or absent selected athlete yields no data, never the full team.
 assert.equal((await invoke(db,'/api/manage','PUT',{snapshot:{athletes:[twoAthletes.athletes[1]]}},owner)).status,200);
 const session=await login(db,team.id);const data=await (await invoke(db,`/api/team/${team.id}/data`,'GET',undefined,{Cookie:session.cookie})).json();assert.deepEqual(data.athletes,[]);
}finally{restore();db.raw.close();}});
test('changing scope rotates the URL and invalidates the old link',async()=>{const restore=fakeFirebase(),db=database();try{
 const all=await (await scopedTeam(db,null)).json();const allSession=await login(db,all.id);
 const individual=await (await scopedTeam(db,'a')).json();assert.notEqual(all.id,individual.id);assert.equal((await invoke(db,`/api/team/${all.id}/data`,'GET',undefined,{Cookie:allSession.cookie})).status,404);
 const aSession=await login(db,individual.id);const other=await (await scopedTeam(db,'b')).json();assert.notEqual(individual.id,other.id);assert.equal((await invoke(db,`/api/team/${individual.id}/data`,'GET',undefined,{Cookie:aSession.cookie})).status,404);
 const restored=await (await scopedTeam(db,null)).json();assert.notEqual(other.id,restored.id);assert.equal(restored.athleteId,null);assert.equal(JSON.parse(db.raw.prepare('SELECT snapshot FROM teams').get().snapshot).athletes.length,2);
}finally{restore();db.raw.close();}});
test('unknown or invalid athlete selection leaves the current sharing intact',async()=>{const restore=fakeFirebase(),db=database();try{
 const team=await (await scopedTeam(db,'a')).json();
 for(const id of ['missing','',42])assert.equal((await scopedTeam(db,id)).status,400);
 const state=await (await invoke(db,'/api/manage','GET',undefined,owner)).json();assert.equal(state.id,team.id);assert.equal(state.athleteId,'a');
}finally{restore();db.raw.close();}});

async function groupLink(db,groupId,members,snapshot=twoAthletes){return invoke(db,'/api/manage','POST',{title:'Turma',password:'a-strong-password',groupId,snapshot:{...snapshot,group:{id:groupId,name:'Turma '+groupId,athleteIds:members}}},owner);}
test('group share includes only its members and returns the chosen group name',async()=>{const restore=fakeFirebase(),db=database();try{
 const response=await groupLink(db,'g1',['a']);assert.equal(response.status,200);const team=await response.json();assert.equal(team.groupId,'g1');assert.equal(team.athleteId,null);
 const session=await login(db,team.id);const data=await (await invoke(db,`/api/team/${team.id}/data`,'GET',undefined,{Cookie:session.cookie})).json();assert.equal(data.scope,'group');assert.equal(data.groupName,'Turma g1');assert.deepEqual(data.athletes.map(a=>a.id),['a']);
}finally{restore();db.raw.close();}});
test('group sync follows membership changes without including outsiders',async()=>{const restore=fakeFirebase(),db=database();try{
 const team=await (await groupLink(db,'g1',['a'])).json(),session=await login(db,team.id);
 assert.equal((await invoke(db,'/api/manage','PUT',{snapshot:{...twoAthletes,group:{id:'g1',name:'Turma',athleteIds:['b']}}},owner)).status,200);
 let data=await (await invoke(db,`/api/team/${team.id}/data`,'GET',undefined,{Cookie:session.cookie})).json();assert.deepEqual(data.athletes.map(a=>a.id),['b']);
 // A missing/deleted group never falls back to all athletes.
 assert.equal((await invoke(db,'/api/manage','PUT',{snapshot:twoAthletes},owner)).status,200);
 data=await (await invoke(db,`/api/team/${team.id}/data`,'GET',undefined,{Cookie:session.cookie})).json();assert.deepEqual(data.athletes,[]);
}finally{restore();db.raw.close();}});
test('switching groups rotates the link and an empty group exports nobody',async()=>{const restore=fakeFirebase(),db=database();try{
 const first=await (await groupLink(db,'g1',['a'])).json();const second=await (await groupLink(db,'g2',[])).json();assert.notEqual(first.id,second.id);assert.equal((await login(db,first.id)).response.status,404);
 assert.deepEqual(JSON.parse(db.raw.prepare('SELECT snapshot FROM teams').get().snapshot).athletes,[]);
}finally{restore();db.raw.close();}});
test('creating a broad link or selecting both a group and an athlete is rejected',async()=>{const restore=fakeFirebase(),db=database();try{
 assert.equal((await invoke(db,'/api/manage','POST',{password:'a-strong-password',snapshot:twoAthletes},owner)).status,400);
 assert.equal((await invoke(db,'/api/manage','POST',{password:'a-strong-password',athleteId:'a',groupId:'g1',snapshot:twoAthletes},owner)).status,400);
 assert.equal((await invoke(db,'/api/manage','POST',{password:'a-strong-password',groupId:'g1',snapshot:twoAthletes},owner)).status,400);
}finally{restore();db.raw.close();}});
