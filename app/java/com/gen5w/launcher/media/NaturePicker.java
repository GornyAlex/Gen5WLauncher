package com.gen5w.launcher.media;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;
import java.util.concurrent.ExecutorService;

/** Opened only through SXM Info while Sounds of Nature is active. Never holds a whole bitmap catalog. */
final class NaturePicker {
    interface Selection {
        boolean current();
        void select(NatureArtwork.Cover item);
    }
    private final Activity activity;
    private final NatureArtwork catalog;
    private final ExecutorService worker;
    private final String title,info;
    private final boolean canChoose;
    private final Selection selection;
    private final LinearLayout row;
    private final TextView status;
    private AlertDialog dialog;
    private volatile boolean closed;
    private int cursor;

    NaturePicker(Activity a,NatureArtwork art,ExecutorService executor,String title,String detail,
                 boolean enabled,Selection callback) {
        activity=a; catalog=art; worker=executor; this.title=title; info=detail;
        canChoose=enabled; selection=callback;
        row=new LinearLayout(a);
        status=new TextView(a);
    }
    void show() {
        LinearLayout body=new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(24,4,24,6);
        status.setText(info);
        status.setMaxLines(4);
        status.setTextSize(16);
        body.addView(status);
        body.addView(row);
        AlertDialog.Builder builder=new AlertDialog.Builder(activity)
            .setTitle("B5.11  •  "+title).setView(body).setNegativeButton("Close",null);
        if (canChoose) builder.setNeutralButton("Auto",(d,w)->choose(null)).setPositiveButton("Next",null);
        dialog=builder.show();
        dialog.setOnDismissListener(d->closed=true);
        if (canChoose) {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v->page());
            page();
        }
    }
    private boolean active() {
        if (closed || activity.isFinishing() || activity.isDestroyed()) return false;
        if (selection.current()) return true;
        dialog.dismiss();
        return false;
    }
    private void choose(NatureArtwork.Cover cover) {
        if (!active()) return;
        dialog.dismiss();
        selection.select(cover);
    }
    private void page() {
        if (!active()) return;
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(false);
        row.removeAllViews();
        final int start=cursor;
        worker.execute(()->{
            if (closed) return;
            Bitmap[] thumbs=new Bitmap[5];
            NatureArtwork.Cover[] covers=new NatureArtwork.Cover[thumbs.length];
            int pos=start,count=0,size=0;
            String note;
            try {
                List<NatureArtwork.Cover> items=catalog.catalog();
                size=items.size();
                while (!closed && count<thumbs.length && pos<size && pos-start<40) {
                    NatureArtwork.Cover cover=items.get(pos++);
                    Bitmap b=cover.read(160);
                    if (b==null) continue;
                    covers[count]=cover;
                    thumbs[count++]=b;
                }
                note=catalog.status();
            } catch (Exception | LinkageError | OutOfMemoryError e) { note=e.getClass().getSimpleName(); }
            final int next=pos>=size ? 0 : pos;
            final String summary=note;
            if (closed) return;
            activity.runOnUiThread(()->{
                if (!active()) return;
                cursor=next;
                status.setText(summary+"\n"+info);
                int height=Math.max(76,Math.min(160,activity.getResources().getDisplayMetrics().heightPixels/5));
                for(int i=0;i<thumbs.length && thumbs[i]!=null;i++) {
                    final NatureArtwork.Cover cover=covers[i];
                    ImageButton button=new ImageButton(activity);
                    button.setImageBitmap(thumbs[i]);
                    button.setContentDescription(cover.label());
                    button.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    button.setOnClickListener(v->choose(cover));
                    row.addView(button,new LinearLayout.LayoutParams(0,height,1));
                }
                dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(next>0 || start>0);
            });
        });
    }
}
