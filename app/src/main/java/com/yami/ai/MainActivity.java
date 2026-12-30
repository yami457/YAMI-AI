package com.yami.ai;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int REQ_PICK_FILE = 1001;
    private static final String GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta";
    private static final String GROQ_BASE = "https://api.groq.com/openai/v1";
    private static final String ELEVEN_BASE = "https://api.elevenlabs.io/v1";

    private SharedPreferences securePrefs;
    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            MasterKey masterKey = new MasterKey.Builder(this)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            securePrefs = EncryptedSharedPreferences.create(
                    this,
                    "yami_secure",
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (Exception e) {
            throw new RuntimeException("Secure storage unavailable", e);
        }

        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        webView.addJavascriptInterface(new Bridge(), "YamiNative");
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("image/*");
                try {
                    startActivityForResult(Intent.createChooser(intent, "ছবি বাছাই করুন"), REQ_PICK_FILE);
                } catch (Exception e) {
                    fileCallback.onReceiveValue(null);
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_FILE && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                result = new Uri[]{data.getData()};
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    private String readAll(InputStream is) throws IOException {
        if (is == null) return "";
        BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line).append('\n');
        }
        br.close();
        return sb.toString();
    }

    private void deliver(final String id, final int code, final String text) {
        final String payload = "{\"code\":" + code + ",\"body\":" + JSONObject.quote(text) + "}";
        final String js = "onNativeResult(" + JSONObject.quote(id) + "," + JSONObject.quote(payload) + ")";
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript(js, null);
            }
        });
    }

    private void request(final String id, final String method, final String url,
                         final String headerName, final String headerValue, final String body) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                int code = -1;
                String text = "";
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestMethod(method);
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(90000);
                    c.setRequestProperty(headerName, headerValue == null ? "" : headerValue);
                    if (body != null) {
                        c.setDoOutput(true);
                        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                        OutputStream os = c.getOutputStream();
                        os.write(body.getBytes(StandardCharsets.UTF_8));
                        os.close();
                    }
                    code = c.getResponseCode();
                    InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
                    text = readAll(is);
                    c.disconnect();
                } catch (Exception e) {
                    text = String.valueOf(e.getMessage());
                }
                deliver(id, code, text);
            }
        }).start();
    }

    private String[] keysOf(String name) {
        String raw = securePrefs.getString(name, "");
        List<String> out = new ArrayList<>();
        for (String part : raw.split(",")) {
            String k = part.trim();
            if (!k.isEmpty()) out.add(k);
        }
        return out.toArray(new String[0]);
    }

    private String firstKey(String name) {
        String[] keys = keysOf(name);
        return keys.length > 0 ? keys[0] : "";
    }

    class Bridge {
        private boolean allowed(String name) {
            return "gemini_key".equals(name)
                    || "groq_key".equals(name)
                    || "elevenlabs_key".equals(name);
        }

        @JavascriptInterface
        public boolean hasKey(String name) {
            return allowed(name) && keysOf(name).length > 0;
        }

        @JavascriptInterface
        public int keyCount(String name) {
            return allowed(name) ? keysOf(name).length : 0;
        }

        @JavascriptInterface
        public void saveKey(String name, String value) {
            if (allowed(name)) {
                securePrefs.edit().putString(name, value == null ? "" : value.trim()).apply();
            }
        }

        @JavascriptInterface
        public void geminiTest(String id, String key) {
            request(id, "GET", GEMINI_BASE + "/models", "x-goog-api-key", key, null);
        }

        @JavascriptInterface
        public void geminiChat(String id, String model, String body) {
            if (model == null || !model.matches("[A-Za-z0-9._-]+")) {
                deliver(id, 400, "invalid model");
                return;
            }
            request(id, "POST", GEMINI_BASE + "/models/" + model + ":generateContent",
                    "x-goog-api-key", firstKey("gemini_key"), body);
        }

        @JavascriptInterface
        public void groqTest(String id, String key) {
            request(id, "GET", GROQ_BASE + "/models", "Authorization", "Bearer " + key, null);
        }

        @JavascriptInterface
        public void groqChat(String id, int index, String body) {
            String[] keys = keysOf("groq_key");
            if (keys.length == 0) {
                deliver(id, 401, "Groq key সেভ করা নেই");
                return;
            }
            int i = Math.max(0, Math.min(index, keys.length - 1));
            request(id, "POST", GROQ_BASE + "/chat/completions",
                    "Authorization", "Bearer " + keys[i], body);
        }

        @JavascriptInterface
        public void elevenTest(String id, String key) {
            request(id, "GET", ELEVEN_BASE + "/user", "xi-api-key", key, null);
        }
    }
}
