package id.rn11.supremeduelist.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

/**
 * High-craft, zero-allocation 2D Flash-vector UI drawing primitives & custom icons.
 * Every icon uses bold #080E18 cartoon ink outlines + flat cel fills (zero AI slop).
 */
public final class UiPrimitives {

    public interface BtnSink {
        void add(int id, float l, float t, float r, float b);
    }

    private static final Typeface TF_BOLD = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);

    private UiPrimitives() {}

    public static void drawSteelBackground(Canvas c, Paint p, int w, int h, boolean settingsBlue) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(settingsBlue ? UiTheme.SETTINGS_BLUE : UiTheme.BG_STEEL_MAIN);
        c.drawRect(0f, 0f, w, h, p);

        // Subtle top-center studio spotlight glow (flat cartoon depth, zero allocation)
        p.setColor(0x16FFFFFF);
        c.drawOval(w * 0.10f, -h * 0.25f, w * 0.90f, h * 0.65f, p);
        p.setColor(0x102CE3FF);
        c.drawOval(w * 0.22f, -h * 0.12f, w * 0.78f, h * 0.48f, p);

        if (!settingsBlue) {
            c.save();
            c.rotate(-14f, w * 0.5f, h * 0.5f);
            p.setColor(0x0BFFFFFF);
            c.drawRect(w * 0.12f, -h * 0.4f, w * 0.23f, h * 1.4f, p);
            c.drawRect(w * 0.68f, -h * 0.4f, w * 0.76f, h * 1.4f, p);
            c.restore();
        }

        // Subtle darker bottom ground band + horizon edge
        p.setColor(0x18041022);
        c.drawRect(0f, h * 0.84f, w, h, p);
        p.setColor(0x20FFFFFF);
        c.drawRect(0f, h * 0.84f, w, h * 0.84f + 2f, p);
    }

    public static void drawBevelButton(Canvas c, Paint p, RectF tmp,
                                       float l, float t, float r, float b,
                                       String label, int topCol, int hiCol, int darkCol,
                                       int textCol, float textSize, float pressScale) {
        float cx = (l + r) * 0.5f;
        float cy = (t + b) * 0.5f;
        float h = b - t;
        float rad = Math.min(14f, h * 0.18f);
        float baseDepth = Math.max(5f, h * 0.085f);
        boolean pressed = (pressScale < 0.999f);
        float effDepth = pressed ? baseDepth * 0.48f : baseDepth;
        float pressDy = pressed ? baseDepth * 0.48f : 0f;
        float shOff = pressed ? 2f : 4f;

        c.save();
        if (pressed) {
            c.scale(pressScale, pressScale, cx, cy);
        }

        // Outer drop shadow
        p.setStyle(Paint.Style.FILL);
        p.setColor(UiTheme.SHADOW_SOFT);
        tmp.set(l + 1f, t + effDepth + shOff, r + 1f, b + shOff);
        c.drawRoundRect(tmp, rad, rad, p);

        // 3D Bottom lip
        p.setColor(darkCol);
        tmp.set(l, t + effDepth + pressDy, r, b);
        c.drawRoundRect(tmp, rad, rad, p);

        // Main top face
        float faceT = t + pressDy;
        float faceB = b - effDepth;
        p.setColor(topCol);
        tmp.set(l, faceT, r, faceB);
        c.drawRoundRect(tmp, rad, rad, p);

        // Top glossy cel-highlight strip + glass rim
        p.setColor(hiCol);
        p.setAlpha(105);
        tmp.set(l + 4f, faceT + 3f, r - 4f, faceT + (faceB - faceT) * 0.36f);
        if (tmp.bottom > tmp.top) {
            c.drawRoundRect(tmp, rad * 0.65f, rad * 0.65f, p);
        }
        p.setAlpha(255);
        p.setColor(UiTheme.GLASS_RIM);
        tmp.set(l + 6f, faceT + 2f, r - 6f, faceT + 4.5f);
        if (tmp.right > tmp.left) c.drawRoundRect(tmp, 2f, 2f, p);

        if (pressed) {
            p.setColor(UiTheme.PRESS_FLASH);
            tmp.set(l + 2f, faceT + 2f, r - 2f, faceB - 2f);
            c.drawRoundRect(tmp, rad * 0.8f, rad * 0.8f, p);
        }

        // Crisp dark cartoon outline
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2.4f, h * 0.032f));
        p.setColor(UiTheme.BORDER_NAVY);
        tmp.set(l, faceT, r, b);
        c.drawRoundRect(tmp, rad, rad, p);

        // Label near bottom of button face (leaves upper room for protruding icons)
        if (label != null && label.length() > 0) {
            p.setStyle(Paint.Style.FILL);
            p.setTypeface(TF_BOLD);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(textSize);
            float maxW = (r - l) * 0.88f;
            float tw = p.measureText(label);
            if (tw > maxW && tw > 1f) {
                p.setTextSize(textSize * (maxW / tw));
            }
            float ty = faceB - (faceB - faceT) * 0.22f;
            float ts = p.getTextSize();
            p.setColor(UiTheme.SHADOW_DEEP);
            c.drawText(label, cx, ty + 2f, p);
            drawOutlinedText(c, p, label, cx, ty, ts,
                textCol, UiTheme.INK_DARK, Math.max(2.8f, ts * 0.16f), Paint.Align.CENTER);
        }

        c.restore();
    }

    public static void drawCenteredBevelButton(Canvas c, Paint p, RectF tmp,
                                               float l, float t, float r, float b,
                                               String label, int topCol, int hiCol, int darkCol,
                                               int textCol, float textSize, float pressScale) {
        drawBevelButton(c, p, tmp, l, t, r, b, null, topCol, hiCol, darkCol, textCol, textSize, pressScale);
        if (label != null && label.length() > 0) {
            float cx = (l + r) * 0.5f;
            float depth = Math.max(5f, (b - t) * 0.085f);
            float cy = (t + (b - depth)) * 0.5f;
            c.save();
            if (pressScale < 0.999f) c.scale(pressScale, pressScale, cx, (t + b) * 0.5f);
            p.setTypeface(TF_BOLD);
            p.setTextSize(textSize);
            float maxW = (r - l) * 0.86f;
            float tw = p.measureText(label);
            if (tw > maxW && tw > 1f) p.setTextSize(textSize * (maxW / tw));
            float baseline = cy - (p.ascent() + p.descent()) * 0.5f;
            drawOutlinedText(c, p, label, cx, baseline, p.getTextSize(),
                textCol, UiTheme.INK_DARK, Math.max(2.5f, p.getTextSize() * 0.14f), Paint.Align.CENTER);
            c.restore();
        }
    }

    public static void drawOutlinedText(Canvas c, Paint p, String text, float x, float y,
                                        float size, int fillCol, int strokeCol,
                                        float strokeW, Paint.Align align) {
        p.setTypeface(TF_BOLD);
        p.setTextAlign(align);
        p.setTextSize(size);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(strokeW);
        p.setColor(strokeCol);
        c.drawText(text, x, y, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(fillCol);
        c.drawText(text, x, y, p);
    }

    // =========================================================================
    // CUSTOM 2D CARTOON VECTOR ICONS (Matching Supreme Duelist Screenshots!)
    // =========================================================================

    private static void drawSingleCartoonSword(Canvas c, Paint p, Path path, float len, float inkW) {
        float bw = len * 0.14f;
        // Blade
        path.reset();
        path.moveTo(0f, -len * 0.56f);
        path.lineTo(bw, -len * 0.34f);
        path.lineTo(bw * 0.85f, len * 0.18f);
        path.lineTo(-bw * 0.85f, len * 0.18f);
        path.lineTo(-bw, -len * 0.34f);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFE2ECF5);
        c.drawPath(path, p);

        // Right half cel shade
        path.reset();
        path.moveTo(0f, -len * 0.56f);
        path.lineTo(bw, -len * 0.34f);
        path.lineTo(bw * 0.85f, len * 0.18f);
        path.lineTo(0f, len * 0.18f);
        path.close();
        p.setColor(0xFFB0C4D8);
        c.drawPath(path, p);

        // Blade outline
        path.reset();
        path.moveTo(0f, -len * 0.56f);
        path.lineTo(bw, -len * 0.34f);
        path.lineTo(bw * 0.85f, len * 0.18f);
        path.lineTo(-bw * 0.85f, len * 0.18f);
        path.lineTo(-bw, -len * 0.34f);
        path.close();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(inkW);
        p.setColor(UiTheme.INK_DARK);
        c.drawPath(path, p);

        // Grip
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF475569);
        c.drawRect(-bw * 0.45f, len * 0.22f, bw * 0.45f, len * 0.48f, p);
        p.setStyle(Paint.Style.STROKE);
        c.drawRect(-bw * 0.45f, len * 0.22f, bw * 0.45f, len * 0.48f, p);

        // Gold crossguard
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFCA28);
        c.drawRoundRect(-bw * 2.0f, len * 0.14f, bw * 2.0f, len * 0.28f, 3f, 3f, p);
        p.setStyle(Paint.Style.STROKE);
        c.drawRoundRect(-bw * 2.0f, len * 0.14f, bw * 2.0f, len * 0.28f, 3f, 3f, p);

        // Pommel
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFCA28);
        c.drawCircle(0f, len * 0.50f, bw * 0.72f, p);
        p.setStyle(Paint.Style.STROKE);
        c.drawCircle(0f, len * 0.50f, bw * 0.72f, p);
    }

    /** 1P=1 sword, 2P=crossed swords, 3P=3-sword fan, 4P=4 parallel swords (Screenshot #2) */
    public static void drawSwordStackIcon(Canvas c, Paint p, Path path, float cx, float cy, float sz, int count) {
        float inkW = Math.max(2.2f, sz * 0.048f);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        if (count <= 1) {
            c.save();
            c.translate(cx, cy);
            drawSingleCartoonSword(c, p, path, sz, inkW);
            c.restore();
        } else if (count == 2) {
            c.save(); c.translate(cx, cy); c.rotate(-36f);
            drawSingleCartoonSword(c, p, path, sz * 0.96f, inkW);
            c.restore();
            c.save(); c.translate(cx, cy); c.rotate(36f);
            drawSingleCartoonSword(c, p, path, sz * 0.96f, inkW);
            c.restore();
        } else if (count == 3) {
            c.save(); c.translate(cx - sz * 0.16f, cy + sz * 0.04f); c.rotate(-34f);
            drawSingleCartoonSword(c, p, path, sz * 0.88f, inkW);
            c.restore();
            c.save(); c.translate(cx + sz * 0.16f, cy + sz * 0.04f); c.rotate(34f);
            drawSingleCartoonSword(c, p, path, sz * 0.88f, inkW);
            c.restore();
            c.save(); c.translate(cx, cy - sz * 0.04f);
            drawSingleCartoonSword(c, p, path, sz * 0.94f, inkW);
            c.restore();
        } else {
            float sp = sz * 0.27f;
            for (int i = 0; i < 4; i++) {
                float sx = cx + (i - 1.5f) * sp;
                c.save();
                c.translate(sx, cy);
                drawSingleCartoonSword(c, p, path, sz * 0.86f, inkW * 0.9f);
                c.restore();
            }
        }
    }

    public static void drawCrownIcon(Canvas c, Paint p, Path path, float cx, float cy, float sz) {
        float w = sz * 0.56f;
        float h = sz * 0.40f;
        float inkW = Math.max(2.2f, sz * 0.055f);

        path.reset();
        path.moveTo(cx - w, cy + h * 0.7f);
        path.lineTo(cx - w * 1.15f, cy - h * 0.55f);
        path.lineTo(cx - w * 0.42f, cy + h * 0.02f);
        path.lineTo(cx, cy - h * 0.95f);
        path.lineTo(cx + w * 0.42f, cy + h * 0.02f);
        path.lineTo(cx + w * 1.15f, cy - h * 0.55f);
        path.lineTo(cx + w, cy + h * 0.7f);
        path.close();

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFD43B);
        c.drawPath(path, p);

        // Lower golden band
        p.setColor(0xFFE69D00);
        c.drawRect(cx - w * 0.95f, cy + h * 0.36f, cx + w * 0.95f, cy + h * 0.7f, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(inkW);
        p.setColor(UiTheme.INK_DARK);
        c.drawPath(path, p);

        // Crown jewels
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFE53935);
        c.drawCircle(cx, cy + h * 0.16f, sz * 0.07f, p);
        p.setColor(0xFF29B6F6);
        c.drawCircle(cx - w * 0.55f, cy + h * 0.22f, sz * 0.055f, p);
        c.drawCircle(cx + w * 0.55f, cy + h * 0.22f, sz * 0.055f, p);
    }

    public static void drawSkullIcon(Canvas c, Paint p, Path path, float cx, float cy, float sz) {
        float r = sz * 0.40f;
        float inkW = Math.max(2.2f, sz * 0.06f);
        // Cranium
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFF5E6C8);
        c.drawCircle(cx, cy - r * 0.12f, r, p);
        // Jaw
        c.drawRoundRect(cx - r * 0.58f, cy + r * 0.30f, cx + r * 0.58f, cy + r * 1.02f, r * 0.2f, r * 0.2f, p);
        // Outline
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(inkW);
        p.setColor(UiTheme.INK_DARK);
        c.drawCircle(cx, cy - r * 0.12f, r, p);
        c.drawRoundRect(cx - r * 0.58f, cy + r * 0.30f, cx + r * 0.58f, cy + r * 1.02f, r * 0.2f, r * 0.2f, p);
        // Refill seamless join
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFF5E6C8);
        c.drawCircle(cx, cy - r * 0.12f, r - inkW * 0.5f, p);
        c.drawRect(cx - r * 0.50f, cy + r * 0.15f, cx + r * 0.50f, cy + r * 0.92f, p);
        // Eye sockets & nose
        p.setColor(UiTheme.INK_DARK);
        c.drawCircle(cx - r * 0.36f, cy - r * 0.06f, r * 0.24f, p);
        c.drawCircle(cx + r * 0.36f, cy - r * 0.06f, r * 0.24f, p);
        path.reset();
        path.moveTo(cx, cy + r * 0.16f);
        path.lineTo(cx - r * 0.14f, cy + r * 0.42f);
        path.lineTo(cx + r * 0.14f, cy + r * 0.42f);
        path.close();
        c.drawPath(path, p);
        // Teeth lines
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.8f, inkW * 0.75f));
        c.drawLine(cx - r * 0.22f, cy + r * 0.65f, cx - r * 0.22f, cy + r * 0.98f, p);
        c.drawLine(cx + r * 0.22f, cy + r * 0.65f, cx + r * 0.22f, cy + r * 0.98f, p);
    }

    public static void drawBossHelmetIcon(Canvas c, Paint p, Path path, float cx, float cy, float sz) {
        float r = sz * 0.38f;
        float inkW = Math.max(2.2f, sz * 0.06f);
        // Curved horns
        path.reset();
        path.moveTo(cx - r * 0.65f, cy - r * 0.35f);
        path.quadTo(cx - r * 1.45f, cy - r * 0.65f, cx - r * 1.10f, cy - r * 1.35f);
        path.quadTo(cx - r * 0.78f, cy - r * 0.80f, cx - r * 0.35f, cy - r * 0.70f);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFE2E8F0);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(inkW);
        p.setColor(UiTheme.INK_DARK);
        c.drawPath(path, p);

        path.reset();
        path.moveTo(cx + r * 0.65f, cy - r * 0.35f);
        path.quadTo(cx + r * 1.45f, cy - r * 0.65f, cx + r * 1.10f, cy - r * 1.35f);
        path.quadTo(cx + r * 0.78f, cy - r * 0.80f, cx + r * 0.35f, cy - r * 0.70f);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFE2E8F0);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        c.drawPath(path, p);

        // Helmet dome
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF94A3B8);
        c.drawRoundRect(cx - r * 0.88f, cy - r * 0.82f, cx + r * 0.88f, cy + r * 0.92f, r * 0.55f, r * 0.55f, p);
        p.setStyle(Paint.Style.STROKE);
        c.drawRoundRect(cx - r * 0.88f, cy - r * 0.82f, cx + r * 0.88f, cy + r * 0.92f, r * 0.55f, r * 0.55f, p);

        // Dark visor T-slit + glowing red boss eyes
        p.setStyle(Paint.Style.FILL);
        p.setColor(UiTheme.INK_DARK);
        c.drawRect(cx - r * 0.62f, cy - r * 0.14f, cx + r * 0.62f, cy + r * 0.16f, p);
        c.drawRect(cx - r * 0.16f, cy - r * 0.14f, cx + r * 0.16f, cy + r * 0.76f, p);
        p.setColor(0xFFFF3B5C);
        c.drawCircle(cx - r * 0.34f, cy + r * 0.01f, r * 0.12f, p);
        c.drawCircle(cx + r * 0.34f, cy + r * 0.01f, r * 0.12f, p);
    }

    public static void drawBoxingGlovesIcon(Canvas c, Paint p, Path path, float cx, float cy, float sz) {
        float r = sz * 0.32f;
        float inkW = Math.max(2.2f, sz * 0.06f);
        // Left Red Glove
        c.save();
        c.translate(cx - r * 0.68f, cy);
        c.rotate(-22f);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFE53935);
        c.drawRoundRect(-r * 0.95f, -r * 0.95f, r * 0.95f, r * 0.75f, r * 0.55f, r * 0.55f, p);
        p.setColor(0xFFFFFFFF);
        c.drawRect(-r * 0.62f, r * 0.55f, r * 0.62f, r * 1.05f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(inkW); p.setColor(UiTheme.INK_DARK);
        c.drawRoundRect(-r * 0.95f, -r * 0.95f, r * 0.95f, r * 0.75f, r * 0.55f, r * 0.55f, p);
        c.drawRect(-r * 0.62f, r * 0.55f, r * 0.62f, r * 1.05f, p);
        c.restore();

        // Right Cyan-Blue Glove
        c.save();
        c.translate(cx + r * 0.68f, cy);
        c.rotate(22f);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF00B8FF);
        c.drawRoundRect(-r * 0.95f, -r * 0.95f, r * 0.95f, r * 0.75f, r * 0.55f, r * 0.55f, p);
        p.setColor(0xFFFFFFFF);
        c.drawRect(-r * 0.62f, r * 0.55f, r * 0.62f, r * 1.05f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(inkW); p.setColor(UiTheme.INK_DARK);
        c.drawRoundRect(-r * 0.95f, -r * 0.95f, r * 0.95f, r * 0.75f, r * 0.55f, r * 0.55f, p);
        c.drawRect(-r * 0.62f, r * 0.55f, r * 0.62f, r * 1.05f, p);
        c.restore();
    }

    public static void drawSoccerBallIcon(Canvas c, Paint p, Path path, float cx, float cy, float sz) {
        float r = sz * 0.42f;
        float inkW = Math.max(2.2f, sz * 0.06f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(cx, cy, r, p);
        // Center pentagon
        p.setColor(0xFF1E293B);
        path.reset();
        for (int i = 0; i < 5; i++) {
            float a = (float) (-Math.PI * 0.5 + i * 2.0 * Math.PI / 5.0);
            float px = cx + (float) Math.cos(a) * r * 0.40f;
            float py = cy + (float) Math.sin(a) * r * 0.40f;
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close();
        c.drawPath(path, p);
        // Outer seam lines & rim patches
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.8f, inkW * 0.7f));
        p.setColor(0xFF1E293B);
        for (int i = 0; i < 5; i++) {
            float a = (float) (-Math.PI * 0.5 + i * 2.0 * Math.PI / 5.0);
            c.drawLine(cx + (float) Math.cos(a) * r * 0.36f, cy + (float) Math.sin(a) * r * 0.36f,
                       cx + (float) Math.cos(a) * r * 0.96f, cy + (float) Math.sin(a) * r * 0.96f, p);
        }
        p.setStrokeWidth(inkW);
        p.setColor(UiTheme.INK_DARK);
        c.drawCircle(cx, cy, r, p);
    }

    public static void drawHomeIcon(Canvas c, Paint p, Path path, float cx, float cy, float sz) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        path.reset();
        path.moveTo(cx, cy - sz * 0.65f);
        path.lineTo(cx - sz * 0.74f, cy + sz * 0.04f);
        path.lineTo(cx - sz * 0.46f, cy + sz * 0.04f);
        path.lineTo(cx - sz * 0.46f, cy + sz * 0.65f);
        path.lineTo(cx + sz * 0.46f, cy + sz * 0.65f);
        path.lineTo(cx + sz * 0.46f, cy + sz * 0.04f);
        path.lineTo(cx + sz * 0.74f, cy + sz * 0.04f);
        path.close();
        c.drawPath(path, p);
        p.setColor(UiTheme.HEADER_NAVY_DK);
        c.drawRect(cx - sz * 0.16f, cy + sz * 0.22f, cx + sz * 0.16f, cy + sz * 0.65f, p);
    }

    public static void drawCornerIconButton(Canvas c, Paint p, RectF tmp,
            float l, float t, float r, float b, int fillCol, int borderCol, float pressScale) {
        float cx = (l + r) * 0.5f, cy = (t + b) * 0.5f, h = b - t, rad = h * 0.22f;
        c.save();
        if (pressScale < 0.999f) c.scale(pressScale, pressScale, cx, cy);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55000000); tmp.set(l, t + 4f, r, b + 4f); c.drawRoundRect(tmp, rad, rad, p);
        p.setColor(fillCol); tmp.set(l, t, r, b); c.drawRoundRect(tmp, rad, rad, p);
        p.setColor(0x28FFFFFF); tmp.set(l + 4f, t + 3f, r - 4f, t + h * 0.42f);
        if (tmp.bottom > tmp.top) c.drawRoundRect(tmp, rad * 0.6f, rad * 0.6f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(3f, h * 0.042f)); p.setColor(borderCol);
        tmp.set(l, t, r, b); c.drawRoundRect(tmp, rad, rad, p);
        c.restore();
    }

    public static void drawPausePlayIcon(Canvas c, Paint p, Path path, RectF tmp,
            float cx, float cy, float sz, boolean showPlay) {
        float inkW = Math.max(2f, sz * 0.07f);
        p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND);
        if (!showPlay) {
            float bw = sz * 0.22f, bh = sz * 0.66f, gap = sz * 0.14f, rad = bw * 0.35f;
            float l1 = cx - gap * 0.5f - bw, r1 = cx - gap * 0.5f;
            float l2 = cx + gap * 0.5f, r2 = cx + gap * 0.5f + bw;
            float top = cy - bh * 0.5f, bot = cy + bh * 0.5f;
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
            tmp.set(l1, top, r1, bot); c.drawRoundRect(tmp, rad, rad, p);
            tmp.set(l2, top, r2, bot); c.drawRoundRect(tmp, rad, rad, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(inkW); p.setColor(UiTheme.INK_DARK);
            tmp.set(l1, top, r1, bot); c.drawRoundRect(tmp, rad, rad, p);
            tmp.set(l2, top, r2, bot); c.drawRoundRect(tmp, rad, rad, p);
        } else {
            float r = sz * 0.36f;
            path.reset(); path.moveTo(cx - r * 0.62f, cy - r * 0.92f);
            path.lineTo(cx + r * 0.98f, cy); path.lineTo(cx - r * 0.62f, cy + r * 0.92f); path.close();
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF); c.drawPath(path, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(inkW); p.setColor(UiTheme.INK_DARK); c.drawPath(path, p);
        }
    }

    public static void drawRematchIcon(Canvas c, Paint p, Path path, RectF tmp, float cx, float cy, float sz) {
        float r = sz * 0.38f, sw = Math.max(3.5f, sz * 0.13f);
        tmp.set(cx - r, cy - r, cx + r, cy + r);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(sw + 4f); p.setColor(UiTheme.INK_DARK); c.drawArc(tmp, -50f, 285f, false, p);
        p.setStrokeWidth(sw); p.setColor(0xFFFFFFFF); c.drawArc(tmp, -50f, 285f, false, p);
        float ax = cx + (float) Math.cos(Math.toRadians(-50.0)) * r;
        float ay = cy + (float) Math.sin(Math.toRadians(-50.0)) * r, ah = sz * 0.22f;
        path.reset(); path.moveTo(ax + ah * 0.55f, ay - ah * 0.72f);
        path.lineTo(ax + ah * 0.45f, ay + ah * 0.55f); path.lineTo(ax - ah * 0.68f, ay + ah * 0.08f); path.close();
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF); c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f); p.setColor(UiTheme.INK_DARK); c.drawPath(path, p);
    }

    public static void drawGearIcon(Canvas c, Paint p, float cx, float cy, float r) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r * 0.32f);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(cx, cy, r * 0.52f, p);
        for (int k = 0; k < 8; k++) {
            float a = k * 0.7854f;
            c.drawLine(cx + (float) Math.cos(a) * r * 0.60f, cy + (float) Math.sin(a) * r * 0.60f,
                       cx + (float) Math.cos(a) * r * 0.98f, cy + (float) Math.sin(a) * r * 0.98f, p);
        }
    }

    /** Crisp 3D-ish rounded white cartoon die with 5 black pips (Screenshot #4) */
    public static void drawDiceIcon(Canvas c, Paint p, RectF tmp, float cx, float cy, float sz) {
        float h = sz * 0.48f;
        float rad = sz * 0.18f;
        float inkW = Math.max(2.2f, sz * 0.06f);
        // Subtle shadow
        p.setStyle(Paint.Style.FILL);
        p.setColor(UiTheme.SHADOW_SOFT);
        tmp.set(cx - h, cy - h + 3f, cx + h, cy + h + 3f);
        c.drawRoundRect(tmp, rad, rad, p);
        // Die body
        p.setColor(0xFFF8FAFC);
        tmp.set(cx - h, cy - h, cx + h, cy + h);
        c.drawRoundRect(tmp, rad, rad, p);
        // Subtle blue-gray lower bevel
        p.setColor(0xFFCBD5E1);
        tmp.set(cx - h + 2f, cy + h * 0.45f, cx + h - 2f, cy + h - 1f);
        c.drawRoundRect(tmp, rad * 0.5f, rad * 0.5f, p);
        // Outline
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(inkW);
        p.setColor(UiTheme.INK_DARK);
        tmp.set(cx - h, cy - h, cx + h, cy + h);
        c.drawRoundRect(tmp, rad, rad, p);
        // 5 crisp black pips
        p.setStyle(Paint.Style.FILL);
        p.setColor(UiTheme.INK_DARK);
        float pr = sz * 0.075f;
        float off = h * 0.48f;
        c.drawCircle(cx, cy, pr, p);
        c.drawCircle(cx - off, cy - off, pr, p);
        c.drawCircle(cx + off, cy - off, pr, p);
        c.drawCircle(cx - off, cy + off, pr, p);
        c.drawCircle(cx + off, cy + off, pr, p);
    }

    /** Loadout outer icon strip: 0=Sword, 1=Top Hat, 2=Paint Bucket, 3=Paint Roller/Mix */
    public static void drawStripIcon(Canvas c, Paint p, Path path, RectF tmp,
                                     float cx, float cy, float sz, int kind, int activeColor) {
        float inkW = Math.max(2.2f, sz * 0.055f);
        if (kind == 0) {
            drawSwordStackIcon(c, p, path, cx, cy, sz * 1.05f, 1);
        } else if (kind == 1) {
            // Top hat with red band (Screenshot #4)
            float w = sz * 0.34f;
            float h = sz * 0.38f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF1E293B);
            tmp.set(cx - w, cy - h, cx + w, cy + h * 0.45f);
            c.drawRoundRect(tmp, 6f, 6f, p);
            p.setColor(0xFFE53935);
            c.drawRect(cx - w, cy + h * 0.08f, cx + w, cy + h * 0.36f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(inkW); p.setColor(UiTheme.INK_DARK);
            c.drawRoundRect(tmp, 6f, 6f, p);
            // Hat brim
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF0F172A);
            tmp.set(cx - w * 1.55f, cy + h * 0.34f, cx + w * 1.55f, cy + h * 0.68f);
            c.drawRoundRect(tmp, 6f, 6f, p);
            p.setStyle(Paint.Style.STROKE); p.setColor(UiTheme.INK_DARK);
            c.drawRoundRect(tmp, 6f, 6f, p);
        } else if (kind == 2) {
            // Tilted silver paint bucket splashing activeColor (Screenshot #4)
            c.save();
            c.translate(cx, cy);
            c.rotate(-24f);
            float bw = sz * 0.30f, bh = sz * 0.32f;
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFCBD5E1);
            tmp.set(-bw, -bh * 0.6f, bw, bh);
            c.drawRoundRect(tmp, 6f, 6f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(inkW); p.setColor(UiTheme.INK_DARK);
            c.drawRoundRect(tmp, 6f, 6f, p);
            // Paint splash lip
            p.setStyle(Paint.Style.FILL); p.setColor(activeColor);
            c.drawOval(-bw * 1.05f, -bh * 0.92f, bw * 1.05f, -bh * 0.28f, p);
            c.drawCircle(bw * 0.85f, -bh * 0.10f, bw * 0.42f, p);
            p.setStyle(Paint.Style.STROKE); p.setColor(UiTheme.INK_DARK);
            c.drawOval(-bw * 1.05f, -bh * 0.92f, bw * 1.05f, -bh * 0.28f, p);
            c.restore();
        } else {
            // Mix / Cape Brush icon
            float r = sz * 0.32f;
            c.save();
            c.translate(cx, cy);
            c.rotate(-35f);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF94A3B8);
            tmp.set(-r * 0.22f, 0f, r * 0.22f, r * 1.1f);
            c.drawRoundRect(tmp, 4f, 4f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(inkW); p.setColor(UiTheme.INK_DARK);
            c.drawRoundRect(tmp, 4f, 4f, p);
            p.setStyle(Paint.Style.FILL); p.setColor(activeColor);
            tmp.set(-r * 0.85f, -r * 0.85f, r * 0.85f, -r * 0.08f);
            c.drawRoundRect(tmp, 6f, 6f, p);
            p.setStyle(Paint.Style.STROKE); p.setColor(UiTheme.INK_DARK);
            c.drawRoundRect(tmp, 6f, 6f, p);
            c.restore();
        }
    }

    /** 12 crisp white/cyan vector icons inside Game Settings dark-navy badges (Screenshot #10) */
    public static void drawSettingsBadgeIcon(Canvas c, Paint p, Path path, RectF tmp,
                                             float cx, float cy, float sz, int kind) {
        float r = sz * 0.38f;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        switch (kind) {
            case 0: // Energy Shield
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sz * 0.08f); p.setColor(0xFF38BDF8);
                c.drawCircle(cx, cy, r * 1.05f, p);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
                c.drawCircle(cx, cy - r * 0.35f, r * 0.26f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sz * 0.08f);
                c.drawLine(cx, cy - r * 0.08f, cx, cy + r * 0.45f, p);
                c.drawLine(cx - r * 0.35f, cy + r * 0.10f, cx + r * 0.35f, cy + r * 0.10f, p);
                break;
            case 1: // Instant KO Lightning
                path.reset();
                path.moveTo(cx + r * 0.18f, cy - r);
                path.lineTo(cx - r * 0.55f, cy + r * 0.08f);
                path.lineTo(cx + r * 0.04f, cy + r * 0.08f);
                path.lineTo(cx - r * 0.22f, cy + r);
                path.lineTo(cx + r * 0.58f, cy - r * 0.12f);
                path.lineTo(cx - r * 0.02f, cy - r * 0.12f);
                path.close();
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFCA28);
                c.drawPath(path, p);
                break;
            case 2: // Hero Passives Star
                path.reset();
                for (int i = 0; i < 10; i++) {
                    float a = (float) (-Math.PI * 0.5 + i * Math.PI / 5.0);
                    float rr = (i % 2 == 0) ? r : r * 0.45f;
                    float px = cx + (float) Math.cos(a) * rr;
                    float py = cy + (float) Math.sin(a) * rr;
                    if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
                }
                path.close();
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF38BDF8);
                c.drawPath(path, p);
                break;
            case 3: // Health Heart
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFF5252);
                c.drawCircle(cx - r * 0.38f, cy - r * 0.22f, r * 0.44f, p);
                c.drawCircle(cx + r * 0.38f, cy - r * 0.22f, r * 0.44f, p);
                path.reset();
                path.moveTo(cx - r * 0.78f, cy - r * 0.05f);
                path.lineTo(cx, cy + r * 0.88f);
                path.lineTo(cx + r * 0.78f, cy - r * 0.05f);
                path.close();
                c.drawPath(path, p);
                break;
            case 4: // One-Hit KO Skull
                drawSkullIcon(c, p, path, cx, cy, sz * 0.88f);
                break;
            case 5: // Sound FX Speaker
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
                path.reset();
                path.moveTo(cx - r * 0.75f, cy - r * 0.28f);
                path.lineTo(cx - r * 0.28f, cy - r * 0.28f);
                path.lineTo(cx + r * 0.18f, cy - r * 0.72f);
                path.lineTo(cx + r * 0.18f, cy + r * 0.72f);
                path.lineTo(cx - r * 0.28f, cy + r * 0.28f);
                path.lineTo(cx - r * 0.75f, cy + r * 0.28f);
                path.close();
                c.drawPath(path, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sz * 0.08f); p.setColor(0xFF38BDF8);
                tmp.set(cx - r * 0.1f, cy - r * 0.45f, cx + r * 0.65f, cy + r * 0.45f);
                c.drawArc(tmp, -45f, 90f, false, p);
                break;
            case 6: // Damage Sword
                c.save(); c.translate(cx, cy); c.rotate(40f);
                drawSingleCartoonSword(c, p, path, sz * 0.92f, Math.max(1.8f, sz * 0.05f));
                c.restore();
                break;
            case 7: // Jump Height Stickman
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
                c.drawCircle(cx, cy - r * 0.55f, r * 0.28f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sz * 0.09f); p.setColor(0xFFFFFFFF);
                c.drawLine(cx, cy - r * 0.25f, cx, cy + r * 0.30f, p);
                c.drawLine(cx, cy - r * 0.10f, cx - r * 0.48f, cy - r * 0.48f, p);
                c.drawLine(cx, cy - r * 0.10f, cx + r * 0.48f, cy - r * 0.48f, p);
                c.drawLine(cx, cy + r * 0.30f, cx - r * 0.40f, cy + r * 0.78f, p);
                c.drawLine(cx, cy + r * 0.30f, cx + r * 0.40f, cy + r * 0.65f, p);
                break;
            case 8: // Skill Speed Clock
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sz * 0.09f); p.setColor(0xFFFFFFFF);
                c.drawCircle(cx, cy, r * 0.88f, p);
                p.setColor(0xFFFFCA28);
                c.drawLine(cx, cy, cx, cy - r * 0.55f, p);
                c.drawLine(cx, cy, cx + r * 0.48f, cy + r * 0.15f, p);
                break;
            case 9: // Gravity Planet
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF38BDF8);
                c.drawCircle(cx, cy, r * 0.58f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sz * 0.08f); p.setColor(0xFFFFFFFF);
                tmp.set(cx - r * 1.05f, cy - r * 0.32f, cx + r * 1.05f, cy + r * 0.32f);
                c.drawOval(tmp, p);
                break;
            case 10: // Big Head
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFCA28);
                c.drawCircle(cx, cy - r * 0.18f, r * 0.62f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sz * 0.09f); p.setColor(0xFFFFFFFF);
                c.drawLine(cx, cy + r * 0.42f, cx, cy + r * 0.88f, p);
                break;
            case 11: // Soccer Weapons
                drawSoccerBallIcon(c, p, path, cx, cy, sz * 0.88f);
                break;
            case 12: // Joystick Mode (outer ring + thumb knob)
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sz * 0.08f); p.setColor(0xFFFFFFFF);
                c.drawCircle(cx, cy, r * 0.92f, p);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF38BDF8);
                c.drawCircle(cx + r * 0.16f, cy - r * 0.14f, r * 0.42f, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(cx + r * 0.06f, cy - r * 0.24f, r * 0.14f, p);
                break;
            default: // Dynamic Camera (viewfinder brackets + lens)
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sz * 0.08f); p.setColor(0xFFFFFFFF);
                tmp.set(cx - r * 0.85f, cy - r * 0.58f, cx + r * 0.85f, cy + r * 0.58f);
                c.drawRoundRect(tmp, r * 0.22f, r * 0.22f, p);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF38BDF8);
                c.drawCircle(cx, cy, r * 0.34f, p);
                break;
        }
    }
}
