package es.micalendario.app;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class MainActivity extends Activity {

    private static final int PICK_FILE = 42;
    private static final int ASK_NOTIF = 7;

    private WebView web;
    private boolean ready = false;
    private String pendingJs = null;
    private ValueCallback<Uri[]> fileCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Reminders.createChannel(this);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);   // guarda las citas (localStorage)
        s.setAllowFileAccess(false);
        s.setTextZoom(100);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("file".equals(u.getScheme())) return false;
                // La Meva Salut, Cita Salut, Google Calendar, 061… se abren fuera de la app
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (Exception ignored) {
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                ready = true;
                if (pendingJs != null) {
                    view.evaluateJavascript(pendingJs, null);
                    pendingJs = null;
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.addCategory(Intent.CATEGORY_OPENABLE);
                pick.setType("*/*");
                try {
                    startActivityForResult(Intent.createChooser(pick, "Elegir archivo"), PICK_FILE);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });

        web.addJavascriptInterface(new Bridge(), "AndroidBridge");
        setContentView(web);

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl("file:///android_asset/index.html");
            handleIntent(getIntent());
        }

        askNotificationPermission();
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, ASK_NOTIF);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    /** Lo que llega de otras apps: un .ics, «añadir al calendario» o un enlace compartido. */
    private void handleIntent(Intent i) {
        if (i == null || i.getAction() == null) return;
        String action = i.getAction();
        String js = null;
        try {
            if (Intent.ACTION_VIEW.equals(action) && i.getData() != null) {
                js = "window.importICS&&window.importICS(" + JSONObject.quote(read(i.getData())) + ")";
            } else if (Intent.ACTION_INSERT.equals(action) || Intent.ACTION_EDIT.equals(action)) {
                JSONObject o = new JSONObject();
                o.put("title", nz(i.getStringExtra("title")));
                o.put("begin", i.getLongExtra("beginTime", 0));
                o.put("end", i.getLongExtra("endTime", 0));
                o.put("loc", nz(i.getStringExtra("eventLocation")));
                o.put("desc", nz(i.getStringExtra("description")));
                o.put("allDay", i.getBooleanExtra("allDay", false));
                o.put("rrule", nz(i.getStringExtra("rrule")));
                js = "window.importEvent&&window.importEvent(" + o + ")";
            } else if (Intent.ACTION_SEND.equals(action)) {
                String text = i.getStringExtra(Intent.EXTRA_TEXT);
                Uri stream = i.getParcelableExtra(Intent.EXTRA_STREAM);
                if (stream != null) {
                    js = "window.importICS&&window.importICS(" + JSONObject.quote(read(stream)) + ")";
                } else if (text != null) {
                    js = "window.importShared&&window.importShared(" + JSONObject.quote(text) + ")";
                }
            }
        } catch (Exception ignored) {
        }
        // Para no repetir la importación si Android recrea la pantalla
        i.setAction(Intent.ACTION_MAIN);
        if (js == null) return;
        if (ready) web.evaluateJavascript(js, null);
        else pendingJs = js;
    }

    private String read(Uri uri) throws IOException {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return "";
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            int total = 0;
            while ((n = in.read(buf)) > 0 && total < 2_000_000) {
                out.write(buf, 0, n);
                total += n;
            }
            return out.toString("UTF-8");
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
            fileCallback = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.onAndroidBack && window.onAndroidBack()", value -> {
            if (!"true".equals(value)) {
                MainActivity.super.onBackPressed();
            }
        });
    }

    /** Puente entre la página y Android. */
    private class Bridge {
        @JavascriptInterface
        public void share(String text) {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_SUBJECT, "Copia de seguridad - Mi calendario");
                i.putExtra(Intent.EXTRA_TEXT, text);
                startActivity(Intent.createChooser(i, "Guardar copia de seguridad"));
            });
        }

        @JavascriptInterface
        public void setReminders(String json) {
            Reminders.schedule(getApplicationContext(), json);
        }

        @JavascriptInterface
        public boolean notificationsOn() {
            NotificationManager nm = getSystemService(NotificationManager.class);
            return nm != null && nm.areNotificationsEnabled();
        }

        @JavascriptInterface
        public void openNotificationSettings() {
            runOnUiThread(() -> {
                Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                try {
                    startActivity(i);
                } catch (Exception ignored) {
                }
            });
        }
    }
}
