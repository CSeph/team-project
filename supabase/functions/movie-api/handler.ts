/** Dependencies supplied by the Edge Function wrapper, isolated for deterministic HTTP tests. */
export interface MovieProxyServices {
  secret: () => string | undefined;
  quota: () => Promise<{ allowed: boolean; retry_after?: number; scope?: string }>;
  fetch: typeof fetch;
  timeoutMs?: number;
}

const upstreamRoot = "https://www.doesthedogdie.com/api/v3/";
const maximumBody = 8 * 1024 * 1024;
const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "apikey, authorization, content-type, x-client-info",
  "Access-Control-Allow-Methods": "GET, OPTIONS",
};
const providerErrors = new Set([
  "missing_api_key", "invalid_api_key", "upgrade_required", "not_found",
  "rate_limit_exceeded", "monthly_limit_exceeded",
]);

/** Returns a browser preflight response without contacting the provider or reading secrets. */
export function preflight(): Response {
  return new Response(null, { status: 204, headers: cors });
}

/** Builds a fixed, safe failure envelope; provider messages and credentials never enter it. */
function failure(status: number, error: string, retry?: number): Response {
  const headers: Record<string, string> = {
    ...cors,
    "Content-Type": "application/json",
    "Cache-Control": "no-store",
  };
  if (retry !== undefined) headers["Retry-After"] = String(retry);
  return new Response(JSON.stringify({ error, message: "Movie information could not be loaded." }),
    { status, headers });
}

/** Validates an allowlisted operation and produces only a path under the fixed upstream host. */
function operation(request: Request): { path: string; array: boolean } | null {
  const params = new URL(request.url).searchParams;
  const action = params.get("action");
  const allowed = action === "search" ? ["action", "query"] : ["action", "id"];
  if ([...params.keys()].some((key) => !allowed.includes(key) || params.getAll(key).length !== 1)) {
    return null;
  }
  if (action === "search") {
    const query = params.get("query")?.trim();
    return query && query.length <= 200
      ? { path: "items?q=" + encodeURIComponent(query), array: true } : null;
  }
  if (action !== "details" && action !== "ratings") return null;
  const id = params.get("id") ?? "";
  if (!/^[1-9][0-9]{0,18}$/.test(id) || BigInt(id) > 9223372036854775807n) return null;
  return { path: "items/" + id + (action === "ratings" ? "/ratings" : ""),
    array: action === "ratings" };
}

/** Reads a capped body, including chunked responses that have no trustworthy Content-Length. */
async function body(response: Response): Promise<string> {
  if (!response.body) return "";
  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  const parts: string[] = [];
  let size = 0;
  try {
    while (true) {
      const next = await reader.read();
      if (next.done) break;
      size += next.value.byteLength;
      if (size > maximumBody) throw new Error("Provider body exceeds the limit.");
      parts.push(decoder.decode(next.value, { stream: true }));
    }
    parts.push(decoder.decode());
    return parts.join("");
  } finally {
    try { await reader.cancel(); } catch { /* The stream may already be aborted. */ }
    reader.releaseLock();
  }
}

/** Accepts only bounded numeric retry seconds, never an arbitrary upstream header value. */
function retrySeconds(value: string | null): number | undefined {
  return value !== null && /^[0-9]{1,9}$/.test(value.trim()) ? Number(value.trim()) : undefined;
}

/**
 * Handles one movie request after the wrapper validates the Supabase publishable key.
 *
 * - Input: an allowlisted search/details/ratings request and server-only DTDD/quota services.
 * - Action: bounds and throttles the fixed-host HTTPS request; interprets provider failures.
 * - Output: native provider JSON or a sanitized {error,message} HTTP failure returns to Java.
 *
 * SRP keeps proxy protocol handling separate from authentication and persistence. Pattern: Adapter.
 * Failure handling follows DTDD's JSON error envelope and 401/403/404/429 statuses. A numeric
 * Retry-After is preserved; network, timeout, malformed, and oversize failures return safe errors.
 */
export async function handleMovieRequest(
  request: Request, services: MovieProxyServices,
): Promise<Response> {
  if (request.method === "OPTIONS") return preflight();
  if (request.method !== "GET") return failure(405, "method_not_allowed");
  const target = operation(request);
  if (!target) return failure(400, "invalid_movie_request");
  const key = services.secret()?.trim();
  if (!key || !/^[\x21-\x7E]{1,512}$/.test(key)) {
    return failure(503, "movie_proxy_not_configured");
  }
  try {
    const quota = await services.quota();
    if (typeof quota?.allowed !== "boolean") throw new Error("Invalid quota response.");
    if (!quota.allowed) {
      const retry = Number.isSafeInteger(quota.retry_after) && quota.retry_after! > 0
        && quota.retry_after! <= 999999999 ? quota.retry_after : undefined;
      return failure(429, quota.scope === "month"
        ? "monthly_limit_exceeded" : "rate_limit_exceeded", retry);
    }
  } catch {
    return failure(503, "movie_proxy_quota_unavailable");
  }
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), services.timeoutMs ?? 14000);
  try {
    const response = await services.fetch(upstreamRoot + target.path, {
      method: "GET", redirect: "error", signal: controller.signal,
      headers: { "X-API-KEY": key, Accept: "application/json" },
    });
    const text = await body(response);
    let value: unknown;
    try { value = JSON.parse(text); } catch { return failure(502, "upstream_invalid_response"); }
    const error = value !== null && typeof value === "object" && !Array.isArray(value)
      && "error" in value ? (value as { error: unknown }).error : undefined;
    if (response.status !== 200 || error !== undefined) {
      const code = typeof error === "string" && providerErrors.has(error)
        ? error : "upstream_unavailable";
      const status = response.status >= 400 && response.status <= 599 ? response.status : 502;
      return failure(status, code, status === 429
        ? retrySeconds(response.headers.get("Retry-After")) : undefined);
    }
    if (target.array ? !Array.isArray(value)
      : value === null || typeof value !== "object" || Array.isArray(value)) {
      return failure(502, "upstream_invalid_response");
    }
    if (JSON.stringify(value).includes(key)) {
      return failure(502, "upstream_invalid_response");
    }
    return new Response(text, { status: 200, headers: {
      ...cors, "Content-Type": "application/json", "Cache-Control": "no-store",
    } });
  } catch {
    return failure(controller.signal.aborted ? 504 : 502,
      controller.signal.aborted ? "upstream_timeout" : "upstream_unavailable");
  } finally {
    clearTimeout(timeout);
  }
}
