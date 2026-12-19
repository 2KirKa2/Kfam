const {test}=require('node:test');
const assert=require('node:assert/strict');
const vm=require('node:vm');
const fs=require('node:fs');
const source=fs.readFileSync('app.js','utf8');
function boot(){
 const elements=new Map(), listeners={}, inserted=[];
 function element(){return {hidden:false,value:'',textContent:'',disabled:false,scrollHeight:100,scrollTop:0,clientHeight:100,append(){},replaceChildren(){},replaceWith(){},focus(){},click(){},classList:{add(){},toggle(){},contains(){return false}}}}
 const get=id=>{if(!elements.has(id))elements.set(id,element());return elements.get(id)};
 let insertError=null;
 const api={auth:{getSession:async()=>({data:{session:null}}),signOut:async()=>({})},from:()=>({insert:async row=>{inserted.push(row);return {error:insertError}},select(){return this},order(){return this},limit:async()=>({data:[]})})};
 const ctx=vm.createContext({window:{supabase:{createClient:()=>api},addEventListener:(n,f)=>listeners[n]=f},document:{getElementById:get,createElement:element,createTextNode:()=>({}),body:element(),addEventListener(){}},navigator:{},localStorage:{getItem(){},setItem(){}},setTimeout,clearTimeout,setInterval:()=>0,clearInterval(){},AbortController,fetch,console,Date,crypto:require('node:crypto').webcrypto,TextEncoder});
 vm.runInContext(source,ctx);const run=code=>vm.runInContext(code,ctx);
 run("me={id:'me',name:'Me'};profiles=[me,{id:'a',name:'A'},{id:'b',name:'B'}];refresh=async()=>{}");
 return {run,get,listeners,inserted,fail:e=>insertError=e};
}
test('separate drafts survive switching chats',()=>{const {run,get}=boot();run("openChat('a')");get('msg').value='draft A';run("openChat('b')");get('msg').value='draft B';run("openChat('a')");assert.equal(get('msg').value,'draft A');run("home();openChat('b')");assert.equal(get('msg').value,'draft B')});
test('failed send retains text; successful send clears it',async()=>{const {run,get,fail,inserted}=boot();run("openChat('a')");get('msg').value='hello';fail(new Error('offline'));await get('send').onsubmit({preventDefault(){}});assert.equal(get('msg').value,'hello');fail(null);await get('send').onsubmit({preventDefault(){}});assert.equal(get('msg').value,'');assert.equal(inserted.at(-1).recipient,'a')});
test('message visibility separates family and private chats',()=>{const {run}=boot();assert.equal(run("visible({recipient:null,sender:'a'},GROUP)"),true);assert.equal(run("visible({recipient:'b',sender:'a'},'a')"),false);assert.equal(run("visible({recipient:'me',sender:'a'},'a')"),true)});
test('ending a call clears media and call state',async()=>{const {run,get}=boot();run("call=make('a',false,'id')");await run("end(false)");assert.equal(run('call'),null);assert.equal(get('call').hidden,true);assert.equal(get('remoteAudio').srcObject,null)});
test('logout clears draft and hidden chat content',async()=>{const {run,get}=boot();run("openChat('a')");get('msg').value='private';run("home()");await run('logout()');assert.equal(run('drafts.size'),0);assert.equal(get('msg').value,'');assert.equal(get('welcome').hidden,false)});

test('settings opens from home and back restores chats',()=>{const {run,get}=boot();run("home();openSettings()");assert.equal(get('settings').hidden,false);assert.equal(get('chats').hidden,true);assert.equal(get('settingsBtn').hidden,true);assert.equal(get('logout').hidden,false);run('home()');assert.equal(get('settings').hidden,true);assert.equal(get('chats').hidden,false);assert.equal(get('settingsBtn').hidden,false)});
test('settings hides account actions before login and back restores login',()=>{const {run,get}=boot();run('me=null;home();openSettings()');assert.equal(get('accountSettings').hidden,true);assert.equal(get('logout').hidden,true);run('home()');assert.equal(get('welcome').hidden,false)});

test('call timer formats elapsed seconds and hours',()=>{const {run}=boot();assert.equal(run('durationText(0)'),'00:00');assert.equal(run('durationText(65000)'),'01:05');assert.equal(run('durationText(3661000)'),'01:01:01')});
test('incoming call shows accept and reject without opening camera',async()=>{const {run,get}=boot();run("call=make('a',true,'id');callUI(call,'Входящий звонок',true)");assert.equal(get('accept').hidden,false);assert.equal(get('hangupLabel').textContent,'Отклонить');assert.equal(get('videoArea').hidden,true);assert.equal(get('camera').hidden,true);assert.equal(get('callType').textContent,'Видеозвонок');await run('end(false)');assert.equal(get('callDuration').hidden,true)});
test('connected audio call displays microphone and timer without video',async()=>{const {run,get}=boot();run("call=make('a',false,'id');call.stream={getTracks:()=>[]};callUI(call,'На связи');callClock(call)");assert.equal(get('mute').hidden,false);assert.equal(get('camera').hidden,true);assert.equal(get('accept').hidden,true);assert.equal(get('callDuration').hidden,false);await run('end(false)');assert.equal(get('callDuration').hidden,true)});
