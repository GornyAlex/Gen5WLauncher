package com.gen5w.launcher;
import java.nio.file.*;
import com.gen5w.launcher.render.SafeThemeZipExtractor;
import java.io.File;
import com.gen5w.launcher.model.*;
public class QuietPageTest {
    public static void main(String[] args)throws Exception{
        SafeThemeZipExtractor.extractSafely(new File(args[0]),new File(args[1]));
        ThemePack p=ThemePack.fromJson(new String(Files.readAllBytes(Paths.get(args[1],"layout.json")),"UTF-8"),"usb",args[1]);
        PanelSpec pager=(PanelSpec)p.root.children.get(0);
        int[] sizes=new int[4];
        for(int i=0;i<4;i++)sizes[i]=((PanelSpec)pager.children.get(i)).children.size();
        assert QuietTile.install(p):p.id;
        for(int i=0;i<4;i++)assert ((PanelSpec)pager.children.get(i)).children.size()==sizes[i]+(i==2?1:0);
        PanelSpec page=(PanelSpec)pager.children.get(2);
        assert page.id.equals("pg_2");
        PanelSpec tile=(PanelSpec)page.children.get(sizes[2]);
        assert tile.action.type.equals("sonata_quiet_fader");
        assert ((WidgetSpec)tile.children.get(1)).title.equals("Quiet Mode");
        assert Files.exists(Paths.get(args[1],((WidgetSpec)tile.children.get(0)).bitmapAsset));
        assert !QuietTile.install(p);
        page.children.remove(tile);
        PanelSpec setup=QuietTile.find(p.root,"sc_settings_b2");
        assert ProjectionTile.install(p):p.id;
        PanelSpec width=(PanelSpec)setup.children.get(setup.children.size()-1);
        assert width.action.type.equals("projection_width_toggle");
        assert ((WidgetSpec)width.children.get(1)).title.equals("Phone Projection");
        assert ((WidgetSpec)width.children.get(2)).title.equals("Full Screen");
        WidgetSpec state = (WidgetSpec)width.children.get(3);
        assert state.telemetryKey.equals(ProjectionTile.STATUS);
        assert state.style.titleSizePx == 27 && state.style.textColor == 0xFFE8C69B;
        String art = ((WidgetSpec)width.children.get(0)).bitmapAsset;
        assert art.equals("icons/projection_width.png");
        assert Files.exists(Paths.get("app/assets/packs/default", art));
        assert java.util.Arrays.equals(width.bounds, new float[]{1593,423,294,217});
        assert !ProjectionTile.install(p);
        setup.children.remove(width);
        p.id="other-theme";assert !QuietTile.install(p);
        assert !ProjectionTile.install(p);
        System.out.println("Full Screen beside General, no overlap or duplicates, projection artwork OK");
        System.out.println("Quiet Mode only under Media on Apps 2, no duplicates, asset exists, other themes unchanged");
    }
}
