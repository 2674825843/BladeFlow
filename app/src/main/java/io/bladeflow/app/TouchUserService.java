package io.bladeflow.app;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/** Read-only shell input service. Never grabs, injects or modifies input. */
public final class TouchUserService extends ITouchService.Stub {
    private volatile boolean running; private volatile ITouchCallback callback;
    private final Set<Process> processes=ConcurrentHashMap.newKeySet();
    private ExecutorService executor;
    public TouchUserService(){}
    @Override public synchronized void start(ITouchCallback c,boolean watchApps){
        stop(); callback=c;running=true;executor=Executors.newCachedThreadPool();
        try{c.asBinder().linkToDeath(()->{stop();System.exit(0);},0);}catch(Exception ignored){}
        executor.submit(this::readInput);if(watchApps)executor.submit(this::watchTop);
    }
    private Process launch(String... command)throws IOException {Process p=new ProcessBuilder(command).redirectErrorStream(true).start();processes.add(p);return p;}
    private String output(String... command)throws Exception {
        Process p=launch(command); ByteArrayOutputStream out=new ByteArrayOutputStream();
        Future<?> timeout=CompletableFuture.runAsync(()->{try{if(!p.waitFor(4,TimeUnit.SECONDS))p.destroy();}catch(InterruptedException e){Thread.currentThread().interrupt();}});
        try(InputStream in=p.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1&&out.size()<2097152)out.write(b,0,n);}finally{p.destroy();processes.remove(p);timeout.cancel(true);}return out.toString("UTF-8");
    }
    private void status(String text){try{ITouchCallback c=callback;if(c!=null)c.onStatus(text);}catch(Exception e){stop();}}
    private void readInput(){
        try{
            String info=output("/system/bin/getevent","-lp");
            List<RawTouchParser.Device> devices=RawTouchParser.devices(info);
            if(devices.isEmpty()){status("无法读取触摸设备。请检查 Shizuku 权限、ColorOS 的“禁止权限监控”设置。诊断："+info.substring(0,Math.min(220,info.length())));return;}
            RawTouchParser.Device d=devices.get(0);
            for(RawTouchParser.Device candidate:devices)if(!candidate.name.toLowerCase(Locale.ROOT).contains("touchpad")&&!candidate.name.toLowerCase(Locale.ROOT).contains("stylus")){d=candidate;break;}
            status("触摸引擎就绪 · "+d.name+" · "+d.maxX+" × "+d.maxY);
            RawTouchParser parser=new RawTouchParser(d,(ids,xs,ys,down)->{try{ITouchCallback c=callback;if(c!=null&&running)c.onFrame(ids,xs,ys,down);}catch(Exception e){stop();}});
            Process p=launch("/system/bin/getevent","-l",d.path);
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(p.getInputStream()))){String line;while(running&&(line=reader.readLine())!=null)parser.line(line);}
            finally {p.destroy();processes.remove(p);}
            if(running)status("触摸监听已中断，请返回应用重新启动。");
        }catch(Exception e){if(running)status("触摸引擎失败："+e.getClass().getSimpleName()+" · "+e.getMessage());}
    }
    private void watchTop(){
        Pattern p=Pattern.compile("(?:topResumedActivity|mResumedActivity|ResumedActivity)[^\\n]*? ([a-zA-Z0-9_.]+)/");String last="";
        while(running&&!Thread.currentThread().isInterrupted()){
            try {
                String text=output("/system/bin/dumpsys","activity","activities");Matcher m=p.matcher(text);String top="";
                if(m.find())top=m.group(1);
                if(!top.equals(last)){last=top;ITouchCallback c=callback;if(c!=null)c.onTopApp(top);}
                Thread.sleep(650);
            }catch(InterruptedException e){Thread.currentThread().interrupt();break;}catch(Exception e){try{ITouchCallback c=callback;if(c!=null)c.onTopApp("");}catch(Exception ignored){}try{Thread.sleep(1000);}catch(InterruptedException x){break;}}
        }
    }
    @Override public synchronized void stop(){running=false;for(Process p:processes)p.destroy();processes.clear();if(executor!=null){executor.shutdownNow();executor=null;}callback=null;}
    @Override public void destroy(){stop();System.exit(0);}
}
