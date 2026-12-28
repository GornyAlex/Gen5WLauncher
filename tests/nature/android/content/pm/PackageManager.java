package android.content.pm;
public class PackageManager {
    public final java.util.Map<String,String> apps=new java.util.HashMap<>();
    public ApplicationInfo getApplicationInfo(String pkg,int flags) {
        if(!apps.containsKey(pkg))throw new IllegalArgumentException();
        ApplicationInfo result=new ApplicationInfo();
        result.publicSourceDir=apps.get(pkg);
        return result;
    }
}
