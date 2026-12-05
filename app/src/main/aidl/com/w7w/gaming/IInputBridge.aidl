package com.w7w.gaming;

interface IInputBridge {
    boolean injectTap(float x, float y) = 1;
    boolean injectDown(int keyCode, float x, float y, long downTime) = 2;
    boolean injectUp(int keyCode, float x, float y, long downTime) = 3;
    boolean injectMove(int keyCode, float x, float y) = 4;
    void destroy() = 16777114;
}