package com.gen5w.launcher.media;

import java.util.Locale;
import java.util.regex.Pattern;

/** Match complete scene names or tokens. Never infer an album from its position in a playlist. */
final class NatureIndex {
    static final String[] APPS = {
        "com.hkmc.av.app.naturesound", "com.mobis.splitscreen.right", "com.android.launcher3"
    };
    private static final String[][] SCENES = {
        {"livelyforest","forest","woods"},
        {"onasailingship","sailingship","sailing","ship","sailboat","yacht"},
        {"cityatdawn","citydawn","dawncity","morningcity","citymorning","city","dawn"},
        {"experiencetheuniverse","universe","cosmos","space","galaxy"},
        {"harbingersofspring","spring"},
        {"asummernightsrest","summernight","summer"},
        {"autumnsentiments","autumn","fall"},
        {"warmthinwinter","winter"},
        {"calmseawaves","seawaves","seawave","sea","ocean","waves"},
        {"rainyday","rain","rainy"},
        {"openaircafe","cafe","coffee"},
        {"warmfireplace","fireplace","campfire"},
        {"snowyvillage","snowvillage","snow"}
    };
    private static final Pattern SEPARATORS = Pattern.compile("[^a-z0-9]+");
    private static final Pattern CONTROL = Pattern.compile("_(btn|button|ic|icon|indicator|thumbbar|seekbar|arrow|progress|pressed|disabled|focus|selector|tab|mask|dim|shadow|logo|splash)_");
    private static final Pattern NATURE = Pattern.compile("_(nature|naturesound|naturesounds|soundofnature|soundsofnature|ns|ambient|soundscape|natural)_");
    private static final Pattern COVER = Pattern.compile("_(art|album|artwork|albumart|cover|thumbnail|thumb|poster|jacket)_");
    private static final Pattern EXT = Pattern.compile(".*\\.(jpg|jpeg|webp|png|bmp)$");

    static String key(String text) {
        String name = SEPARATORS.matcher(text.toLowerCase(Locale.US)).replaceAll("");
        for (String[] group : SCENES) for (String alias : group)
            if (alias.equals(name)) return group[0];
        return name;
    }
    static String tokens(String path) {
        int end = path.lastIndexOf('.');
        String stem = end > 0 ? path.substring(0,end) : path;
        return "_" + SEPARATORS.matcher(stem.toLowerCase(Locale.US)).replaceAll("_") + "_";
    }
    static boolean candidate(int app, String path) {
        String low = path.toLowerCase(Locale.US);
        if (!(low.startsWith("assets/") || low.startsWith("res/drawable") ||
              low.startsWith("res/raw") || low.startsWith("res/mipmap")) ||
              low.endsWith(".9.png") || !EXT.matcher(low).matches()) return false;
        String name = tokens(path);
        if (CONTROL.matcher(name).find()) return false;
        return app == 0 || NATURE.matcher(name).find() || named(name) != null;
    }
    private static String named(String name) {
        String flat = name.replace("_","");
        for (String[] group : SCENES) if (flat.contains(group[0])) return group[0];
        for (String[] group : SCENES) for (String alias : group)
            if (name.contains("_"+alias+"_")) return group[0];
        return null;
    }
    static int priority(String path) {
        String name = tokens(path);
        if (COVER.matcher(name).find()) return 3;
        if (name.contains("_bg_") || name.contains("_background_") || name.contains("_blur_")) return 0;
        return NATURE.matcher(name).find() ? 2 : 1;
    }
    static boolean matches(int app,String path,String scene) {
        if (scene.length()<3 || scene.equals("soundsofnature")) return false;
        String name = tokens(path);
        if (name.replace("_","").contains(scene)) return true;
        return (app==0 || NATURE.matcher(name).find()) &&
                (scene.equals(named(name)) || name.contains("_"+scene+"_"));
    }
}
