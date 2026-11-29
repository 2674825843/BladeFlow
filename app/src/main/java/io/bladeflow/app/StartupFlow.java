package io.bladeflow.app;

/** Coordinates a user-requested start across Android's asynchronous permission screens. */
public final class StartupFlow {
    public enum Action { NONE, WAIT, OPEN_SHIZUKU, REQUEST_SHIZUKU, OPEN_OVERLAY, REQUEST_NOTIFICATIONS, START_SERVICE }
    public static final class State {
        final boolean shizuku, permission, overlay, notification;
        public State(boolean s,boolean p,boolean o,boolean n){shizuku=s;permission=p;overlay=o;notification=n;}
    }
    private boolean pending, managerOpened, permissionWaiting, overlayOpened, notificationRequested;
    public boolean pending(){return pending;}
    public void begin(){cancel();pending=true;}
    public void cancel(){pending=managerOpened=permissionWaiting=overlayOpened=notificationRequested=false;}
    public void permissionResult(boolean granted){permissionWaiting=false;if(!granted)cancel();}
    public void overlayResult(boolean granted){if(!granted)cancel();}
    public Action next(State s){
        if(!pending)return Action.NONE;
        if(!s.shizuku){permissionWaiting=false;if(managerOpened)return Action.WAIT;managerOpened=true;return Action.OPEN_SHIZUKU;}
        if(!s.permission){if(permissionWaiting)return Action.WAIT;permissionWaiting=true;return Action.REQUEST_SHIZUKU;}
        if(!s.overlay){if(overlayOpened)return Action.WAIT;overlayOpened=true;return Action.OPEN_OVERLAY;}
        if(!s.notification&&!notificationRequested){notificationRequested=true;return Action.REQUEST_NOTIFICATIONS;}
        pending=false;return Action.START_SERVICE;
    }
    public int save(){return (pending?1:0)|(managerOpened?2:0)|(permissionWaiting?4:0)|(overlayOpened?8:0)|(notificationRequested?16:0);}
    public void restore(int bits){pending=(bits&1)!=0;managerOpened=(bits&2)!=0;permissionWaiting=(bits&4)!=0;overlayOpened=(bits&8)!=0;notificationRequested=(bits&16)!=0;}
}
