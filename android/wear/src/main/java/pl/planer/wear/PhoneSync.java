package pl.planer.wear;

import com.google.android.gms.wearable.*;

/** Zmiany z telefonu trafiają na kafelek także wtedy, gdy aplikacja jest zamknięta. */
public class PhoneSync extends WearableListenerService {
  @Override public void onDataChanged(DataEventBuffer events) {
    for (DataEvent e : events) {
      if (e.getType() != DataEvent.TYPE_CHANGED || !"/woda".equals(e.getDataItem().getUri().getPath())) continue;
      DataMap m = DataMapItem.fromDataItem(e.getDataItem()).getDataMap();
      if (Water.today().equals(m.getString("date"))) Water.store(getApplicationContext(), m.getInt("count"));
    }
  }
}