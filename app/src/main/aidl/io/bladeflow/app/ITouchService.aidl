package io.bladeflow.app;
import io.bladeflow.app.ITouchCallback;
interface ITouchService {
    void start(ITouchCallback callback, boolean watchApps) = 0;
    void stop() = 1;
    void destroy() = 16777114;
}
