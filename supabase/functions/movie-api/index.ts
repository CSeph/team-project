import { withSupabase } from "npm:@supabase/server@1.10.0";
import { handleMovieRequest, preflight } from "./handler.ts";

/** Accepts public movie clients; private account data is never served by this function. */
const movie = withSupabase({ auth: "publishable" }, async (request, context) => {
  return await handleMovieRequest(request, {
    secret: () => Deno.env.get("DTDD"),
    fetch,
    timeoutMs: 10000,
    quota: async () => {
      const { data, error } = await context.supabaseAdmin.rpc("movie_proxy_take_quota", {
        p_minute_limit: Number(Deno.env.get("MOVIE_PROXY_MINUTE_LIMIT") ?? "30"),
        p_month_limit: Number(Deno.env.get("MOVIE_PROXY_MONTH_LIMIT") ?? "5000"),
      }).abortSignal(AbortSignal.timeout(3000));
      if (error) throw new Error("The movie proxy quota service is unavailable.");
      return data;
    },
  });
});

/** Browser preflight has no credentials; all actual requests pass the publishable-key wrapper. */
export default {
  fetch: (request: Request) => request.method === "OPTIONS" ? preflight() : movie(request),
};
