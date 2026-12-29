package pl.planer.app;

import android.app.*;
import android.content.*;
import android.view.View;
import android.widget.RemoteViews;

/** Powiadomienia w stylu planera: ciemna karta, tytuł z godziną, opis i do dwóch przycisków. */
final class Notif {
  static final int AMBER = 0xFFFFC46B, WHITE = 0xFFEAF1EF, BLUE = 0xFF6CC9F2;

  static PendingIntent open(Context c) {
    return PendingIntent.getActivity(c, 0, new Intent(c, Main.class), PendingIntent.FLAG_IMMUTABLE);
  }

  /** Przycisk, który tylko zamyka powiadomienie. */
  static PendingIntent dismiss(Context c, int id) {
    return PendingIntent.getBroadcast(c, id, new Intent(c, Alarm.class).setAction("pl.planer.app.DISMISS").putExtra("cancel", id),
        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  static String plural(int n, String one, String few, String many) {
    int d = n % 10, t = n % 100;
    return n == 1 ? one : (d >= 2 && d <= 4 && (t < 12 || t > 14)) ? few : many;
  }

  /** labels/pis/colors: do dwóch przycisków (pierwszy w kolorze, drugi biały). */
  static void post(Context c, String channel, String channelName, int importance, int id, String title, String time, String text,
      String[] labels, PendingIntent[] pis, int[] colors) {
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    nm.createNotificationChannel(new NotificationChannel(channel, channelName, importance));
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.notif);
    v.setTextViewText(R.id.n_title, title);
    v.setTextViewText(R.id.n_time, time == null ? "" : time);
    v.setTextViewText(R.id.n_text, text);
    int[] ids = {R.id.n_a1, R.id.n_a2};
    for (int i = 0; i < 2; i++) {
      if (labels != null && i < labels.length) {
        v.setViewVisibility(ids[i], View.VISIBLE);
        v.setTextViewText(ids[i], labels[i]);
        v.setTextColor(ids[i], i < colors.length ? colors[i] : WHITE);
        v.setOnClickPendingIntent(ids[i], pis[i]);
      } else v.setViewVisibility(ids[i], View.GONE);
    }
    Notification.Builder b = new Notification.Builder(c, channel).setSmallIcon(R.drawable.dzwonek)
        .setContentTitle(title).setContentText(text)
        .setCustomContentView(v).setCustomBigContentView(v)
        .setStyle(new Notification.DecoratedCustomViewStyle())
        .setContentIntent(open(c)).setAutoCancel(true);
    nm.notify(id, b.build());
  }
}