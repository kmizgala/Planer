package pl.planer.app;

import android.content.Context;
import org.json.*;

/** Odhaczenia z widżetu: od razu w kopii planu, a do planera trafiają przy otwarciu aplikacji. */
final class Ops {
  static synchronized JSONArray pending(Context c) {
    try { return new JSONArray(Plan.prefs(c).getString("ops", "[]")); }
    catch (JSONException e) { return new JSONArray(); }
  }

  static synchronized void add(Context c, String id, String date, boolean done) {
    try {
      JSONArray ops = pending(c).put(new JSONObject().put("id", id).put("date", date).put("done", done));
      Plan.prefs(c).edit().putString("ops", ops.toString())
          .putString("data", apply(Plan.prefs(c).getString("data", "[]"), ops)).apply();
    } catch (JSONException e) { /* nic do zapisania */ }
  }

  static synchronized void ack(Context c, int n) {
    JSONArray ops = pending(c);
    for (int i = 0; i < n && ops.length() > 0; i++) ops.remove(0);
    Plan.prefs(c).edit().putString("ops", ops.toString()).apply();
  }

  static String apply(String json, JSONArray ops) {
    try {
      JSONArray all = new JSONArray(json);
      for (int k = 0; k < ops.length(); k++) {
        JSONObject op = ops.getJSONObject(k);
        for (int i = 0; i < all.length(); i++) {
          JSONObject o = all.getJSONObject(i);
          if (!o.optString("id").equals(op.getString("id"))) continue;
          if (o.optString("kind").isEmpty()) o.put("done", op.getBoolean("done"));
          else {
            JSONArray log = o.optJSONArray("log"), next = new JSONArray();
            for (int n = 0; log != null && n < log.length(); n++)
              if (!log.getString(n).equals(op.getString("date"))) next.put(log.getString(n));
            if (op.getBoolean("done")) next.put(op.getString("date"));
            o.put("log", next);
          }
        }
      }
      return all.toString();
    } catch (JSONException e) { return json; }
  }
}