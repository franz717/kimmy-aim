package com.kimmyaim;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;

import java.nio.ByteBuffer;

public class CaptureService extends Service {
    public static volatile ImageReader reader;
    public static volatile int width, height;
    private MediaProjection projection;
    private VirtualDisplay display;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_STICKY;

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("kim", "KimmyAim", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
            Notification n = new Notification.Builder(this, "kim")
                    .setContentTitle("KimmyAim aktif")
                    .setSmallIcon(android.R.drawable.ic_menu_compass)
                    .build();
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            } else {
                startForeground(1, n);
            }
        }

        int code = intent.getIntExtra("code", 0);
        @SuppressWarnings("deprecation")
        Intent data = intent.getParcelableExtra("data");

        DisplayMetrics dm = getResources().getDisplayMetrics();
        width = dm.widthPixels;
        height = dm.heightPixels;
        int density = dm.densityDpi;

        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2);

        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        projection = mpm.getMediaProjection(code, data);
        if (projection == null) return START_STICKY;

        display = projection.createVirtualDisplay("kimcap", width, height, density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.getSurface(), null, null);
        return START_STICKY;
    }

    public static Bitmap grab() {
        if (reader == null) return null;
        Image img = reader.acquireLatestImage();
        if (img == null) return null;
        try {
            Image.Plane p = img.getPlanes()[0];
            ByteBuffer buf = p.getBuffer();
            int pxStride = p.getPixelStride();
            int rowStride = p.getRowStride();
            int rowPad = rowStride - pxStride * width;
            Bitmap padded = Bitmap.createBitmap(width + rowPad / pxStride, height, Bitmap.Config.ARGB_8888);
            padded.copyPixelsFromBuffer(buf);
            Bitmap out = Bitmap.createBitmap(padded, 0, 0, width, height);
            padded.recycle();
            return out;
        } catch (Exception e) {
            return null;
        } finally {
            img.close();
        }
    }

    @Override
    public void onDestroy() {
        if (display != null) display.release();
        if (projection != null) projection.stop();
        super.onDestroy();
    }
}
