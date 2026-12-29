package pl.planer.wear;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.wear.tiles.TileService;
import com.google.android.gms.wearable.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Licznik wody wspólny dla ekranu aplikacji, kafelka i telefonu. */
final class Water {
  static final int GOAL = 6;

  static String today() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }

  private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("Main", Context.MODE_PRIVATE); }

  static int count(Context c) {
    return today().equals(prefs(c).getString("date", "")) ? prefs(c).getInt("count", 0) : 0;
  }

  /** Zapis lokalny i odświeżenie kafelka. */
  static void store(Context c, int n) {
    prefs(c).edit().putString("date", today()).putInt("count", n).apply();
    TileService.getUpdater(c).requestUpdate(WaterTile.class);
  }

  /** Zmiana zrobiona na zegarku: zapis i wysłanie na telefon. */
  static void change(Context c, int by) {
    int n = Math.max(0, Math.min(30, count(c) + by));
    if (n == count(c)) return;
    store(c, n);
    PutDataMapRequest r = PutDataMapRequest.create("/woda");
    r.getDataMap().putString("date", today());
    r.getDataMap().putInt("count", n);
    r.getDataMap().putLong("at", System.currentTimeMillis());
    Wearable.getDataClient(c).putDataItem(r.asPutDataRequest().setUrgent());
  }
}
