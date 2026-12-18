package com.israil.squadforge.esports;

import android.app.Activity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import com.unity3d.mediation.LevelPlay;
import com.unity3d.mediation.LevelPlayAdError;
import com.unity3d.mediation.LevelPlayAdInfo;
import com.unity3d.mediation.LevelPlayConfiguration;
import com.unity3d.mediation.LevelPlayInitError;
import com.unity3d.mediation.LevelPlayInitListener;
import com.unity3d.mediation.LevelPlayInitRequest;
import com.unity3d.mediation.banner.LevelPlayBannerAdView;
import com.unity3d.mediation.banner.LevelPlayBannerAdViewListener;
import com.unity3d.mediation.interstitial.LevelPlayInterstitialAd;
import com.unity3d.mediation.interstitial.LevelPlayInterstitialAdListener;
import com.unity3d.mediation.rewarded.LevelPlayReward;
import com.unity3d.mediation.rewarded.LevelPlayRewardedAd;
import com.unity3d.mediation.rewarded.LevelPlayRewardedAdListener;

/**
 * Unity LevelPlay Mediation Manager for SquadForge Esports Studio (By Israil).
 * Publisher: 711765 | AppKey: 2aaec07b5 | Clean Family-Safe Policy
 */
public final class LevelPlayHub {

    public static final String APP_KEY = "2aaec07b5";
    public static final String AD_UNIT_BANNER = "lbu4wcssnh2xrn27";
    public static final String AD_UNIT_INTERSTITIAL = "xd6xktegcxgbj6dw";
    public static final String AD_UNIT_REWARDED = "ekxo36erdok2f5cv";

    public interface StatusListener {
        void onStatusChanged(String status, boolean live);
    }

    private final Activity activity;
    private final StatusListener listener;
    private LevelPlayBannerAdView bannerView;
    private LevelPlayInterstitialAd interstitialAd;
    private LevelPlayRewardedAd rewardedAd;
    private volatile boolean initialized = false;
    private volatile String status = "LevelPlay 2aaec07b5: Connecting...";
    private Runnable onIntClosed;
    private Runnable onRewardDone;

    public LevelPlayHub(Activity activity, StatusListener listener) {
        this.activity = activity;
        this.listener = listener;
    }

    public String getStatus() {
        return status;
    }

    private void emit(String msg, boolean live) {
        status = msg;
        if (listener != null) {
            try {
                activity.runOnUiThread(() -> listener.onStatusChanged(msg, live));
            } catch (Throwable ignored) {}
        }
    }

    public void init(ViewGroup bannerHost) {
        try {
            LevelPlay.setMetaData("is_child_directed", "false");
            LevelPlayInitRequest req = new LevelPlayInitRequest.Builder(APP_KEY).build();
            LevelPlay.init(activity.getApplicationContext(), req, new LevelPlayInitListener() {
                @Override
                public void onInitSuccess(LevelPlayConfiguration cfg) {
                    initialized = true;
                    emit("LevelPlay LIVE (2aaec07b5) · Banner + Int + Rew", true);
                    activity.runOnUiThread(() -> {
                        attachBanner(bannerHost);
                        loadInterstitial();
                        loadRewarded();
                    });
                }

                @Override
                public void onInitFailed(LevelPlayInitError err) {
                    emit("LevelPlay Offline Mode (Retry on Network)", false);
                }
            });
        } catch (Throwable t) {
            emit("LevelPlay Standby", false);
        }
    }

    private void attachBanner(ViewGroup host) {
        if (host == null || activity.isFinishing()) return;
        try {
            if (bannerView != null) {
                try { bannerView.destroy(); } catch (Throwable ignored) {}
            }
            bannerView = new LevelPlayBannerAdView(activity, AD_UNIT_BANNER);
            bannerView.setBannerListener(new LevelPlayBannerAdViewListener() {
                @Override public void onAdLoaded(LevelPlayAdInfo i) {
                    emit("LevelPlay LIVE · Banner Active (" + AD_UNIT_BANNER + ")", true);
                }
                @Override public void onAdLoadFailed(LevelPlayAdError e) {}
                @Override public void onAdDisplayed(LevelPlayAdInfo i) {}
                @Override public void onAdDisplayFailed(LevelPlayAdInfo i, LevelPlayAdError e) {}
                @Override public void onAdClicked(LevelPlayAdInfo i) {}
                @Override public void onAdExpanded(LevelPlayAdInfo i) {}
                @Override public void onAdCollapsed(LevelPlayAdInfo i) {}
                @Override public void onAdLeftApplication(LevelPlayAdInfo i) {}
            });
            host.removeAllViews();
            host.addView(bannerView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            bannerView.loadAd();
        } catch (Throwable ignored) {}
    }

    private void loadInterstitial() {
        try {
            interstitialAd = new LevelPlayInterstitialAd(AD_UNIT_INTERSTITIAL);
            interstitialAd.setListener(new LevelPlayInterstitialAdListener() {
                @Override public void onAdLoaded(LevelPlayAdInfo i) {
                    emit("LevelPlay LIVE · Interstitial & Rewarded Ready", true);
                }
                @Override public void onAdLoadFailed(LevelPlayAdError e) {}
                @Override public void onAdDisplayed(LevelPlayAdInfo i) {}
                @Override public void onAdDisplayFailed(LevelPlayAdError e, LevelPlayAdInfo i) {
                    fire(true);
                }
                @Override public void onAdClicked(LevelPlayAdInfo i) {}
                @Override public void onAdClosed(LevelPlayAdInfo i) {
                    fire(true);
                    try { interstitialAd.loadAd(); } catch (Throwable ignored) {}
                }
                @Override public void onAdInfoChanged(LevelPlayAdInfo i) {}

                private void fire(boolean run) {
                    Runnable r = onIntClosed;
                    onIntClosed = null;
                    if (run && r != null) activity.runOnUiThread(r);
                }
            });
            interstitialAd.loadAd();
        } catch (Throwable ignored) {}
    }

    private void loadRewarded() {
        try {
            rewardedAd = new LevelPlayRewardedAd(AD_UNIT_REWARDED);
            rewardedAd.setListener(new LevelPlayRewardedAdListener() {
                @Override public void onAdLoaded(LevelPlayAdInfo i) {
                    emit("LevelPlay LIVE · All 3 Units Ready", true);
                }
                @Override public void onAdLoadFailed(LevelPlayAdError e) {}
                @Override public void onAdDisplayed(LevelPlayAdInfo i) {}
                @Override public void onAdDisplayFailed(LevelPlayAdError e, LevelPlayAdInfo i) {}
                @Override public void onAdClicked(LevelPlayAdInfo i) {}
                @Override public void onAdClosed(LevelPlayAdInfo i) {
                    try { rewardedAd.loadAd(); } catch (Throwable ignored) {}
                }
                @Override public void onAdRewarded(LevelPlayReward r, LevelPlayAdInfo i) {
                    Runnable cb = onRewardDone;
                    onRewardDone = null;
                    if (cb != null) activity.runOnUiThread(cb);
                }
                @Override public void onAdInfoChanged(LevelPlayAdInfo i) {}
            });
            rewardedAd.loadAd();
        } catch (Throwable ignored) {}
    }

    public boolean showInterstitialOrRun(Runnable next) {
        try {
            if (initialized && interstitialAd != null && interstitialAd.isAdReady()) {
                this.onIntClosed = next;
                interstitialAd.showAd(activity);
                return true;
            }
        } catch (Throwable ignored) {}
        if (next != null) next.run();
        return false;
    }

    public boolean showRewarded(Runnable onReward) {
        try {
            if (initialized && rewardedAd != null && rewardedAd.isAdReady()) {
                this.onRewardDone = onReward;
                rewardedAd.showAd(activity);
                return true;
            }
            if (rewardedAd != null) rewardedAd.loadAd();
        } catch (Throwable ignored) {}
        return false;
    }

    public void destroy() {
        try {
            if (bannerView != null) bannerView.destroy();
        } catch (Throwable ignored) {}
        bannerView = null;
    }
}
