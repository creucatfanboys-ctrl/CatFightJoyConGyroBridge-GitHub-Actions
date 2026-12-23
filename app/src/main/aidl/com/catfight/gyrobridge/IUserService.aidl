package com.catfight.gyrobridge;

import com.catfight.gyrobridge.IEventCallback;

interface IUserService {
    void start(IEventCallback callback);
    void stop();
    void destroy() = 16777114;
    void exit() = 16777115;
}
