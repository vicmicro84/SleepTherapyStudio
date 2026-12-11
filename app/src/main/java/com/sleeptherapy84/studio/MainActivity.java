package com.sleeptherapy84.studio;

import android.app.Activity;
import android.app.PictureInPictureParams;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Rational;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private WebView webView;
    private boolean playbackActive = false;
    private boolean audioPlaybackActive = false;
    private boolean videoPlaybackActive = false;
    private boolean videoPip = false;
    static MainActivity current;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        current = this;
        getWindow().setStatusBarColor(Color.rgb(13, 6, 24));
        getWindow().setNavigationBarColor(Color.rgb(13, 6, 24));
        FrameLayout root = new FrameLayout(this);
        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(13, 6, 24));
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setMediaPlaybackRequiresUserGesture(false);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setAllowContentAccess(true);
        webView.addJavascriptInterface(new NativeBridge(), "SleepTherapyNative");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme() == null ? "" : uri.getScheme();
                if ("https".equals(scheme) || "http".equals(scheme)) {
                    String host = uri.getHost() == null ? "" : uri.getHost();
                    if (host.equals("youtube.com") || host.endsWith(".youtube.com") || host.equals("youtu.be") || host.equals("lrclib.net") || host.endsWith(".lrclib.net")) return false;
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception ignored) {}
                    return true;
                }
                return false;
            }
        });
        root.addView(webView, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        webView.loadUrl("file:///android_asset/index.html");
        PlaybackService.ensureChannel(this);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 8402);
        }
    }

    public class NativeBridge {
        @JavascriptInterface public void setPlaybackActive(boolean active) {
            runOnUiThread(() -> {
                audioPlaybackActive = active;
                playbackActive = audioPlaybackActive || videoPlaybackActive;
                Intent i = new Intent(MainActivity.this, PlaybackService.class);
                if (playbackActive) {
                    i.setAction(PlaybackService.ACTION_START);
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
                } else {
                    i.setAction(PlaybackService.ACTION_STOP);
                    startService(i);
                }
            });
        }
        @JavascriptInterface public void setVideoPlaybackActive(boolean active) {
            runOnUiThread(() -> {
                videoPlaybackActive = active;
                playbackActive = audioPlaybackActive || videoPlaybackActive;
                Intent i = new Intent(MainActivity.this, PlaybackService.class);
                if (playbackActive) {
                    i.setAction(PlaybackService.ACTION_START);
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
                } else {
                    i.setAction(PlaybackService.ACTION_STOP);
                    startService(i);
                }
            });
        }
        @JavascriptInterface public void enterPip(boolean video) {
            runOnUiThread(() -> enterNativePip(video));
        }
        @JavascriptInterface public void exitPip() {
            runOnUiThread(() -> { if (Build.VERSION.SDK_INT >= 26 && isInPictureInPictureMode()) moveTaskToBack(false); });
        }
    }

    private void enterNativePip(boolean video) {
        if (Build.VERSION.SDK_INT < 26) {
            runJs("document.body.classList.add('pip-active')");
            return;
        }
        videoPip = video;
        PictureInPictureParams params = new PictureInPictureParams.Builder()
                .setAspectRatio(new Rational(16, 9)).build();
        try { enterPictureInPictureMode(params); } catch (Exception ignored) {}
    }

    @Override public void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (Build.VERSION.SDK_INT >= 26 && playbackActive && !isInPictureInPictureMode()) {
            videoPip = videoPlaybackActive;
            enterNativePip(videoPip);
        }
    }

    @Override public void onPictureInPictureModeChanged(boolean inPip, android.content.res.Configuration config) {
        super.onPictureInPictureModeChanged(inPip, config);
        if (webView != null) {
            if (inPip) {
                String cls = videoPip ? "native-pip-video" : "native-pip-audio";
                runJs("document.body.classList.add('native-pip');document.body.classList.add('" + cls + "');if(window.__nativePipChanged)window.__nativePipChanged(true)");
            } else {
                runJs("document.body.classList.remove('native-pip','native-pip-video','native-pip-audio');if(window.__nativePipChanged)window.__nativePipChanged(false)");
            }
        }
    }

    static void dispatchPlaybackAction(String action) {
        MainActivity a = current;
        if (a == null || a.webView == null) return;
        a.runOnUiThread(() -> a.runJs("if(window.__nativePlaybackAction){window.__nativePlaybackAction('" + action + "') }"));
    }
    private void runJs(String js) { if (webView != null) webView.evaluateJavascript(js, null); }

    @Override public void onBackPressed() {
        if (Build.VERSION.SDK_INT >= 26 && isInPictureInPictureMode()) { finish(); return; }
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }
    @Override protected void onDestroy() { if (current == this) current = null; if (webView != null) webView.destroy(); super.onDestroy(); }
}
