package com.catfight.gyrobridge;

import org.json.JSONObject;

public final class MotionState {
    private static final Object LOCK = new Object();
    private static final float[][] gyro = new float[2][3];
    private static final float[][] accel = new float[2][3];

    // getevent -lt emits EV_ABS ABS_RX <hex>, etc. Linux input values may be signed 32-bit.
    public static void accept(String line, boolean isLeft) {
        int side = isLeft ? 0 : 1;
        String[] names = {"ABS_X", "ABS_Y", "ABS_Z", "ABS_RX", "ABS_RY", "ABS_RZ"};
        for (int i = 0; i < names.length; i++) {
            int at = line.indexOf(names[i]);
            if (at < 0) continue;
            String tail = line.substring(at + names[i].length()).trim();
            String token = tail.split("\\s+")[0];
            try {
                long parsed = Long.parseUnsignedLong(token.replace("0x", ""), 16);
                int value = (int) parsed;
                synchronized (LOCK) {
                    if (i < 3) accel[side][i] = value;
                    else gyro[side][i - 3] = value;
                }
            } catch (Exception ignored) {}
            return;
        }
    }

    public static String toJson() {
        synchronized (LOCK) {
            try {
                JSONObject root = new JSONObject();
                root.put("type", "joycon-motion");
                root.put("left", sideJson(0));
                root.put("right", sideJson(1));
                return root.toString();
            } catch (Exception e) {
                return "{\"type\":\"joycon-motion\"}";
            }
        }
    }

    private static JSONObject sideJson(int i) throws Exception {
        JSONObject g = new JSONObject();
        // Raw kernel input counts are retained. The HTML bridge sensitivity must be tuned against them.
        g.put("x", gyro[i][0] / 1000.0);
        g.put("y", gyro[i][1] / 1000.0);
        g.put("z", gyro[i][2] / 1000.0);
        JSONObject a = new JSONObject();
        a.put("x", accel[i][0] / 1000.0);
        a.put("y", accel[i][1] / 1000.0);
        a.put("z", accel[i][2] / 1000.0);
        JSONObject side = new JSONObject();
        side.put("gyro", g);
        side.put("accel", a);
        return side;
    }
}
