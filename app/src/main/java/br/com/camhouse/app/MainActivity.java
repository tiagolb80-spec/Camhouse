package br.com.camhouse.app;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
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
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        setContentView(web);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WebView.enableSafeBrowsing(this, null);
        }
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override public void onBackPressed() {
        super.onBackPressed();
    }
}
