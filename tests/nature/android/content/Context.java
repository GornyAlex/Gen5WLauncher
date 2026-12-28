package android.content;
public class Context {
    public final android.content.pm.PackageManager pm=new android.content.pm.PackageManager();
    public android.content.pm.PackageManager getPackageManager(){return pm;}
    public final java.util.Map<String,String> prefs=new java.util.HashMap<>();
    public SharedPreferences getSharedPreferences(String name,int mode) {
        return (SharedPreferences)java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class[]{SharedPreferences.class,SharedPreferences.Editor.class}, (obj,m,args)->{
                if("edit".equals(m.getName()))return obj;
                if("getString".equals(m.getName()))return prefs.get(args[0]);
                if("putString".equals(m.getName())){prefs.put((String)args[0],(String)args[1]);return obj;}
                if("apply".equals(m.getName()))return null;
                throw new AssertionError(m);
            });
    }
}
