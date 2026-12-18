package br.com.camhouse.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.graphics.Color;
import android.view.Window;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.setStatusBarColor(Color.rgb(10, 14, 22));
        w.setNavigationBarColor(Color.rgb(10, 14, 22));
        w.getDecorView().setSystemUiVisibility(0);

        WebView web = new WebView(this);
        web.setBackgroundColor(Color.rgb(10, 14, 22));
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        web.addJavascriptInterface(new CameraBridge(), "CamhouseBridge");
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    private class CameraBridge {
        @JavascriptInterface
        public void openRtsp(String host, String port, String path) {
            if (host == null || !host.matches("^(192\\.168\\.\\d{1,3}\\.\\d{1,3}|10\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}|172\\.(1[6-9]|2\\d|3[01])\\.\\d{1,3}\\.\\d{1,3})$")) return;
            int p;
            try { p = Integer.parseInt(port); } catch (Exception e) { p = 554; }
            if (p < 1 || p > 65535) p = 554;
            String safePath = (path == null || !path.startsWith("/") || path.contains(" ") || path.contains("..")) ? "/onvif1" : path;
            final String rtspUrl = "rtsp://" + host + ":" + p + safePath;
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(MainActivity.this, CameraPlayerActivity.class);
                    intent.putExtra("rtsp_url", rtspUrl);
                    startActivity(intent);
                } catch (Exception e) {
                    android.util.Log.e("Camhouse", "Falha ao abrir player RTSP", e);
                }
            });
        }
    }

    @Override public void onBackPressed() { super.onBackPressed(); }
}