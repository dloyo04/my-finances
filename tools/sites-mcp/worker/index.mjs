const tools = ["get_balances", "list_accounts"].map(name => ({
  name, description: name === "get_balances" ? "Read current balances in the selected NoMoney profile" : "List accounts in the selected NoMoney profile",
  inputSchema: { type: "object", properties: {}, additionalProperties: false },
  annotations: { readOnlyHint: true, destructiveHint: false }
}));
const toolNames = new Set(tools.map(t => t.name));
const json = (v, status = 200) => new Response(JSON.stringify(v), {status, headers: {"Content-Type":"application/json", "Cache-Control":"no-store"}});
const sleep = ms => new Promise(r => setTimeout(r, ms));
const idOk = x => typeof x === "string" && /^[0-9a-f-]{36}$/.test(x);
const enc = new TextEncoder();
const dec = new TextDecoder();
async function keyFor(secret) {
  return crypto.subtle.importKey("raw", await crypto.subtle.digest("SHA-256", enc.encode("nomoney-bridge-result:"+secret)), "AES-GCM", false, ["encrypt","decrypt"]);
}
async function seal(value, secret, id) {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const data = new Uint8Array(await crypto.subtle.encrypt({name:"AES-GCM",iv,additionalData:enc.encode(id)}, await keyFor(secret), enc.encode(JSON.stringify(value))));
  return JSON.stringify([Array.from(iv),Array.from(data)]);
}
async function unseal(value, secret, id) {
  const [iv,data] = JSON.parse(value);
  return JSON.parse(dec.decode(await crypto.subtle.decrypt({name:"AES-GCM",iv:new Uint8Array(iv),additionalData:enc.encode(id)},await keyFor(secret),new Uint8Array(data))));
}
async function sameSecret(a,b) {
  if (!a || !b || b.length < 32) return false;
  const x = new Uint8Array(await crypto.subtle.digest("SHA-256", enc.encode(a)));
  const y = new Uint8Array(await crypto.subtle.digest("SHA-256", enc.encode(b)));
  return x.reduce((v,k,i)=>v|(k^y[i]),0) === 0;
}
async function body(req) {
  const reader = req.body?.getReader();
  if (!reader) throw new Error("missing");
  let size=0;
  const parts=[];
  while(true) {
    const {value,done}=await reader.read();
    if(done) break;
    size+=value.length;
    if(size>262144){await reader.cancel();throw new Error("oversize");}
    parts.push(value);
  }
  const bytes = new Uint8Array(size);
  let offset=0; for(const part of parts){bytes.set(part,offset);offset+=part.length;}
  return JSON.parse(dec.decode(bytes));
}
const db = (env,sql,...args) => env.DB.prepare(sql).bind(...args);
async function prune(env,now) {
  await db(env,"DELETE FROM bridge_request WHERE expires_at <= ?",now).run();
  await db(env,"DELETE FROM bridge_session WHERE expires_at <= ? OR heartbeat <= ?",now,now-12000).run();
}
const rpc = (id,result) => json({jsonrpc:"2.0",id,result});
const rpcError = (id,message) => rpc(id,{isError:true,content:[{type:"text",text:message}]});
async function mcp(req,env,b,now) {
  const id=b.id??null;
  if(b.method==="server/discover") return rpc(id,{supportedVersions:["2026-07-28"],capabilities:{tools:{}}});
  if(b.method==="tools/list") return rpc(id,{tools});
  if(!env.OWNER_USER_ID || req.headers.get("oai-authenticated-user-id")!==env.OWNER_USER_ID) return json({error:"unauthorized"},403);
  if(b.method!=="tools/call" || !toolNames.has(b.params?.name) || Object.keys(b.params?.arguments??{}).length) return rpcError(id,"Unsupported read-only request");
  const s=await db(env,"SELECT * FROM bridge_session WHERE slot=1 AND expires_at>? AND heartbeat>?",now,now-12000).first();
  if(!s) return rpcError(id,"NoMoney no está conectado");
  const requestId=crypto.randomUUID();
  const expiry=now+10000;
  // Limit outstanding work per session; parallel requests are safe but bounded.
  const inserted=await db(env,"INSERT INTO bridge_request(id,session_id,tool,expires_at,state) SELECT ?,?,?,?,'pending' WHERE (SELECT count(*) FROM bridge_request WHERE session_id=? AND expires_at>?)<8",requestId,s.session_id,b.params.name,expiry,s.session_id,now).run();
  if(!inserted.meta.changes) return rpcError(id,"NoMoney is busy");
  try {
    while(Date.now()<expiry) {
      const row=await db(env,"SELECT r.state,r.response FROM bridge_request r JOIN bridge_session s ON s.session_id=r.session_id WHERE r.id=? AND r.expires_at>? AND s.expires_at>? AND s.heartbeat>?",requestId,Date.now(),Date.now(),Date.now()-12000).first();
      if(!row) return rpcError(id,"NoMoney se desconectó");
      if(row.state==="done" && row.response) {
        const result=await unseal(row.response,env.DEVICE_KEY,requestId);
        return rpc(id,result);
      }
      await sleep(250);
    }
    return rpcError(id,"NoMoney no respondió; vuelve a conectar la app");
  } finally {
    await db(env,"DELETE FROM bridge_request WHERE id=?",requestId).run();
  }
}
async function device(req,env,b,path,now) {
  const session=b.session;
  if(!idOk(session)) return json({error:"invalid session"},400);
  if(path==="/device/start") {
    const created=await db(env,"INSERT OR IGNORE INTO bridge_session(slot,session_id,expires_at,heartbeat) VALUES(1,?,?,?)",session,now+900000,now).run();
    return created.meta.changes ? json({ok:true}) : json({error:"session active"},409);
  }
  const active=await db(env,"SELECT session_id FROM bridge_session WHERE slot=1 AND session_id=? AND expires_at>? AND heartbeat>?",session,now,now-12000).first();
  if(!active) return json({error:"session expired"},410);
  if(path==="/device/stop") {
    await db(env,"DELETE FROM bridge_request WHERE session_id=?",session).run();
    await db(env,"DELETE FROM bridge_session WHERE session_id=?",session).run();
    return json({ok:true});
  }
  if(path==="/device/poll") {
    await db(env,"UPDATE bridge_session SET heartbeat=? WHERE session_id=? AND expires_at>?",now,session,now).run();
    const row=await db(env,"UPDATE bridge_request SET state='claimed' WHERE id=(SELECT id FROM bridge_request WHERE session_id=? AND state='pending' AND expires_at>? ORDER BY expires_at LIMIT 1) AND state='pending' RETURNING id,tool",session,now).first();
    return json({request:row??null});
  }
  if(path==="/device/result") {
    if(!idOk(b.id) || !b.result || !Array.isArray(b.result.content)) return json({error:"invalid result"},400);
    const result=await seal(b.result,env.DEVICE_KEY,b.id);
    const update=await db(env,"UPDATE bridge_request SET state='done',response=? WHERE id=? AND session_id=? AND state='claimed' AND expires_at>? AND EXISTS(SELECT 1 FROM bridge_session WHERE session_id=? AND expires_at>?)",result,b.id,session,now,session,now).run();
    return update.meta.changes ? json({ok:true}) : json({error:"request expired"},410);
  }
  return json({error:"not found"},404);
}
export default {async fetch(req,env) {
  const path=new URL(req.url).pathname;
  if(req.method==="GET" && path==="/") {
    // The owner reads the Site-scoped identifier on the private, authenticated page.
    return json({ownerId:req.headers.get("oai-authenticated-user-id"),service:"NoMoney bridge"});
  }
  if(req.method!=="POST") return json({error:"not found"},404);
  try {
    if(path!=="/mcp" && !["/device/start","/device/poll","/device/result","/device/stop"].includes(path)) return json({error:"not found"},404);
    const b=await body(req), now=Date.now();
    if(!b || typeof b!=="object" || Array.isArray(b)) return json({error:"invalid request"},400);
    if(path==="/mcp" && ["server/discover","tools/list"].includes(b.method)) return mcp(req,env,b,now);
    if(!env.DEVICE_KEY || env.DEVICE_KEY.length<32 || !env.OWNER_USER_ID) return json({error:"not configured"},503);
    // Authentication precedes any database work.
    if(path==="/mcp" && req.headers.get("oai-authenticated-user-id")!==env.OWNER_USER_ID) return json({error:"unauthorized"},403);
    if(path.startsWith("/device/") && !await sameSecret(req.headers.get("X-NoMoney-Device-Key"),env.DEVICE_KEY)) return json({error:"unauthorized"},403);
    await prune(env,now);
    if(path==="/mcp") return await mcp(req,env,b,now);
    if(path.startsWith("/device/")) return await device(req,env,b,path,now);
    return json({error:"not found"},404);
  } catch { return json({error:"bridge request failed"},400); }
}};
