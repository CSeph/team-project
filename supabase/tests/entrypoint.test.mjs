import { after, before, beforeEach, test } from "node:test";
import assert from "node:assert/strict";
import { registerHooks } from "node:module";

const project = "https://synthetic-project.supabase.co";
const publicKey = "sb_publishable_synthetic_client_key";
const serverKey = "sb_secret_synthetic_backend_key";
const providerKey = "synthetic_dtdd_server_key";
const environmentNames = ["SUPABASE_URL", "SUPABASE_PUBLISHABLE_KEYS", "SUPABASE_SECRET_KEYS",
  "SUPABASE_PUBLISHABLE_KEY", "SUPABASE_SECRET_KEY", "SUPABASE_JWKS", "SUPABASE_JWKS_URL",
  "dtdd", "DTDD", "MOVIE_PROXY_MINUTE_LIMIT", "MOVIE_PROXY_MONTH_LIMIT"];
const originalEnvironment = new Map(environmentNames.map((name) => [name, process.env[name]]));
const originalDeno = Object.getOwnPropertyDescriptor(globalThis, "Deno");
const originalFetch = globalThis.fetch;
const sdkUrl = import.meta.resolve("@supabase/server");
let entrypoint;
let hooks;
let calls;
let rpcStatus;
let rpcBody;

/** Loads the actual production entrypoint and published SDK, changing only npm: resolution for Node. */
before(async () => {
  Object.defineProperty(globalThis, "Deno", { configurable: true,
    value: { env: { get: (name) => process.env[name] } } });
  hooks = registerHooks({ resolve(specifier, context, nextResolve) {
    return specifier.startsWith("npm:@supabase/server@")
      ? { url: sdkUrl, shortCircuit: true } : nextResolve(specifier, context);
  } });
  entrypoint = (await import("../functions/movie-api/index.ts")).default;
});

/** Supplies synthetic platform secrets and intercepts every network destination before each scenario. */
beforeEach(() => {
  for (const name of environmentNames) delete process.env[name];
  process.env.SUPABASE_URL = project;
  process.env.SUPABASE_PUBLISHABLE_KEYS = JSON.stringify({ default: publicKey });
  process.env.SUPABASE_SECRET_KEYS = JSON.stringify({ default: serverKey });
  process.env.dtdd = providerKey;
  calls = [];
  rpcStatus = 200;
  rpcBody = { allowed: true };
  globalThis.fetch = async (input, init) => {
    const request = input instanceof Request ? input : new Request(input, init);
    const url = new URL(request.url);
    const recorded = { url, method: request.method, headers: request.headers,
      body: request.method === "GET" ? null : await request.text() };
    calls.push(recorded);
    if (url.origin === project && url.pathname === "/rest/v1/rpc/movie_proxy_take_quota") {
      return Response.json(rpcBody, { status: rpcStatus });
    }
    if (url.origin === "https://www.doesthedogdie.com") {
      const item = { id: 42, name: "Minions", releaseYear: 2015, itemTypeId: 15, extra: "native" };
      return Response.json(url.pathname.endsWith("/ratings") ? [{ id: 8 }]
        : url.pathname === "/api/v3/items" ? [item] : item);
    }
    throw new Error("Unexpected network destination in the entrypoint fixture.");
  };
});

/** Restores all process-global test shims; other test files also run in separate Node processes. */
after(() => {
  hooks?.deregister();
  globalThis.fetch = originalFetch;
  if (originalDeno) Object.defineProperty(globalThis, "Deno", originalDeno);
  else delete globalThis.Deno;
  for (const [name, value] of originalEnvironment) {
    if (value === undefined) delete process.env[name];
    else process.env[name] = value;
  }
});

/** Calls the real wrapper with a client-supplied key; no SDK authentication behavior is mocked. */
function invoke(key, query = "action=search&query=Minions", method = "GET", headers = {}) {
  return entrypoint.fetch(new Request(project + "/functions/v1/movie-api?" + query, {
    method, headers: { ...headers, ...(key === undefined ? {} : { apikey: key }) },
  }));
}

/** Checks the complete returned body without placing any synthetic secret in an assertion diff. */
async function safeBody(response) {
  const text = await response.text();
  assert.equal(text.includes(serverKey), false, "An administrative credential escaped the backend.");
  assert.equal(text.includes(providerKey), false, "The provider credential escaped the backend.");
  return JSON.parse(text);
}

/** Input: absent, invalid, or administrative client keys. Action: wrapper auth. Output: zero RPC/provider calls. */
for (const [name, key] of [["missing", undefined], ["invalid", "sb_publishable_unregistered"],
  ["server-secret", serverKey]]) {
  test(`the real SDK rejects ${name} credentials before any backend work`, async () => {
    const response = await invoke(key);
    assert.equal(response.status, 401);
    assert.equal(calls.length, 0);
    await safeBody(response);
  });
}

/** Input: a valid public key. Action: real wrapper, quota RPC, provider search. Output: native data, secret isolation. */
test("a publishable client key reaches the quota RPC and fixed provider through the real SDK", async () => {
  const response = await invoke(publicKey, undefined, "GET", { "X-API-KEY": "client-forged-provider-key" });
  assert.equal(response.status, 200);
  assert.deepEqual(await safeBody(response), [
    { id: 42, name: "Minions", releaseYear: 2015, itemTypeId: 15, extra: "native" },
  ]);
  assert.equal(calls.length, 2);
  assert.equal(calls[0].url.pathname, "/rest/v1/rpc/movie_proxy_take_quota");
  assert.equal(calls[0].method, "POST");
  assert.equal(calls[0].headers.get("apikey"), serverKey);
  assert.deepEqual(JSON.parse(calls[0].body), { p_minute_limit: 30, p_month_limit: 5000 });
  assert.equal(calls[1].url.origin, "https://www.doesthedogdie.com");
  assert.equal(calls[1].url.pathname, "/api/v3/items");
  assert.equal(calls[1].headers.get("X-API-KEY"), providerKey);
  assert.equal(calls[1].headers.get("apikey"), null);
  assert.equal(calls[1].headers.get("Authorization"), null);
});

/** Input: credential-free OPTIONS. Action: the thin entrypoint. Output: CORS without SDK/RPC/provider work. */
test("browser preflight works without a key or backend calls", async () => {
  const response = await invoke(undefined, "", "OPTIONS");
  assert.equal(response.status, 204);
  assert.equal(response.headers.get("Access-Control-Allow-Origin"), "*");
  assert.equal(calls.length, 0);
});

/** Input: a failing privileged RPC containing sensitive-looking text. Action: reserve quota. Output: safe 503, no provider. */
test("a real SDK RPC error fails closed without forwarding its private message", async () => {
  rpcStatus = 500;
  rpcBody = { code: "XX000", message: serverKey + " " + providerKey };
  const response = await invoke(publicKey);
  assert.equal(response.status, 503);
  assert.equal((await safeBody(response)).error, "movie_proxy_quota_unavailable");
  assert.equal(calls.length, 1);
  assert.equal(calls[0].url.origin, project);
});

/** Input: an exhausted quota RPC response. Action: the real wrapper pipeline. Output: 429 without provider traffic. */
test("quota denial through the real SDK never reaches the provider", async () => {
  rpcBody = { allowed: false, scope: "minute", retry_after: 7 };
  const response = await invoke(publicKey);
  assert.equal(response.status, 429);
  assert.equal(response.headers.get("Retry-After"), "7");
  assert.equal((await safeBody(response)).error, "rate_limit_exceeded");
  assert.equal(calls.length, 1);
});

/** Input: a public client with missing server administration settings. Action: lazy SDK client construction. Output: safe refusal. */
test("missing administrative environment cannot bypass the quota service", async () => {
  process.env.SUPABASE_SECRET_KEYS = "{}";
  const response = await invoke(publicKey);
  assert.equal(response.status, 503);
  assert.equal((await safeBody(response)).error, "movie_proxy_quota_unavailable");
  assert.equal(calls.length, 0);
});

/** Input: uppercase DTDD but no lowercase dtdd secret. Action: enter the handler. Output: 503 before quota/provider work. */
test("the production entrypoint requires the exact lowercase dtdd secret name", async () => {
  delete process.env.dtdd;
  process.env.DTDD = providerKey;
  const response = await invoke(publicKey);
  assert.equal(response.status, 503);
  assert.equal((await safeBody(response)).error, "movie_proxy_not_configured");
  assert.equal(calls.length, 0);
});
