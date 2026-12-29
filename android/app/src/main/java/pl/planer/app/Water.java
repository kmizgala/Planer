package pl.planer.app;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.*;

/** Widżet "Woda": licznik szklanek i przypomnienia co 2 godziny, dopóki widżet jest na ekranie. */
public class Water extends AppWidgetProvider {
  static final int GOAL = 6;
  private static final String ADD = "pl.planer.app.WATER_ADD", UNDO = "pl.planer.app.WATER_UNDO", REMIND = "pl.planer.app.WATER_REMIND",
      EXTRA = "label", SNOOZE = "pl.planer.app.WATER_SNOOZE";

  private static String key() { return "water-" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
  static int count(Context c) { return Plan.prefs(c).getInt(key(), 0); }

  /** Szklanki z wszystkich zapisanych dni: {"2026-12-20":4,...}. */
  static String days(Context c) {
    org.json.JSONObject o = new org.json.JSONObject();
    for (java.util.Map.Entry<String, ?> e : Plan.prefs(c).getAll().entrySet())
      if (e.getKey().matches("water-\\d{4}-\\d\\d-\\d\\d") && e.getValue() instanceof Integer)
        try { o.put(e.getKey().substring(6), e.getValue()); } catch (org.json.JSONException x) { /* pomiń */ }
    return o.toString();
  }

  @Override public void onReceive(Context c, Intent i) {
    String a = String.valueOf(i.getAction());
    if (a.equals(SNOOZE)) {
      c.getSystemService(NotificationManager.class).cancel(888);
      alarm(c, System.currentTimeMillis() + 15 * 60000L, PendingIntent.getBroadcast(c, 10, new Intent(c, Water.class).setAction(REMIND).putExtra(EXTRA, i.getStringExtra(EXTRA)),
          PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
      return;
    }
    if (a.equals(ADD) || a.equals(UNDO)) {
      int n = Math.max(0, Math.min(30, count(c) + (a.equals(ADD) ? 1 : -1)));
      Plan.prefs(c).edit().putInt(key(), n).apply();
      WearSync.send(c, n);
      c.getSystemService(NotificationManager.class).cancel(888);
    } else if (a.equals(REMIND)) {
      if (placed(c) && count(c) < GOAL) {
        remind(c, i.getStringExtra(EXTRA));
      }
    } else super.onReceive(c, i);
    refresh(c);
    schedule(c);
  }

  /** Stan przysłany z zegarka. */
  static void set(Context c, int n) {
    boolean more = n > count(c);
    Plan.prefs(c).edit().putInt(key(), n).apply();
    if (more) {
      c.getSystemService(NotificationManager.class).cancel(888);
    }
    refresh(c);
  }

  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { refresh(c); }

  private static boolean placed(Context c) {
    AppWidgetManager m = AppWidgetManager.getInstance(c);
    return m.getAppWidgetIds(new ComponentName(c, Water.class)).length + m.getAppWidgetIds(new ComponentName(c, WaterGlass.class)).length > 0;
  }

  private static PendingIntent action(Context c, String a) {
    return PendingIntent.getBroadcast(c, 10, new Intent(c, Water.class).setAction(a),
        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  static void refresh(Context c) {
    AppWidgetManager m = AppWidgetManager.getInstance(c);
    int n = count(c);
    float level = Math.min(n, GOAL) / (float) GOAL;
    RemoteViews tile = new RemoteViews(c.getPackageName(), R.layout.water);
    android.text.SpannableString big = new android.text.SpannableString(n + " z " + GOAL);
    String ns = String.valueOf(n);
    big.setSpan(new android.text.style.AbsoluteSizeSpan(48, true), 0, ns.length(), 0);
    big.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), 0, ns.length(), 0);
    big.setSpan(new android.text.style.AbsoluteSizeSpan(22, true), ns.length(), big.length(), 0);
    tile.setTextViewText(R.id.water_head, big);
    tile.setImageViewBitmap(R.id.water_bg, tileBg(level));
    tile.setOnClickPendingIntent(R.id.tile, action(c, ADD));
    for (int id : m.getAppWidgetIds(new ComponentName(c, Water.class))) m.updateAppWidget(id, tile);
    RemoteViews gl = new RemoteViews(c.getPackageName(), R.layout.water_glass);
    gl.setImageViewBitmap(R.id.water_glass, glass(c, level));
    gl.setOnClickPendingIntent(R.id.water_glass, action(c, ADD));
    gl.setOnClickPendingIntent(R.id.water_add, action(c, ADD));
    for (int id : m.getAppWidgetIds(new ComponentName(c, WaterGlass.class))) m.updateAppWidget(id, gl);
  }

  /** Ciemna kafelka z falą wody sięgającą do poziomu wypicia. */
  private static Bitmap tileBg(float level) {
    int w = 360, h = 360;
    Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    Canvas g = new Canvas(b);
    Path clip = new Path();
    clip.addRoundRect(new RectF(0, 0, w, h), 56, 56, Path.Direction.CW);
    g.clipPath(clip);
    g.drawColor(0xFF0F1719);
    if (level > 0) {
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      p.setColor(0xFF1D6C92);
      float top = h - level * (h - 14);
      Path wv = new Path();
      wv.moveTo(0, top);
      for (int x = 0; x < w; x += 180) {
        wv.quadTo(x + 45, top - 16, x + 90, top);
        wv.quadTo(x + 135, top + 16, x + 180, top);
      }
      wv.lineTo(w, h);
      wv.lineTo(0, h);
      wv.close();
      g.drawPath(wv, p);
    }
    return b;
  }

  /** Szklanka zwężana ku dołowi; woda sięga do podanej części wysokości. */
  private static Bitmap glass(Context c, float level) {
    Bitmap b = Bitmap.createBitmap(200, 240, Bitmap.Config.ARGB_8888);
    Canvas g = new Canvas(b);
    Path shape = new Path();
    shape.moveTo(30, 12);
    shape.lineTo(170, 12);
    shape.lineTo(150, 216);
    shape.quadTo(148, 230, 134, 230);
    shape.lineTo(66, 230);
    shape.quadTo(52, 230, 50, 216);
    shape.close();
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    if (level > 0) {
      g.save();
      g.clipPath(shape);
      p.setColor(0xFF6CC9F2);
      float top = 230 - level * 200;
      Path water = new Path();
      water.moveTo(0, top);
      water.quadTo(50, top - 10, 100, top);
      water.quadTo(150, top + 10, 200, top);
      water.lineTo(200, 240);
      water.lineTo(0, 240);
      water.close();
      g.drawPath(water, p);
      g.restore();
    }
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(8);
    p.setStrokeJoin(Paint.Join.ROUND);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setColor(c.getColor(R.color.atrament));
    g.drawPath(shape, p);
    return b;
  }

  private static final class Anchor { long at; String label; Anchor(long at, String label) { this.at = at; this.label = label; } }

  private static long at(Calendar day, int h, int m) {
    Calendar t = (Calendar) day.clone();
    t.set(Calendar.HOUR_OF_DAY, h); t.set(Calendar.MINUTE, m); t.set(Calendar.SECOND, 0); t.set(Calendar.MILLISECOND, 0);
    return t.getTimeInMillis();
  }

  /** Momenty dnia, przy których pije się wodę: start dnia, przed i po ruchu, po powrocie z pracy, wieczór. Co najmniej godzina odstępu. */
  static List<Anchor> anchors(Context c, Calendar day) {
    List<Anchor> all = new ArrayList<>();
    all.add(new Anchor(at(day, 8, 0), "Szklanka na start dnia"));
    for (Plan.Item it : Plan.day(c, day)) {
      if (it.start == 0 || it.done) continue;
      String t = it.title.toLowerCase(new Locale("pl"));
      if (t.matches(".*(siłown|trening|taniec|basen|pływ|joga|spacer|bieg|rower).*")) {
        all.add(new Anchor(it.start - 15 * 60000L, "Szklanka przed: " + it.title));
        all.add(new Anchor(it.end + 5 * 60000L, "Szklanka po: " + it.title));
      } else if (t.contains("powrót")) all.add(new Anchor(it.end + 10 * 60000L, "Szklanka po powrocie"));
    }
    all.add(new Anchor(at(day, 20, 30), "Ostatnia szklanka na dziś"));
    Collections.sort(all, (a, b) -> Long.compare(a.at, b.at));
    List<Anchor> out = new ArrayList<>();
    for (Anchor a : all) {
      Calendar t = Calendar.getInstance();
      t.setTimeInMillis(a.at);
      int h = t.get(Calendar.HOUR_OF_DAY);
      if (h < 7 || h >= 22 || t.get(Calendar.DATE) != day.get(Calendar.DATE)) continue;
      if (!out.isEmpty() && a.at - out.get(out.size() - 1).at < 60 * 60000L) continue;
      out.add(a);
      if (out.size() >= GOAL) break;
    }
    return out;
  }

  /** Następne przypomnienie z planu na dziś lub jutro. */
  static void schedule(Context c) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    PendingIntent pi = action(c, REMIND);
    am.cancel(pi);
    if (!placed(c)) return;
    long now = System.currentTimeMillis();
    for (int n = 0; n < 2; n++) {
      Calendar day = Calendar.getInstance();
      day.add(Calendar.DATE, n);
      for (Anchor a : anchors(c, day))
        if (a.at > now + 1000) {
          alarm(c, a.at, PendingIntent.getBroadcast(c, 10, new Intent(c, Water.class).setAction(REMIND).putExtra(EXTRA, a.label),
              PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
          return;
        }
    }
  }

  private static void alarm(Context c, long at, PendingIntent pi) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
      am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
  }

  private static void remind(Context c, String label) {
    String powod = Powody.losuj(label, count(c), GOAL);
    String title = label == null || label.isEmpty() ? "Czas na wodę" : label;
    PendingIntent snooze = PendingIntent.getBroadcast(c, 11, new Intent(c, Water.class).setAction(SNOOZE).putExtra(EXTRA, label),
        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    Notif.post(c, "woda", "Picie wody", NotificationManager.IMPORTANCE_DEFAULT, 888, title,
        new SimpleDateFormat("HH:mm", Locale.US).format(new Date()), powod + " (" + count(c) + " z " + GOAL + ")",
        new String[]{"Wypiłam", "Za 15 min"}, new PendingIntent[]{action(c, ADD), snooze}, new int[]{Notif.BLUE, Notif.WHITE});
  }
}