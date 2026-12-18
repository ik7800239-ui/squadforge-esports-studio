package com.israil.squadforge.esports;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Esports UI tokens & clean programmatic View helpers for SquadForge (By Israil).
 */
public final class ForgeTheme {

    public static final int BG_VOID = 0xFF07080F;
    public static final int BG_CARD = 0xFF101320;
    public static final int BG_INPUT = 0xFF161B2E;
    public static final int BG_NAV = 0xFF0B0E18;

    public static final int CRIMSON = 0xFFFF1744;
    public static final int CRIMSON_DARK = 0xFF7A0920;
    public static final int CYAN = 0xFF00E5FF;
    public static final int GOLD = 0xFFFFD54F;
    public static final int EMERALD = 0xFF00E676;
    public static final int VIOLET = 0xFFB388FF;

    public static final int TEXT_MAIN = 0xFFF4F7FF;
    public static final int TEXT_MUTED = 0xFF94A3B8;
    public static final int BORDER = 0x443B4B6B;

    private ForgeTheme() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable card(Context c, int fill, int stroke, float strokeDp, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setStroke(Math.max(1, dp(c, strokeDp)), stroke);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable gradCard(Context c, int topColor, int botColor, int stroke, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{topColor, botColor});
        d.setStroke(dp(c, 1.4f), stroke);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static TextView label(Context c, String txt, float sp, int color, boolean bold) {
        TextView tv = new TextView(c);
        tv.setText(txt);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        return tv;
    }

    public static TextView mono(Context c, String txt, float sp, int color) {
        TextView tv = new TextView(c);
        tv.setText(txt);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.MONOSPACE);
        return tv;
    }

    public static TextView chip(Context c, String txt, int bg, int border, int fg) {
        TextView tv = label(c, txt, 11f, fg, true);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(card(c, bg, border, 1.2f, 10f));
        int h = dp(c, 11);
        int v = dp(c, 8);
        tv.setPadding(h, v, h, v);
        return tv;
    }

    public static EditText input(Context c, String hint, String initial) {
        EditText et = new EditText(c);
        et.setHint(hint);
        et.setHintTextColor(0xFF64748B);
        et.setText(initial);
        et.setTextColor(TEXT_MAIN);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        et.setSingleLine(true);
        et.setBackground(card(c, BG_INPUT, BORDER, 1.1f, 9f));
        int h = dp(c, 10);
        int v = dp(c, 7);
        et.setPadding(h, v, h, v);
        return et;
    }

    public static LinearLayout.LayoutParams gap(Context c, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, bottomDp);
        return lp;
    }
}
