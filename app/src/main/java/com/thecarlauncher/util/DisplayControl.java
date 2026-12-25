package com.thecarlauncher.util;

import android.content.Context;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.view.View;

/**
 * Colour profiles; the brightness is in {@link ScreenDim}.
 * Colour profiles (saturation, contrast, warmth) colour the launcher's picture; changing the
 * colours of other apps needs system rights an ordinary app does not have.
 */
public final class DisplayControl {
    public static final String P_SAT = "disp_saturation", P_CONTRAST = "disp_contrast", P_WARMTH = "disp_warmth",
            P_PROFILE = "disp_profile";

    /** name sr, name en, saturation %, contrast %, warmth (-5..5). */
    public static final Object[][] PROFILES = {
            {"Standardno", "Standard", 100, 100, 0},
            {"Živo", "Vivid", 135, 108, 0},
            {"Meko", "Soft", 80, 94, 1},
            {"Toplo", "Warm", 100, 100, 3},
            {"Hladno", "Cool", 100, 100, -3},
            {"Noć", "Night", 70, 90, 4},
    };

    private DisplayControl() {}

    public static int saturation(Context c) { return Prefs.integer(c, P_SAT, 100); }

    public static int contrast(Context c) { return Prefs.integer(c, P_CONTRAST, 100); }

    public static int warmth(Context c) { return Prefs.integer(c, P_WARMTH, 0); }

    /** Index into PROFILES, or -1 for own values. */
    public static int profile(Context c) {
        for (int i = 0; i < PROFILES.length; i++) {
            if ((Integer) PROFILES[i][2] == saturation(c) && (Integer) PROFILES[i][3] == contrast(c)
                    && (Integer) PROFILES[i][4] == warmth(c)) return i;
        }
        return -1;
    }

    public static void setProfile(Context c, int i) {
        Prefs.put(c, P_SAT, (Integer) PROFILES[i][2]);
        Prefs.put(c, P_CONTRAST, (Integer) PROFILES[i][3]);
        Prefs.put(c, P_WARMTH, (Integer) PROFILES[i][4]);
    }

    public static void set(Context c, int sat, int contrast, int warmth) {
        Prefs.put(c, P_SAT, Math.max(0, Math.min(200, sat)));
        Prefs.put(c, P_CONTRAST, Math.max(60, Math.min(150, contrast)));
        Prefs.put(c, P_WARMTH, Math.max(-5, Math.min(5, warmth)));
    }

    /** Colours the launcher's whole picture with the chosen profile (nothing when neutral). */
    public static void applyColors(View root) {
        Context c = root.getContext();
        int sat = saturation(c), con = contrast(c), warm = warmth(c);
        if (sat == 100 && con == 100 && warm == 0) {
            root.setLayerType(View.LAYER_TYPE_NONE, null);
            return;
        }
        ColorMatrix m = new ColorMatrix();
        m.setSaturation(sat / 100f);
        float k = con / 100f, t = 128f * (1 - k);
        m.postConcat(new ColorMatrix(new float[]{
                k, 0, 0, 0, t,
                0, k, 0, 0, t,
                0, 0, k, 0, t,
                0, 0, 0, 1, 0}));
        float w = warm * 0.03f;
        m.postConcat(new ColorMatrix(new float[]{
                1 + w, 0, 0, 0, 0,
                0, 1 + w * 0.3f, 0, 0, 0,
                0, 0, 1 - w * 1.2f, 0, 0,
                0, 0, 0, 1, 0}));
        Paint p = new Paint();
        p.setColorFilter(new ColorMatrixColorFilter(m));
        root.setLayerType(View.LAYER_TYPE_HARDWARE, p);
    }
}
