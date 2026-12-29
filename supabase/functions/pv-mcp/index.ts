// PV String T&C — MCP server (Supabase Edge Function)
// Lets Claude read, add and edit the PV module and inverter model libraries of ONE account.
// Secrets (Edge Functions -> Secrets):  MCP_KEY  (long random text)   MCP_USER_ID  (uuid of your account)
// SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are provided automatically.

const URL_ = Deno.env.get("SUPABASE_URL")!;
const SRK = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
const KEY = Deno.env.get("MCP_KEY") || "";
const UID = Deno.env.get("MCP_USER_ID") || "";

const H = { apikey: SRK, Authorization: "Bearer " + SRK, "Content-Type": "application/json" };
const CORS = { "access-control-allow-origin": "*", "access-control-allow-headers": "*", "access-control-allow-methods": "GET,POST,DELETE,OPTIONS" };

const MOD_NUM = ["pmp", "vmp", "imp", "voc", "isc", "eff", "maxsysv", "fuse", "tcpmax", "tcvoc", "tcisc", "len", "wid", "dep", "area", "bifaciality"];
const INV_NUM = ["ratedac", "ratedv", "freq", "eff", "maxout", "maxvin", "mpptmin", "mpptmax", "maxcurmppt", "nmppt", "ninputs"];

type Row = { user_id: string; data: any; updated: number };

async function getRow(): Promise<Row | null> {
  const r = await fetch(`${URL_}/rest/v1/pv_settings?user_id=eq.${UID}&select=*`, { headers: H });
  if (!r.ok) throw new Error("Database read failed: " + (await r.text()));
  const rows = await r.json();
  return rows[0] || null;
}
async function saveRow(row: Row, data: any) {
  const next = Math.max(Date.now(), (row.updated || 0) + 1);
  // optimistic lock: only write if nobody changed the row meanwhile
  const r = await fetch(`${URL_}/rest/v1/pv_settings?user_id=eq.${UID}&updated=eq.${row.updated}`, {
    method: "PATCH", headers: { ...H, Prefer: "return=representation" }, body: JSON.stringify({ data, updated: next }),
  });
  if (!r.ok) throw new Error("Database write failed: " + (await r.text()));
  const out = await r.json();
  if (!out.length) throw new Error("The library changed while saving (the app synced at the same time). Please try again.");
}
function uid() { return Math.random().toString(36).slice(2, 10) + Date.now().toString(36); }
const norm = (s: any) => String(s ?? "").toLowerCase().replace(/\s+/g, " ").trim();
function num(v: any) { if (v === null || v === undefined || v === "") return null; const n = Number(v); return isNaN(n) ? null : n; }

function listOf(data: any, which: "modules" | "inverters") { return which === "modules" ? (data.moduleLibrary ||= []) : (data.inverterModelLibrary ||= []); }
function summarize(x: any) { return x; }

async function withLibrary(fn: (data: any) => any) {
  const row = await getRow();
  if (!row) throw new Error("No library found for this account yet. Open the app, log in and tap Sync now once, then try again.");
  const data = row.data || {};
  const result = fn(data);
  if (result && result.__write) { await saveRow(row, data); }
  return result;
}

const TOOLS = [
  {
    name: "list_modules", description: "List PV modules (panels) in the library. Optional text filter on make/model.",
    inputSchema: { type: "object", properties: { query: { type: "string" }, limit: { type: "number" } } },
  },
  {
    name: "list_inverter_models", description: "List inverter models in the library. Optional text filter on make/model.",
    inputSchema: { type: "object", properties: { query: { type: "string" }, limit: { type: "number" } } },
  },
  {
    name: "upsert_module",
    description: "Add a PV module, or update it if the same id (or the same make + model + pmp) exists. Only make, voc and isc are required for a new module. Units: pmp W, vmp/voc V, imp/isc A, eff %, maxsysv V, fuse A, tcpmax/tcvoc/tcisc %/°C, len/wid/dep mm, area m², bifaciality %. Fields not given keep their current value.",
    inputSchema: {
      type: "object", required: ["make"], properties: {
        id: { type: "string" }, make: { type: "string" }, model: { type: "string" }, bifacial: { type: "boolean" },
        pmp: { type: "number" }, vmp: { type: "number" }, imp: { type: "number" }, voc: { type: "number" }, isc: { type: "number" },
        eff: { type: "number" }, maxsysv: { type: "number" }, fuse: { type: "number" }, tcpmax: { type: "number" }, tcvoc: { type: "number" },
        tcisc: { type: "number" }, len: { type: "number" }, wid: { type: "number" }, dep: { type: "number" }, area: { type: "number" }, bifaciality: { type: "number" },
      },
    },
  },
  {
    name: "upsert_inverter_model",
    description: "Add an inverter model, or update it if the same id (or the same make + model) exists. Units: ratedac W, ratedv V, freq Hz, eff %, maxout A (max AC output current), maxvin V (max DC input voltage), mpptmin/mpptmax V, maxcurmppt A, nmppt and ninputs counts. Fields not given keep their current value.",
    inputSchema: {
      type: "object", required: ["make", "model"], properties: {
        id: { type: "string" }, make: { type: "string" }, model: { type: "string" },
        ratedac: { type: "number" }, ratedv: { type: "number" }, freq: { type: "number" }, eff: { type: "number" }, maxout: { type: "number" },
        maxvin: { type: "number" }, mpptmin: { type: "number" }, mpptmax: { type: "number" }, maxcurmppt: { type: "number" }, nmppt: { type: "number" }, ninputs: { type: "number" },
      },
    },
  },
  {
    name: "delete_module", description: "Delete a PV module by id. Ask the user to confirm first.",
    inputSchema: { type: "object", required: ["id"], properties: { id: { type: "string" } } },
  },
  {
    name: "delete_inverter_model", description: "Delete an inverter model by id. Ask the user to confirm first.",
    inputSchema: { type: "object", required: ["id"], properties: { id: { type: "string" } } },
  },
];

function filterList(list: any[], a: any) {
  const q = norm(a.query), lim = Math.min(Number(a.limit) || 50, 200);
  return list.filter((x) => !q || norm(x.make + " " + x.model).includes(q)).slice(0, lim).map(summarize);
}

async function callTool(name: string, a: any) {
  a = a || {};
  switch (name) {
    case "list_modules": return await withLibrary((d) => ({ count: listOf(d, "modules").length, items: filterList(listOf(d, "modules"), a) }));
    case "list_inverter_models": return await withLibrary((d) => ({ count: listOf(d, "inverters").length, items: filterList(listOf(d, "inverters"), a) }));
    case "upsert_module": {
      if (!String(a.make || "").trim()) throw new Error("make is required");
      return await withLibrary((d) => {
        const list = listOf(d, "modules");
        let ex = a.id ? list.find((x: any) => x.id === a.id) : null;
        if (!ex) ex = list.find((x: any) => norm(x.make) === norm(a.make) && norm(x.model) === norm(a.model) && (num(a.pmp) === null || num(x.pmp) === num(a.pmp)));
        const patch: any = { make: String(a.make).trim(), model: String(a.model ?? ex?.model ?? "").trim() };
        for (const f of MOD_NUM) if (a[f] !== undefined) patch[f] = num(a[f]);
        if (a.bifacial !== undefined) patch.bifacial = !!a.bifacial;
        if (a.len !== undefined || a.wid !== undefined) {
          const L = num(a.len ?? ex?.len), W = num(a.wid ?? ex?.wid);
          if (a.area === undefined && L && W) patch.area = +((L / 1000) * (W / 1000)).toFixed(6);
        }
        if (!ex) {
          if (num(a.voc) === null || num(a.isc) === null) throw new Error("A new module needs voc and isc.");
          const it = { id: uid(), preset: false, bifacial: false, bifaciality: 0, tcpmax: 0, tcvoc: 0, tcisc: 0, ...patch };
          list.push(it); return { __write: true, action: "added", item: it };
        }
        Object.assign(ex, patch); return { __write: true, action: "updated", item: ex };
      });
    }
    case "upsert_inverter_model": {
      if (!String(a.make || "").trim() || !String(a.model || "").trim()) throw new Error("make and model are required");
      return await withLibrary((d) => {
        const list = listOf(d, "inverters");
        let ex = a.id ? list.find((x: any) => x.id === a.id) : null;
        if (!ex) ex = list.find((x: any) => norm(x.make) === norm(a.make) && norm(x.model) === norm(a.model));
        const patch: any = { make: String(a.make).trim(), model: String(a.model).trim() };
        for (const f of INV_NUM) if (a[f] !== undefined) patch[f] = num(a[f]);
        if (!ex) { const it = { id: uid(), ...patch }; list.push(it); return { __write: true, action: "added", item: it }; }
        Object.assign(ex, patch); return { __write: true, action: "updated", item: ex };
      });
    }
    case "delete_module": case "delete_inverter_model": {
      const which = name === "delete_module" ? "modules" : "inverters";
      return await withLibrary((d) => {
        const list = listOf(d, which);
        const i = list.findIndex((x: any) => x.id === a.id);
        if (i < 0) throw new Error("Not found: " + a.id);
        const [gone] = list.splice(i, 1);
        if (which === "inverters" && gone.preset) { (d.deletedPresetInverterIds ||= []).includes(gone.id) || d.deletedPresetInverterIds.push(gone.id); }
        return { __write: true, action: "deleted", item: gone };
      });
    }
    default: throw new Error("Unknown tool: " + name);
  }
}

const json = (obj: any, status = 200) => new Response(JSON.stringify(obj), { status, headers: { ...CORS, "content-type": "application/json" } });

async function handle(msg: any) {
  const { id, method, params } = msg;
  if (method === "initialize") {
    return { jsonrpc: "2.0", id, result: { protocolVersion: params?.protocolVersion || "2025-03-26", capabilities: { tools: {} }, serverInfo: { name: "pv-string-tc-libraries", version: "1.0.0" } } };
  }
  if (method === "ping") return { jsonrpc: "2.0", id, result: {} };
  if (method === "tools/list") return { jsonrpc: "2.0", id, result: { tools: TOOLS } };
  if (method === "tools/call") {
    try {
      const out = await callTool(params?.name, params?.arguments);
      if (out && out.__write) delete out.__write;
      return { jsonrpc: "2.0", id, result: { content: [{ type: "text", text: JSON.stringify(out, null, 1) + (out?.action ? "\nDone. Open the app and tap Sync now to get it on your devices." : "") }] } };
    } catch (e) {
      return { jsonrpc: "2.0", id, result: { isError: true, content: [{ type: "text", text: String((e as Error).message || e) }] } };
    }
  }
  if (id === undefined) return null;   // notification
  return { jsonrpc: "2.0", id, error: { code: -32601, message: "Method not found" } };
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
  const u = new URL(req.url);
  const given = u.searchParams.get("key") || (req.headers.get("authorization") || "").replace(/^Bearer\s+/i, "");
  if (!KEY || KEY.length < 16 || !UID || given !== KEY) return json({ error: "unauthorized" }, 401);
  if (req.method === "GET") return new Response("pv-mcp ok", { status: 200, headers: CORS });
  if (req.method !== "POST") return json({ error: "method not allowed" }, 405);
  let body: any;
  try { body = await req.json(); } catch { return json({ jsonrpc: "2.0", id: null, error: { code: -32700, message: "Parse error" } }, 400); }
  if (Array.isArray(body)) {
    const outs = (await Promise.all(body.map(handle))).filter((x) => x);
    return outs.length ? json(outs) : new Response(null, { status: 202, headers: CORS });
  }
  const out = await handle(body);
  return out ? json(out) : new Response(null, { status: 202, headers: CORS });
});
