import test from "node:test";
import assert from "node:assert/strict";
import { handleMovieRequest, preflight } from "../functions/movie-api/handler.ts";

const secret = "synthetic-server-key";
const movie = { id: 42, name: "Minions", releaseYear: 2015, itemTypeId: 15, extra: "native field" };

/** Creates isolated provider/quota services; all credentials and responses are synthetic. */
function fixture(overrides = {}) {
  const observed = { requests: [], quotas: 0 };
  const services = {
    secret: () => secret,
    quota: async () => { observed.quotas++; return { allowed: true }; },
    fetch: async (url, init) => {
      observed.requests.push({ url, init });
      return Response.json([movie]);
    },
    ...overrides,
  };
  return { observed, services, run: (query, method = "GET") => handleMovieRequest(
    new Request("https://project.supabase.co/functions/v1/movie-api?" + query, { method }), services) };
}

/** Input: a title with reserved characters. Action: search. Output: fixed-host native JSON. */
test("search encodes the title and sends the server key only to the fixed provider host", async () => {
  const f = fixture();
  const response = await f.run("action=search&query=" + encodeURIComponent("Minions & friends"));
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), [movie]);
  assert.equal(f.observed.quotas, 1);
  const { url, init } = f.observed.requests[0];
  assert.equal(new URL(url).origin, "https://www.doesthedogdie.com");
  assert.equal(new URL(url).pathname, "/api/v3/items");
  assert.equal(new URL(url).searchParams.get("q"), "Minions & friends");
  assert.equal(init.headers["X-API-KEY"], secret);
  assert.equal(init.redirect, "error");
  assert.equal(response.headers.get("Access-Control-Allow-Origin"), "*");
});

/** Input: each detail operation. Action: retrieve it. Output: exact fixed-provider item routes. */
for (const [action, payload, suffix] of [["details", movie, ""], ["ratings", [{ id: 8 }], "/ratings"]]) {
  test(`${action} returns native JSON and uses the selected provider identity`, async () => {
    let requested;
    const f = fixture({ fetch: async (url) => { requested = url; return Response.json(payload); } });
    const response = await f.run(`action=${action}&id=42`);
    assert.equal(response.status, 200);
    assert.equal(requested, `https://www.doesthedogdie.com/api/v3/items/42${suffix}`);
    assert.deepEqual(await response.json(), payload);
  });
}

/** Input: malformed or unallowlisted parameters. Action: validate. Output: zero quota/provider calls. */
for (const query of [
  "", "action=delete&id=42", "action=search", "action=search&query=%20",
  "action=search&query=" + "x".repeat(201), "action=search&query=a&query=b",
  "action=search&query=a&url=https://attacker.example", "action=search&query=a&action=details",
  "action=details", "action=details&id=0", "action=details&id=-1", "action=details&id=01",
  "action=details&id=1.5", "action=details&id=9223372036854775808",
  "action=ratings&id=../secrets", "action=details&id=42&query=unwanted",
]) {
  test(`invalid request is rejected before any upstream activity: ${query.slice(0, 75)}`, async () => {
    const f = fixture();
    assert.equal((await f.run(query)).status, 400);
    assert.equal(f.observed.quotas, 0);
    assert.equal(f.observed.requests.length, 0);
  });
}

/** Input: non-GET methods. Action: route the request. Output: no provider call or quota use. */
for (const method of ["POST", "PUT", "DELETE", "HEAD"]) {
  test(`${method} cannot turn the movie proxy into a write endpoint`, async () => {
    const f = fixture();
    assert.equal((await f.run("action=details&id=42", method)).status, 405);
    assert.equal(f.observed.requests.length, 0);
    assert.equal(f.observed.quotas, 0);
  });
}

/** Input: browser preflight. Action: route OPTIONS. Output: CORS with no credential/provider work. */
test("browser preflight requires no API request or quota reservation", async () => {
  const f = fixture({ secret: () => { throw new Error("Must not inspect a secret."); } });
  assert.equal((await f.run("", "OPTIONS")).status, 204);
  assert.equal(preflight().headers.get("Access-Control-Allow-Methods"), "GET, OPTIONS");
  assert.equal(f.observed.quotas, 0);
});

/** Input: absent, blank, or invalid server secret. Action: retrieve. Output: controlled 503, no fetch. */
for (const value of [undefined, "", "  ", "invalid\nsecret"]) {
  test(`missing or invalid dtdd secret configuration fails safely: ${JSON.stringify(value)}`, async () => {
    const f = fixture({ secret: () => value });
    const response = await f.run("action=search&query=Minions");
    assert.equal(response.status, 503);
    assert.equal(f.observed.requests.length, 0);
    assert.equal(f.observed.quotas, 0);
  });
}

/** Input: an exhausted minute/month budget. Action: reserve quota. Output: safe 429 without a fetch. */
for (const scope of ["minute", "month"]) {
  test(`${scope} quota exhaustion refuses the provider request`, async () => {
    const f = fixture({ quota: async () => ({ allowed: false, scope, retry_after: 12 }) });
    const response = await f.run("action=search&query=Minions");
    assert.equal(response.status, 429);
    assert.equal(response.headers.get("Retry-After"), "12");
    assert.equal((await response.json()).error,
      scope === "month" ? "monthly_limit_exceeded" : "rate_limit_exceeded");
    assert.equal(f.observed.requests.length, 0);
  });
}

/** Input: failed/malformed quota storage. Action: reserve quota. Output: fail closed before provider. */
for (const quota of [async () => { throw new Error(secret); }, async () => ({}), async () => ({ allowed: "yes" })]) {
  test("an unavailable quota guard cannot silently allow upstream traffic", async () => {
    const f = fixture({ quota });
    const response = await f.run("action=search&query=Minions");
    assert.equal(response.status, 503);
    assert.equal(f.observed.requests.length, 0);
    assert.ok(!(await response.text()).includes(secret));
  });
}

/** Input: documented provider failures. Action: translate status/envelope. Output: no raw secret/message. */
for (const [status, code] of [
  [401, "missing_api_key"], [401, "invalid_api_key"], [403, "upgrade_required"],
  [404, "not_found"], [429, "rate_limit_exceeded"], [429, "monthly_limit_exceeded"],
]) {
  test(`provider ${code} preserves its status and only the safe machine-readable code`, async () => {
    const f = fixture({ fetch: async () => Response.json(
      { error: code, message: `Private account information and ${secret}` },
      { status, headers: { "Retry-After": "12", "Set-Cookie": "private=1" } }) });
    const response = await f.run("action=search&query=Minions");
    assert.equal(response.status, status);
    const payload = await response.json();
    assert.equal(payload.error, code);
    assert.ok(!JSON.stringify(payload).includes(secret));
    assert.ok(!JSON.stringify(payload).includes("Private account"));
    assert.equal(response.headers.get("Set-Cookie"), null);
    assert.equal(response.headers.get("Retry-After"), status === 429 ? "12" : null);
  });
}

/** Input: an untrusted provider error/header. Action: sanitize. Output: no echoing arbitrary values. */
test("unknown provider codes and malformed retry values are never reflected", async () => {
  const f = fixture({ fetch: async () => Response.json({ error: secret, message: secret },
    { status: 429, headers: { "Retry-After": "private-account-value" } }) });
  const response = await f.run("action=search&query=Minions");
  assert.equal(response.status, 429);
  assert.equal(response.headers.get("Retry-After"), null);
  assert.ok(!(await response.text()).includes(secret));
});

/** Input: invalid successful bodies. Action: parse and validate. Output: controlled gateway failure. */
for (const [action, payload] of [["search&query=Minions", "not JSON"],
  ["search&query=Minions", "{}"], ["details&id=42", "[]"],
  ["details&id=42", '{"error":false}'], ["details&id=42", '{"error":null}']]) {
  test(`invalid provider success cannot become movie data: ${payload}`, async () => {
    const f = fixture({ fetch: async () => new Response(payload) });
    assert.equal((await f.run("action=" + action)).status, 502);
  });
}

/** Input: a chunked oversized body. Action: bounded reading. Output: safe rejection before parsing. */
test("responses larger than eight MiB are rejected without returning provider text", async () => {
  const f = fixture({ fetch: async () => new Response("x".repeat(8 * 1024 * 1024 + 1)) });
  assert.equal((await f.run("action=search&query=Minions")).status, 502);
});

/** Input: a transport exception containing a secret. Action: translate failure. Output: safe 502. */
test("provider connection failures do not leak exception content", async () => {
  const f = fixture({ fetch: async () => { throw new Error(secret); } });
  const response = await f.run("action=search&query=Minions");
  assert.equal(response.status, 502);
  assert.ok(!(await response.text()).includes(secret));
});

/** Input: an upstream success that echoes a credential. Action: inspect decoded JSON. Output: no leak. */
for (const encoded of [JSON.stringify([{ ...movie, debug: secret }]),
  JSON.stringify([{ ...movie, debug: secret }]).replaceAll("s", "\\u0073")]) {
  test("an echoed provider credential is blocked even inside successful or escaped JSON", async () => {
    const f = fixture({ fetch: async () => new Response(encoded) });
    const response = await f.run("action=search&query=Minions");
    assert.equal(response.status, 502);
    assert.ok(!(await response.text()).includes(secret));
  });
}

/** Input: a stalled provider. Action: abort its request. Output: bounded timeout with safe 504. */
test("a provider timeout aborts the request and returns a controlled gateway timeout", async () => {
  const f = fixture({ timeoutMs: 5, fetch: async (_url, init) => new Promise((_resolve, reject) => {
    init.signal.addEventListener("abort", () => reject(new Error(secret)), { once: true });
  }) });
  const response = await f.run("action=search&query=Minions");
  assert.equal(response.status, 504);
  assert.ok(!(await response.text()).includes(secret));
});
