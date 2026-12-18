package com.israil.squadforge.esports;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/**
 * Clean Family-Safe Sponsor WebView for SquadForge Esports Studio.
 * Strict Zero-18+ / Zero-Popunder guardrails.
 */
public final class SponsorWebActivity extends Activity {

    public static final String EXTRA_URL = "extra_url";
    public static final String HOSTED_ADS_URL = "https://squadforge-esports.vercel.app/apk-ads.html";
    public static final String DEFAULT_DIRECT_LINK = "https://uplcm.com/4/12492518";
    public static final String ALT_DIRECT_LINK = "https://uplcm.com/4/12492690";

    private static final String[] BLOCKED_TOKENS = {
            "adult", "porn", "xxx", "nsfw", "dating", "escort", "casino", "betting", "gambling", "popunder"
    };

    private WebView webView;

    public static boolean isSafeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) return false;
        String lower = rawUrl.trim().toLowerCase(Locale.US);
        if (!lower.startsWith("https://")) return false;
        for (String bad : BLOCKED_TOKENS) {
            if (lower.contains(bad)) return false;
        }
        return true;
    }

    public static void configureSafeWebSettings(WebView wv) {
        WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setSupportMultipleWindows(false);
        ws.setJavaScriptCanOpenWindowsAutomatically(false);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String url = getIntent() != null ? getIntent().getStringExtra(EXTRA_URL) : null;
        if (!isSafeUrl(url)) url = DEFAULT_DIRECT_LINK;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ForgeTheme.BG_VOID);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(0xFF0A0D16);
        int p = ForgeTheme.dp(this, 10);
        bar.setPadding(p, p, p, p);

        TextView title = ForgeTheme.label(this, "⚡ CLEAN ESPORTS SPONSOR (ZERO 18+)", 11.5f, ForgeTheme.GOLD, true);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = ForgeTheme.chip(this, "✕ DONE", ForgeTheme.CRIMSON_DARK, ForgeTheme.CRIMSON, ForgeTheme.TEXT_MAIN);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        close.setOnClickListener(v -> finish());
        bar.addView(close);
        root.addView(bar);

        webView = new WebView(this);
        webView.setBackgroundColor(ForgeTheme.BG_VOID);
        configureSafeWebSettings(webView);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String target = request != null && request.getUrl() != null ? request.getUrl().toString() : "";
                return !isSafeUrl(target);
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String u) {
                return !isSafeUrl(u);
            }
        });
        root.addView(webView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        webView.loadUrl(url);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            try { webView.destroy(); } catch (Throwable ignored) {}
        }
        super.onDestroy();
    }
}
