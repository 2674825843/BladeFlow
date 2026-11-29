package io.bladeflow.app;
oneway interface ITouchCallback {
    void onFrame(in int[] ids, in float[] xs, in float[] ys, in boolean[] downs);
    void onStatus(String message);
    void onTopApp(String packageName);
}
