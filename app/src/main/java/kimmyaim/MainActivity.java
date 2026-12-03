package com.kimmyaim;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int REQ_CAP = 1001;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(40, 60, 40, 40);

        TextView tv = new TextView(this);
        tv.setText("1. Tap CAPTURE -> Allow screen recording\n" +
                   "2. Tap ACCESSIBILITY -> aktifkan KimmyAim\n" +
                   "3. Buka MLBB (landscape), pilih Kimmy\n" +
                   "4. Auto-aim akan lock ke musuh terdekat\n\n" +
                   "Skill 2 default: 82% x 85% layar. Ubah di AimService.java kalau nyasar.");
        ll.addView(tv);

        Button cap = new Button(this);
        cap.setText("CAPTURE");
        cap.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
                startActivityForResult(mpm.createScreenCaptureIntent(), REQ_CAP);
            }
        });
        ll.addView(cap);

        Button acc = new Button(this);
        acc.setText("ACCESSIBILITY");
        acc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            }
        });
        ll.addView(acc);

        setContentView(ll);
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onActivityResult(int rq, int rc, Intent data) {
        super.onActivityResult(rq, rc, data);
        if (rq == REQ_CAP && rc == RESULT_OK && data != null) {
            Intent svc = new Intent(this, CaptureService.class);
            svc.putExtra("code", rc);
            svc.putExtra("data", data);
            startForegroundService(svc);
        }
    }
}
