package com.barbarik.vayu.media;

import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.LruCache;

import com.barbarik.vayu.config.VayuConfig;

public final class VayuVideoShapeClipper {

    private static final LruCache<Long, Path> PATH_CACHE = new LruCache<>(32);
    private static final RectF TEMP_RECT = new RectF();

    private VayuVideoShapeClipper() {
    }

    public static boolean isCustomShapeActive() {
        return VayuConfig.getVideoMessageShape() != VayuConfig.VIDEO_SHAPE_CIRCLE;
    }

    public static Path getShapePath(int shape, int width, int height) {
        if (width <= 0 || height <= 0) {
            return null;
        }
        long key = (((long) shape) << 40) ^ (((long) width) << 20) ^ ((long) height);
        synchronized (PATH_CACHE) {
            Path cached = PATH_CACHE.get(key);
            if (cached != null) {
                return cached;
            }
            Path built = buildPath(shape, width, height);
            PATH_CACHE.put(key, built);
            return built;
        }
    }

    public static Path getActivePath(int width, int height) {
        return getShapePath(VayuConfig.getVideoMessageShape(), width, height);
    }

    public static void clipCanvas(Canvas canvas, float cx, float cy, float radius) {
        int shape = VayuConfig.getVideoMessageShape();
        if (shape == VayuConfig.VIDEO_SHAPE_CIRCLE || radius <= 0f) {
            Path p = new Path();
            p.addCircle(cx, cy, radius, Path.Direction.CW);
            canvas.clipPath(p);
            return;
        }
        int size = Math.max(1, Math.round(radius * 2f));
        Path base = getShapePath(shape, size, size);
        if (base == null) {
            return;
        }
        canvas.translate(cx - radius, cy - radius);
        canvas.clipPath(base);
        canvas.translate(-(cx - radius), -(cy - radius));
    }

    public static void drawStroke(Canvas canvas, float cx, float cy, float radius, android.graphics.Paint paint) {
        int shape = VayuConfig.getVideoMessageShape();
        if (shape == VayuConfig.VIDEO_SHAPE_CIRCLE || radius <= 0f || paint == null) {
            canvas.drawCircle(cx, cy, radius, paint);
            return;
        }
        int size = Math.max(1, Math.round(radius * 2f));
        Path base = getShapePath(shape, size, size);
        if (base == null) {
            canvas.drawCircle(cx, cy, radius, paint);
            return;
        }
        int save = canvas.save();
        canvas.translate(cx - radius, cy - radius);
        canvas.drawPath(base, paint);
        canvas.restoreToCount(save);
    }

    private static Path buildPath(int shape, int width, int height) {
        Path path = new Path();
        float cx = width * 0.5f;
        float cy = height * 0.5f;
        float rx = width * 0.5f;
        float ry = height * 0.5f;
        float r = Math.min(rx, ry);
        switch (shape) {
            case VayuConfig.VIDEO_SHAPE_SQUIRCLE: {
                float k = 0.88f;
                path.moveTo(cx, 0f);
                path.cubicTo(cx + rx * k, 0f, width, cy - ry * k, width, cy);
                path.cubicTo(width, cy + ry * k, cx + rx * k, height, cx, height);
                path.cubicTo(cx - rx * k, height, 0f, cy + ry * k, 0f, cy);
                path.cubicTo(0f, cy - ry * k, cx - rx * k, 0f, cx, 0f);
                path.close();
                break;
            }
            case VayuConfig.VIDEO_SHAPE_ROUNDED_SQUARE: {
                float corner = r * 0.36f;
                synchronized (TEMP_RECT) {
                    TEMP_RECT.set(0f, 0f, width, height);
                    path.addRoundRect(TEMP_RECT, corner, corner, Path.Direction.CW);
                }
                break;
            }
            case VayuConfig.VIDEO_SHAPE_HEXAGON:
                buildPolygon(path, cx, cy, r * 0.98f, 6, -90.0);
                break;
            case VayuConfig.VIDEO_SHAPE_OCTAGON:
                buildPolygon(path, cx, cy, r * 0.99f, 8, -22.5);
                break;
            case VayuConfig.VIDEO_SHAPE_DIAMOND:
                buildPolygon(path, cx, cy, r * 0.98f, 4, -90.0);
                break;
            default:
                path.addCircle(cx, cy, r, Path.Direction.CW);
                break;
        }
        return path;
    }

    private static void buildPolygon(Path path, float cx, float cy, float radius, int sides, double startDeg) {
        for (int i = 0; i < sides; i++) {
            double rad = Math.toRadians(startDeg + (360.0 / sides) * i);
            float x = cx + (float) (Math.cos(rad) * radius);
            float y = cy + (float) (Math.sin(rad) * radius);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.close();
    }
}
