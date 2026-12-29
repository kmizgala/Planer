package pl.planer.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

/** Drugi widżet wody: szklanka z przyciskiem "+". Rysowaniem zajmuje się Water. */
public class WaterGlass extends AppWidgetProvider {
  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { Water.refresh(c); }
}