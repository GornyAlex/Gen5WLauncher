package android.graphics;
public class Bitmap {
 public enum Config { ARGB_8888 }
 public enum CompressFormat { PNG }
 public boolean compress(CompressFormat fmt,int quality,java.io.OutputStream out){
  try {
   java.awt.image.BufferedImage im=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_ARGB);
   return javax.imageio.ImageIO.write(im,"png",out);
  } catch(java.io.IOException e){return false;}
 }
 private int w,h;
 public static Bitmap createBitmap(int w,int h, Config c){Bitmap b=new Bitmap(); b.w=w;b.h=h;return b;}
 public boolean isRecycled(){return false;}
 public static Bitmap createScaledBitmap(Bitmap src,int w,int h,boolean filter){return createBitmap(w,h,Config.ARGB_8888);}
 public int getWidth(){return w;}
 public int getHeight(){return h;}
 public int getByteCount(){return w*h*4;}
}
