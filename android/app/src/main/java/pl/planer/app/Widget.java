package pl.planer.app;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.graphics.Paint;
import android.net.Uri;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.*;

public class Widget extends AppWidgetProvider {
  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { draw(c, m, ids); }

  static void refresh(Context c) {
    AppWidgetManager m = AppWidgetManager.getInstance(c);
    draw(c, m, m.getAppWidgetIds(new ComponentName(c, Widget.class)));
  }

  private static final String TOGGLE = "pl.planer.app.TOGGLE";
  private static final int MAX = 10;

  @Override public void onReceive(Context c, Intent i) {
    if (!TOGGLE.equals(i.getAction())) { super.onReceive(c, i); return; }
    Ops.add(c, i.getStringExtra("id"), i.getStringExtra("date"), i.getBooleanExtra("done", true));
    refresh(c);
    Alarm.schedule(c);
  }

  private static int chipBg(Plan.Item it) {
    String t = (it.cat + " " + it.title).toLowerCase(new Locale("pl"));
    if (t.matches(".*(ruch|siłown|trening|taniec|basen|pływ|joga|bieg|rower|spacer).*")) return R.drawable.chip_ruch;
    if (t.matches(".*(nauka|angiel|hiszp|słówk|lekcj).*")) return R.drawable.chip_nauka;
    if (t.matches(".*(dom|gotow|sprząt|pranie|kuch).*")) return R.drawable.chip_dom;
    if (t.matches(".*(rodzic|rozryw|rodz).*")) return R.drawable.chip_rodz;
    return R.drawable.chip_inne;
  }
  private static int chipFg(int bg) {
    if (bg == R.drawable.chip_ruch) return 0xFFFF9A7D;
    if (bg == R.drawable.chip_nauka) return 0xFFBDABFF;
    if (bg == R.drawable.chip_dom) return 0xFF8FD694;
    if (bg == R.drawable.chip_rodz) return 0xFFF5A3C7;
    return 0xFFA3B5B4;
  }

  private static void draw(Context c, AppWidgetManager m, int[] ids) {
    Calendar now = Calendar.getInstance();
    String date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now.getTime());
    List<Plan.Item> items = Plan.day(c, now);
    Collections.sort(items, (a, b) -> Integer.compare(a.done ? 2 : a.nocheck ? 1 : 0, b.done ? 2 : b.nocheck ? 1 : 0));
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
    String head = new SimpleDateFormat("EEEE, d MMM", new Locale("pl")).format(now.getTime()).replace(".", "");
    v.setTextViewText(R.id.head, head.substring(0, 1).toUpperCase(new Locale("pl")) + head.substring(1));
    PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, Main.class), PendingIntent.FLAG_IMMUTABLE);
    v.setOnClickPendingIntent(R.id.plus, open);
    // zajęcia z godziną u góry jako kolorowe kafelki (najwyżej dwa), reszta jako lista z polami
    v.removeAllViews(R.id.chips);
    List<Plan.Item> list = new ArrayList<>();
    int chips = 0;
    for (Plan.Item it : items) {
      if (chips < 2 && it.fixed && !it.time.isEmpty() && !it.done) {
        RemoteViews ch = new RemoteViews(c.getPackageName(), R.layout.widget_chip);
        int bg = chipBg(it);
        ch.setInt(R.id.chip, "setBackgroundResource", bg);
        ch.setTextViewText(R.id.chip_title, it.title);
        ch.setTextViewText(R.id.chip_time, it.time);
        ch.setTextColor(R.id.chip_time, chipFg(bg));
        v.addView(R.id.chips, ch);
        chips++;
      } else list.add(it);
    }
    v.setViewVisibility(R.id.chips, chips > 0 ? android.view.View.VISIBLE : android.view.View.GONE);
    v.removeAllViews(R.id.rows);
    if (list.isEmpty() && chips == 0) {
      RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.widget_row);
      row.setViewVisibility(R.id.boxwrap, android.view.View.GONE);
      row.setTextViewText(R.id.text, Plan.prefs(c).contains("data") ? "Dziś nic nie zaplanowano." : "Otwórz aplikację i się zaloguj.");
      v.addView(R.id.rows, row);
    }
    for (Plan.Item it : list.subList(0, Math.min(MAX, list.size()))) {
      RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.widget_row);
      if (it.nocheck) {
        row.setViewVisibility(R.id.box, android.view.View.INVISIBLE);
      } else {
        row.setInt(R.id.box, "setBackgroundResource", it.done ? R.drawable.box_on : R.drawable.box_off);
        row.setTextViewText(R.id.box, it.done ? "✓" : "");
      }
      row.setTextViewText(R.id.text, (it.time.isEmpty() ? "" : it.time + "  ") + it.title);
      if (it.done) {
        row.setInt(R.id.text, "setPaintFlags", Paint.STRIKE_THRU_TEXT_FLAG | Paint.ANTI_ALIAS_FLAG);
        row.setTextColor(R.id.text, c.getColor(R.color.olowek));
      }
      if (!it.nocheck) {
        Intent t = new Intent(c, Widget.class).setAction(TOGGLE)
            .setData(Uri.parse("planer://odhacz/" + Uri.encode(it.id) + "/" + date))
            .putExtra("id", it.id).putExtra("date", date).putExtra("done", !it.done);
        row.setOnClickPendingIntent(R.id.boxwrap, PendingIntent.getBroadcast(c, 0, t,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
      }
      v.addView(R.id.rows, row);
    }
    v.setOnClickPendingIntent(R.id.root, open);
    for (int id : ids) m.updateAppWidget(id, v);
  }
}