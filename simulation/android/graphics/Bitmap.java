package android.graphics;
public class Bitmap {
 public enum Config { ARGB_8888 }
 private int w,h;
 public static Bitmap createBitmap(int w,int h, Config c){Bitmap b=new Bitmap(); b.w=w;b.h=h;return b;}
 public boolean isRecycled(){return false;}
 public static Bitmap createScaledBitmap(Bitmap src,int w,int h,boolean filter){return createBitmap(w,h,Config.ARGB_8888);}
 public int getWidth(){return w;}
 public int getHeight(){return h;}
 public int getByteCount(){return w*h*4;}
}
