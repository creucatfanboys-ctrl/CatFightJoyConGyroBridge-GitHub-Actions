package com.catfight.gyrobridge;

oneway interface IEventCallback {
    void onEvent(String line, boolean isLeft);
    void onReaderError(String message);
}
