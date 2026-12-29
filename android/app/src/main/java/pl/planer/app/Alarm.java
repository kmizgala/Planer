package pl.planer.app;

import android.app.*;
import android.content.*;
import java.util.*;

/** Ustawia zawsze jeden, najbliższy alarm: 15 minut przed zajęciem. */
public class Alarm extends BroadcastReceiver {
  private static final long LEAD = 15 * 60 * 1000L;

  @Override public void onReceive(Context c, Intent i) {
    if (i.hasExtra("cancel")) { c.getSystemService(NotificationManager.class).cancel(i.getIntExtra("cancel", 0)); return; }
    long at = i.getLongExtra("at", 0);
    if (at > 0) {
      long now = System.currentTimeMillis();
      Set<String> sent = sent(c);
      for (int n = 0; n < 2; n++) {
        Calendar day = Calendar.getInstance();
        day.add(Calendar.DATE, n);
        for (Plan.Item it : Plan.day(c, day)) {
          String key = it.start + "|" + it.title;
          if (it.remind && it.start > now - 60000 && it.start - LEAD <= Math.max(at, now) && !sent.contains(key)) {
            show(c, it);
            sent.add(key);
          }
        }
      }
      Calendar t = Calendar.getInstance();
      t.setTimeInMillis(at);
      if (t.get(Calendar.MINUTE) == 0 && (t.get(Calendar.HOUR_OF_DAY) == 9 || t.get(Calendar.HOUR_OF_DAY) == 18)) digest(c, t);
      Plan.prefs(c).edit().putLong("last", at).putStringSet("sent", sent).apply();
    }
    schedule(c);
    Widget.refresh(c);
  }

  /** Już wysłane przypomnienia ("start|tytuł"); stare wpisy są usuwane. */
  private static Set<String> sent(Context c) {
    Set<String> out = new HashSet<>();
    long old = System.currentTimeMillis() - 24 * 3600 * 1000L;
    for (String k : Plan.prefs(c).getStringSet("sent", new HashSet<String>())) {
      try { if (Long.parseLong(k.substring(0, k.indexOf('|'))) > old) out.add(k); } catch (Exception e) { /* pomiń */ }
    }
    return out;
  }

  /** Zadania i nawyki bez godziny: przypomnienie o 9:00 i 18:00, tylko gdy coś zostało do zrobienia. */
  private static void digest(Context c, Calendar t) {
    List<String> open = new ArrayList<>();
    for (Plan.Item it : Plan.day(c, t)) if (it.loose) open.add(it.title);
    if (open.isEmpty()) return;
    int id = ("d" + t.getTimeInMillis()).hashCode();
    boolean morning = t.get(Calendar.HOUR_OF_DAY) == 9;
    int n = open.size();
    String title = morning ? "Dziś " + n + " " + Notif.plural(n, "zadanie", "zadania", "zadań") + " bez godziny"
        : "Zostało " + n + " " + Notif.plural(n, "zadanie", "zadania", "zadań");
    String text = (morning ? "Na początek: " : "Jeszcze do zrobienia: ") + String.join(", ", open.subList(0, Math.min(3, n))) + (n > 3 ? "…" : "");
    Notif.post(c, "bez-godziny", "Zadania bez godziny", NotificationManager.IMPORTANCE_DEFAULT, id, title, morning ? "9:00" : "18:00", text,
        new String[]{"Otwórz listę", "Nie teraz"}, new PendingIntent[]{Notif.open(c), Notif.dismiss(c, id)}, new int[]{Notif.AMBER, Notif.WHITE});
  }

  private static void show(Context c, Plan.Item it) {
    int id = (it.title + it.start).hashCode();
    java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("HH:mm", Locale.US);
    String when = it.start - System.currentTimeMillis() > 60000 ? "za " + Math.max(1, Math.round((it.start - System.currentTimeMillis()) / 60000f)) + " min" : "teraz";
    Notif.post(c, "zajecia", "Przypomnienia o zajęciach", NotificationManager.IMPORTANCE_HIGH, id, it.title + " " + when, f.format(new Date()),
        it.time + "–" + f.format(new Date(it.end)) + ".",
        new String[]{"Otwórz", "Nie teraz"}, new PendingIntent[]{Notif.open(c), Notif.dismiss(c, id)}, new int[]{Notif.AMBER, Notif.WHITE});
  }
  /** Wysyła testowe powiadomienie i zwraca opis stanu (uprawnienia, bateria, liczba zajęć). */
  static String test(Context c) {
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    boolean on = nm.areNotificationsEnabled();
    nm.createNotificationChannel(new NotificationChannel("zajecia", "Przypomnienia o zajęciach", NotificationManager.IMPORTANCE_HIGH));
    PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, Main.class), PendingIntent.FLAG_IMMUTABLE);
    nm.notify(777, new Notification.Builder(c, "zajecia").setSmallIcon(R.drawable.dzwonek)
        .setContentTitle("Test powiadomień").setContentText("Jeśli to widzisz, powiadomienia działają.")
        .setContentIntent(open).setAutoCancel(true).build());
    boolean bat = c.getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(c.getPackageName());
    int n = Plan.day(c, Calendar.getInstance()).size();
    return (on ? "Powiadomienia: włączone." : "Powiadomienia są WYŁĄCZONE w ustawieniach telefonu (Aplikacje > Planer > Powiadomienia).")
        + (bat ? " Bateria: bez ograniczeń." : " Bateria: system może ograniczać Planera (ustaw „Bez ograniczeń”).")
        + " Dzisiejszych pozycji w pamięci aplikacji: " + n + "."
        + (Plan.prefs(c).getLong("steps", -1) < 0 ? " Kroki: brak odczytu (sprawdź Health Connect)." : " Kroki dziś: " + Plan.prefs(c).getLong("steps", 0) + ".");
  }

  static void schedule(Context c) {
    long now = System.currentTimeMillis(), last = Plan.prefs(c).getLong("last", 0), next = Long.MAX_VALUE;
    Set<String> sent = sent(c);
    for (int n = 0; n < 8 && next == Long.MAX_VALUE; n++) {
      Calendar day = Calendar.getInstance();
      day.add(Calendar.DATE, n);
      boolean loose = false;
      for (Plan.Item it : Plan.day(c, day)) {
        if (it.loose) loose = true;
        if (!it.remind || it.start <= now || sent.contains(it.start + "|" + it.title)) continue;
        // jeśli do startu zostało mniej niż 15 min (np. zadanie dodane tuż przed), przypomnij od razu
        long at = Math.max(it.start - LEAD, now + 2000);
        if (at < next) next = at;
      }
      if (loose) for (int h : new int[]{9, 18}) {
        Calendar t = (Calendar) day.clone();
        t.set(Calendar.HOUR_OF_DAY, h); t.set(Calendar.MINUTE, 0); t.set(Calendar.SECOND, 0); t.set(Calendar.MILLISECOND, 0);
        long at = t.getTimeInMillis();
        if (at > now && at != last && at < next) next = at;
      }
    }
    AlarmManager am = c.getSystemService(AlarmManager.class);
    PendingIntent pi = PendingIntent.getBroadcast(c, 1, new Intent(c, Alarm.class).putExtra("at", next),
        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    am.cancel(pi);
    if (next == Long.MAX_VALUE) return;
    if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
      am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
  }
}
