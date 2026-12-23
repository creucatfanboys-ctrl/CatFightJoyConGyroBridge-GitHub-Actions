package com.catfight.gyrobridge;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.pm.PackageManager;
import rikka.shizuku.Shizuku;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private TextView status;
    private MotionServer server;
    private Process leftProc, rightProc;
    private volatile boolean running = false;
    private final ExecutorService pool = Executors.newFixedThreadPool(3);
    private static final int REQUEST_CODE = 4102;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
        (requestCode, grantResult) -> {
            if (requestCode == REQUEST_CODE) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) startBridge();
                else setStatus("Shizuku permission denied.");
            }
        };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Shizuku.addRequestPermissionResultListener(permissionListener);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(28, 36, 28, 28);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("Cat Fight — Joy-Con 1 Gyro Bridge");
        title.setTextSize(22);
        layout.addView(title);

        status = new TextView(this);
        status.setText("Waiting. Keep Shizuku running and authorize this app.");
        status.setTextSize(15);
        status.setPadding(0, 24, 0, 24);
        layout.addView(status);

        Button start = new Button(this);
        start.setText("Start gyro streaming");
        start.setOnClickListener(v -> requestAndStart());
        layout.addView(start);

        Button stop = new Button(this);
        stop.setText("Stop");
        stop.setOnClickListener(v -> stopBridge());
        layout.addView(stop);

        TextView info = new TextView(this);
        info.setText("Blue / left: /dev/input/event12\\nRed / right: /dev/input/event10\\nWebSocket: ws://127.0.0.1:8765\\nKeep this app open while playing.");
        info.setPadding(0, 24, 0, 0);
        layout.addView(info);
        setContentView(layout);
    }

    private void requestAndStart() {
        if (!Shizuku.pingBinder()) {
            setStatus("Shizuku is not running. Start it, then tap Start again.");
            return;
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            startBridge();
        } else {
            Shizuku.requestPermission(REQUEST_CODE);
        }
    }

    private void startBridge() {
        if (running) return;
        try {
            server = new MotionServer();
            server.start();
            running = true;
            leftProc = Shizuku.newProcess(new String[]{"getevent", "-lt", "/dev/input/event12"}, null, null);
            rightProc = Shizuku.newProcess(new String[]{"getevent", "-lt", "/dev/input/event10"}, null, null);
            pool.execute(() -> readDevice(leftProc, true));
            pool.execute(() -> readDevice(rightProc, false));
            pool.execute(() -> {
                while (running) {
                    try {
                        if (server != null) server.broadcast(MotionState.toJson());
                        Thread.sleep(20);
                    } catch (Exception ignored) {}
                }
            });
            setStatus("Streaming! Blue LEFT + Red RIGHT. Open your Cat Fight HTML and connect gyro bridge.");
        } catch (Exception e) {
            running = false;
            setStatus("Could not start: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            stopBridge();
        }
    }

    private void readDevice(Process process, boolean left) {
        if (process == null) return;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while (running && (line = reader.readLine()) != null) {
                MotionState.accept(line, left);
            }
            if (running) setStatus("A getevent reader stopped. Check the device path and Shizuku permission.");
        } catch (Exception e) {
            if (running) setStatus("Read error: " + e.getMessage());
        }
    }

    private void stopBridge() {
        running = false;
        try { if (leftProc != null) leftProc.destroy(); } catch (Exception ignored) {}
        try { if (rightProc != null) rightProc.destroy(); } catch (Exception ignored) {}
        try { if (server != null) { server.stop(500); server = null; } } catch (Exception ignored) {}
        setStatus("Stopped.");
    }

    private void setStatus(String text) {
        runOnUiThread(() -> { if (status != null) status.setText(text); });
    }

    @Override protected void onDestroy() {
        stopBridge();
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        pool.shutdownNow();
        super.onDestroy();
    }
}
