package com.gen5w.launcher.media;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import com.gen5w.launcher.render.AssetResolver;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** B5.12 only. Observe GPM widget packets independently of Home's artwork selection. */
final class ProjectionSamples {
    static final int SLOTS = 24, SIDE = 192, MAX_INPUT = 4 * 1024 * 1024;
    static final String HEADER = "epoch_ms,elapsed_ms,packet,track,field,kind,selected,input_bytes,width,height,input_sha256,png_sha256,file,status,queue_drops\n";
    private static final ProjectionSamples SESSION = new ProjectionSamples();
    private static final AtomicInteger drops = new AtomicInteger();
    private static final ThreadPoolExecutor io = new ThreadPoolExecutor(0,1,15,TimeUnit.SECONDS,
            new ArrayBlockingQueue<Runnable>(3), r -> {
                Thread t = new Thread(r,"aa-samples");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            }, (r,e) -> drops.incrementAndGet());

    private long deadline;
    private int sequence;
    private File dir;
    private int slot, lastTrack = -1;
    private final ArrayDeque<String> rows = new ArrayDeque<>();
    private final Map<String,String> previous = new HashMap<>();

    // Called on the receiver thread. The packet map belongs to this broadcast and is
    // not mutated after dispatch. Do not read providers, compress or access disk here.
    static void observe(Context app, Map<String,Object> fields, ProjectionArt chosen, int track) {
        if (fields == null) return;
        long elapsed = SystemClock.elapsedRealtime(), time = System.currentTimeMillis();
        if (SESSION.deadline == 0) SESSION.deadline = elapsed + 15 * 60_000L;
        if (elapsed >= SESSION.deadline) return;
        int number = ++SESSION.sequence;
        io.execute(() -> {
            try {
                File root = app.getFilesDir();
                if (root != null) SESSION.record(root,fields,chosen,track,time,elapsed,number);
            } catch (Exception | OutOfMemoryError ignored) {
                drops.incrementAndGet();
            }
        });
    }

    // Only the single diagnostic worker accesses the following state.
    void record(File root, Map<String,Object> fields, ProjectionArt chosen, int track,
                long time, long elapsed, int packet) throws IOException {
        if (dir == null) {
            File folder = new File(root,"aa-art-b512");
            if (!folder.isDirectory() && !folder.mkdir()) return;
            // A fresh process begins its own capture on the first Android Auto packet.
            for (int i=0;i<SLOTS;i++) new File(folder,filename(i)).delete();
            new File(folder,"index.csv").delete();
            dir = folder;
        }
        String prefix = time+","+elapsed+","+packet+","+track+",";
        boolean changed = lastTrack != track;
        if (changed) {
            lastTrack = track;
            previous.clear();
        }
        int[] budget = {96,8,MAX_INPUT};
        scan(fields,null,"",0,chosen,prefix,budget);
        if (changed && budget[1] == 8) append(prefix+"-,none,0,0,0,0,-,-,-,no_image");
    }

    private void scan(Map<String,Object> map, Bundle bundle, String path, int depth,
                      ProjectionArt chosen, String prefix, int[] budget) throws IOException {
        for (String key : map == null ? bundle.keySet() : map.keySet()) {
            if (--budget[0] < 0 || budget[1] == 0) break;
            if (key == null || key.length() > 100) continue;
            Object value;
            try { value = map == null ? bundle.get(key) : map.get(key); }
            catch (RuntimeException badField) { continue; }
            String name = path + (key.matches("[a-zA-Z_][a-zA-Z0-9_.]{0,99}") ? key : "other");
            if (value instanceof Bundle && depth < 2) {
                scan(null,(Bundle)value,name+".",depth+1,chosen,prefix,budget);
                continue;
            }
            String id = key.toLowerCase(Locale.US).replace("_","");
            boolean artKey = id.contains("artwork") || id.contains("albumart") || id.contains("cover")
                    || id.contains("image") || id.contains("logo") || id.contains("icon")
                    || id.contains("bitmap") || id.contains("thumbnail") || id.endsWith("art") || id.endsWith("arturi");
            boolean binary = value instanceof byte[];
            boolean bitmap = value instanceof Bitmap;
            // Never fetch extra URIs or log their values, metadata strings or stream addresses.
            if (!binary && !bitmap && !(artKey && (value instanceof String || value instanceof Uri))) continue;
            boolean selected = chosen != null && (chosen.value == value ||
                    (value instanceof Uri && chosen.value.equals(value.toString())));
            String kind = binary ? "bytes" : bitmap ? "bitmap" : "reference";
            String field = name+","+kind+","+(selected ? 1 : 0);
            int n=0, w=0, h=0;
            String hash="-", status="reference_only";
            byte[] png=null;
            try {
                Bitmap image=null;
                if (binary) {
                    byte[] data=(byte[])value;
                    n=data.length;
                    if (n == 0) continue;
                    if (n > budget[2]) {
                        if (!artKey) continue;
                        status="size_limit";
                    } else {
                        budget[2]-=n;
                        BitmapFactory.Options bounds=new BitmapFactory.Options();
                        bounds.inJustDecodeBounds=true;
                        BitmapFactory.decodeByteArray(data,0,n,bounds);
                        w=bounds.outWidth; h=bounds.outHeight;
                        if (w<=0 || h<=0) {
                            if (!artKey) continue;
                            status="invalid";
                        } else {
                            hash=sha(data);
                            if ((hash+","+field).equals(previous.get(name))) continue;
                            if (w<=8192 && h<=8192)
                                image=AssetResolver.decodeBitmapBounded(data,SIDE,SIDE);
                            status=(w>8192 || h>8192) ? "size_limit" : "invalid";
                        }
                    }
                } else if (bitmap) {
                    image=(Bitmap)value;
                    w=image.getWidth(); h=image.getHeight();
                    status="invalid";
                }
                if (image!=null && !image.isRecycled()) {
                    int side=Math.max(image.getWidth(),image.getHeight());
                    if (side>SIDE) image=Bitmap.createScaledBitmap(image,
                            Math.max(1,image.getWidth()*SIDE/side),Math.max(1,image.getHeight()*SIDE/side),true);
                    ByteArrayOutputStream buffer=new ByteArrayOutputStream();
                    if (image.compress(Bitmap.CompressFormat.PNG,100,buffer) && buffer.size()>0 && buffer.size()<=192*1024) {
                        png=buffer.toByteArray();
                        status="ok";
                    }
                }
            } catch (RuntimeException invalid) { status="invalid"; }
            String digest=png==null ? "-" : sha(png);
            String stamp=(!hash.equals("-") && png!=null ? hash : digest+status+n)+","+field;
            if (stamp.equals(previous.get(name))) continue;
            budget[1]--;
            String file="-";
            if (png!=null) {
                file=filename(slot);
                write(file,png);
            }
            append(prefix+field+","+n+","+w+","+h+","+hash+","+digest+","+file+","+status);
            if (previous.size()>=96) previous.clear();
            previous.put(name,stamp);
        }
    }

    private static String filename(int slot) { return "art"+(slot<10 ? "0" : "")+slot+".png"; }

    private void append(String row) throws IOException {
        if (rows.size()==SLOTS) rows.removeFirst();
        rows.addLast(row+","+drops.get()+"\n");
        StringBuilder csv=new StringBuilder(HEADER);
        for (String entry : rows) csv.append(entry);
        write("index.csv",csv.toString().getBytes("US-ASCII"));
        if (!row.endsWith(",ok")) new File(dir,filename(slot)).delete();
        slot=(slot+1)%SLOTS;
    }

    private void write(String name, byte[] data) throws IOException {
        File tmp=new File(dir,"sample.tmp");
        try (FileOutputStream out=new FileOutputStream(tmp)) { out.write(data); }
        if (!tmp.renameTo(new File(dir,name))) throw new IOException("sample rename");
    }

    private static String sha(byte[] data) {
        try {
            byte[] hash=MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder out=new StringBuilder(64);
            for (byte b:hash) out.append(Character.forDigit((b>>4)&15,16)).append(Character.forDigit(b&15,16));
            return out.toString();
        } catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
}
