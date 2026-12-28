package com.gen5w.launcher.media;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import com.gen5w.launcher.render.AssetResolver;
import java.util.Locale;
import java.util.Map;

/** GPM widget only. Keep track data, device names and URLs out of diagnostics. */
final class ProjectionArt {
    static final String ACTION = "com.hkmc.gpmaudio.widgetupdate";
    private static final int MAX_BYTES = 4 * 1024 * 1024;
    private static final int SIDE = 320;
    final Object value;
    final String kind;

    private ProjectionArt(Object value, String kind) {
        this.value = value;
        this.kind = kind;
    }

    static ProjectionArt find(Map<String,Object> fields) {
        if (fields == null) return null;
        ProjectionArt uri = null;
        for (Map.Entry<String,Object> field : fields.entrySet()) {
            String name = field.getKey();
            if (name == null || name.length() > 100) continue;
            Object obj = field.getValue();
            ProjectionArt art = candidate(name, obj);
            if (art != null) {
                if (!(art.value instanceof String)) return art;
                uri = art;
            }
            if (obj instanceof Bundle) {
                try {
                    Bundle child = (Bundle)obj;
                    int count = 0;
                    for (String key : child.keySet()) {
                        if (++count > 32) break;
                        art = candidate(key, child.get(key));
                        if (art != null) {
                            if (!(art.value instanceof String)) return art;
                            uri = art;
                        }
                    }
                } catch (RuntimeException ignored) { }
            }
        }
        return uri;
    }

    private static ProjectionArt candidate(String name, Object obj) {
        if (obj == null || name == null || name.length() > 100) return null;
        String id = name.toLowerCase(Locale.US).replace("_", "");
        if (!(id.contains("albumart") || id.contains("artwork") || id.contains("cover")
                || id.equals("albumimage") || id.equals("bitmap") || id.equals("image")
                || id.equals("art") || id.equals("android.media.metadata.art"))) return null;
        if (obj instanceof byte[]) {
            int n = ((byte[])obj).length;
            if (n > 0 && n <= MAX_BYTES) return new ProjectionArt(obj,"bytes");
        } else if (obj instanceof Bitmap) {
            Bitmap b = (Bitmap)obj;
            if (!b.isRecycled() && b.getWidth() > 0 && b.getHeight() > 0)
                return new ProjectionArt(b,"bitmap");
        } else if (obj instanceof Uri || obj instanceof String) {
            String uri = obj.toString();
            if (uri.length() <= 2048 && (uri.startsWith("content://")
                    || uri.startsWith("android.resource://")
                    || ("artworkuri".equals(id) && (uri.startsWith("/") || uri.startsWith("file:///")))))
                return new ProjectionArt(uri, "uri");
        }
        return null;
    }

    Bitmap decode() {
        if (value instanceof byte[])
            return AssetResolver.decodeBitmapBounded((byte[])value, SIDE, SIDE);
        Bitmap b = (Bitmap)value;
        if (b.isRecycled()) return null;
        int max = Math.max(b.getWidth(), b.getHeight());
        return max <= SIDE ? b : Bitmap.createScaledBitmap(b, Math.max(1,b.getWidth()*SIDE/max),
                Math.max(1,b.getHeight()*SIDE/max),true);
    }
}
