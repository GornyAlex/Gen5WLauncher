package com.gen5w.launcher;

import com.gen5w.launcher.model.LayoutNode;
import com.gen5w.launcher.model.PanelSpec;
import com.gen5w.launcher.model.ThemePack;
import com.gen5w.launcher.model.WidgetSpec;

/** Use a bundled width glyph in the empty slot beside General. */
final class ProjectionTile {
    static final String TYPE = "projection_width_toggle";
    static final String STATUS = "local.projection_width";

    static boolean install(ThemePack pack) {
        if (pack == null || !("sonata-camel-hev".equals(pack.id) || "sonata-atelier-gold".equals(pack.id))
                || pack.referenceWidth != 1920 || pack.referenceHeight != 720) return false;
        PanelSpec page = QuietTile.find(pack.root, "sc_settings_b2");
        PanelSpec general = QuietTile.find(page, "sc_opt_10");
        if (general == null || !"freeform".equals(page.layout) || general.children.size() != 2
                || !(general.children.get(0) instanceof WidgetSpec)
                || !(general.children.get(1) instanceof WidgetSpec)) return false;
        for (LayoutNode node : page.children) {
            float[] b = node.bounds;
            if (b == null || b.length != 4 || (b[0] < 1887 && b[1] < 640
                    && b[0] + b[2] > 1593 && b[1] + b[3] > 423)) return false;
        }

        PanelSpec tile = new PanelSpec();
        tile.id = TYPE;
        tile.layout = "freeform";
        tile.style = general.style;
        tile.bounds = new float[]{1593, 423, 294, 217};
        tile.action.type = TYPE;
        WidgetSpec icon = new WidgetSpec();
        icon.kind = "image";
        icon.id = TYPE + "_icon";
        icon.bounds = new float[]{165, 89, 120, 120};
        icon.style = general.children.get(0).style;
        icon.bitmapAsset = "icons/projection_width.png";
        WidgetSpec text = new WidgetSpec();
        text.kind = "text";
        text.id = TYPE + "_title";
        text.bounds = new float[]{26, 15, 260, 46};
        text.title = "Phone Projection";
        text.style = general.children.get(1).style;
        WidgetSpec subtitle = new WidgetSpec();
        subtitle.kind = "text";
        subtitle.id = TYPE + "_subtitle";
        subtitle.bounds = new float[]{26, 54, 260, 46};
        subtitle.title = "Full Screen";
        subtitle.style = text.style;
        WidgetSpec status = new WidgetSpec();
        status.kind = "text";
        status.id = TYPE + "_status";
        status.bounds = new float[]{26, 128, 149, 42};
        status.title = "{value}";
        status.telemetryKey = STATUS;
        status.style.transparent = true;
        status.style.bgColor = status.style.borderColor = status.style.borderWidthPx = 0;
        status.style.titleSizePx = 27;
        status.style.textColor = 0xFFE8C69B;
        tile.children.add(icon);
        tile.children.add(text);
        tile.children.add(subtitle);
        tile.children.add(status);
        page.children.add(tile);
        return true;
    }
}
