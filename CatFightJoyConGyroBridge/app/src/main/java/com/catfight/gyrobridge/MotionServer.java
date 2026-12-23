package com.catfight.gyrobridge;

import java.net.InetSocketAddress;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

public class MotionServer extends WebSocketServer {
    public MotionServer() { super(new InetSocketAddress("127.0.0.1", 8765)); }
    @Override public void onOpen(WebSocket conn, ClientHandshake handshake) {
        conn.send("{\"type\":\"hello\",\"bridge\":\"CatFightJoyCon1\"}");
    }
    @Override public void onClose(WebSocket conn, int code, String reason, boolean remote) {}
    @Override public void onMessage(WebSocket conn, String message) {}
    @Override public void onError(WebSocket conn, Exception ex) {}
    @Override public void onStart() {}
}
