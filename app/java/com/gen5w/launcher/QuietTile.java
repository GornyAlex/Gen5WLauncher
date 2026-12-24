package com.gen5w.launcher;

import com.gen5w.launcher.model.*;

/** Add one tile at runtime, only to the known empty second row of Sonata Apps 2. */
final class QuietTile {
    static final String TYPE="sonata_quiet_fader";
    static final String STATUS="local.quiet_label";
    static boolean install(ThemePack pack) {
        if(pack==null || !("sonata-camel-hev".equals(pack.id) || "sonata-atelier-gold".equals(pack.id))
                || pack.referenceWidth!=1920 || pack.referenceHeight!=720) return false;
        PanelSpec apps=find(pack.root,"pg_2");
        PanelSpec media=find(apps,"sc_2_00");
        if(media==null || !"freeform".equals(apps.layout) || media.children.size()!=2 ||
                !(media.children.get(0) instanceof WidgetSpec) || !(media.children.get(1) instanceof WidgetSpec)) return false;
        for(LayoutNode item:apps.children) {
            float[] b=item.bounds;
            if (b==null || b.length!=4 || (b[0]<327 && b[1]<621 && b[0]+b[2]>33 && b[1]+b[3]>377)) return false;
        }
        PanelSpec tile=new PanelSpec();
        tile.id=TYPE; tile.layout="freeform"; tile.style=media.style;
        tile.bounds=new float[]{33,377,294,244}; tile.action.type=TYPE;
        WidgetSpec icon=new WidgetSpec();
        icon.kind="image"; icon.id=TYPE+"_icon"; icon.bounds=new float[]{165,117,120,120};
        icon.style=media.children.get(0).style;
        icon.bitmapAsset="icons/sc_opt_02.png";
        WidgetSpec text=new WidgetSpec();
        text.kind="text"; text.id=TYPE+"_title"; text.bounds=new float[]{26,19,260,46};
        text.title="Quiet Mode"; text.style=media.children.get(1).style;
        WidgetSpec state=new WidgetSpec();
        state.id=TYPE+"_status"; state.bounds=new float[]{26,77,240,42};
        state.kind="text"; state.title="{value}"; state.telemetryKey=STATUS;
        state.style.transparent=true; state.style.bgColor=state.style.borderColor=state.style.borderWidthPx=0;
        state.style.titleSizePx=27; state.style.textColor=0xFFE8C69B;
        tile.children.add(icon);tile.children.add(text);tile.children.add(state);
        apps.children.add(tile);
        return true;
    }
    private static PanelSpec find(PanelSpec root,String id) {
        if(root==null) return null;
        if(id.equals(root.id)) return root;
        for(LayoutNode node:root.children) if(node instanceof PanelSpec) {
            PanelSpec match=find((PanelSpec)node,id);
            if(match!=null)return match;
        }
        return null;
    }
}
