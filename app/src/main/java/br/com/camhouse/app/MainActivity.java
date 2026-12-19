package br.com.camhouse.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.content.SharedPreferences;
import android.net.Uri;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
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
        public void saveCameraPassword(String host, String password) {
            if (host == null || password == null || password.isEmpty()) return;
            try {
                String alias = secretAlias(host);
                KeyStore ks = KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
                SecretKey key;
                if (ks.containsAlias(alias)) key = ((SecretKey) ks.getKey(alias, null));
                else { KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"); kg.init(new KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build()); key = kg.generateKey(); }
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE, key); byte[] encrypted = cipher.doFinal(password.getBytes("UTF-8"));
                String packed = Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP);
                getSharedPreferences("camhouse_secrets", MODE_PRIVATE).edit().putString(alias, packed).apply();
            } catch (Exception e) { android.util.Log.e("Camhouse", "Falha ao proteger senha da câmera", e); }
        }

        private String secretAlias(String host) { return "cam_" + Integer.toHexString(host.hashCode()); }

        private String readCameraPassword(String host) {
            try {
                String packed = getSharedPreferences("camhouse_secrets", MODE_PRIVATE).getString(secretAlias(host), null); if (packed == null) return "";
                String[] parts = packed.split(":", 2); byte[] iv = Base64.decode(parts[0], Base64.NO_WRAP); byte[] data = Base64.decode(parts[1], Base64.NO_WRAP);
                KeyStore ks = KeyStore.getInstance("AndroidKeyStore"); ks.load(null); SecretKey key = (SecretKey) ks.getKey(secretAlias(host), null);
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv)); return new String(cipher.doFinal(data), "UTF-8");
            } catch (Exception e) { android.util.Log.e("Camhouse", "Falha ao recuperar senha protegida", e); return ""; }
        }

        @JavascriptInterface
        public void openRtsp(String host, String port, String path, String username) {
            if (host == null || !host.matches("^(192\\.168\\.\\d{1,3}\\.\\d{1,3}|10\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}|172\\.(1[6-9]|2\\d|3[01])\\.\\d{1,3}\\.\\d{1,3})$")) return;
            int p;
            try { p = Integer.parseInt(port); } catch (Exception e) { p = 554; }
            if (p < 1 || p > 65535) p = 554;
            String safePath = (path == null || !path.startsWith("/") || path.contains(" ") || path.contains("..")) ? "/onvif1" : path;
            String password = readCameraPassword(host);
            String auth = (username != null && !username.isEmpty() && !password.isEmpty()) ? Uri.encode(username) + ":" + Uri.encode(password) + "@" : "";
            final int rtspPort = p;
            final String rtspUrl = "rtsp://" + auth + host + ":" + rtspPort + safePath;
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(MainActivity.this, CameraPlayerActivity.class);
                    intent.putExtra("rtsp_url", rtspUrl);
                    intent.putExtra("camera_host", host);
                    intent.putExtra("camera_port", rtspPort);
                    startActivity(intent);
                } catch (Exception e) {
                    android.util.Log.e("Camhouse", "Falha ao abrir player RTSP", e);
                }
            });
        }
    }

    @Override public void onBackPressed() { super.onBackPressed(); }
}