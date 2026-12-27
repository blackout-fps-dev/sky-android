package com.sosta.sky;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

public class BubbleService extends Service {

    private WindowManager wm;
    private View bubble;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            if (bubble == null) addBubble();
        } catch (Throwable t) {
            Sky.log("BUBBLE_ERROR " + t.getMessage());
        }
        return START_STICKY;
    }

    private void addBubble() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Sky.log("BUBBLE_NO_PERMISSION");
            stopSelf();
            return;
        }
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        TextView t = new TextView(this);
        t.setText("س");
        t.setTextColor(Color.WHITE);
        t.setTextSize(20);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0xFF1B2340);
        g.setStroke(3, 0xFF2FE0B0);
        t.setBackground(g);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(BubbleService.this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                i.putExtra("listen", true);
                startActivity(i);
            }
        });
        int size = (int) (56 * getResources().getDisplayMetrics().density);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                size, size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        lp.x = 12;
        wm.addView(t, lp);
        bubble = t;
        Sky.log("BUBBLE_ON");
    }

    @Override
    public void onDestroy() {
        try {
            if (wm != null && bubble != null) wm.removeView(bubble);
        } catch (Throwable t) { }
        bubble = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
