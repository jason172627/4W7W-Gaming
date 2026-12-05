package com.w7w.gaming;

interface IInputBridge {
    boolean injectTap(float x, float y) = 1;
    boolean injectDown(float x, float y, long downTime) = 2;
    boolean injectUp(float x, float y, long downTime) = 3;
    void destroy() = 16777114;
}