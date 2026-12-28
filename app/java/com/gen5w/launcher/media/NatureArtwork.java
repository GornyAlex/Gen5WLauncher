package com.gen5w.launcher.media;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import com.gen5w.launcher.render.AssetResolver;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Confined to the album-art executor. Only public files of the installed OEM apps are indexed. */
final class NatureArtwork {
    static final String ACTION = "com.hkmc.nature_sound.widgetupdate";
    private static final int MAX = 4*1024*1024;
    private final Context context;
    private List<Cover> entries;
    private String packages = "";
    NatureArtwork(Context context) { this.context = context; }

    static final class Cover {
        final int app, rank;
        final String apk, path;
        Cover(int app, String apk, String path) {
            this.app=app; this.apk=apk; this.path=path;
            rank=NatureIndex.priority(path);
        }
        String id() { return NatureIndex.APPS[app]+"/"+path; }
        String label() { return path.substring(path.lastIndexOf('/')+1); }
        Bitmap read(int side) {
            try (ZipFile z = new ZipFile(apk)) {
                ZipEntry entry = z.getEntry(path);
                if (entry==null || entry.getSize()>MAX) return null;
                BitmapFactory.Options opt = new BitmapFactory.Options();
                opt.inJustDecodeBounds = true;
                try (InputStream in=z.getInputStream(entry)) { BitmapFactory.decodeStream(in,null,opt); }
                int min=Math.min(opt.outWidth,opt.outHeight), max=Math.max(opt.outWidth,opt.outHeight);
                if (min<72 || max>8192 || max>min*4) return null;
                opt.inJustDecodeBounds=false;
                opt.inSampleSize=1;
                while (max/opt.inSampleSize>side) opt.inSampleSize*=2;
                try (InputStream in=z.getInputStream(entry)) { return BitmapFactory.decodeStream(in,null,opt); }
            } catch (Exception | OutOfMemoryError ignored) { return null; }
        }
    }
    static final class Result {
        final Bitmap image;
        final String source;
        Result(Bitmap b,String name) { image=b; source=name; }
    }
    List<Cover> catalog() {
        if (entries!=null) return entries;
        List<Cover> found=new ArrayList<>();
        Set<String> seen=new HashSet<>();
        StringBuilder counts=new StringBuilder("Player / Split / Home");
        for (int i=0; i<NatureIndex.APPS.length; i++) {
            int start=found.size();
            try {
                String apk=context.getPackageManager().getApplicationInfo(NatureIndex.APPS[i],0).publicSourceDir;
                try (ZipFile z=new ZipFile(apk)) {
                    Enumeration<? extends ZipEntry> it=z.entries();
                    while(it.hasMoreElements() && found.size()-start<300) {
                        ZipEntry e=it.nextElement();
                        if (e.getSize()<900 || e.getSize()>MAX || e.getName().length()>240 ||
                                !NatureIndex.candidate(i,e.getName()) || !seen.add(e.getName()+"#"+e.getCrc())) continue;
                        found.add(new Cover(i,apk,e.getName()));
                    }
                }
                counts.append("  ").append(found.size()-start);
            } catch (Exception | LinkageError ignored) { counts.append("  —"); }
        }
        Collections.sort(found,(a,b)->b.rank-a.rank);
        packages=counts.toString();
        if (!found.isEmpty()) entries=found;
        return found;
    }
    String status() { return packages; }

    static boolean hint(String key) {
        if (key==null || key.length()>100) return false;
        String s=key.toLowerCase(Locale.US);
        return s.equals("art") || s.contains("artwork") || s.endsWith("_art") || s.contains("cover") || s.contains("album") || s.contains("image")
            || s.contains("bitmap") || s.contains("photo") || s.contains("thumb") || s.contains("picture")
            || s.contains("drawable") || s.contains("background") || s.contains("img") || s.equals("bg");
    }
    static boolean payload(String key,Object v) {
        if (v instanceof Bitmap || v instanceof Bundle) return true;
        if (v instanceof Uri) return hint(key);
        if (v instanceof byte[]) return ((byte[])v).length>0 && ((byte[])v).length<=MAX;
        if (v instanceof Integer) return hint(key) && ((Integer)v >>> 24)==0x7f;
        if (!(v instanceof String)) return false;
        String s=(String)v;
        return s.length()<=2048 && ((hint(key) && s.startsWith("content://")) || s.startsWith("android.resource://") ||
                (hint(key) && (s.startsWith("/") || s.startsWith("file://"))));
    }
    private Bitmap stream(InputStream input) throws IOException {
        if (input==null) return null;
        try (InputStream in=input) {
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            byte[] buf=new byte[8192];
            int n;
            while ((n=in.read(buf))>0) {
                if (out.size()+n>MAX) return null;
                out.write(buf,0,n);
            }
            return AssetResolver.decodeBitmapBounded(out.toByteArray(),320,320);
        }
    }
    private Bitmap resource(Resources r,int id) throws IOException {
        String type=r.getResourceTypeName(id);
        if (!("drawable".equals(type) || "raw".equals(type) || "mipmap".equals(type))) return null;
        return stream(r.openRawResource(id));
    }
    private Bitmap decode(Object v) throws Exception {
        if (v instanceof Bitmap) {
            Bitmap b=(Bitmap)v;
            if (b.isRecycled()) return null;
            int m=Math.max(b.getWidth(),b.getHeight());
            return m<=320 ? b : Bitmap.createScaledBitmap(b,Math.max(1,b.getWidth()*320/m),
                    Math.max(1,b.getHeight()*320/m),true);
        }
        if (v instanceof byte[]) return AssetResolver.decodeBitmapBounded((byte[])v,320,320);
        PackageManager pm=context.getPackageManager();
        if (v instanceof Integer) return resource(pm.getResourcesForApplication(NatureIndex.APPS[0]),(Integer)v);
        Uri u=v instanceof Uri ? (Uri)v : Uri.parse(v.toString());
        String scheme=u.getScheme();
        if ("content".equals(scheme)) {
            ProviderInfo p=pm.resolveContentProvider(u.getAuthority(),0);
            if (p==null || !("com.android.providers.media".equals(p.packageName)
                    || Arrays.asList(NatureIndex.APPS).contains(p.packageName))) return null;
        } else if ("android.resource".equals(scheme)) {
            if (!Arrays.asList(NatureIndex.APPS).contains(u.getAuthority())) return null;
        } else if (scheme==null || "file".equals(scheme)) {
            File f=new File(u.getPath()).getCanonicalFile();
            String path=f.getPath();
            if (!(path.startsWith("/system/media/") || path.startsWith("/vendor/media/") ||
                  path.startsWith("/storage/") || path.startsWith("/mnt/sdcard/")) || !f.isFile() || f.length()>MAX) return null;
            return stream(new FileInputStream(f));
        } else return null;
        return stream(context.getContentResolver().openInputStream(u));
    }
    private Result direct(Map<String,Object> values,int depth) {
        for (Map.Entry<String,Object> e:values.entrySet()) {
            Object v=e.getValue();
            if (!payload(e.getKey(),v)) continue;
            try {
                if (v instanceof Bundle) {
                    if (depth!=0) continue;
                    Bundle bundle=(Bundle)v;
                    Map<String,Object> child=new LinkedHashMap<>();
                    for (String k:bundle.keySet()) if(child.size()<24) child.put(k,bundle.get(k));
                    Result result=direct(child,1);
                    if (result!=null) return result;
                } else {
                    Bitmap b=decode(v);
                    if (b!=null) return new Result(b,"Widget • "+e.getKey());
                }
            } catch (Exception | LinkageError ignored) {}
        }
        return null;
    }

    // Some builds keep numbered drawables in a typed array next to the localized track list.
    // Only accept a unique same-length image table and a unique exact title index.
    private Result paired(String scene) {
        try {
            Resources r=context.getPackageManager().getResourcesForApplication(NatureIndex.APPS[0]);
            for (int t=1;t<=32;t++) {
                int base=0x7f000000 | (t<<16);
                try { if (!"array".equals(r.getResourceTypeName(base))) continue; }
                catch (Resources.NotFoundException missing) { continue; }
                int pos=-1, length=0;
                List<int[]> art=new ArrayList<>();
                for (int j=0;j<128;j++) {
                    int id=base+j;
                    String name;
                    try { name=r.getResourceEntryName(id); }
                    catch (Resources.NotFoundException end) { break; }
                    TypedArray a=r.obtainTypedArray(id);
                    try {
                        int n=a.length();
                        if (n<2 || n>64) continue;
                        int[] images=new int[n];
                        boolean drawables=hint(name);
                        for(int i=0;i<n;i++) {
                            int ref=a.getResourceId(i,0);
                            if (ref!=0 && "drawable".equals(r.getResourceTypeName(ref))) images[i]=ref;
                            else {
                                drawables=false;
                                String title=a.getString(i);
                                if(title!=null && scene.equals(NatureIndex.key(title))) {
                                    if(pos>=0 && (pos!=i || length!=n)) return null;
                                    pos=i; length=n;
                                }
                            }
                        }
                        if(drawables) art.add(images);
                    } finally { a.recycle(); }
                }
                if (pos<0) return null;
                int chosen=0;
                for (int[] table:art) if (table.length==length) {
                    if(chosen!=0 && table[pos]!=chosen) return null;
                    chosen=table[pos];
                }
                if (chosen!=0) {
                    Bitmap b=resource(r,chosen);
                    if (b!=null) return new Result(b,"Player list • "+r.getResourceEntryName(chosen));
                }
                break;
            }
        } catch (Exception | LinkageError ignored) {}
        return null;
    }
    private static final String PREF="nature_covers_v1";
    void save(String scene, Cover cover) {
        context.getSharedPreferences(PREF,0).edit().putString(scene,cover==null ? null : cover.id()).apply();
    }
    Result load(String scene,Map<String,Object> values) {
        boolean identified=scene.length()>0 && !scene.equals("soundsofnature");
        if (identified) {
            try {
                String selected=context.getSharedPreferences(PREF,0).getString(scene,null);
                if (selected!=null) for(Cover c:catalog()) if (selected.equals(c.id())) {
                    Bitmap b=c.read(320);
                    if (b!=null) return new Result(b,"Selected • "+c.label());
                    break;
                }
            } catch (Exception | LinkageError ignored) {}
        }
        Result widget=direct(values,0);
        if (widget!=null) return widget;
        if (!identified) return new Result(null,"Waiting for title");
        int attempts=0;
        for(Cover c:catalog()) {
            if (!NatureIndex.matches(c.app,c.path,scene)) continue;
            Bitmap b=c.read(320);
            if (b!=null) return new Result(b,"OEM • "+c.label());
            if (++attempts>=8) break;
        }
        Result pair=paired(scene);
        return pair!=null ? pair : new Result(null,"No exact match");
    }
}
