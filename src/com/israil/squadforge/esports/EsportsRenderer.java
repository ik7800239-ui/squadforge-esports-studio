package com.israil.squadforge.esports;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;

/**
 * Pure Native Android Canvas HD Renderer for:
 * 1) 4-Team & 8-Team FF / BGMI Knockout Tournament Brackets + Custom Room ID Card (1440x960)
 * 2) Vector Neon Esports Guild Logo & Clan Emblems (1024x1024, 6 templates x 6 neon themes)
 * 3) 4-Player Squad Lineup Card & Auto-Ranked Tournament Points Table (1280x1520)
 */
public final class EsportsRenderer {

    public static final String[] GAME_MODES = {
            "FREE FIRE MAX · CS 4v4",
            "FREE FIRE MAX · BR FULL MAP",
            "BGMI · TDM WAREHOUSE",
            "BGMI · ERANGEL SQUAD",
    };

    public static final String[] LOGO_TEMPLATES = {
            "PHOENIX WINGS",
            "MECHA SKULL",
            "SAMURAI BLADE",
            "APEX CROWN",
            "CYBER VIPER",
            "REACTOR CORE",
    };

    public static final String[] THEME_NAMES = {
            "CRIMSON",
            "CYBER CYAN",
            "ESPORTS GOLD",
            "VENOM GREEN",
            "ROYAL VIOLET",
            "INFERNO ORANGE",
    };

    public static final int[][] PALETTES = {
            {0xFFFF1744, 0xFFFFD54F, 0xFF1A0710}, // Crimson + Gold
            {0xFF00E5FF, 0xFF38BDF8, 0xFF07131E}, // Cyber Cyan
            {0xFFFFD54F, 0xFFFF6D00, 0xFF1B1406}, // Esports Gold
            {0xFF00E676, 0xFF00E5FF, 0xFF061910}, // Venom Green
            {0xFFB388FF, 0xFFFF4081, 0xFF140A22}, // Royal Violet
            {0xFFFF5722, 0xFFFFC107, 0xFF1D0B05}, // Inferno Orange
    };

    private EsportsRenderer() {}

    private static Paint newPaint(int flags) {
        return new Paint(Paint.ANTI_ALIAS_FLAG | flags);
    }

    private static void drawArenaBg(Canvas c, int w, int h, int primary, int accent, int tintBg) {
        Paint bg = newPaint(0);
        bg.setShader(new LinearGradient(0, 0, w, h, 0xFF06070D, tintBg, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, bg);

        Paint orb = newPaint(0);
        orb.setShader(new RadialGradient(w * 0.5f, h * 0.38f, Math.max(w, h) * 0.65f,
                (primary & 0x00FFFFFF) | 0x30000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, orb);

        // Tactical diagonal speed slashes & grid lines
        Paint grid = newPaint(0);
        grid.setColor(0x16FFFFFF);
        grid.setStrokeWidth(1.5f);
        int step = Math.max(48, w / 16);
        for (int x = step; x < w; x += step) c.drawLine(x, 0, x, h, grid);
        for (int y = step; y < h; y += step) c.drawLine(0, y, w, y, grid);

        Paint border = newPaint(0);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(4f);
        border.setShader(new LinearGradient(0, 0, w, h, primary, accent, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(16, 16, w - 16, h - 16), 28f, 28f, border);
    }

    private static void drawFooterWatermark(Canvas c, int w, int h, int accent, boolean hideWatermark) {
        Paint p = newPaint(Paint.SUBPIXEL_TEXT_FLAG);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        p.setTextSize(22f);
        p.setColor(0xBB94A3B8);
        String msg = hideWatermark
                ? "PRO 4K ESPORTS EXPORT · VERIFIED TOURNAMENT EDITION"
                : "SQUADFORGE ESPORTS STUDIO · CRAFTED BY ISRAIL";
        c.drawText(msg, w * 0.5f, h - 32f, p);
        p.setColor(accent);
        c.drawRect(w * 0.25f, h - 62f, w * 0.75f, h - 59f, p);
    }

    private static String safeStr(String s, String fallback) {
        if (s == null) return fallback;
        String t = s.trim();
        return t.isEmpty() ? fallback : t;
    }

    // -------------------------------------------------------------------------
    // 1. FF / BGMI TOURNAMENT BRACKET + ROOM CARD (1440 x 960)
    // -------------------------------------------------------------------------
    public static Bitmap renderBracketBitmap(
            String title,
            int modeIdx,
            int themeIdx,
            String[] teams8,
            int winnerSeedIdx,
            String roomId,
            String roomPass,
            String prizePool,
            boolean hideWatermark
    ) {
        final int w = 1440;
        final int h = 960;
        int[] pal = PALETTES[Math.max(0, Math.min(PALETTES.length - 1, themeIdx))];
        int primary = pal[0];
        int accent = pal[1];

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        drawArenaBg(c, w, h, primary, accent, pal[2]);

        Paint txt = newPaint(Paint.SUBPIXEL_TEXT_FLAG);
        txt.setTypeface(Typeface.DEFAULT_BOLD);
        txt.setTextAlign(Paint.Align.LEFT);

        // Header Banner
        txt.setTextSize(26f);
        txt.setColor(accent);
        String mode = GAME_MODES[Math.max(0, Math.min(GAME_MODES.length - 1, modeIdx))];
        c.drawText(mode + " · KNOCKOUT BRACKET", 52f, 76f, txt);

        txt.setTextSize(54f);
        txt.setColor(0xFFFFFFFF);
        c.drawText(safeStr(title, "ISRAIL PRO ESPORTS CUP").toUpperCase(Locale.US), 52f, 134f, txt);

        // Prize & Custom Room Pill on Top Right
        Paint pillFill = newPaint(0);
        pillFill.setColor(0xDD111626);
        Paint pillStroke = newPaint(0);
        pillStroke.setStyle(Paint.Style.STROKE);
        pillStroke.setStrokeWidth(2.5f);
        pillStroke.setColor(primary);

        RectF roomBox = new RectF(920f, 44f, 1388f, 146f);
        c.drawRoundRect(roomBox, 18f, 18f, pillFill);
        c.drawRoundRect(roomBox, 18f, 18f, pillStroke);

        txt.setTextAlign(Paint.Align.RIGHT);
        txt.setTextSize(24f);
        txt.setColor(accent);
        c.drawText("PRIZE: " + safeStr(prizePool, "₹1,500 BOOYAH"), 1364f, 84f, txt);
        txt.setTextSize(22f);
        txt.setColor(0xFF00E5FF);
        String roomTxt = "ROOM: " + safeStr(roomId, "884210") + "  |  PASS: " + safeStr(roomPass, "777");
        c.drawText(roomTxt, 1364f, 124f, txt);

        // Prepare 8 team labels
        String[] t = new String[8];
        for (int i = 0; i < 8; i++) {
            String fallback = "SQUAD #" + (i + 1);
            t[i] = (teams8 != null && i < teams8.length) ? safeStr(teams8[i], fallback) : fallback;
        }
        int winIdx = ((winnerSeedIdx % 8) + 8) % 8;

        // Draw Left 4 QF -> Left Semi, Right 4 QF -> Right Semi -> Center Trophy Champion!
        float[][] leftSlots = {{60, 210}, {60, 350}, {60, 520}, {60, 660}};
        float[][] rightSlots = {{1100, 210}, {1100, 350}, {1100, 520}, {1100, 660}};

        Paint lineP = newPaint(0);
        lineP.setStyle(Paint.Style.STROKE);
        lineP.setStrokeWidth(4f);
        lineP.setColor((primary & 0x00FFFFFF) | 0xCC000000);

        for (int i = 0; i < 4; i++) {
            drawSeedBox(c, leftSlots[i][0], leftSlots[i][1], 280f, 86f, i + 1, t[i], i == winIdx, primary, accent);
            drawSeedBox(c, rightSlots[i][0], rightSlots[i][1], 280f, 86f, i + 5, t[i + 4], (i + 4) == winIdx, primary, accent);
        }

        // Semi winners
        String sfL1 = (winIdx == 0 || winIdx == 1) ? t[winIdx] : t[0];
        String sfL2 = (winIdx == 2 || winIdx == 3) ? t[winIdx] : t[2];
        String sfR1 = (winIdx == 4 || winIdx == 5) ? t[winIdx] : t[4];
        String sfR2 = (winIdx == 6 || winIdx == 7) ? t[winIdx] : t[6];
        String finalL = (winIdx < 4) ? t[winIdx] : sfL1;
        String finalR = (winIdx >= 4) ? t[winIdx] : sfR1;

        // Connector Lines Left
        c.drawLine(340, 253, 390, 253, lineP);
        c.drawLine(340, 393, 390, 393, lineP);
        c.drawLine(390, 253, 390, 393, lineP);
        c.drawLine(390, 323, 426, 323, lineP);

        c.drawLine(340, 563, 390, 563, lineP);
        c.drawLine(340, 703, 390, 703, lineP);
        c.drawLine(390, 563, 390, 703, lineP);
        c.drawLine(390, 633, 426, 633, lineP);

        // Connector Lines Right
        c.drawLine(1100, 253, 1050, 253, lineP);
        c.drawLine(1100, 393, 1050, 393, lineP);
        c.drawLine(1050, 253, 1050, 393, lineP);
        c.drawLine(1050, 323, 1014, 323, lineP);

        c.drawLine(1100, 563, 1050, 563, lineP);
        c.drawLine(1100, 703, 1050, 703, lineP);
        c.drawLine(1050, 563, 1050, 703, lineP);
        c.drawLine(1050, 633, 1014, 633, lineP);

        drawRoundBox(c, 426, 282, 220, 82, "SEMI L1", sfL1, accent, primary);
        drawRoundBox(c, 426, 592, 220, 82, "SEMI L2", sfL2, accent, primary);
        drawRoundBox(c, 794, 282, 220, 82, "SEMI R1", sfR1, accent, primary);
        drawRoundBox(c, 794, 592, 220, 82, "SEMI R2", sfR2, accent, primary);

        // Finalists lines -> Center Grand Final Crown Pod
        lineP.setColor(accent);
        c.drawLine(536, 364, 536, 478, lineP);
        c.drawLine(536, 592, 536, 478, lineP);
        c.drawLine(536, 478, 596, 478, lineP);

        c.drawLine(904, 364, 904, 478, lineP);
        c.drawLine(904, 592, 904, 478, lineP);
        c.drawLine(904, 478, 844, 478, lineP);

        // Grand Champion Box in Center
        RectF champ = new RectF(586f, 392f, 854f, 578f);
        Paint cBg = newPaint(0);
        cBg.setShader(new LinearGradient(champ.left, champ.top, champ.right, champ.bottom,
                (primary & 0x00FFFFFF) | 0x55000000, 0xEE101423, Shader.TileMode.CLAMP));
        Paint cStroke = newPaint(0);
        cStroke.setStyle(Paint.Style.STROKE);
        cStroke.setStrokeWidth(4.5f);
        cStroke.setColor(accent);
        c.drawRoundRect(champ, 24f, 24f, cBg);
        c.drawRoundRect(champ, 24f, 24f, cStroke);

        txt.setTextAlign(Paint.Align.CENTER);
        txt.setTextSize(22f);
        txt.setColor(accent);
        c.drawText("🏆 CHAMPION", 720f, 444f, txt);
        txt.setTextSize(32f);
        txt.setColor(0xFFFFFFFF);
        String chName = t[winIdx];
        if (chName.length() > 14) chName = chName.substring(0, 14);
        c.drawText(chName.toUpperCase(Locale.US), 720f, 496f, txt);
        txt.setTextSize(19f);
        txt.setColor(0xFF00E676);
        c.drawText(finalL + "  vs  " + finalR, 720f, 544f, txt);

        drawFooterWatermark(c, w, h, accent, hideWatermark);
        return bmp;
    }

    private static void drawSeedBox(Canvas c, float x, float y, float bw, float bh, int seed, String name, boolean isChamp, int primary, int accent) {
        RectF r = new RectF(x, y, x + bw, y + bh);
        Paint fill = newPaint(0);
        fill.setColor(isChamp ? 0xEE2B0E18 : 0xDD101626);
        Paint st = newPaint(0);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(isChamp ? 3.2f : 2f);
        st.setColor(isChamp ? accent : primary);
        c.drawRoundRect(r, 14f, 14f, fill);
        c.drawRoundRect(r, 14f, 14f, st);

        Paint p = newPaint(Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(22f);
        p.setColor(accent);
        c.drawText("#" + seed, x + 16f, y + 52f, p);

        p.setTextSize(24f);
        p.setColor(0xFFFFFFFF);
        String s = name.length() > 14 ? name.substring(0, 14) : name;
        c.drawText(s.toUpperCase(Locale.US), x + 64f, y + 52f, p);
    }

    private static void drawRoundBox(Canvas c, float x, float y, float bw, float bh, String sub, String name, int accent, int primary) {
        RectF r = new RectF(x, y, x + bw, y + bh);
        Paint fill = newPaint(0);
        fill.setColor(0xDD141B2D);
        Paint st = newPaint(0);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(2.2f);
        st.setColor((primary & 0x00FFFFFF) | 0x99000000);
        c.drawRoundRect(r, 12f, 12f, fill);
        c.drawRoundRect(r, 12f, 12f, st);

        Paint p = newPaint(Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(16f);
        p.setColor(accent);
        c.drawText(sub, x + bw * 0.5f, y + 28f, p);
        p.setTextSize(22f);
        p.setColor(0xFFFFFFFF);
        String s = name.length() > 13 ? name.substring(0, 13) : name;
        c.drawText(s.toUpperCase(Locale.US), x + bw * 0.5f, y + 60f, p);
    }

    // -------------------------------------------------------------------------
    // 2. NEON ESPORTS GUILD LOGO & CLAN AVATAR (1024 x 1024)
    // -------------------------------------------------------------------------
    public static Bitmap renderGuildLogoBitmap(
            String clanName,
            String clanTag,
            int templateIdx,
            int themeIdx,
            boolean hideWatermark
    ) {
        final int sz = 1024;
        int[] pal = PALETTES[Math.max(0, Math.min(PALETTES.length - 1, themeIdx))];
        int primary = pal[0];
        int accent = pal[1];

        Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        drawArenaBg(c, sz, sz, primary, accent, pal[2]);

        float cx = sz * 0.5f;
        float cy = sz * 0.44f;

        // Outer neon aura ring
        Paint ring = newPaint(0);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(14f);
        ring.setColor((primary & 0x00FFFFFF) | 0x44000000);
        c.drawCircle(cx, cy, 315f, ring);
        ring.setStrokeWidth(4f);
        ring.setColor(accent);
        c.drawCircle(cx, cy, 295f, ring);

        // Tactical Armored Shield Hexagon Base
        Path shield = new Path();
        shield.moveTo(cx, cy - 265f);
        shield.lineTo(cx + 230f, cy - 160f);
        shield.lineTo(cx + 195f, cy + 125f);
        shield.lineTo(cx, cy + 275f);
        shield.lineTo(cx - 195f, cy + 125f);
        shield.lineTo(cx - 230f, cy - 160f);
        shield.close();

        Paint shFill = newPaint(0);
        shFill.setShader(new LinearGradient(cx - 220, cy - 250, cx + 220, cy + 250, 0xFF1A1F33, 0xFF090B12, Shader.TileMode.CLAMP));
        c.drawPath(shield, shFill);

        Paint shStroke = newPaint(0);
        shStroke.setStyle(Paint.Style.STROKE);
        shStroke.setStrokeWidth(10f);
        shStroke.setShader(new LinearGradient(cx, cy - 265, cx, cy + 275, accent, primary, Shader.TileMode.CLAMP));
        c.drawPath(shield, shStroke);

        // Vector Mascot Geometry (6 distinct crisp emblems)
        int tpl = ((templateIdx % 6) + 6) % 6;
        Paint emp = newPaint(0);
        emp.setStyle(Paint.Style.FILL);
        emp.setShader(new LinearGradient(cx - 140, cy - 150, cx + 140, cy + 150, accent, primary, Shader.TileMode.CLAMP));

        Path m = new Path();
        if (tpl == 0) {
            // PHOENIX WINGS
            for (int dir : new int[]{-1, 1}) {
                m.moveTo(cx + dir * 24f, cy - 90f);
                m.lineTo(cx + dir * 180f, cy - 145f);
                m.lineTo(cx + dir * 120f, cy - 25f);
                m.lineTo(cx + dir * 165f, cy + 25f);
                m.lineTo(cx + dir * 75f, cy + 55f);
                m.lineTo(cx + dir * 95f, cy + 120f);
                m.lineTo(cx + dir * 18f, cy + 60f);
                m.close();
            }
            c.drawPath(m, emp);
            c.drawCircle(cx, cy - 45f, 34f, emp);
        } else if (tpl == 1) {
            // MECHA SKULL
            m.moveTo(cx - 110f, cy - 85f);
            m.lineTo(cx, cy - 155f);
            m.lineTo(cx + 110f, cy - 85f);
            m.lineTo(cx + 95f, cy + 55f);
            m.lineTo(cx + 55f, cy + 125f);
            m.lineTo(cx - 55f, cy + 125f);
            m.lineTo(cx - 95f, cy + 55f);
            m.close();
            c.drawPath(m, emp);
            Paint eye = newPaint(0);
            eye.setColor(0xFF07080F);
            c.drawPath(tri(cx - 70f, cy - 18f, cx - 22f, cy - 8f, cx - 55f, cy + 22f), eye);
            c.drawPath(tri(cx + 70f, cy - 18f, cx + 22f, cy - 8f, cx + 55f, cy + 22f), eye);
            c.drawRect(cx - 26f, cy + 72f, cx + 26f, cy + 92f, eye);
        } else if (tpl == 2) {
            // SAMURAI CROSS BLADES
            for (int dir : new int[]{-1, 1}) {
                m.moveTo(cx - dir * 135f, cy + 135f);
                m.lineTo(cx + dir * 115f, cy - 150f);
                m.lineTo(cx + dir * 150f, cy - 135f);
                m.lineTo(cx - dir * 95f, cy + 145f);
                m.close();
            }
            c.drawPath(m, emp);
            Paint helm = newPaint(0);
            helm.setColor(0xFF0D111C);
            helm.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy + 10f, 70f, helm);
            shStroke.setStrokeWidth(6f);
            c.drawCircle(cx, cy + 10f, 70f, shStroke);
        } else if (tpl == 3) {
            // APEX CROWN
            m.moveTo(cx - 145f, cy + 85f);
            m.lineTo(cx - 165f, cy - 95f);
            m.lineTo(cx - 65f, cy - 10f);
            m.lineTo(cx, cy - 145f);
            m.lineTo(cx + 65f, cy - 10f);
            m.lineTo(cx + 165f, cy - 95f);
            m.lineTo(cx + 145f, cy + 85f);
            m.close();
            c.drawPath(m, emp);
            c.drawRoundRect(new RectF(cx - 140f, cy + 100f, cx + 140f, cy + 136f), 12f, 12f, emp);
        } else if (tpl == 4) {
            // CYBER THUNDER BOLT VIPER
            m.moveTo(cx + 35f, cy - 165f);
            m.lineTo(cx - 95f, cy + 12f);
            m.lineTo(cx - 5f, cy + 12f);
            m.lineTo(cx - 45f, cy + 160f);
            m.lineTo(cx + 105f, cy - 25f);
            m.lineTo(cx + 12f, cy - 25f);
            m.close();
            c.drawPath(m, emp);
        } else {
            // REACTOR CORE
            for (int k = 0; k < 6; k++) {
                double ang = Math.toRadians(k * 60.0 - 15.0);
                double ang2 = Math.toRadians(k * 60.0 + 22.0);
                m.moveTo(cx + (float) Math.cos(ang) * 48f, cy + (float) Math.sin(ang) * 48f);
                m.lineTo(cx + (float) Math.cos(ang) * 168f, cy + (float) Math.sin(ang) * 168f);
                m.lineTo(cx + (float) Math.cos(ang2) * 155f, cy + (float) Math.sin(ang2) * 155f);
                m.lineTo(cx + (float) Math.cos(ang2) * 48f, cy + (float) Math.sin(ang2) * 48f);
                m.close();
            }
            c.drawPath(m, emp);
            c.drawCircle(cx, cy, 32f, emp);
        }

        // Ribbon Banner Across Bottom of Shield
        RectF ribbon = new RectF(150f, 675f, sz - 150f, 815f);
        Paint ribFill = newPaint(0);
        ribFill.setShader(new LinearGradient(ribbon.left, ribbon.top, ribbon.right, ribbon.bottom, 0xF5111524, 0xF5070910, Shader.TileMode.CLAMP));
        Paint ribStroke = newPaint(0);
        ribStroke.setStyle(Paint.Style.STROKE);
        ribStroke.setStrokeWidth(5f);
        ribStroke.setColor(accent);
        c.drawRoundRect(ribbon, 24f, 24f, ribFill);
        c.drawRoundRect(ribbon, 24f, 24f, ribStroke);

        Paint txt = newPaint(Paint.SUBPIXEL_TEXT_FLAG);
        txt.setTypeface(Typeface.DEFAULT_BOLD);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setColor(0xFFFFFFFF);
        String cName = safeStr(clanName, "TEAM CRIMSON").toUpperCase(Locale.US);
        txt.setTextSize(cName.length() > 11 ? 46f : 58f);
        c.drawText(cName, cx, 745f, txt);

        txt.setTextSize(26f);
        txt.setColor(accent);
        c.drawText(safeStr(clanTag, "PRO ESPORTS · EST 2026").toUpperCase(Locale.US), cx, 792f, txt);

        drawFooterWatermark(c, sz, sz, accent, hideWatermark);
        return bmp;
    }

    private static Path tri(float x1, float y1, float x2, float y2, float x3, float y3) {
        Path p = new Path();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        p.lineTo(x3, y3);
        p.close();
        return p;
    }

    // -------------------------------------------------------------------------
    // 3. SQUAD LINEUP & AUTO-RANKED POINTS TABLE CARD (1280 x 1480)
    // -------------------------------------------------------------------------
    public static Bitmap renderSquadCardBitmap(
            boolean pointsTableMode,
            String headerTitle,
            String subTag,
            int themeIdx,
            String[] names,
            String[] rolesOrWins,
            String[] kdOrKills,
            boolean hideWatermark
    ) {
        final int w = 1280;
        final int h = 1480;
        int[] pal = PALETTES[Math.max(0, Math.min(PALETTES.length - 1, themeIdx))];
        int primary = pal[0];
        int accent = pal[1];

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        drawArenaBg(c, w, h, primary, accent, pal[2]);

        Paint txt = newPaint(Paint.SUBPIXEL_TEXT_FLAG);
        txt.setTypeface(Typeface.DEFAULT_BOLD);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setTextSize(28f);
        txt.setColor(accent);
        c.drawText(pointsTableMode ? "OFFICIAL STANDINGS · POINTS TABLE" : "SQUAD LINEUP · READY FOR BATTLE", w * 0.5f, 92f, txt);

        txt.setTextSize(62f);
        txt.setColor(0xFFFFFFFF);
        c.drawText(safeStr(headerTitle, "TEAM ISRAIL").toUpperCase(Locale.US), w * 0.5f, 166f, txt);

        txt.setTextSize(25f);
        txt.setColor(0xFF00E5FF);
        c.drawText(safeStr(subTag, "FF MAX / BGMI · VIVO Y36 60FPS"), w * 0.5f, 212f, txt);

        if (pointsTableMode) {
            // Compute points = wins * 12 + kills and sort descending!
            Integer[] order = {0, 1, 2, 3};
            final int[] totalPts = new int[4];
            final int[] wArr = new int[4];
            final int[] kArr = new int[4];
            for (int i = 0; i < 4; i++) {
                wArr[i] = parseIntSafe(rolesOrWins != null && i < rolesOrWins.length ? rolesOrWins[i] : "1", 1);
                kArr[i] = parseIntSafe(kdOrKills != null && i < kdOrKills.length ? kdOrKills[i] : "10", 10);
                totalPts[i] = wArr[i] * 12 + kArr[i];
            }
            Arrays.sort(order, new Comparator<Integer>() {
                @Override
                public int compare(Integer a, Integer b) {
                    return Integer.compare(totalPts[b], totalPts[a]);
                }
            });

            // Header bar
            Paint hBar = newPaint(0);
            hBar.setColor((primary & 0x00FFFFFF) | 0x44000000);
            c.drawRoundRect(new RectF(70, 270, w - 70, 345), 14f, 14f, hBar);

            txt.setTextAlign(Paint.Align.LEFT);
            txt.setTextSize(24f);
            txt.setColor(accent);
            c.drawText("RANK", 105, 317, txt);
            c.drawText("SQUAD / CLAN", 260, 317, txt);
            txt.setTextAlign(Paint.Align.CENTER);
            c.drawText("BOOYAH", 760, 317, txt);
            c.drawText("KILLS", 930, 317, txt);
            c.drawText("TOTAL PTS", 1110, 317, txt);

            int[] rankColors = {0xFFFFD54F, 0xFFE2E8F0, 0xFFFF8A65, 0xFF94A3B8};
            for (int row = 0; row < 4; row++) {
                int idx = order[row];
                float top = 385f + row * 225f;
                RectF card = new RectF(70f, top, w - 70f, top + 190f);
                Paint bg = newPaint(0);
                bg.setColor(row == 0 ? 0xEE24101B : 0xDD111626);
                Paint st = newPaint(0);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(row == 0 ? 3.5f : 2f);
                st.setColor(row == 0 ? accent : primary);
                c.drawRoundRect(card, 20f, 20f, bg);
                c.drawRoundRect(card, 20f, 20f, st);

                txt.setTextAlign(Paint.Align.LEFT);
                txt.setTextSize(46f);
                txt.setColor(rankColors[row]);
                c.drawText("#" + (row + 1), 108f, top + 112f, txt);

                txt.setTextSize(38f);
                txt.setColor(0xFFFFFFFF);
                String tName = safeStr(names != null && idx < names.length ? names[idx] : "", "SQUAD " + (idx + 1));
                c.drawText(tName.toUpperCase(Locale.US), 260f, top + 110f, txt);

                txt.setTextAlign(Paint.Align.CENTER);
                txt.setTextSize(38f);
                txt.setColor(0xFF00E5FF);
                c.drawText(String.valueOf(wArr[idx]), 760f, top + 110f, txt);
                c.drawText(String.valueOf(kArr[idx]), 930f, top + 110f, txt);
                txt.setColor(accent);
                txt.setTextSize(48f);
                c.drawText(String.valueOf(totalPts[idx]), 1110f, top + 114f, txt);
            }
        } else {
            // 4-PLAYER SQUAD LINEUP CARDS
            String[] defRoles = {"IGL · CAPTAIN", "PRIMARY RUSHER", "AWM SNIPER", "FLANK SUPPORT"};
            for (int i = 0; i < 4; i++) {
                float top = 285f + i * 265f;
                RectF card = new RectF(76f, top, w - 76f, top + 225f);
                Paint bg = newPaint(0);
                bg.setShader(new LinearGradient(card.left, card.top, card.right, card.bottom,
                        0xEE141A2E, 0xEE0B0E18, Shader.TileMode.CLAMP));
                Paint st = newPaint(0);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(3f);
                st.setColor(i == 0 ? accent : primary);
                c.drawRoundRect(card, 22f, 22f, bg);
                c.drawRoundRect(card, 22f, 22f, st);

                // Player slot badge
                Paint badge = newPaint(0);
                badge.setColor(i == 0 ? accent : primary);
                c.drawRoundRect(new RectF(108f, top + 45f, 240f, top + 180f), 18f, 18f, badge);

                txt.setTextAlign(Paint.Align.CENTER);
                txt.setTextSize(48f);
                txt.setColor(0xFF07080F);
                c.drawText("P" + (i + 1), 174f, top + 130f, txt);

                txt.setTextAlign(Paint.Align.LEFT);
                txt.setTextSize(46f);
                txt.setColor(0xFFFFFFFF);
                String pName = safeStr(names != null && i < names.length ? names[i] : "", "PLAYER " + (i + 1));
                c.drawText(pName.toUpperCase(Locale.US), 282f, top + 96f, txt);

                txt.setTextSize(28f);
                txt.setColor(accent);
                String role = safeStr(rolesOrWins != null && i < rolesOrWins.length ? rolesOrWins[i] : "", defRoles[i]);
                c.drawText("ROLE: " + role.toUpperCase(Locale.US), 282f, top + 158f, txt);

                txt.setTextAlign(Paint.Align.RIGHT);
                txt.setTextSize(34f);
                txt.setColor(0xFF00E676);
                String kd = safeStr(kdOrKills != null && i < kdOrKills.length ? kdOrKills[i] : "", "K/D 4.8");
                c.drawText(kd.toUpperCase(Locale.US), w - 120f, top + 128f, txt);
            }
        }

        drawFooterWatermark(c, w, h, accent, hideWatermark);
        return bmp;
    }

    private static int parseIntSafe(String s, int def) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9-]", "").trim());
        } catch (Throwable t) {
            return def;
        }
    }
}
