package com.gen5w.launcher.ipc;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;

public final class HybridEconomy {
    public interface Reader { Integer read(int tag); }
    public static final String AVG="hev.average", NOW="hev.secondary", TITLE="hev.secondary_label", TIME="hev.sample_ms";
    public static final String MISSING="--";
    private final Map<String,Integer> flags;
    public final int unit, avg, avgD, drive, driveD, instant, instantD, instantU;
    public static Map<String,Integer> discover() {
        Map<String,Integer> out = new TreeMap<String,Integer>();
        try {
            Class<?> cls = Class.forName("com.hkmc.hev.HEVManager$HEVFlag");
            for(Field f : cls.getFields()){
                if(f.getType()!=int.class || !Modifier.isStatic(f.getModifiers())) continue;
                String key=f.getName().toUpperCase(Locale.US);
                if(!key.matches(".*(FCI|FCL|FCU|ECON|FUEL|MILEAGE|CONSUM|EFFICI|INSTANT|DISPLAY_SOC).*"))continue;
                try {out.put(key, f.getInt(null));} catch(Exception ignored){}
            }
        } catch(Exception ignored){} catch(LinkageError ignored){}
        return out;
    }
    public HybridEconomy(Map<String,Integer> names){
        flags = new TreeMap<String,Integer>(names);
        unit=id("AVG_FCU"); avg=id("AVG_FCI","AVG_FCL");
        avgD=id("AVG_FCL_DIGIT","AVG_FCI_DIGIT");
        drive=id("AVG_FCL_DRIVE_INFO","AVG_FCI_DRIVE_INFO");
        driveD=id("AVG_FCI_DIGIT","AVG_FCL_DRIVE_INFO_DIGIT");
        int v=-1, d=-1, u=-1;
        for(String s:new String[]{"INSTANT_FCI","INST_FCI","INSTANTANEOUS_FCI","INSTANT_FCL","INST_FCL","INSTANT_FUEL_ECONOMY","INSTANT_MPG","INST_MPG"}){
            if(id(s)<0 || id(s+"_DIGIT")<0) continue;
            v=id(s); d=id(s+"_DIGIT");
            u=s.endsWith("MPG")?-2:id(s+"_UNIT",s.replace("_FCI","_FCU").replace("_FCL","_FCU")+"_UNIT","INSTANT_FCU","INST_FCU");
            if(u!=-1)break;
            v=d=-1;
        }
        instant=v; instantD=d; instantU=u;
    }
    private int id(String... keys){
        for(String k:keys){Integer v=flags.get(k); if(v!=null && v>=0 && v<=65535)return v;}
        return -1;
    }
    public static String format(Integer value,Integer digits,Integer units){
        if(value==null || digits==null || units==null || (units!=2 && units!=3)
                || value<0 || value>999 || (digits!=0 && digits!=1))return MISSING;
        return (digits==1?Integer.toString(value):value/10+"."+value%10)+" MPG";
    }
    private static Integer get(Reader r,int id){
        if(id<0)return null;
        try{return r.read(id);}catch(RuntimeException e){return null;}catch(LinkageError e){return null;}
    }
    public void sample(Reader r,Map<String,String> out,long ms){
        Integer u=get(r,unit);
        String mean=format(get(r,avg),get(r,avgD),u);
        String second=MISSING, label="Instant";
        if(instant>=0){
            Integer iu=instantU==-2?Integer.valueOf(2):get(r,instantU);
            second=format(get(r,instant),get(r,instantD),iu);
        }else if(drive>=0 && driveD>=0){
            label="Drive Avg";
            second=format(get(r,drive),get(r,driveD),u);
        }
        out.put(AVG,mean);out.put(NOW,second);out.put(TITLE,label);out.put(TIME,Long.toString(ms));
    }
    public static void expire(Map<String,String> values,long ms){
        String time=values.get(TIME);
        if(time==null && !values.containsKey(AVG) && !values.containsKey(NOW))return;
        try{long last=Long.parseLong(time);if(last>=0 && ms>=last && ms-last<=3500L)return;}catch(NumberFormatException ignored){}
        values.remove(AVG);values.remove(NOW);values.remove(TIME);
    }
}
