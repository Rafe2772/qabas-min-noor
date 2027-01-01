package com.qabas.minnoor;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;

final class MainActivityShape {
    static GradientDrawable make(Context context, int fill, int stroke, int radius) {
        float density = context.getResources().getDisplayMetrics().density;
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setStroke((int) density, stroke);
        d.setCornerRadius(radius * density);
        return d;
    }
    private MainActivityShape() {}
}
