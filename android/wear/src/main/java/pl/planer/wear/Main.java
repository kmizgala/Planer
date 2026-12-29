package pl.planer.wear;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import com.google.android.gms.wearable.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Licznik wody na zegarku: dotknięcie dodaje szklankę, przycisk "-" cofa. Stan wspólny z telefonem. */
public class Main extends Activity implements DataClient.OnDataChangedListener {
  static final int GOAL = 6;
  private int count;
  private Face face;

  private static String today() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    face = new Face(this);
    setContentView(face);
  }

  @Override protected void onResume() {
    super.onResume();
    // zapisana lokalnie kopia pokazuje się od razu, potem dochodzi stan z synchronizacji
    boolean sameDay = today().equals(getPreferences(MODE_PRIVATE).getString("date", ""));
    show(sameDay ? getPreferences(MODE_PRIVATE).getInt("count", 0) : 0);
    Wearable.getDataClient(this).addListener(this);
    Wearable.getDataClient(this).getDataItems().addOnSuccessListener(items -> {
      long newest = 0;
      int n = -1;
      for (DataItem item : items) {
        if (!"/woda".equals(item.getUri().getPath())) continue;
        DataMap m = DataMapItem.fromDataItem(item).getDataMap();
        if (today().equals(m.getString("date")) && m.getLong("at") > newest) {
          newest = m.getLong("at");
          n = m.getInt("count");
        }
      }
      items.release();
      if (n >= 0) show(n);
    });
  }

  @Override protected void onPause() {
    super.onPause();
    Wearable.getDataClient(this).removeListener(this);
  }

  @Override public void onDataChanged(DataEventBuffer events) {
    for (DataEvent e : events) {
      if (e.getType() != DataEvent.TYPE_CHANGED || !"/woda".equals(e.getDataItem().getUri().getPath())) continue;
      DataMap m = DataMapItem.fromDataItem(e.getDataItem()).getDataMap();
      if (today().equals(m.getString("date"))) show(m.getInt("count"));
    }
  }

  private void show(int n) {
    count = n;
    Water.store(this, n);
    face.invalidate();
  }

  private void change(int by) {
    int n = Math.max(0, Math.min(30, count + by));
    if (n == count) return;
    show(n);
    face.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
    PutDataMapRequest r = PutDataMapRequest.create("/woda");
    r.getDataMap().putString("date", today());
    r.getDataMap().putInt("count", n);
    r.getDataMap().putLong("at", System.currentTimeMillis());
    Wearable.getDataClient(this).putDataItem(r.asPutDataRequest().setUrgent());
  }

  private class Face extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Face(Context c) {
      super(c);
      setBackgroundColor(Color.BLACK);
      setContentDescription("Woda. Dotknij, aby dodać szklankę.");
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
      if (e.getAction() == MotionEvent.ACTION_UP) change(e.getY() > getHeight() * 0.76f ? -1 : 1);
      return true;
    }

    @Override protected void onDraw(Canvas g) {
      float w = getWidth(), h = getHeight();
      p.setStyle(Paint.Style.FILL);
      p.setTextAlign(Paint.Align.CENTER);
      p.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
      p.setColor(0xFFF1F1F1);
      p.setTextSize(h * 0.12f);
      g.drawText(count + "/" + GOAL + (count >= GOAL ? " ✓" : ""), w / 2, h * 0.19f, p);

      float top = h * 0.25f, bottom = h * 0.72f, half = w * 0.17f, low = w * 0.12f;
      Path glass = new Path();
      glass.moveTo(w / 2 - half, top);
      glass.lineTo(w / 2 + half, top);
      glass.lineTo(w / 2 + low, bottom);
      glass.lineTo(w / 2 - low, bottom);
      glass.close();
      g.save();
      g.clipPath(glass);
      p.setColor(0xFF6F98FF);
      float level = Math.min(count, GOAL) / (float) GOAL;
      g.drawRect(0, bottom - level * (bottom - top) * 0.92f, w, bottom, p);
      g.restore();
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(w * 0.012f);
      p.setStrokeJoin(Paint.Join.ROUND);
      p.setColor(0xFFF1F1F1);
      g.drawPath(glass, p);

      p.setStyle(Paint.Style.FILL);
      p.setColor(0xFF8A8A8A);
      p.setTextSize(h * 0.14f);
      g.drawText("−", w / 2, h * 0.90f, p);
    }
  }
}