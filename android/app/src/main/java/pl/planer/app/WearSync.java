package pl.planer.app;

import android.content.Context;
import com.google.android.gms.wearable.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Wspólny licznik wody z zegarkiem. */
public class WearSync extends WearableListenerService {
  private static String today() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }

  static void send(Context c, int count) {
    PutDataMapRequest r = PutDataMapRequest.create("/woda");
    r.getDataMap().putString("date", today());
    r.getDataMap().putInt("count", count);
    r.getDataMap().putLong("at", System.currentTimeMillis());
    Wearable.getDataClient(c).putDataItem(r.asPutDataRequest().setUrgent());
  }

  @Override public void onDataChanged(DataEventBuffer events) {
    for (DataEvent e : events) {
      if (e.getType() != DataEvent.TYPE_CHANGED || !"/woda".equals(e.getDataItem().getUri().getPath())) continue;
      DataMap m = DataMapItem.fromDataItem(e.getDataItem()).getDataMap();
      if (today().equals(m.getString("date"))) Water.set(getApplicationContext(), m.getInt("count"));
    }
  }
}