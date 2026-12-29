package pl.planer.app;

import android.app.*;
import android.content.*;
import android.health.connect.*;
import android.health.connect.datatypes.DataOrigin;
import android.health.connect.datatypes.StepsRecord;
import android.os.Build;
import android.os.OutcomeReceiver;
import java.time.*;
import java.util.*;
import java.util.function.LongConsumer;

/** Kroki z Health Connect (zapisuje je tam Samsung Health) i propozycja spaceru w wolnym czasie. */
public class Steps extends BroadcastReceiver {
  static final int GOAL = 6000;
  private static final String SAMSUNG_HEALTH = "com.sec.android.app.shealth";
  private static final String CHECK = "pl.planer.app.STEPS_CHECK";
  // sprawdzamy co pół godziny między 12:00 a 19:30; przypomnienie najwyżej raz dziennie
  private static final int FROM = 12, TO = 20;

  @Override public void onReceive(Context c, Intent i) {
    schedule(c);
    if (!CHECK.equals(i.getAction())) return;
    Calendar now = Calendar.getInstance();
    int h = now.get(Calendar.HOUR_OF_DAY);
    String today = LocalDate.now().toString();
    if (h < FROM || h >= TO || today.equals(Plan.prefs(c).getString("walk-day", "")) || !free(c, now)) return;
    PendingResult pending = goAsync();
    read(c, n -> {
      if (n >= 0 && n < GOAL) {
        remind(c, n);
        Plan.prefs(c).edit().putString("walk-day", today).apply();
      }
      pending.finish();
    });
  }

  /** Czy przez najbliższe pół godziny nie ma niczego zaplanowanego na konkretną godzinę. */
  private static boolean free(Context c, Calendar now) {
    long from = now.getTimeInMillis(), to = from + 30 * 60 * 1000L;
    for (Plan.Item it : Plan.day(c, now))
      if (!it.done && !it.time.isEmpty() && it.start < to && it.end > from) return false;
    return true;
  }

  /** Dzisiejsze kroki; -1, gdy brak zgody, danych albo telefon jest za stary. */
  static void read(Context c, LongConsumer result) {
    if (Build.VERSION.SDK_INT < 34) { result.accept(-1); return; }
    try {
      AggregateRecordsRequest<Long> request = new AggregateRecordsRequest.Builder<Long>(new TimeInstantRangeFilter.Builder()
              .setStartTime(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant())
              .setEndTime(Instant.now()).build())
          .addAggregationType(StepsRecord.STEPS_COUNT_TOTAL)
          // tylko kroki zapisane przez Samsung Health, bez innych aplikacji
          .addDataOriginsFilter(new DataOrigin.Builder().setPackageName(SAMSUNG_HEALTH).build()).build();
      c.getSystemService(HealthConnectManager.class).aggregate(request, c.getMainExecutor(),
          new OutcomeReceiver<AggregateRecordsResponse<Long>, HealthConnectException>() {
            @Override public void onResult(AggregateRecordsResponse<Long> r) {
              Long n = r.get(StepsRecord.STEPS_COUNT_TOTAL);
              result.accept(n == null ? -1 : n);
            }
            @Override public void onError(HealthConnectException e) { result.accept(-1); }
          });
    } catch (RuntimeException e) { result.accept(-1); }
  }

  /** Zapamiętuje ostatni odczyt, żeby przycisk testu powiadomień mógł go pokazać. */
  static void remember(Context c) {
    read(c, n -> Plan.prefs(c).edit().putLong("steps", n).apply());
  }

  private static void remind(Context c, long n) {
    long now = System.currentTimeMillis(), next = 0;
    for (Plan.Item it : Plan.day(c, Calendar.getInstance())) if (it.start > now && (next == 0 || it.start < next)) next = it.start;
    int free = next == 0 ? 40 : (int) Math.min(120, (next - now) / 60000 - 10);
    String text = "Masz " + String.format(Locale.US, "%,d", n).replace(',', ' ') + " z " + String.format(Locale.US, "%,d", GOAL).replace(',', ' ') + " kroków"
        + (next == 0 ? "." : ", a następne zajęcie o " + new java.text.SimpleDateFormat("HH:mm", Locale.US).format(new Date(next)) + ".");
    Notif.post(c, "spacer", "Spacer", NotificationManager.IMPORTANCE_DEFAULT, 999, Math.max(20, free) + " wolnych minut na spacer",
        new java.text.SimpleDateFormat("HH:mm", Locale.US).format(new Date(now)), text,
        new String[]{"Idę", "Nie dziś"}, new PendingIntent[]{Notif.open(c), Notif.dismiss(c, 999)}, new int[]{Notif.AMBER, Notif.WHITE});
  }
  static void schedule(Context c) {
    Calendar t = Calendar.getInstance();
    t.set(Calendar.SECOND, 0); t.set(Calendar.MILLISECOND, 0);
    t.set(Calendar.MINUTE, t.get(Calendar.MINUTE) / 30 * 30);
    do t.add(Calendar.MINUTE, 30);
    while (t.get(Calendar.HOUR_OF_DAY) < FROM || t.get(Calendar.HOUR_OF_DAY) >= TO);
    PendingIntent pi = PendingIntent.getBroadcast(c, 20, new Intent(c, Steps.class).setAction(CHECK),
        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    AlarmManager am = c.getSystemService(AlarmManager.class);
    if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
      am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi);
    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi);
  }
}
