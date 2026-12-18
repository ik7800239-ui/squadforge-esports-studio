package com.israil.squadforge.esports;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * SquadForge Esports Studio v1.1.0 ("FF / BGMI Tournament Bracket, Guild Logo & Squad Card Maker")
 * Crafted by Israil · Powered by Unity LevelPlay (appKey: 2aaec07b5) + Clean Monetag Ads
 */
public final class MainActivity extends Activity {

    private static final long INT_COOLDOWN_MS = 35_000L;

    private final List<WebView> bannerWebViews = new ArrayList<>();
    private LevelPlayHub levelPlay;
    private long lastInterstitialMs = 0L;
    private boolean proNoWatermark = false;
    private int activeTab = 0;

    private final ScrollView[] pages = new ScrollView[4];
    private final LinearLayout[] navTabs = new LinearLayout[4];
    private final View[] navBars = new View[4];
    private final TextView[] navIcons = new TextView[4];
    private final TextView[] navLabels = new TextView[4];

    private LinearLayout bannerHost;
    private TextView headerBadge;

    // Tab 0: Bracket
    private ImageView bracketPreview;
    private EditText brTitleEt, brPrizeEt, brRoomIdEt, brRoomPassEt;
    private final EditText[] brTeamEts = new EditText[8];
    private int brModeIdx = 0;
    private int brThemeIdx = 0;
    private int brWinnerIdx = 0;
    private Bitmap bracketBmp;

    // Tab 1: Guild Logo
    private ImageView logoPreview;
    private EditText lgNameEt, lgTagEt;
    private int lgTplIdx = 0;
    private int lgThemeIdx = 0;
    private Bitmap logoBmp;

    // Tab 2: Squad Card / Points Table
    private ImageView squadPreview;
    private boolean sqPointsMode = false;
    private int sqThemeIdx = 1;
    private EditText sqTitleEt, sqSubEt;
    private TextView sqModeToggleBtn;
    private final EditText[] sqNameEts = new EditText[4];
    private final EditText[] sqRoleWinEts = new EditText[4];
    private final EditText[] sqKdKillEts = new EditText[4];
    private Bitmap squadBmp;

    // Tab 3: Pro & Monetize
    private TextView lpStatusLbl;
    private TextView watermarkStateLbl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildRoot());

        levelPlay = new LevelPlayHub(this, (status, live) -> {
            if (lpStatusLbl != null) {
                lpStatusLbl.setText(status);
                lpStatusLbl.setTextColor(live ? ForgeTheme.EMERALD : ForgeTheme.GOLD);
            }
            if (headerBadge != null) {
                headerBadge.setText(live ? "● LEVELPLAY LIVE" : "● STUDIO READY");
                headerBadge.setTextColor(live ? ForgeTheme.EMERALD : ForgeTheme.CYAN);
            }
        });
        levelPlay.init(bannerHost);

        refreshBracket();
        refreshLogo();
        refreshSquad();
        selectTab(0);
    }

    @Override
    protected void onDestroy() {
        if (levelPlay != null) levelPlay.destroy();
        for (WebView w : bannerWebViews) {
            try { w.destroy(); } catch (Throwable ignored) {}
        }
        bannerWebViews.clear();
        recycleSafely(bracketBmp);
        recycleSafely(logoBmp);
        recycleSafely(squadBmp);
        super.onDestroy();
    }

    private static void recycleSafely(Bitmap b) {
        try {
            if (b != null && !b.isRecycled()) b.recycle();
        } catch (Throwable ignored) {}
    }

    private View buildRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ForgeTheme.BG_VOID);

        // Top Header
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.setBackgroundColor(0xFF0A0D16);
        int hp = ForgeTheme.dp(this, 12);
        hdr.setPadding(hp, ForgeTheme.dp(this, 10), hp, ForgeTheme.dp(this, 10));

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.addView(ForgeTheme.label(this, "SQUADFORGE ESPORTS", 15f, ForgeTheme.TEXT_MAIN, true));
        titleBox.addView(ForgeTheme.mono(this, "FF & BGMI STUDIO · BY ISRAIL", 9.5f, ForgeTheme.GOLD));
        hdr.addView(titleBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        headerBadge = ForgeTheme.mono(this, "● STUDIO READY", 10f, ForgeTheme.CYAN);
        headerBadge.setBackground(ForgeTheme.card(this, 0x2200E5FF, ForgeTheme.CYAN, 1f, 8f));
        headerBadge.setPadding(ForgeTheme.dp(this, 8), ForgeTheme.dp(this, 4), ForgeTheme.dp(this, 8), ForgeTheme.dp(this, 4));
        hdr.addView(headerBadge);
        root.addView(hdr);

        // Content Stack
        LinearLayout contentWrap = new LinearLayout(this);
        contentWrap.setOrientation(LinearLayout.VERTICAL);
        pages[0] = buildBracketTab();
        pages[1] = buildLogoTab();
        pages[2] = buildSquadTab();
        pages[3] = buildProTab();
        for (int i = 0; i < 4; i++) {
            contentWrap.addView(pages[i], new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        root.addView(contentWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Persistent Clean Unity LevelPlay Banner Host (non-intrusive above nav)
        bannerHost = new LinearLayout(this);
        bannerHost.setOrientation(LinearLayout.VERTICAL);
        bannerHost.setGravity(Gravity.CENTER);
        bannerHost.setBackgroundColor(0xFF070910);
        bannerHost.addView(ForgeTheme.mono(this, "UNITY LEVELPLAY CLEAN BANNER · ZERO 18+", 9.5f, ForgeTheme.TEXT_MUTED));
        root.addView(bannerHost, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ForgeTheme.dp(this, 54)));

        // Bottom 4-Tab Nav
        root.addView(buildBottomNav());
        return root;
    }

    private ScrollView wrapScroll(LinearLayout body) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        int p = ForgeTheme.dp(this, 12);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(p, p, p, ForgeTheme.dp(this, 18));
        sv.addView(body);
        return sv;
    }

    private ImageView makePreviewView(int heightDp) {
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setBackground(ForgeTheme.card(this, 0xFF05070D, ForgeTheme.BORDER, 1.2f, 12f));
        iv.setPadding(ForgeTheme.dp(this, 4), ForgeTheme.dp(this, 4), ForgeTheme.dp(this, 4), ForgeTheme.dp(this, 4));
        iv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ForgeTheme.dp(this, heightDp)));
        return iv;
    }

    private void attachRefreshWatcher(EditText et, Runnable onUpdate) {
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { onUpdate.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    // -------------------------------------------------------------------------
    // TAB 0: TOURNAMENT BRACKET + ROOM CARD
    // -------------------------------------------------------------------------
    private ScrollView buildBracketTab() {
        LinearLayout b = new LinearLayout(this);
        bracketPreview = makePreviewView(220);
        b.addView(bracketPreview, ForgeTheme.gap(this, 10));

        // Action Row (Export + Share)
        LinearLayout actRow = new LinearLayout(this);
        TextView saveBtn = ForgeTheme.chip(this, "💾 SAVE HD PNG", ForgeTheme.CRIMSON_DARK, ForgeTheme.CRIMSON, ForgeTheme.TEXT_MAIN);
        TextView shareBtn = ForgeTheme.chip(this, "📲 SHARE WHATSAPP", 0x2200E676, ForgeTheme.EMERALD, ForgeTheme.EMERALD);
        saveBtn.setOnClickListener(v -> exportBitmap("bracket", bracketBmp, false));
        shareBtn.setOnClickListener(v -> exportBitmap("bracket", bracketBmp, true));
        actRow.addView(saveBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        slp.leftMargin = ForgeTheme.dp(this, 8);
        actRow.addView(shareBtn, slp);
        b.addView(actRow, ForgeTheme.gap(this, 10));

        // Controls Card
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ForgeTheme.card(this, ForgeTheme.BG_CARD, ForgeTheme.BORDER, 1.1f, 14f));
        int p = ForgeTheme.dp(this, 11);
        card.setPadding(p, p, p, p);

        LinearLayout cycleRow = new LinearLayout(this);
        TextView modeBtn = ForgeTheme.chip(this, "🎮 MODE: FF MAX CS", ForgeTheme.BG_INPUT, ForgeTheme.CYAN, ForgeTheme.CYAN);
        TextView themeBtn = ForgeTheme.chip(this, "🎨 THEME", ForgeTheme.BG_INPUT, ForgeTheme.GOLD, ForgeTheme.GOLD);
        modeBtn.setOnClickListener(v -> {
            brModeIdx = (brModeIdx + 1) % EsportsRenderer.GAME_MODES.length;
            modeBtn.setText("🎮 " + EsportsRenderer.GAME_MODES[brModeIdx].split("·")[1].trim());
            refreshBracket();
        });
        themeBtn.setOnClickListener(v -> {
            brThemeIdx = (brThemeIdx + 1) % EsportsRenderer.THEME_NAMES.length;
            themeBtn.setText("🎨 " + EsportsRenderer.THEME_NAMES[brThemeIdx]);
            refreshBracket();
        });
        cycleRow.addView(modeBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cycleRow.addView(themeBtn, slp);
        card.addView(cycleRow, ForgeTheme.gap(this, 8));

        brTitleEt = ForgeTheme.input(this, "Tournament Name", "ISRAIL PRO CUP S1");
        brPrizeEt = ForgeTheme.input(this, "Prize Pool", "₹1,500 BOOYAH");
        brRoomIdEt = ForgeTheme.input(this, "Room ID", "884210");
        brRoomPassEt = ForgeTheme.input(this, "Pass", "777");
        card.addView(brTitleEt, ForgeTheme.gap(this, 7));

        LinearLayout metaRow = new LinearLayout(this);
        metaRow.addView(brPrizeEt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
        LinearLayout.LayoutParams m2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        m2.leftMargin = ForgeTheme.dp(this, 6);
        metaRow.addView(brRoomIdEt, m2);
        metaRow.addView(brRoomPassEt, m2);
        card.addView(metaRow, ForgeTheme.gap(this, 8));

        LinearLayout shRow = new LinearLayout(this);
        TextView shuffleBtn = ForgeTheme.chip(this, "🎲 SHUFFLE MATCHUPS", ForgeTheme.BG_INPUT, ForgeTheme.BORDER, ForgeTheme.TEXT_MAIN);
        TextView champBtn = ForgeTheme.chip(this, "🏆 NEXT WINNER (#" + (brWinnerIdx + 1) + ")", ForgeTheme.BG_INPUT, ForgeTheme.GOLD, ForgeTheme.GOLD);
        shuffleBtn.setOnClickListener(v -> {
            String[] cur = readTeamArray();
            List<String> list = Arrays.asList(cur);
            Collections.shuffle(list);
            for (int i = 0; i < 8; i++) brTeamEts[i].setText(list.get(i));
            refreshBracket();
        });
        champBtn.setOnClickListener(v -> {
            brWinnerIdx = (brWinnerIdx + 1) % 8;
            champBtn.setText("🏆 WINNER (#" + (brWinnerIdx + 1) + ")");
            refreshBracket();
        });
        shRow.addView(shuffleBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        shRow.addView(champBtn, slp);
        card.addView(shRow, ForgeTheme.gap(this, 8));

        String[] defTeams = {"TEAM ISRAIL", "RED DRAGONS", "VIVO ESPORTS", "SOUL X7", "CRIMSON 4K", "GODLIKE IND", "APEX RAIDERS", "VIPER CLAN"};
        for (int i = 0; i < 8; i += 2) {
            LinearLayout r = new LinearLayout(this);
            brTeamEts[i] = ForgeTheme.input(this, "Squad #" + (i + 1), defTeams[i]);
            brTeamEts[i + 1] = ForgeTheme.input(this, "Squad #" + (i + 2), defTeams[i + 1]);
            attachRefreshWatcher(brTeamEts[i], this::refreshBracket);
            attachRefreshWatcher(brTeamEts[i + 1], this::refreshBracket);
            r.addView(brTeamEts[i], new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(brTeamEts[i + 1], slp);
            card.addView(r, ForgeTheme.gap(this, 6));
        }
        attachRefreshWatcher(brTitleEt, this::refreshBracket);
        attachRefreshWatcher(brPrizeEt, this::refreshBracket);
        attachRefreshWatcher(brRoomIdEt, this::refreshBracket);
        attachRefreshWatcher(brRoomPassEt, this::refreshBracket);

        b.addView(card, ForgeTheme.gap(this, 10));
        b.addView(buildMonetagStrip("bracket", 78));
        return wrapScroll(b);
    }

    private String[] readTeamArray() {
        String[] arr = new String[8];
        for (int i = 0; i < 8; i++) arr[i] = brTeamEts[i] != null ? brTeamEts[i].getText().toString() : "";
        return arr;
    }

    private void refreshBracket() {
        Bitmap prev = bracketBmp;
        bracketBmp = EsportsRenderer.renderBracketBitmap(
                brTitleEt.getText().toString(),
                brModeIdx,
                brThemeIdx,
                readTeamArray(),
                brWinnerIdx,
                brRoomIdEt.getText().toString(),
                brRoomPassEt.getText().toString(),
                brPrizeEt.getText().toString(),
                proNoWatermark
        );
        bracketPreview.setImageBitmap(bracketBmp);
        recycleSafely(prev);
    }

    // -------------------------------------------------------------------------
    // TAB 1: NEON GUILD LOGO MAKER
    // -------------------------------------------------------------------------
    private ScrollView buildLogoTab() {
        LinearLayout b = new LinearLayout(this);
        logoPreview = makePreviewView(260);
        b.addView(logoPreview, ForgeTheme.gap(this, 10));

        LinearLayout actRow = new LinearLayout(this);
        TextView saveBtn = ForgeTheme.chip(this, "💾 SAVE CLAN LOGO", ForgeTheme.CRIMSON_DARK, ForgeTheme.CRIMSON, ForgeTheme.TEXT_MAIN);
        TextView shareBtn = ForgeTheme.chip(this, "📲 SET / SHARE DP", 0x2200E676, ForgeTheme.EMERALD, ForgeTheme.EMERALD);
        saveBtn.setOnClickListener(v -> exportBitmap("guild_logo", logoBmp, false));
        shareBtn.setOnClickListener(v -> exportBitmap("guild_logo", logoBmp, true));
        actRow.addView(saveBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        slp.leftMargin = ForgeTheme.dp(this, 8);
        actRow.addView(shareBtn, slp);
        b.addView(actRow, ForgeTheme.gap(this, 10));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ForgeTheme.card(this, ForgeTheme.BG_CARD, ForgeTheme.BORDER, 1.1f, 14f));
        int p = ForgeTheme.dp(this, 11);
        card.setPadding(p, p, p, p);

        lgNameEt = ForgeTheme.input(this, "Guild / Clan Name", "TEAM ISRAIL");
        lgTagEt = ForgeTheme.input(this, "Tag / Subtitle", "FF MAX PRO · [X7]");
        attachRefreshWatcher(lgNameEt, this::refreshLogo);
        attachRefreshWatcher(lgTagEt, this::refreshLogo);
        card.addView(lgNameEt, ForgeTheme.gap(this, 8));
        card.addView(lgTagEt, ForgeTheme.gap(this, 8));

        LinearLayout row = new LinearLayout(this);
        TextView tplBtn = ForgeTheme.chip(this, "🛡 MASCOT: PHOENIX", ForgeTheme.BG_INPUT, ForgeTheme.CYAN, ForgeTheme.CYAN);
        TextView colBtn = ForgeTheme.chip(this, "🎨 NEON: CRIMSON", ForgeTheme.BG_INPUT, ForgeTheme.GOLD, ForgeTheme.GOLD);
        tplBtn.setOnClickListener(v -> {
            lgTplIdx = (lgTplIdx + 1) % EsportsRenderer.LOGO_TEMPLATES.length;
            tplBtn.setText("🛡 " + EsportsRenderer.LOGO_TEMPLATES[lgTplIdx]);
            refreshLogo();
        });
        colBtn.setOnClickListener(v -> {
            lgThemeIdx = (lgThemeIdx + 1) % EsportsRenderer.THEME_NAMES.length;
            colBtn.setText("🎨 " + EsportsRenderer.THEME_NAMES[lgThemeIdx]);
            refreshLogo();
        });
        row.addView(tplBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(colBtn, slp);
        card.addView(row);

        b.addView(card, ForgeTheme.gap(this, 10));
        b.addView(buildMonetagStrip("bracket", 78));
        return wrapScroll(b);
    }

    private void refreshLogo() {
        Bitmap prev = logoBmp;
        logoBmp = EsportsRenderer.renderGuildLogoBitmap(
                lgNameEt.getText().toString(),
                lgTagEt.getText().toString(),
                lgTplIdx,
                lgThemeIdx,
                proNoWatermark
        );
        logoPreview.setImageBitmap(logoBmp);
        recycleSafely(prev);
    }

    // -------------------------------------------------------------------------
    // TAB 2: SQUAD LINEUP & POINTS TABLE CARD
    // -------------------------------------------------------------------------
    private ScrollView buildSquadTab() {
        LinearLayout b = new LinearLayout(this);
        squadPreview = makePreviewView(250);
        b.addView(squadPreview, ForgeTheme.gap(this, 10));

        LinearLayout actRow = new LinearLayout(this);
        TextView saveBtn = ForgeTheme.chip(this, "💾 SAVE POSTER", ForgeTheme.CRIMSON_DARK, ForgeTheme.CRIMSON, ForgeTheme.TEXT_MAIN);
        TextView shareBtn = ForgeTheme.chip(this, "📲 SHARE POSTER", 0x2200E676, ForgeTheme.EMERALD, ForgeTheme.EMERALD);
        saveBtn.setOnClickListener(v -> exportBitmap("squad_card", squadBmp, false));
        shareBtn.setOnClickListener(v -> exportBitmap("squad_card", squadBmp, true));
        actRow.addView(saveBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        slp.leftMargin = ForgeTheme.dp(this, 8);
        actRow.addView(shareBtn, slp);
        b.addView(actRow, ForgeTheme.gap(this, 10));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ForgeTheme.card(this, ForgeTheme.BG_CARD, ForgeTheme.BORDER, 1.1f, 14f));
        int p = ForgeTheme.dp(this, 11);
        card.setPadding(p, p, p, p);

        LinearLayout modeRow = new LinearLayout(this);
        sqModeToggleBtn = ForgeTheme.chip(this, "📋 MODE: 4-MAN LINEUP", ForgeTheme.BG_INPUT, ForgeTheme.CYAN, ForgeTheme.CYAN);
        TextView sqThemeBtn = ForgeTheme.chip(this, "🎨 CYBER CYAN", ForgeTheme.BG_INPUT, ForgeTheme.GOLD, ForgeTheme.GOLD);
        sqModeToggleBtn.setOnClickListener(v -> {
            sqPointsMode = !sqPointsMode;
            sqModeToggleBtn.setText(sqPointsMode ? "🏆 MODE: POINTS TABLE" : "📋 MODE: 4-MAN LINEUP");
            if (sqPointsMode) {
                for (int i = 0; i < 4; i++) {
                    sqRoleWinEts[i].setText(String.valueOf(Math.max(0, 3 - i)));
                    sqKdKillEts[i].setText(String.valueOf(18 - i * 3));
                }
            } else {
                String[] roles = {"IGL · CAPTAIN", "RUSHER", "SNIPER", "SUPPORT"};
                String[] kds = {"K/D 5.4", "K/D 4.9", "K/D 4.3", "K/D 3.9"};
                for (int i = 0; i < 4; i++) {
                    sqRoleWinEts[i].setText(roles[i]);
                    sqKdKillEts[i].setText(kds[i]);
                }
            }
            refreshSquad();
        });
        sqThemeBtn.setOnClickListener(v -> {
            sqThemeIdx = (sqThemeIdx + 1) % EsportsRenderer.THEME_NAMES.length;
            sqThemeBtn.setText("🎨 " + EsportsRenderer.THEME_NAMES[sqThemeIdx]);
            refreshSquad();
        });
        modeRow.addView(sqModeToggleBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
        modeRow.addView(sqThemeBtn, slp);
        card.addView(modeRow, ForgeTheme.gap(this, 8));

        sqTitleEt = ForgeTheme.input(this, "Clan / Event Title", "TEAM ISRAIL ESPORTS");
        sqSubEt = ForgeTheme.input(this, "Subtitle / Device", "BGMI & FF MAX · VIVO Y36 60FPS");
        attachRefreshWatcher(sqTitleEt, this::refreshSquad);
        attachRefreshWatcher(sqSubEt, this::refreshSquad);
        card.addView(sqTitleEt, ForgeTheme.gap(this, 6));
        card.addView(sqSubEt, ForgeTheme.gap(this, 8));

        String[] pDef = {"ISRAIL OP", "SHADOW 77", "SNIPER X", "VIPER PRO"};
        String[] rDef = {"IGL · CAPTAIN", "RUSHER", "SNIPER", "SUPPORT"};
        String[] kDef = {"K/D 5.4", "K/D 4.9", "K/D 4.3", "K/D 3.9"};
        for (int i = 0; i < 4; i++) {
            LinearLayout r = new LinearLayout(this);
            sqNameEts[i] = ForgeTheme.input(this, "Player/Team #" + (i + 1), pDef[i]);
            sqRoleWinEts[i] = ForgeTheme.input(this, "Role / Wins", rDef[i]);
            sqKdKillEts[i] = ForgeTheme.input(this, "K/D / Kills", kDef[i]);
            attachRefreshWatcher(sqNameEts[i], this::refreshSquad);
            attachRefreshWatcher(sqRoleWinEts[i], this::refreshSquad);
            attachRefreshWatcher(sqKdKillEts[i], this::refreshSquad);
            r.addView(sqNameEts[i], new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
            LinearLayout.LayoutParams col2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            col2.leftMargin = ForgeTheme.dp(this, 5);
            r.addView(sqRoleWinEts[i], col2);
            r.addView(sqKdKillEts[i], col2);
            card.addView(r, ForgeTheme.gap(this, 6));
        }
        b.addView(card, ForgeTheme.gap(this, 10));
        b.addView(buildMonetagStrip("bracket", 78));
        return wrapScroll(b);
    }

    private void refreshSquad() {
        String[] names = new String[4];
        String[] rw = new String[4];
        String[] kk = new String[4];
        for (int i = 0; i < 4; i++) {
            names[i] = sqNameEts[i].getText().toString();
            rw[i] = sqRoleWinEts[i].getText().toString();
            kk[i] = sqKdKillEts[i].getText().toString();
        }
        Bitmap prev = squadBmp;
        squadBmp = EsportsRenderer.renderSquadCardBitmap(
                sqPointsMode,
                sqTitleEt.getText().toString(),
                sqSubEt.getText().toString(),
                sqThemeIdx,
                names, rw, kk, proNoWatermark
        );
        squadPreview.setImageBitmap(squadBmp);
        recycleSafely(prev);
    }

    // -------------------------------------------------------------------------
    // TAB 3: PRO EXPORT & LEVELPLAY HUB
    // -------------------------------------------------------------------------
    private ScrollView buildProTab() {
        LinearLayout b = new LinearLayout(this);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ForgeTheme.gradCard(this, 0xFF190C15, 0xFF0E1322, ForgeTheme.CRIMSON, 14f));
        int p = ForgeTheme.dp(this, 14);
        card.setPadding(p, p, p, p);

        card.addView(ForgeTheme.label(this, "⚡ SQUADFORGE PRO & LEVELPLAY HUB", 14f, ForgeTheme.TEXT_MAIN, true), ForgeTheme.gap(this, 8));
        lpStatusLbl = ForgeTheme.mono(this, levelPlay != null ? levelPlay.getStatus() : "Initializing...", 10.5f, ForgeTheme.GOLD);
        card.addView(lpStatusLbl, ForgeTheme.gap(this, 6));
        card.addView(ForgeTheme.mono(this, "Publisher ID: 711765 | AppKey: " + LevelPlayHub.APP_KEY, 10f, ForgeTheme.CYAN), ForgeTheme.gap(this, 10));

        watermarkStateLbl = ForgeTheme.mono(this, "Export Mode: Standard Branding (By Israil)", 10.5f, ForgeTheme.TEXT_MUTED);
        card.addView(watermarkStateLbl, ForgeTheme.gap(this, 10));

        TextView rewardBtn = ForgeTheme.chip(this, "🎬 WATCH REWARDED AD -> PRO EDITION HEADER", ForgeTheme.CRIMSON, ForgeTheme.GOLD, ForgeTheme.GOLD);
        rewardBtn.setOnClickListener(v -> {
            boolean opened = levelPlay != null && levelPlay.showRewarded(() -> {
                proNoWatermark = true;
                watermarkStateLbl.setText("Export Mode: ★ PRO TOURNAMENT EDITION UNLOCKED!");
                watermarkStateLbl.setTextColor(ForgeTheme.EMERALD);
                refreshBracket();
                refreshLogo();
                refreshSquad();
                Toast.makeText(this, "★ PRO TOURNAMENT EDITION UNLOCKED!", Toast.LENGTH_LONG).show();
            });
            if (!opened) {
                proNoWatermark = true;
                watermarkStateLbl.setText("Export Mode: ★ PRO TOURNAMENT EDITION UNLOCKED!");
                watermarkStateLbl.setTextColor(ForgeTheme.EMERALD);
                refreshBracket();
                refreshLogo();
                refreshSquad();
                openSponsorUrl(SponsorWebActivity.ALT_DIRECT_LINK);
            }
        });
        card.addView(rewardBtn, ForgeTheme.gap(this, 10));

        TextView appShareBtn = ForgeTheme.chip(this, "📲 SHARE SQUADFORGE APK WITH CLAN", 0x2200E5FF, ForgeTheme.CYAN, ForgeTheme.CYAN);
        appShareBtn.setOnClickListener(v -> {
            Intent s = new Intent(Intent.ACTION_SEND);
            s.setType("text/plain");
            s.putExtra(Intent.EXTRA_TEXT, "FF / BGMI Tournament Bracket, Guild Logo & Squad Card Maker try kar: https://squadforge-esports.vercel.app/");
            startActivity(Intent.createChooser(s, "Share SquadForge App"));
        });
        card.addView(appShareBtn, ForgeTheme.gap(this, 8));

        TextView webBtn = ForgeTheme.chip(this, "🌐 OPEN WEB STUDIO (SQUADFORGE-ESPORTS)", 0x2200E676, ForgeTheme.EMERALD, ForgeTheme.EMERALD);
        webBtn.setOnClickListener(v -> openSponsorUrl("https://squadforge-esports.vercel.app/"));
        card.addView(webBtn, ForgeTheme.gap(this, 8));

        TextView spBtn = ForgeTheme.chip(this, "⚡ FEATURED CLEAN SPONSOR PASS", ForgeTheme.BG_INPUT, ForgeTheme.GOLD, ForgeTheme.GOLD);
        spBtn.setOnClickListener(v -> openSponsorUrl(SponsorWebActivity.DEFAULT_DIRECT_LINK));
        card.addView(spBtn, ForgeTheme.gap(this, 10));

        card.addView(ForgeTheme.mono(this,
                "SquadForge Esports Studio v1.1.0 · Crafted by Israil\nUnity LevelPlay (2aaec07b5) + Clean Monetag · Zero 18+ Policy",
                9.5f, ForgeTheme.TEXT_MUTED));

        b.addView(card, ForgeTheme.gap(this, 10));
        b.addView(buildMonetagStrip("pro", 88));
        return wrapScroll(b);
    }

    private View buildMonetagStrip(final String slot, int heightDp) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(ForgeTheme.card(this, ForgeTheme.BG_CARD, ForgeTheme.BORDER, 1f, 12f));
        int p = ForgeTheme.dp(this, 4);
        box.setPadding(p, p, p, p);

        WebView wv = new WebView(this);
        wv.setBackgroundColor(0xFF07080F);
        SponsorWebActivity.configureSafeWebSettings(wv);
        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                String u = req != null && req.getUrl() != null ? req.getUrl().toString() : "";
                if (u.startsWith(SponsorWebActivity.HOSTED_ADS_URL)) return false;
                if (SponsorWebActivity.isSafeUrl(u)) openSponsorUrl(u);
                return true;
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url != null && url.startsWith(SponsorWebActivity.HOSTED_ADS_URL)) return false;
                if (SponsorWebActivity.isSafeUrl(url)) openSponsorUrl(url);
                return true;
            }
        });
        wv.loadUrl(SponsorWebActivity.HOSTED_ADS_URL + "?slot=" + slot);
        bannerWebViews.add(wv);

        box.addView(wv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ForgeTheme.dp(this, heightDp)));
        return box;
    }

    private void openSponsorUrl(String url) {
        Intent i = new Intent(this, SponsorWebActivity.class);
        if (url != null && !url.isEmpty()) i.putExtra(SponsorWebActivity.EXTRA_URL, url);
        startActivity(i);
    }

    // -------------------------------------------------------------------------
    // PNG SAVE + SHARE WITH CLEAN LEVELPLAY INTERSTITIAL TRIGGER
    // -------------------------------------------------------------------------
    private void exportBitmap(final String prefix, final Bitmap bmp, final boolean openShareSheet) {
        if (bmp == null || bmp.isRecycled()) return;
        Runnable job = () -> {
            try {
                File dir = new File(getCacheDir(), "exports");
                if (!dir.exists()) dir.mkdirs();
                String fname = "SquadForge_" + prefix + "_" + System.currentTimeMillis() + ".png";
                File out = new File(dir, fname);
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                }
                if (openShareSheet) {
                    Uri contentUri = PosterFileProvider.uriFor(out);
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("image/png");
                    share.putExtra(Intent.EXTRA_STREAM, contentUri);
                    share.putExtra(Intent.EXTRA_TEXT, "Created with SquadForge Esports Studio (By Israil)");
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(share, "Share Esports Poster"));
                } else {
                    saveToPictures(bmp, fname);
                }
            } catch (Throwable t) {
                Toast.makeText(this, "Export error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };

        long now = System.currentTimeMillis();
        if (levelPlay != null && (now - lastInterstitialMs) > INT_COOLDOWN_MS) {
            lastInterstitialMs = now;
            levelPlay.showInterstitialOrRun(job);
        } else {
            job.run();
        }
    }

    private void saveToPictures(Bitmap bmp, String fname) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fname);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
                cv.put("relative_path", Environment.DIRECTORY_PICTURES + "/SquadForge");
                Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                if (u != null) {
                    try (OutputStream os = getContentResolver().openOutputStream(u)) {
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
                    }
                    Toast.makeText(this, "✓ Saved to Pictures/SquadForge/" + fname, Toast.LENGTH_LONG).show();
                    return;
                }
            }
            File extDir = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "SquadForge");
            if (!extDir.exists()) extDir.mkdirs();
            File f = new File(extDir, fname);
            try (FileOutputStream fos = new FileOutputStream(f)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
            Toast.makeText(this, "✓ Saved HD PNG: " + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (Throwable e) {
            Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // -------------------------------------------------------------------------
    // BOTTOM NAV
    // -------------------------------------------------------------------------
    private View buildBottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(ForgeTheme.BG_NAV);
        nav.setPadding(0, 0, 0, ForgeTheme.dp(this, 4));

        String[] icons = {"🏆", "🛡", "👥", "⚡"};
        String[] titles = {"BRACKET", "LOGO", "SQUAD", "PRO / ADS"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout tab = new LinearLayout(this);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);

            View bar = new View(this);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ForgeTheme.dp(this, 2.5f));
            blp.bottomMargin = ForgeTheme.dp(this, 4);
            tab.addView(bar, blp);

            TextView ico = ForgeTheme.label(this, icons[i], 14f, ForgeTheme.TEXT_MUTED, false);
            ico.setGravity(Gravity.CENTER);
            TextView lbl = ForgeTheme.label(this, titles[i], 8.8f, ForgeTheme.TEXT_MUTED, true);
            lbl.setGravity(Gravity.CENTER);
            tab.addView(ico);
            tab.addView(lbl);

            tab.setOnClickListener(v -> selectTab(idx));
            navTabs[i] = tab;
            navBars[i] = bar;
            navIcons[i] = ico;
            navLabels[i] = lbl;
            nav.addView(tab, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return nav;
    }

    private void selectTab(int idx) {
        activeTab = idx;
        for (int i = 0; i < 4; i++) {
            boolean sel = (i == idx);
            if (pages[i] != null) pages[i].setVisibility(sel ? View.VISIBLE : View.GONE);
            if (navBars[i] != null) navBars[i].setBackgroundColor(sel ? ForgeTheme.CRIMSON : 0x2264748B);
            if (navIcons[i] != null) navIcons[i].setTextColor(sel ? ForgeTheme.CRIMSON : ForgeTheme.TEXT_MUTED);
            if (navLabels[i] != null) navLabels[i].setTextColor(sel ? ForgeTheme.TEXT_MAIN : ForgeTheme.TEXT_MUTED);
        }
    }
}
