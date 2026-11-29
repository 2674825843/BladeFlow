package io.bladeflow.app;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.PixelFormat;
import android.hardware.input.InputManager;
import android.os.*;
import android.util.DisplayMetrics;
import android.view.*;
import java.util.*;
import rikka.shizuku.Shizuku;

public final class OverlayService extends Service {
    public static volatile boolean running;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private WindowManager wm; private TrailView view; private Prefs prefs;private ITouchService engine;
    private boolean bound,screen=true,allowed=true,paused; private String scope="all",top="";private Set<String> packages=Collections.emptySet();
    private Shizuku.UserServiceArgs args;private final int[] location=new int[2];private int extraRotation;private boolean flipX,flipY;
    private final Shizuku.OnBinderDeadListener dead=()->handler.post(()->{status("Shizuku 已断开，请启动 Shizuku 后重新开启刀光");stopSelf();});
    private final ITouchCallback callback=new ITouchCallback.Stub(){
        @Override public void onFrame(int[] ids,float[] xs,float[] ys,boolean[] down){
            handler.post(()->{
                if(view==null||!screen||!allowed||paused||((KeyguardManager)getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked())return;
                DisplayMetrics real=new DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(real);view.getLocationOnScreen(location);
                int rotation=(wm.getDefaultDisplay().getRotation()+extraRotation)&3;
                for(int i=0;i<ids.length;i++){float[] p=RawTouchParser.rotate(xs[i],ys[i],rotation);if(flipX)p[0]=1-p[0];if(flipY)p[1]=1-p[1];view.point(ids[i],p[0]*real.widthPixels-location[0],p[1]*real.heightPixels-location[1],down[i]);}
            });
        }
        @Override public void onStatus(String message){handler.post(()->status(message));}
        @Override public void onTopApp(String packageName){handler.post(()->{top=packageName;boolean next=scope.equals("all")||(!top.isEmpty()&&(scope.equals("only")==packages.contains(top)));if(allowed!=next){allowed=next;if(view!=null)view.clear();}});}
    };
    private final ServiceConnection connection=new ServiceConnection(){
        @Override public void onServiceConnected(ComponentName name,IBinder binder){engine=ITouchService.Stub.asInterface(binder);try{engine.start(callback,!scope.equals("all"));status("触摸引擎连接成功，正在检测触摸屏…");}catch(Exception e){status("连接失败："+e.getMessage());stopSelf();}}
        @Override public void onServiceDisconnected(ComponentName n){engine=null;status("触摸引擎断开，请重新启动");stopSelf();}
    };
    private final BroadcastReceiver screenReceiver=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){screen=!Intent.ACTION_SCREEN_OFF.equals(i.getAction());if(view!=null)view.clear();}};
    @Override public void onCreate(){super.onCreate();prefs=new Prefs(this);wm=(WindowManager)getSystemService(WINDOW_SERVICE);Shizuku.addBinderDeadListener(dead);IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_USER_PRESENT);registerReceiver(screenReceiver,f);}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        String action=intent==null?"":intent.getAction();
        if("stop".equals(action)){stopSelf();return START_NOT_STICKY;}
        if("pause".equals(action)){paused=!paused;if(view!=null)view.clear();notification();return START_NOT_STICKY;}
        if("refresh".equals(action)&&view!=null){load();return START_NOT_STICKY;}
        try{
            if(!android.provider.Settings.canDrawOverlays(this)||!Shizuku.pingBinder()||Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){status("请先完成 Shizuku 和悬浮窗授权");stopSelf();return START_NOT_STICKY;}
            notification();
            if(view==null){
                view=new TrailView(this,false);WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED|WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
                lp.gravity=Gravity.TOP|Gravity.LEFT;lp.alpha=.75f;
                if(Build.VERSION.SDK_INT>=31)lp.alpha=Math.min(.75f,getSystemService(InputManager.class).getMaximumObscuringOpacityForTouch());
                if(Build.VERSION.SDK_INT>=28)lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                wm.addView(view,lp);load();
                args=new Shizuku.UserServiceArgs(new ComponentName(this,TouchUserService.class)).tag("bladeflow-input").version(1).daemon(false).processNameSuffix("touch");
                bound=true;Shizuku.bindUserService(args,connection);running=true;
            }
        }catch(Exception e){status("启动失败："+e.getClass().getSimpleName()+" · "+e.getMessage());stopSelf();}
        return START_NOT_STICKY;
    }
    private void load(){
        boolean wasWatching=!scope.equals("all");
        view.effect(prefs.renderedEffect());scope=prefs.raw().getString("scope","all");packages=new HashSet<>(prefs.raw().getStringSet("packages",Collections.emptySet()));allowed=scope.equals("all")||(!top.isEmpty()&&(scope.equals("only")==packages.contains(top)));
        view.region(prefs.raw().getFloat("left",0),prefs.raw().getFloat("top",0),prefs.raw().getFloat("right",1),prefs.raw().getFloat("bottom",1));extraRotation=prefs.raw().getInt("rotation",0);flipX=prefs.raw().getBoolean("flipX",false);flipY=prefs.raw().getBoolean("flipY",false);
        if(engine!=null&&wasWatching!=!scope.equals("all"))try{engine.start(callback,!scope.equals("all"));}catch(Exception e){status("刷新失败，请重新启动");}
    }
    private void status(String s){prefs.raw().edit().putString("status",s).apply();}
    private void notification(){
        NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("trails","刀光运行状态",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,OverlayService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent pause=PendingIntent.getService(this,2,new Intent(this,OverlayService.class).setAction("pause"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n=new Notification.Builder(this,"trails").setSmallIcon(io.bladeflow.app.R.drawable.ic_notification).setContentTitle(paused?"刀光已暂停":"刀光正在运行").setContentText("点击打开设置 · 随时暂停或停止").setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,paused?"继续":"暂停",pause).build()).addAction(new Notification.Action.Builder(null,"停止",stop).build()).build();
        if(Build.VERSION.SDK_INT>=34)startForeground(17,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);else startForeground(17,n);
    }
    @Override public void onDestroy(){running=false;Shizuku.removeBinderDeadListener(dead);try{unregisterReceiver(screenReceiver);}catch(Exception ignored){}if(engine!=null)try{engine.stop();}catch(Exception ignored){}if(bound&&args!=null)try{Shizuku.unbindUserService(args,connection,true);}catch(Exception ignored){}if(view!=null)try{wm.removeViewImmediate(view);}catch(Exception ignored){}view=null;handler.removeCallbacksAndMessages(null);super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
