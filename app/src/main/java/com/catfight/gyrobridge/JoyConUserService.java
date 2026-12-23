package com.catfight.gyrobridge;

import android.os.RemoteException;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/** Runs inside Shizuku's privileged UserService process. */
public final class JoyConUserService extends IUserService.Stub {
    private volatile boolean running;
    private Process leftProcess;
    private Process rightProcess;
    private Thread leftThread;
    private Thread rightThread;
    private IEventCallback callback;

    public JoyConUserService() { }

    @Override
    public synchronized void start(IEventCallback eventCallback) throws RemoteException {
        stopReaders();
        callback = eventCallback;
        running = true;
        leftProcess = startReader("/dev/input/event12", true);
        rightProcess = startReader("/dev/input/event10", false);
    }

    private Process startReader(String path, boolean isLeft) {
        try {
            Process process = new ProcessBuilder("getevent", "-lt", path)
                    .redirectErrorStream(true).start();
            Thread thread = new Thread(() -> readLoop(process, isLeft),
                    isLeft ? "joycon-blue-left" : "joycon-red-right");
            thread.setDaemon(true);
            thread.start();
            if (isLeft) leftThread = thread; else rightThread = thread;
            return process;
        } catch (Exception e) {
            notifyError(path + ": " + e.getMessage());
            return null;
        }
    }

    private void readLoop(Process process, boolean isLeft) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while (running && (line = reader.readLine()) != null) {
                IEventCallback cb = callback;
                if (cb != null) cb.onEvent(line, isLeft);
            }
            if (running) notifyError((isLeft ? "Blue/left" : "Red/right") + " IMU reader stopped.");
        } catch (Exception e) {
            if (running) notifyError("IMU read error: " + e.getMessage());
        }
    }

    private void notifyError(String message) {
        try { if (callback != null) callback.onReaderError(message); }
        catch (RemoteException ignored) { }
    }

    @Override public synchronized void stop() { stopReaders(); }

    private void stopReaders() {
        running = false;
        try { if (leftProcess != null) leftProcess.destroy(); } catch (Exception ignored) { }
        try { if (rightProcess != null) rightProcess.destroy(); } catch (Exception ignored) { }
        leftProcess = null;
        rightProcess = null;
        leftThread = null;
        rightThread = null;
    }

    @Override public void destroy() { stopReaders(); System.exit(0); }
    @Override public void exit() { destroy(); }
}
