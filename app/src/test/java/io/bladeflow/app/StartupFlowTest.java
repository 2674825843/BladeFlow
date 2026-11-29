package io.bladeflow.app;
import org.junit.Test;
import static org.junit.Assert.*;
import static io.bladeflow.app.StartupFlow.Action.*;
public class StartupFlowTest {
    private StartupFlow.State state(boolean s,boolean p,boolean o,boolean n){return new StartupFlow.State(s,p,o,n);}
    @Test public void preparedPhoneStartsInOneActionAndOnlyOnce(){StartupFlow f=new StartupFlow();f.begin();assertEquals(START_SERVICE,f.next(state(true,true,true,true)));assertFalse(f.pending());assertEquals(NONE,f.next(state(true,true,true,true)));}
    @Test public void firstUseContinuesAcrossAllAuthorizations(){StartupFlow f=new StartupFlow();f.begin();assertEquals(OPEN_SHIZUKU,f.next(state(false,false,false,false)));assertEquals(WAIT,f.next(state(false,false,false,false)));assertEquals(REQUEST_SHIZUKU,f.next(state(true,false,false,false)));assertEquals(WAIT,f.next(state(true,false,false,false)));f.permissionResult(true);assertEquals(OPEN_OVERLAY,f.next(state(true,true,false,false)));assertEquals(WAIT,f.next(state(true,true,false,false)));f.overlayResult(true);assertEquals(REQUEST_NOTIFICATIONS,f.next(state(true,true,true,false)));assertEquals(START_SERVICE,f.next(state(true,true,true,false)));}
    @Test public void shizukuDenialCancelsAndNeverStarts(){StartupFlow f=new StartupFlow();f.begin();assertEquals(REQUEST_SHIZUKU,f.next(state(true,false,true,true)));f.permissionResult(false);assertFalse(f.pending());assertEquals(NONE,f.next(state(true,true,true,true)));}
    @Test public void overlayDenialCancelsAndDoesNotLoopBackToSettings(){StartupFlow f=new StartupFlow();f.begin();assertEquals(OPEN_OVERLAY,f.next(state(true,true,false,true)));f.overlayResult(false);assertEquals(NONE,f.next(state(true,true,false,true)));}
    @Test public void cancellationPreventsDelayedAutoStart(){StartupFlow f=new StartupFlow();f.begin();f.next(state(false,false,true,true));f.cancel();assertEquals(NONE,f.next(state(true,true,true,true)));}
    @Test public void activityRecreationDoesNotDuplicatePermissionRequests(){StartupFlow f=new StartupFlow();f.begin();assertEquals(REQUEST_SHIZUKU,f.next(state(true,false,true,true)));StartupFlow restored=new StartupFlow();restored.restore(f.save());assertEquals(WAIT,restored.next(state(true,false,true,true)));restored.permissionResult(true);assertEquals(START_SERVICE,restored.next(state(true,true,true,true)));}
    @Test public void activityRecreationAfterOverlayGrantContinues(){StartupFlow f=new StartupFlow();f.begin();assertEquals(OPEN_OVERLAY,f.next(state(true,true,false,true)));StartupFlow restored=new StartupFlow();restored.restore(f.save());assertEquals(START_SERVICE,restored.next(state(true,true,true,true)));}
    @Test public void disconnectedShizukuPermissionRequestCanBeRetried(){StartupFlow f=new StartupFlow();f.begin();assertEquals(REQUEST_SHIZUKU,f.next(state(true,false,true,true)));assertEquals(OPEN_SHIZUKU,f.next(state(false,false,true,true)));assertEquals(REQUEST_SHIZUKU,f.next(state(true,false,true,true)));}
}
