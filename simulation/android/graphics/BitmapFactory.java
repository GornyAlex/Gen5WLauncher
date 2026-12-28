package android.graphics;
public final class BitmapFactory {
    public static class Options {
        public boolean inJustDecodeBounds;
        public int outWidth, outHeight;
    }
    // Match the two-byte fake image format used in simulation/render/AssetResolver.
    public static Bitmap decodeByteArray(byte[] data, int offset, int count, Options opts) {
        if (count>=2 && data[offset]>0 && data[offset+1]>0) {
            opts.outWidth=data[offset];
            opts.outHeight=data[offset+1];
        } else opts.outWidth=opts.outHeight=-1;
        return null;
    }
}
