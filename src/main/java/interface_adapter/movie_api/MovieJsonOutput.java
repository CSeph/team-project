package interface_adapter.movie_api;

import org.json.JSONObject;

/** OUTPUT 1: native provider JSON for callers outside the business-rule layer. */
public interface MovieJsonOutput {
  /** Returns {items: [...]} using native item fields; throws movienotfound for no movie matches. */
  JSONObject search(String query);

  /** Returns native item fields plus ratings (null if report retrieval failed). */
  JSONObject details(String id);
}
