package pl.planer.app;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.webkit.*;
import android.widget.*;

public class Main extends Activity {
  private WebView web;
  private ValueCallback<Uri[]> picker;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    String url = Plan.prefs(this).getString("url", "");
    // planer przeniósł się pod nowy adres; zapisany stary przełączamy sami
    if ("solitary-king-1a23.klotusie.workers.dev".equalsIgnoreCase(Uri.parse(url).getHost())) {
      url = "https://planer.klotusie.workers.dev";
      Plan.prefs(this).edit().putString("url", url).apply();
    }
    if (url.isEmpty()) setup(); else open(url);
  }

  private void setup() {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(48, 160, 48, 48);
    box.setFitsSystemWindows(true);
    TextView label = new TextView(this);
    label.setText("Wklej adres swojego planera (…workers.dev)");
    label.setTextSize(18);
    EditText field = new EditText(this);
    field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
    field.setHint("https://moj-planer.nazwa.workers.dev");
    Button ok = new Button(this);
    ok.setText("Dalej");
    ok.setOnClickListener(v -> {
      String u = field.getText().toString().trim();
      if (!u.contains("://")) u = "https://" + u;
      Uri p = Uri.parse(u);
      if (!"https".equals(p.getScheme()) || p.getHost() == null || !p.getHost().contains(".")) {
        field.setError("Podaj pełny adres https");
        return;
      }
      Plan.prefs(this).edit().putString("url", u).apply();
      open(u);
    });
    box.addView(label);
    box.addView(field);
    box.addView(ok);
    setContentView(box);
  }

  private void open(String url) {
    final String host = Uri.parse(url).getHost();
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.addJavascriptInterface(new Object() {
      @JavascriptInterface public String waterDays() { return Water.days(getApplicationContext()); }
      @JavascriptInterface public boolean waterDone() { return Water.count(getApplicationContext()) >= Water.GOAL; }
      @JavascriptInterface public long steps() { Steps.remember(getApplicationContext()); return Plan.prefs(getApplicationContext()).getLong("steps", -1); }
      @JavascriptInterface public String ops() { return Ops.pending(getApplicationContext()).toString(); }
      @JavascriptInterface public void ack(int n) { Ops.ack(getApplicationContext(), n); }
      @JavascriptInterface public String test() { return Alarm.test(getApplicationContext()); }
      @JavascriptInterface public void sync(String json) {
        Context c = getApplicationContext();
        json = Ops.apply(json, Ops.pending(c));
        if (json.equals(Plan.prefs(c).getString("data", ""))) return;
        Plan.prefs(c).edit().putString("data", json).apply();
        Alarm.schedule(c);
        Widget.refresh(c);
      }
    }, "AndroidPlaner");
    web.setWebViewClient(new WebViewClient() {
      // w aplikacji zostaje tylko własna strona; inne linki otwiera przeglądarka
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl();
        if ("https".equals(u.getScheme()) && host.equals(u.getHost())) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (ActivityNotFoundException e) { /* brak przeglądarki */ }
        return true;
      }
      @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
        if (!r.isForMainFrame()) return;
        new android.app.AlertDialog.Builder(Main.this)
            .setMessage("Nie można otworzyć planera. Sprawdź internet i adres.")
            .setPositiveButton("Spróbuj ponownie", (d, w) -> web.loadUrl(url))
            .setNegativeButton("Zmień adres", (d, w) -> { Plan.prefs(Main.this).edit().remove("url").apply(); setup(); })
            .show();
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (picker != null) picker.onReceiveValue(null);
        picker = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
        try { startActivityForResult(i, 2); } catch (ActivityNotFoundException e) { picker = null; return false; }
        return true;
      }
    });
    FrameLayout frame = new FrameLayout(this);
    frame.setFitsSystemWindows(true);
    frame.addView(web);
    setContentView(frame);
    web.loadUrl(url);
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req == 2 && picker != null) {
      picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
      picker = null;
    }
  }

  // zgoda na odczyt kroków; pytamy po zamknięciu okna o powiadomieniach
  @Override public void onRequestPermissionsResult(int req, String[] names, int[] results) {
    String steps = "android.permission.health.READ_STEPS", back = "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND";
    if (Build.VERSION.SDK_INT < 34) return;
    if (req == 1 && (checkSelfPermission(steps) != 0 || checkSelfPermission(back) != 0))
      requestPermissions(new String[]{steps, back}, 3);
    else if (req == 3) Steps.remember(getApplicationContext());
  }

  @Override protected void onResume() {
    super.onResume();
    Alarm.schedule(this);
    Widget.refresh(this);
    Water.refresh(this);
    Water.schedule(this);
    Steps.schedule(this);
    Steps.remember(getApplicationContext());
  }

  @Override public void onBackPressed() {
    if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
  }
}
