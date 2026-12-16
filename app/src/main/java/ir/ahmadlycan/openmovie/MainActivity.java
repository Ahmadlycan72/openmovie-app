package ir.ahmadlycan.openmovie;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * OpenMovie Android — پوستهٔ WebView برای سایت OpenMovie و پخش‌کنندهٔ تورنت آن.
 *
 * - آدرس شروع، آدرس پخش‌کنندهٔ تورنت و دامنه‌های مجاز در res/values/strings.xml هستند.
 * - لینک‌های دامنه‌های مجاز (سایت + openmovie-torrent) داخل خود اپ باز می‌شوند.
 * - لینک‌های دعوت (t/<id>) و لینک مستقیم هر فیلم (openmovie/#/title/<id>) و اسکیم openmovie://
 *   به‌صورت deep link داخل اپ باز می‌شوند.
 * - لینک‌های مستقیم magnet: به پخش‌کنندهٔ تورنت خودمان هدایت می‌شوند.
 * - ویدیو در حالت تمام‌صفحه با چرخش افقی پخش می‌شود.
 * - دکمهٔ برگشت: اول تاریخچهٔ وب، اگر نبود از صفحهٔ فیلم به خانه برمی‌گردد، بعد خروج.
 */
public class MainActivity extends Activity {

    private static final String BG_COLOR = "#0B0D12";
    private static final String ACCENT_COLOR = "#E8B33D";
    private static final long SPLASH_MAX_MS = 15000L;

    private WebView webView;
    private ProgressBar progressBar;
    private FrameLayout rootLayout;
    private View splashView;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private WebChromeClient chromeClient;
    private String startUrl;
    private String torrentPlayerUrl;
    private final List<String> allowedHosts = new ArrayList<>();
    private int previousOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        startUrl = getString(R.string.start_url);
        torrentPlayerUrl = getString(R.string.torrent_player_url);
        for (String host : getResources().getStringArray(R.array.allowed_hosts)) {
            allowedHosts.add(host.toLowerCase());
        }

        rootLayout = findViewById(R.id.root);
        webView = findViewById(R.id.webview);
        progressBar = findViewById(R.id.progress);
        splashView = findViewById(R.id.splash);

        getWindow().setStatusBarColor(Color.parseColor(BG_COLOR));
        getWindow().setNavigationBarColor(Color.parseColor(BG_COLOR));

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setUserAgentString(settings.getUserAgentString() + " OpenMovieApp/" + BuildConfig.VERSION_NAME);

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        webView.setBackgroundColor(Color.parseColor(BG_COLOR));
        webView.setHorizontalScrollBarEnabled(false);
        if (BuildConfig.DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleUri(view, request.getUrl());
            }

            @SuppressWarnings("deprecation")
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUri(view, Uri.parse(url));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                hideSplash();
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    hideSplash();
                    showOfflinePage();
                }
            }
        });

        chromeClient = new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
                progressBar.setVisibility(newProgress >= 100 || customView != null ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customViewCallback = callback;
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                view.setBackgroundColor(Color.BLACK);
                rootLayout.addView(view, lp);
                webView.setVisibility(View.GONE);
                progressBar.setVisibility(View.GONE);
                /* چرخش افقی هنگام پخش تمام‌صفحه */
                previousOrientation = getRequestedOrientation();
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                setSystemBarsHidden(true);
            }

            @Override
            public void onHideCustomView() {
                if (customView == null) return;
                rootLayout.removeView(customView);
                customView = null;
                webView.setVisibility(View.VISIBLE);
                setSystemBarsHidden(false);
                /* بازگشت به جهت قبلی گوشی */
                setRequestedOrientation(
                        previousOrientation == ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                ? ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                : previousOrientation);
                if (customViewCallback != null) {
                    customViewCallback.onCustomViewHidden();
                    customViewCallback = null;
                }
            }
        };
        webView.setWebChromeClient(chromeClient);

        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimeType, long contentLength) {
                startDownload(url, contentDisposition, mimeType);
            }
        });

        /* اگر به هر دلیلی صفحه دیر آمد، اسپلش بیش از حد نماند */
        mainHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                hideSplash();
            }
        }, SPLASH_MAX_MS);

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else if (!openFromIntent(getIntent())) {
            webView.loadUrl(startUrl);
        }
    }

    /* ---------- اسپلش ---------- */
    private void hideSplash() {
        if (splashView == null || splashView.getVisibility() != View.VISIBLE) return;
        splashView.animate().alpha(0f).setDuration(280).withEndAction(new Runnable() {
            @Override
            public void run() {
                if (splashView != null) splashView.setVisibility(View.GONE);
            }
        }).start();
    }

    /* ---------- deep link ---------- */

    /** اگر Intent یک لینک دعوت/فیلم باشد آن را باز می‌کند و true برمی‌گرداند. */
    private boolean openFromIntent(Intent intent) {
        if (intent == null) return false;
        if (!Intent.ACTION_VIEW.equals(intent.getAction())) return false;
        Uri data = intent.getData();
        if (data == null) return false;
        String scheme = data.getScheme() == null ? "" : data.getScheme().toLowerCase();
        String host = data.getHost() == null ? "" : data.getHost().toLowerCase();
        if ("http".equals(scheme) || "https".equals(scheme)) {
            if (!isAllowedHost(host)) return false;
            webView.loadUrl(mapDeepLink(data));
            return true;
        }
        if ("openmovie".equals(scheme)) {
            webView.loadUrl(mapDeepLink(data));
            return true;
        }
        return false;
    }

    /**
     * نگاشت لینک‌های دعوت به مسیرهای سایت:
     *  - https://ahmadlycan72.github.io/t/<id>            → startUrl#/title/<id>
     *  - https://ahmadlycan72.github.io/openmovie/#/title/<id> → همان
     *  - openmovie://title/<id>  یا  openmovie://t/<id>     → startUrl#/title/<id>
     */
    private String mapDeepLink(Uri uri) {
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();
        if ("openmovie".equals(scheme)) {
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
            String path = uri.getPath() == null ? "" : uri.getPath();
            String id = "";
            if ("title".equals(host) || "t".equals(host)) {
                id = path;
            } else if (path.startsWith("/title/")) {
                id = path.substring("/title/".length());
            } else if (path.startsWith("/t/")) {
                id = path.substring("/t/".length());
            }
            id = id.replace("/", "").trim();
            if (!id.isEmpty()) return startUrl + "#/title/" + Uri.encode(id);
            return startUrl;
        }
        String path = uri.getPath() == null ? "" : uri.getPath();
        String lower = path.toLowerCase();
        int idx = lower.indexOf("/t/");
        if (idx >= 0) {
            String tail = path.substring(idx + 3);
            if (tail.endsWith("/")) tail = tail.substring(0, tail.length() - 1);
            if (!tail.isEmpty() && tail.indexOf('/') < 0) {
                return startUrl + "#/title/" + Uri.encode(tail);
            }
        }
        return uri.toString();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (webView != null) {
            openFromIntent(intent);
        }
    }

    /* تصمیم‌گیری برای هر لینک: داخل اپ، پخش‌کنندهٔ تورنت، یا بیرون از اپ */
    private boolean handleUri(WebView view, Uri uri) {
        if (uri == null) return false;
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();

        /* لینک‌های مستقیم magnet داخل پخش‌کنندهٔ تورنت خودمان باز می‌شوند */
        if ("magnet".equals(scheme)) {
            String title = "";
            try {
                String dn = uri.getQueryParameter("dn");
                if (dn != null) title = dn;
            } catch (Exception ignored) {
                /* پارامتر dn ندارد */
            }
            String target = torrentPlayerUrl
                    + "?magnet=" + Uri.encode(uri.toString())
                    + "&title=" + Uri.encode(title);
            view.loadUrl(target);
            return true;
        }

        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            if ("openmovie".equals(scheme)) {
                view.loadUrl(mapDeepLink(uri));
                return true;
            }
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            } catch (ActivityNotFoundException ignored) {
                Toast.makeText(this, "برنامه‌ای برای باز کردن این لینک پیدا نشد", Toast.LENGTH_SHORT).show();
            }
            return true;
        }

        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
        if (isAllowedHost(host)) {
            /* سایت OpenMovie، لینک‌های دعوت /t/... و پخش‌کنندهٔ تورنت داخل خود اپ باز می‌شوند */
            String path = uri.getPath() == null ? "" : uri.getPath();
            if (path.startsWith("/t/")) {
                view.loadUrl(mapDeepLink(uri));
                return true;
            }
            return false;
        }

        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException ignored) {
            Toast.makeText(this, "مرورگری برای باز کردن این لینک پیدا نشد", Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    private boolean isAllowedHost(String host) {
        for (String allowed : allowedHosts) {
            if (host.equals(allowed) || host.endsWith("." + allowed)) return true;
        }
        return false;
    }

    /* ---------- دانلود ---------- */
    private void startDownload(String url, String contentDisposition, String mimeType) {
        if (url == null) return;
        if (url.startsWith("blob:") || url.startsWith("data:")) {
            Toast.makeText(this, "این نوع لینک دانلود در اپ پشتیبانی نمی‌شود", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            String fileName = URLUtil.guessFileName(url, contentDisposition, mimeType);
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setMimeType(mimeType);
            request.addRequestHeader("User-Agent", webView.getSettings().getUserAgentString());
            request.setTitle(fileName);
            request.setDescription("OpenMovie — دانلود");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) {
                dm.enqueue(request);
                Toast.makeText(this, "دانلود شروع شد: " + fileName, Toast.LENGTH_LONG).show();
            }
        } catch (Exception error) {
            Toast.makeText(this, "دانلود ناموفق بود", Toast.LENGTH_SHORT).show();
        }
    }

    /* ---------- صفحهٔ آفلاین فارسی ---------- */
    private void showOfflinePage() {
        String html = "<!doctype html><html lang='fa' dir='rtl'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1'></head>"
                + "<body style='margin:0;background:" + BG_COLOR + ";color:#f2f4f7;font-family:Tahoma,sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;text-align:center'>"
                + "<div style='padding:28px;max-width:360px'>"
                + "<div style='width:88px;height:88px;margin:0 auto 16px;border-radius:50%;border:2px solid rgba(232,179,61,.45);display:flex;align-items:center;justify-content:center;background:rgba(232,179,61,.12)'>"
                + "<svg width='42' height='42' viewBox='0 0 24 24' fill='none' stroke='#e8b33d' stroke-width='1.8' stroke-linecap='round' stroke-linejoin='round'><path d='M2.5 8.5a16 16 0 0 1 19 0'/><path d='M5.5 12a11 11 0 0 1 13 0'/><path d='M8.6 15.4a6 6 0 0 1 6.8 0'/><circle cx='12' cy='19' r='1.1' fill='#e8b33d' stroke='none'/><path d='M3 3l18 18' stroke='#ff6b5e'/></svg>"
                + "</div>"
                + "<h1 style='font-size:1.3rem;margin:0 0 10px;color:#ffffff'>اتصال اینترنت برقرار نیست</h1>"
                + "<p style='color:#b9c2d0;font-size:.92rem;line-height:2;margin:0 0 22px'>برای نمایش OpenMovie و پخش تورنت به اینترنت نیاز است. وای‌فای یا دادهٔ همراه را بررسی کن و دوباره تلاش کن.</p>"
                + "<a href='" + startUrl + "' style='display:inline-block;padding:12px 30px;border-radius:14px;background:" + ACCENT_COLOR + ";color:#1a1405;font-weight:bold;text-decoration:none;font-size:.95rem'>تلاش دوباره</a>"
                + "</div></body></html>";
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    /* ---------- تمام‌صفحه ---------- */
    private void setSystemBarsHidden(boolean hidden) {
        View decor = getWindow().getDecorView();
        if (hidden) {
            decor.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                getWindow().setAttributes(lp);
            }
        } else {
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    /* ---------- چرخهٔ حیات و دکمهٔ برگشت ---------- */
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    private boolean isHomeUrl(String url) {
        if (url == null || url.isEmpty()) return true;
        if (url.startsWith("about:blank") || url.startsWith("data:")) return true;
        String clean = url.split("#")[0];
        String base = startUrl.endsWith("/") ? startUrl.substring(0, startUrl.length() - 1) : startUrl;
        String cleanNoSlash = clean.endsWith("/") ? clean.substring(0, clean.length() - 1) : clean;
        return cleanNoSlash.equals(base);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (customView != null) {
                chromeClient.onHideCustomView();
                return true;
            }
            if (webView != null) {
                /* ۱) برگشت در تاریخچهٔ وب (از صفحهٔ فیلم به لیست/خانه) */
                if (webView.canGoBack()) {
                    webView.goBack();
                    return true;
                }
                /* ۲) اگر صفحهٔ فعلی خانه نیست (مثلاً ورود مستقیم با deep link)، اول به خانه برو */
                if (!isHomeUrl(webView.getUrl())) {
                    webView.loadUrl(startUrl);
                    return true;
                }
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onPause() {
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (webView != null) {
            rootLayout.removeView(webView);
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
