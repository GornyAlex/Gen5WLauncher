package android.graphics;
public class BitmapFactory {
    public static class Options {
        public boolean inJustDecodeBounds;
        public int inSampleSize,outWidth,outHeight;
    }
    public static Bitmap decodeStream(java.io.InputStream input,Rect rect, Options o) throws Exception {
        java.awt.image.BufferedImage img=javax.imageio.ImageIO.read(input);
        if(img==null)return null;
        o.outWidth=img.getWidth();o.outHeight=img.getHeight();
        if(o.inJustDecodeBounds)return null;
        return Bitmap.createBitmap(o.outWidth/o.inSampleSize,o.outHeight/o.inSampleSize,Bitmap.Config.ARGB_8888);
    }
}
