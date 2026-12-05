package com.w7w.gaming;

interface IInputBridge {
    boolean injectTap(float x, float y) = 1;
    void destroy() = 16777114;
}