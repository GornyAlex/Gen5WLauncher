package com.gen5w.launcher.media;
import android.content.*;
import com.gen5w.launcher.ipc.SwitcherClient;
import android.os.Handler;
import java.lang.reflect.*;
import java.util.concurrent.*;

public class SourceSwitchTest {
    private static final String AA = "com.hkmc.gpmaudio.widgetupdate";
    private static final String FM = "com.hkmc.radio.widgetupdate";
    private static final String SXM = "com.hkmc.sxmradio.widgetupdate";
    private final Context ctx = new Context();
    private final NowPlayingController player = new NowPlayingController(ctx);
    private Object field(String key) throws Exception {
        Field f = NowPlayingController.class.getDeclaredField(key);
        f.setAccessible(true);
        return f.get(player);
    }
    private void send(String name, Object... pairs) throws Exception {
        Intent msg = new Intent(name);
        for (int i=0;i<pairs.length;i+=2) msg.getExtras().put((String)pairs[i],pairs[i+1]);
        ((BroadcastReceiver)field("mediaReceiver")).onReceive(ctx,msg);
    }
    private void awaitDecodes() throws Exception {
        ((ExecutorService)field("artDecodeExecutor")).submit(new Runnable(){public void run(){}}).get(2,TimeUnit.SECONDS);
    }
    private void expect(String id,int width) {
        int got = player.getAlbumArt()==null ? 0 : player.getAlbumArt().getWidth();
        if (!id.equals(player.getState().sourceId) || got!=width || (player.getState().hasArtwork!=(width>0)))
            throw new AssertionError(id + " expected width " + width + " actual " + got + " source "+player.getState().sourceId);
    }
    void checkRadio() {
        boolean playing=player.getState().playing;
        SwitcherClient.keys.clear();
        for(int i=0;i<2;i++)player.dispatchMediaCommand(ctx,"media_play_pause");
        Handler.flush();
        if(!SwitcherClient.keys.equals(java.util.Arrays.asList("radio_user_mute","radio_user_mute"))
                || playing!=player.getState().playing)throw new AssertionError("Radio routing "+SwitcherClient.keys);
        SwitcherClient.keys.clear();
    }
    void checkMedia(String action,String expected)throws Exception {
        send(action,"title","Track","playstate",1);
        if(!expected.equals(player.getState().sourceId))throw new AssertionError("Expected "+expected+" got "+player.getState().sourceId);
        java.util.List<String> events=android.media.AudioManager.events;
        events.clear();
        SwitcherClient.keys.clear();
        player.dispatchMediaCommand(ctx,"media_play_pause");
        player.dispatchMediaCommand(ctx,"media_play_pause");
        Handler.flush();
        if ("bt_audio".equals(expected)) {
            ((ExecutorService)field("remoteCmdExecutor")).submit(()->{}).get(2,TimeUnit.SECONDS);
            if (!events.isEmpty() || !SwitcherClient.keys.equals(java.util.Arrays.asList("media_play_pause","media_play_pause")))
                throw new AssertionError("Bluetooth fallback "+events+" "+SwitcherClient.keys);
            SwitcherClient.keys.clear();
        } else if(!events.equals(java.util.Arrays.asList("85/0","85/1","85/0","85/1"))||!SwitcherClient.keys.isEmpty())
            throw new AssertionError(expected+" duplicate or wrong route "+events+" "+SwitcherClient.keys);
        events.clear();
    }
    void checkProjectionCover() throws Exception {
        final String mode = "com.hkmc.mode.EXTRA_MODE_TYPE";
        send(MediaSelection.MODE,mode,54);
        send(AA,"title","First","artwork_raw_image",new byte[]{84,84},"update_key",4);
        send(MediaSelection.MODE,mode,116);
        awaitDecodes(); Handler.flush(); expect("android_auto",84);
        send(AA,"audio_current_time",1234,"artwork_raw_image",null,"update_key",8);
        expect("android_auto",84);
        send(AA,"title","Second"); expect("android_auto",0);
        android.os.Bundle meta = new android.os.Bundle();
        meta.put("albumArt",android.graphics.Bitmap.createBitmap(640,320,android.graphics.Bitmap.Config.ARGB_8888));
        send(AA,"metadata",meta); awaitDecodes(); Handler.flush(); expect("android_auto",320);
        send(AA,"artwork_raw_image",new byte[0]); expect("android_auto",320);
        send(AA,"album_art",new byte[]{0,0}); awaitDecodes(); Handler.flush(); expect("android_auto",320);
        send(AA,"title","Third","album_art",new byte[]{71,72}); awaitDecodes();
        send(AA,"title","Fourth","artwork_raw_image",new byte[]{77,78}); awaitDecodes();
        Handler.flush(); expect("android_auto",77);
        send(AA,"title","Fifth","artwork_raw_image",new byte[]{73,73}); awaitDecodes();
        send(MediaSelection.DETACH); Handler.tick(); expect("none",0);
        send(MediaSelection.ATTACH);
        send(MediaSelection.MODE,mode,13);
        send(AA,"title","Late","album_art",new byte[]{81,81}); awaitDecodes(); Handler.flush();
        expect("sxm",0);
        System.out.println("B5.11 Android Auto artwork: early, mask, nested Bitmap, tick, bad data, new title, late callback, detach and XM OK");
    }

    void checkModeRouting() throws Exception {
        final String mode = "com.hkmc.mode.EXTRA_MODE_TYPE";
        final String bt = "com.hkmc.audio.btaudio.widgetupdate";
        send(FM, "frq_total", 9330);
        send(bt,"filename","Android Phone","playstate",1);
        expect("radio",0);
        send("com.hkmc.intent.action.MEDIA_BLUETOOTH_SHORTCUT");
        checkMedia(bt,"bt_audio");
        send(MediaSelection.MODE, mode, 116);
        send(AA, "title", "Music", "playstate", 1, "artwork_raw_image", new byte[]{63,63});
        awaitDecodes(); Handler.flush(); expect("android_auto",63);
        send(MediaSelection.DETACH); expect("none",0);
        send(AA, "title", "Late"); expect("none",0);
        send(MediaSelection.MODE, mode, 13);
        send(SXM, "channel_no", 9, "channel_logo", new byte[]{67,67});
        Handler.tick(); expect("sxm",67);
        send(bt, "filename","Android Phone","playstate",1);
        send(bt, "valid_media",false,"playstate",0);
        send(AA, "title","Late");
        Handler.tick(); expect("sxm",67); checkRadio();
        send(MediaSelection.MODE, mode, 54); expect("bt_audio",0);
        checkMedia(bt,"bt_audio");
        send(MediaSelection.MODE, mode, 129);
        send(NatureArtwork.ACTION, "title","forest");
        Handler.tick(); expect("nature_sound",0);
        send(FM, "frq_total", 9330, "station_logo",new byte[]{88,44});
        expect("nature_sound",0);
        send(MediaSelection.MODE, "com.hkmc.mode.EXTRA_CHANGED_MODE", 2);
        Handler.tick(); expect("radio",88);
        if (!player.getState().title.contains("93.3")) throw new AssertionError("FM lost");
        send(bt,"filename","Android Phone","playstate",1,"artwork_raw_image",new byte[]{77,77});
        send(MediaSelection.MODE, mode, "FM1");
        awaitDecodes(); Handler.tick(); expect("radio",88); checkRadio();
        send(MediaSelection.MODE, mode, 13); expect("sxm",0);
        send(SXM, "channel_no", 9); Handler.tick();
        send(bt, "filename", "Android Phone", "playstate", 1);
        if (!"sxm".equals(player.getState().sourceId)) throw new AssertionError("late Bluetooth");
        send(MediaSelection.MODE, mode, 54); checkMedia(bt, "bt_audio");
        send(MediaSelection.MODE, mode, "AM");
        send(FM, "radio_mode","AM","frq_total",610);
        send(bt, "filename","Android Phone","playstate",1);
        expect("radio",0); checkRadio();
        send(MediaSelection.MODE, mode, "GPM");
        send(MediaSelection.AVAILABLE,mode,116,"com.hkmc.mode.EXTRA_ENABLE",false);
        expect("none",0);
        send(MediaSelection.ATTACH);
        send(AA, "title","Reconnected"); expect("android_auto",0);
        send(MediaSelection.MODE,mode,9876);
        checkMedia("com.hkmc.audio.usb.widgetupdate","usb_music");
        System.out.println("B5.10 mode replay, early FM, SXM art, late BT, mute routing, detach/reconnect and unknown mode OK");
    }
    void run() throws Exception {
        try {
            String ns=NatureArtwork.ACTION;
            for(String[] pair:new String[][]{
                {"Lively Forest","forest"},{"On a Sailing Ship","ship"},{"City at Dawn","city"},
                {"Harbingers of Spring","spring"},{"A Summer Night’s Rest","summer"},
                {"Autumn Sentiments","autumn"},{"Warmth in Winter","winter"},
                {"Experience the Universe","space"}}) {
                String path="res/drawable-hdpi/split_nature_bg_"+pair[1]+".png";
                if (!NatureIndex.candidate(1,path) || !NatureIndex.matches(1,path,NatureIndex.key(pair[0])))
                    throw new AssertionError(path);
            }
            if(NatureIndex.candidate(1,"res/drawable/nav_btn.png") ||
                NatureIndex.matches(0,"res/drawable/album_04.png","autumnsentiments") ||
                NatureIndex.matches(0,"assets/sea_wave.jpg","onasailingship") ||
                NatureIndex.matches(0,"assets/snow.png","warmthinwinter")) throw new AssertionError("guess");
            send(ns,"title","forest","artwork_raw_image",new byte[]{99,77});
            awaitDecodes(); Handler.flush(); expect("nature_sound",99);
            send(ns,"playstate",0,"artwork_uri","NULL"); expect("nature_sound",99);
            send(ns,"title","autumn_sentiments"); expect("nature_sound",0);
            awaitDecodes(); Handler.flush(); expect("nature_sound",0);
            android.os.Bundle nested=new android.os.Bundle();
            nested.put("preview",new byte[]{74,75});
            send(ns,"details",nested); awaitDecodes(); Handler.flush(); expect("nature_sound",74);
            send(ns,"title","city_at_dawn","cover",new byte[]{76,76}); awaitDecodes();
            send(ns,"title","warmth_in_winter","cover",new byte[]{78,78}); awaitDecodes();
            Handler.flush(); expect("nature_sound",78);
            send(ns,"title","___","playstate",1); expect("nature_sound",78);
            send(ns,"title","spring","cover",new byte[]{80,80}); awaitDecodes();
            send(FM,"frq_total",93.7f); Handler.flush(); expect("radio",0);
            System.out.println("B5.2 nature: 8 title mappings, indirect payload, metadata, no match, rapid switch and FM OK");
            send(AA,"artwork_raw_image",new byte[]{45,45});
            awaitDecodes(); Handler.flush(); expect("android_auto",45);
            send(AA,"artwork_raw_image",new byte[]{65,65}); awaitDecodes();
            send(FM,"frq_total",93.7f,"HDradio_num",1);
            expect("radio",0);
            Handler.tick(); expect("radio",0);
            send(FM,"station_logo",new byte[]{88,44}); Handler.flush(); expect("radio",88);
            send(FM,"frq_total",93.7f,"HDradio_num",1,"broad_name","Super Q");
            expect("radio",88);
            checkRadio(); expect("radio",88);
            send(FM,"frq_total",94.7f); expect("radio",0);
            send(SXM,"channel_no",51,"channel_logo",new byte[]{61,61}); Handler.tick(); expect("sxm",61);
            java.util.List<String> events=android.media.AudioManager.events;
            if(!player.satelliteDiagnostics().contains("Radio granted"))throw new AssertionError("permission check");
            Context.radioGranted=false;
            com.hkmc.media.sxm65h.Manager.denyTune=true;
            player.dispatchMediaCommand(ctx,"media_next"); Handler.flush();
            player.dispatchMediaCommand(ctx,"media_prev"); Handler.flush();
            if(!player.satelliteDiagnostics().contains("Radio denied") || !player.satelliteDiagnostics().contains("SecurityException"))throw new AssertionError(player.satelliteDiagnostics());
            checkRadio();
            if(!events.equals(java.util.Arrays.asList("87/0","87/1","88/0","88/1")))throw new AssertionError("key mismatch "+events);
            events.clear();
            Context.radioGranted=true;
            com.hkmc.media.sxm65h.Manager.denyTune=false;
            player.dispatchMediaCommand(ctx,"media_next"); Handler.flush();
            if(com.hkmc.media.sxm65h.Manager.last!=340)throw new AssertionError("controller next preset");
            send(SXM,"channel_no",340); Handler.tick();expect("sxm",0);
            player.dispatchMediaCommand(ctx,"media_prev"); Handler.flush();
            if(com.hkmc.media.sxm65h.Manager.last!=51)throw new AssertionError("controller prev preset");
            if(!events.isEmpty())throw new AssertionError("duplicate event after tuning");
            System.out.println("B5 granted/denied, FM and SXM mute, no double tune OK");
            send(SXM,"channel_no",52,"channel_logo",new byte[]{52,52}); expect("sxm",0);
            send(AA,"artwork_raw_image",new byte[]{45,45});
            awaitDecodes(); Handler.tick(); expect("android_auto",45);
            checkMedia(AA,"android_auto");
            checkMedia("com.hkmc.audio.usb.widgetupdate","usb_music");
            checkMedia("com.hkmc.dipoaudio.widgetupdate","carplay");
            checkMedia("com.hkmc.audio.btaudio.widgetupdate","bt_audio");
            send(FM,"radio_mode","AM","frq_total",610);
            checkRadio();
            System.out.println("AM mute, Android Auto / USB / CarPlay / BT media fallback OK");
            checkModeRouting();
            checkProjectionCover();
            System.out.println("Passed 12 controller checks including SXM arrows: Android Auto / FM HD1 / FM / SiriusXM / Android Auto and delayed results");
        } finally {player.release();}
    }
    public static void main(String[] args) throws Exception {new SourceSwitchTest().run();}
}
