package com.catfight.gyrobridge;

import android.app.Activity;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import rikka.shizuku.Shizuku;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private TextView status;
    private MotionServer server;
    private volatile boolean running = false;
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private static final int REQUEST_CODE = 4102;
    private IUserService userService;
    private boolean serviceBound;
    private Shizuku.UserServiceArgs serviceArgs;

    private final IEventCallback.Stub eventCallback = new IEventCallback.Stub() {
        @Override public void onEvent(String line, boolean isLeft) {
            MotionState.accept(line, isLeft);
        }
        @Override public void onReaderError(String message) {
            setStatus(message);
        }
    };

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            userService = IUserService.Stub.asInterface(binder);
            try {
                userService.start(eventCallback);
                setStatus("Streaming IMU: Blue LEFT (event12) + Red RIGHT (event10). Connect the game HTML.");
            } catch (RemoteException e) {
                setStatus("Could not start IMU readers: " + e.getMessage());
                stopBridge();
            }
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            userService = null;
            if (running) setStatus("Shizuku UserService disconnected.");
        }
    };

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
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) startBridge();
        else Shizuku.requestPermission(REQUEST_CODE);
    }

    private void startBridge() {
        if (running) return;
        try {
            server = new MotionServer();
            server.start();
            running = true;
            serviceArgs = new Shizuku.UserServiceArgs(
                    new ComponentName(getPackageName(), JoyConUserService.class.getName()))
                    .daemon(false).debuggable(false).processNameSuffix("joycon_gyro").version(1);
            Shizuku.bindUserService(serviceArgs, serviceConnection);
            serviceBound = true;
            pool.execute(() -> {
                while (running) {
                    try {
                        MotionServer current = server;
                        if (current != null) current.broadcast(MotionState.toJson());
                        Thread.sleep(20);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    } catch (Exception ignored) { }
                }
            });
            setStatus("Starting Shizuku service...");
        } catch (Exception e) {
            setStatus("Could not start: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            stopBridge();
        }
    }

    private synchronized void stopBridge() {
        running = false;
        try { if (userService != null) userService.stop(); } catch (Exception ignored) { }
        userService = null;
        if (serviceArgs != null && serviceBound) {
            try { Shizuku.unbindUserService(serviceArgs, serviceConnection, true); } catch (Exception ignored) { }
        }
        serviceBound = false;
        try { if (server != null) { server.stop(500); server = null; } } catch (Exception ignored) { }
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
