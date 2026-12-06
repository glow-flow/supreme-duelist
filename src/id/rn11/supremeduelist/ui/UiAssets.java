package id.rn11.supremeduelist.ui;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import id.rn11.supremeduelist.R;

/**
 * Loads anti-slop 2D Flash-vector PNG/JPG drawables once in RGB_565 for low RAM & 90fps.
 * Gracefully degrades to null if any asset is absent.
 */
public final class UiAssets {
    public volatile Bitmap bgSplash;
    public volatile Bitmap thumbZombie;
    public volatile Bitmap thumbDouble;
    public volatile Bitmap thumbSoccer;
    private volatile boolean loaded = false;

    public synchronized void load(Context ctx) {
        if (loaded || ctx == null) return;
        Resources res = ctx.getResources();
        if (res == null) return;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inPreferredConfig = Bitmap.Config.RGB_565;
        opts.inScaled = false;
        bgSplash = safeDecode(res, R.drawable.bg_splash, opts);
        thumbZombie = safeDecode(res, R.drawable.thumb_zombie, opts);
        thumbDouble = safeDecode(res, R.drawable.thumb_double, opts);
        thumbSoccer = safeDecode(res, R.drawable.thumb_soccer, opts);
        loaded = true;
    }

    public boolean isLoaded() { return loaded; }

    public synchronized void recycleSplash() {
        bgSplash = safeRecycle(bgSplash);
    }

    public synchronized void recycle() {
        bgSplash = safeRecycle(bgSplash);
        thumbZombie = safeRecycle(thumbZombie);
        thumbDouble = safeRecycle(thumbDouble);
        thumbSoccer = safeRecycle(thumbSoccer);
        loaded = false;
    }

    private static Bitmap safeDecode(Resources res, int id, BitmapFactory.Options opts) {
        try { return BitmapFactory.decodeResource(res, id, opts); }
        catch (Throwable ignored) { return null; }
    }

    private static Bitmap safeRecycle(Bitmap b) {
        if (b != null && !b.isRecycled()) {
            try { b.recycle(); } catch (Throwable ignored) {}
        }
        return null;
    }
}
