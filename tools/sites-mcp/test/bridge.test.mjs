import test from "node:test";
import assert from "node:assert/strict";
import { DatabaseSync } from "node:sqlite";
import { readFileSync } from "node:fs";
import worker from "../worker/index.mjs";

function setup() {
  const sqlite=new DatabaseSync(":memory:");
  sqlite.exec(readFileSync(new URL("../drizzle/0000_bridge.sql",import.meta.url),"utf8"));
  const env={OWNER_USER_ID:"owner-test",DEVICE_KEY:"fictional-device-key-abcdef0123456789",DB:{
    prepare(sql){return {bind(...params){return {
      async first(){return sqlite.prepare(sql).get(...params)??null;},
      async run(){return {meta:{changes:Number(sqlite.prepare(sql).run(...params).changes)}};}
    };}};}
  }};
  const request=(path,b,headers={})=>worker.fetch(new Request("https://test.chatgpt.site"+path,{method:"POST",headers:{"Content-Type":"application/json",...headers},body:JSON.stringify(b)}),env);
  const owner={"oai-authenticated-user-id":"owner-test"};
  const device={"X-NoMoney-Device-Key":env.DEVICE_KEY};
  const call=(name,headers=owner)=>request("/mcp",{jsonrpc:"2.0",id:9,method:"tools/call",params:{name,arguments:{}}},headers);
  return {sqlite,request,owner,device,call};
}

test("discovery is read-only, unauthenticated calls fail, absent phone is not zero",async()=>{
  const {sqlite,request,owner,call}=setup();
  assert.equal((await request("/mcp",{id:1,method:"server/discover"})).status,200);
  const list=await (await request("/mcp",{id:1,method:"tools/list"})).json();
  assert.deepEqual(list.result.tools.map(x=>x.name),["get_balances","list_accounts"]);
  assert.equal((await call("get_balances",{})).status,403);
  assert.equal((await call("get_balances",{"oai-authenticated-user-id":"other"})).status,403);
  assert.equal((await (await call("commit_draft",owner)).json()).result.isError,true);
  const absent=await (await call("get_balances")).json();
  assert.equal(absent.result.isError,true);
  assert.match(absent.result.content[0].text,/no está conectado/);
  sqlite.close();
});

test("device round trip: scoped request, encrypted response, single completion, stop",async()=>{
  const {sqlite,request,device,call}=setup();
  const session=crypto.randomUUID(),wrong=crypto.randomUUID();
  assert.equal((await request("/device/start",{session})).status,403);
  assert.equal((await request("/device/start",{session},device)).status,200);
  assert.equal((await request("/device/start",{session:wrong},device)).status,409);
  const pending=call("get_balances");
  let job;
  for(let i=0;i<20;i++){
    const r=await (await request("/device/poll",{session},device)).json();
    if(r.request){job=r.request;break;}
    await new Promise(r=>setTimeout(r,20));
  }
  assert.equal(job.tool,"get_balances");
  const result={content:[{type:"text",text:"fictional 123.45 USD"}],structuredContent:{demo:true}};
  assert.equal((await request("/device/result",{session:wrong,id:job.id,result},device)).status,410);
  assert.equal((await request("/device/result",{session,id:job.id,result},device)).status,200);
  const row=sqlite.prepare("SELECT response FROM bridge_request WHERE id=?").get(job.id);
  assert.ok(row);
  assert.ok(!row.response.includes("fictional"));
  assert.equal((await request("/device/result",{session,id:job.id,result},device)).status,410);
  assert.deepEqual((await (await pending).json()).result,result);
  assert.equal(sqlite.prepare("SELECT count(*) AS n FROM bridge_request").get().n,0);
  assert.equal((await request("/device/stop",{session},device)).status,200);
  assert.equal((await (await call("get_balances")).json()).result.isError,true);
  sqlite.close();
});

test("expired sessions cannot be revived by poll",async()=>{
  const {sqlite,request,device,call}=setup();
  const session=crypto.randomUUID();
  await request("/device/start",{session},device);
  sqlite.prepare("UPDATE bridge_session SET expires_at=?").run(Date.now()-1);
  assert.equal((await request("/device/poll",{session},device)).status,410);
  assert.equal((await (await call("get_balances")).json()).result.isError,true);
  sqlite.close();
});

test("stopping a session rejects a pending read without returning a cached balance",async()=>{
  const {sqlite,request,device,call}=setup();
  const session=crypto.randomUUID();
  await request("/device/start",{session},device);
  const pending=call("get_balances");
  let job;
  for(let i=0;i<20;i++){
    const r=await (await request("/device/poll",{session},device)).json();
    if(r.request){job=r.request;break;}
    await new Promise(r=>setTimeout(r,20));
  }
  assert.ok(job);
  const now=Date.now();
  await request("/device/stop",{session},device);
  const result=await (await pending).json();
  assert.equal(result.result.isError,true);
  assert.match(result.result.content[0].text,/desconectó/);
  assert.ok(Date.now()-now<3000);
  sqlite.close();
});
