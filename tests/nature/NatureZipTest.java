package com.gen5w.launcher.media;
import android.content.Context;
import java.io.*;
import java.util.*;
import java.util.zip.*;
public class NatureZipTest {
    static void fixture(Context c,int app,ZipFile input,String... names) throws Exception {
        File f=File.createTempFile("nature-test-", ".zip");
        f.deleteOnExit();
        try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(f))) {
            for(int i=0;i<names.length;i+=2) {
                z.putNextEntry(new ZipEntry(names[i]));
                try (InputStream in=input.getInputStream(input.getEntry(names[i+1]))) {
                    byte[] buffer=new byte[8192];
                    int n;
                    while ((n=in.read(buffer))>0) z.write(buffer,0,n);
                }
                z.closeEntry();
            }
        }
        c.pm.apps.put(NatureIndex.APPS[app],f.getPath());
    }
    public static void main(String[] args) throws Exception {
        Context ctx=new Context();
        try(ZipFile zip=new ZipFile(args[0])) {
            fixture(ctx,0,zip,"res/drawable/album_04.png","icons/sc_1_01.png",
                "res/drawable/btn_next.png","icons/sc_1_02.png");
            fixture(ctx,1,zip,"res/drawable/split_nature_bg_forest.png","thumbnail.png",
                "res/drawable/weather.png","icons/sc_1_03.png");
        }
        NatureArtwork lib=new NatureArtwork(ctx);
        Map<String,Object> data=Collections.emptyMap();
        assert lib.catalog().size()==2 : lib.status();
        NatureArtwork.Result r=lib.load("livelyforest",data);
        assert r.image!=null && r.image.getWidth()<=320 && r.source.contains("split_nature_bg_forest") : r.source;
        assert lib.load("summer",data).image==null;
        assert lib.catalog().get(0).read(160)!=null;
        lib.save("livelyforest",lib.catalog().get(0));
        assert new NatureArtwork(ctx).load("livelyforest",data).source.contains("album_04");
        lib.save("livelyforest",null);
        assert lib.load("livelyforest",data).source.contains("split_nature_bg_forest");
        System.out.println("OEM ZIP fixtures: wide original, numbered file, saved override, reset and exclusions OK");
    }
}
