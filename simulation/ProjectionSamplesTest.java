package com.gen5w.launcher.media;

import android.graphics.Bitmap;
import android.os.Bundle;
import java.io.File;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;
import javax.imageio.ImageIO;

public class ProjectionSamplesTest {
    private static String hash(byte[] bytes) throws Exception {
        StringBuilder out=new StringBuilder();
        for (byte b:MessageDigest.getInstance("SHA-256").digest(bytes)) out.append(String.format("%02x",b));
        return out.toString();
    }
    private static List<String> verify(File root) throws Exception {
        File dir=new File(root,"aa-art-b512");
        List<String> rows=Files.readAllLines(new File(dir,"index.csv").toPath());
        assert rows.remove(0).equals(ProjectionSamples.HEADER.trim());
        Set<String> files=new HashSet<>();
        for(String row:rows) {
            String[] items=row.split(",");
            assert items.length==15 : row;
            assert !row.contains("Secret") && !row.contains("file:") && !row.contains("https:");
            if ("ok".equals(items[13])) {
                assert files.add(items[12]);
                File f=new File(dir,items[12]);
                assert items[11].equals(hash(Files.readAllBytes(f.toPath())));
                java.awt.image.BufferedImage image=ImageIO.read(f);
                assert Math.max(image.getWidth(),image.getHeight())<=192;
            } else assert items[12].equals("-");
        }
        assert files.size()+1==dir.list().length;
        return rows;
    }
    public static void main(String[] args) throws Exception {
        File root=new File(args[0],"samples");
        assert root.mkdir();
        ProjectionSamples probe=new ProjectionSamples();
        Map<String,Object> packet=new LinkedHashMap<>();
        byte[] icon={22,23,1};
        packet.put("title","Secret song");
        packet.put("artwork_raw_image",icon);
        Bundle meta=new Bundle();
        meta.put("album_art",new byte[]{81,91});
        meta.put("cover_uri","file:///Secret/localpath");
        meta.put("display_icon",Bitmap.createBitmap(640,320,Bitmap.Config.ARGB_8888));
        packet.put("metadata",meta);
        packet.put("mystery",new byte[]{33,43});
        packet.put("cover_bad",new byte[]{0,0});
        packet.put("cover_big",new byte[4194305]);
        ProjectionArt art=ProjectionArt.find(packet);
        assert art.value==icon;
        probe.record(root,packet,art,1,101,10,1);
        List<String> rows=verify(root);
        assert rows.size()==7 : rows;
        assert rows.get(0).contains("artwork_raw_image,bytes,1,3,22,23,"+hash(icon));
        assert rows.toString().contains("metadata.album_art,bytes,0,2,81,91,");
        assert rows.toString().contains("metadata.display_icon,bitmap,0,0,640,320,");
        assert rows.toString().contains("reference_only") && rows.toString().contains("size_limit");
        assert rows.toString().contains("invalid") && rows.toString().contains("mystery,bytes,0");
        probe.record(root,packet,art,1,102,11,2);
        assert rows.equals(verify(root));
        packet.clear();
        packet.put("artwork_raw_image",new byte[]{22,23,2});
        probe.record(root,packet,ProjectionArt.find(packet),1,103,12,3);
        assert verify(root).size()==8;
        probe.record(root,packet,ProjectionArt.find(packet),2,104,13,4);
        assert verify(root).size()==9;
        for(int i=0;i<45;i++) probe.record(root,packet,ProjectionArt.find(packet),i+3,200+i,20+i,5+i);
        rows=verify(root);
        assert rows.size()==24 && rows.get(23).startsWith("244,64,49,47,");
        probe.record(root,Collections.emptyMap(),null,48,245,65,50);
        assert verify(root).get(23).contains("no_image");
        // Preserve a realistic multi-field example for the USB integration check.
        root=new File(args[0],"example");
        assert root.mkdir();
        android.content.Context context=new android.content.Context();
        context.files=root;
        packet.put("metadata",meta);
        ProjectionSamples.observe(context,packet,ProjectionArt.find(packet),1);
        for(int i=0;i<200 && !new File(root,"aa-art-b512/index.csv").exists();i++) Thread.sleep(10);
        java.lang.reflect.Field pool=ProjectionSamples.class.getDeclaredField("io");
        pool.setAccessible(true);
        ((java.util.concurrent.ExecutorService)pool.get(null)).submit(()->{}).get(4,java.util.concurrent.TimeUnit.SECONDS);
        assert verify(root).size()==4;
        System.out.println("B5.12 AA samples: multi-field, selected flag, PNG, checksums, redaction, generation, rotation, limits and worker OK");
    }
}
