package pl.planer.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;

/** Ostatnia kopia planu przekazana przez stronę i wyliczanie zajęć na dany dzień. */
final class Plan {
  static final class Item {
    String id, title, time, cat; long start, end; boolean done, remind, loose, nocheck, fixed;
  }

  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("planer", Context.MODE_PRIVATE); }

  private static String iso(Calendar d) { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d.getTime()); }

  private static boolean has(JSONArray a, Object v) {
    if (a == null) return false;
    for (int i = 0; i < a.length(); i++) if (String.valueOf(a.opt(i)).equals(String.valueOf(v))) return true;
    return false;
  }

  private static int weekCount(JSONArray log, Calendar date) {
    Calendar m = (Calendar) date.clone();
    m.add(Calendar.DATE, -((m.get(Calendar.DAY_OF_WEEK) + 5) % 7));
    int n = 0;
    for (int i = 0; i < 7; i++) {
      if (has(log, iso(m))) n++;
      m.add(Calendar.DATE, 1);
    }
    return n;
  }

  private static String plusDay(String iso) {
    try {
      Calendar c = Calendar.getInstance();
      c.setTime(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso));
      c.add(Calendar.DATE, 1);
      return iso(c);
    } catch (java.text.ParseException e) { return iso; }
  }

  private static boolean away(List<String[]> trips, String d, String time) {
    for (String[] t : trips)
      if (d.compareTo(t[0]) >= 0 && d.compareTo(t[1]) <= 0
          && !(d.equals(t[0]) && !t[2].isEmpty() && !time.isEmpty() && time.compareTo(t[2]) < 0)
          && !(d.equals(t[1]) && !t[3].isEmpty() && !time.isEmpty() && time.compareTo(t[3]) >= 0)) return true;
    return false;
  }

  static List<Item> day(Context c, Calendar date) {
    List<Item> out = new ArrayList<>();
    try {
      JSONArray all = new JSONArray(prefs(c).getString("data", "[]"));
      String d = iso(date);
      int dow = date.get(Calendar.DAY_OF_WEEK) - 1;
      // wyjazdy do rodziców: zakres from..to, godzina wyjazdu dotyczy tylko pierwszego dnia
      List<String[]> trips = new ArrayList<>();
      for (int i = 0; i < all.length(); i++) {
        JSONObject o = all.getJSONObject(i);
        if (!o.optString("kind").equals("away")) continue;
        String from = o.optString("from"), to = o.optString("to");
        if (from.isEmpty() && o.optString("id").length() >= 15) from = o.optString("id").substring(5);
        if (to.isEmpty()) to = plusDay(from);
        trips.add(new String[]{from, to, o.optString("time"), o.optString("back")});
      }
      boolean onLeave = false;
      for (int i = 0; i < all.length(); i++) {
        JSONObject o = all.getJSONObject(i);
        if (o.optString("kind").equals("leave") && d.compareTo(o.optString("from")) >= 0 && d.compareTo(o.optString("to")) <= 0) onLeave = true;
      }
      for (int i = 0; i < all.length(); i++) {
        JSONObject o = all.getJSONObject(i);
        String kind = o.optString("kind");
        if (onLeave && kind.equals("fixed") && o.optBoolean("off") && (o.optInt("mins") >= 300 || o.optString("title").toLowerCase().contains("prac"))) continue;
        boolean done;
        String time = o.optString("time");
        if (kind.equals("fixed") || kind.equals("habit")) {
          // jednorazowe przesunięcia: moves[pierwotny dzień] = {date, time}
          JSONObject moves = o.optJSONObject("moves"), here = null;
          if (moves != null)
            for (Iterator<String> k = moves.keys(); k.hasNext(); ) {
              JSONObject m = moves.optJSONObject(k.next());
              if (m != null && d.equals(m.optString("date"))) here = m;
            }
          if (here != null) time = here.optString("time");
          else {
            if (moves != null && moves.has(d)) continue;
            if (!has(o.optJSONArray("days"), dow) || d.compareTo(o.optString("from")) < 0) continue;
            if (o.optBoolean("home") && away(trips, d, time)) continue;
          }
          done = has(o.optJSONArray("log"), d);
          // nawyk "N razy w tygodniu": po osiągnięciu celu nie przypominaj do końca tygodnia
          int times = o.optInt("times");
          if (times > 0 && !done && weekCount(o.optJSONArray("log"), date) >= times) continue;
        } else if (kind.isEmpty()) {
          if (!d.equals(o.optString("date"))) continue;
          done = o.optBoolean("done");
        } else continue;
        Item it = new Item();
        it.id = o.optString("id");
        it.nocheck = o.optBoolean("nocheck") || o.optBoolean("off");
        it.title = o.optString("title");
        it.cat = o.optString("cat");
        it.fixed = kind.equals("fixed");
        it.time = time;
        it.done = done;
        if (it.time.matches("\\d\\d:\\d\\d")) {
          Calendar s = (Calendar) date.clone();
          s.set(Calendar.HOUR_OF_DAY, Integer.parseInt(it.time.substring(0, 2)));
          s.set(Calendar.MINUTE, Integer.parseInt(it.time.substring(3)));
          s.set(Calendar.SECOND, 0);
          s.set(Calendar.MILLISECOND, 0);
          it.start = s.getTimeInMillis();
          it.end = it.start + Math.max(15, o.optInt("mins", 30)) * 60000L;
          // bez przypomnień o całodniowej pracy
          it.remind = !done && !o.optBoolean("noremind") && !(o.optBoolean("off") && o.optInt("mins") >= 480);
        } else { it.time = ""; it.loose = !done && !o.optBoolean("off") && !o.optBoolean("noremind"); }
        out.add(it);
      }
    } catch (Exception e) { /* uszkodzona kopia: pusty dzień */ }
    Collections.sort(out, (a, b) -> (a.time.isEmpty() ? "99" : a.time).compareTo(b.time.isEmpty() ? "99" : b.time));
    return out;
  }
}
