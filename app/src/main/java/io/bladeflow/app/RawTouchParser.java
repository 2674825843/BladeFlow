package io.bladeflow.app;

import java.util.*;
import java.util.regex.*;

/** Linux Protocol B parser. Pure Java, also exercised by host tests. */
public final class RawTouchParser {
    public interface Listener { void frame(int[] ids, float[] xs, float[] ys, boolean[] downs); }
    public static final class Device {
        public String path, name="Touchscreen";
        public int minX, maxX, minY, maxY;
        boolean x,y;
    }
    public static List<Device> devices(String text) {
        List<Device> out=new ArrayList<>(); Device d=null;
        Pattern range=Pattern.compile("(?:ABS_MT_POSITION_([XY])|003([56]))\\s*:.*?min\\s+(-?\\d+),\\s*max\\s+(-?\\d+)");
        for(String line:text.split("\\n")) {
            if(line.contains("add device ")) { if(d!=null&&d.x&&d.y) out.add(d); d=new Device(); Matcher p=Pattern.compile("/dev/input/event\\d+").matcher(line); if(p.find())d.path=p.group(); }
            if(d==null)continue;
            if(line.trim().startsWith("name:"))d.name=line.substring(line.indexOf(':')+1).replace("\"","").trim();
            Matcher m=range.matcher(line); if(m.find()) {
                boolean x="X".equals(m.group(1))||"5".equals(m.group(2));
                if(x){d.minX=Integer.parseInt(m.group(3));d.maxX=Integer.parseInt(m.group(4));d.x=true;}
                else {d.minY=Integer.parseInt(m.group(3));d.maxY=Integer.parseInt(m.group(4));d.y=true;}
            }
        }
        if(d!=null&&d.x&&d.y)out.add(d); out.removeIf(v->v.path==null||v.maxX<=v.minX||v.maxY<=v.minY); return out;
    }
    private final Device device; private final Listener listener;
    private int slot=0; private final int[] tracking=new int[32], x=new int[32],y=new int[32];
    private final boolean[] active=new boolean[32],released=new boolean[32],dirty=new boolean[32],hasX=new boolean[32],hasY=new boolean[32];
    public RawTouchParser(Device d, Listener l){device=d;listener=l;Arrays.fill(tracking,-1);}
    public void line(String line) {
        String[] t=line.trim().split("\\s+"); if(t.length<3)return;
        String type=t[t.length-3], code=t[t.length-2], raw=t[t.length-1];
        int v;try{v=(int)Long.parseLong(raw,16);}catch(Exception e){return;}
        if(type.equals("EV_ABS")||type.equals("0003")) {
            if(code.equals("ABS_MT_SLOT")||code.equals("002f")){slot=(v>=0&&v<32)?v:-1;return;}
            if(slot<0)return;
            if(code.equals("ABS_MT_TRACKING_ID")||code.equals("0039")) {
                if(v==-1){released[slot]=active[slot];active[slot]=false;}
                else {tracking[slot]=v;active[slot]=true;}
                dirty[slot]=true;
            } else if(code.equals("ABS_MT_POSITION_X")||code.equals("0035")){x[slot]=v;hasX[slot]=true;dirty[slot]=true;}
            else if(code.equals("ABS_MT_POSITION_Y")||code.equals("0036")){y[slot]=v;hasY[slot]=true;dirty[slot]=true;}
        } else if((type.equals("EV_SYN")||type.equals("0000"))&&(code.equals("SYN_DROPPED")||code.equals("0003"))) {
            for(int i=0;i<32;i++){released[i]=active[i];active[i]=false;dirty[i]=true;} emit();
        } else if((type.equals("EV_SYN")||type.equals("0000"))&&(code.equals("SYN_REPORT")||code.equals("0000")))emit();
    }
    private void emit(){
        int count=0;for(int i=0;i<32;i++)if(dirty[i]&&(active[i]||released[i])&&hasX[i]&&hasY[i])count++;
        if(count==0)return;
        int[] ids=new int[count];float[] xs=new float[count],ys=new float[count];boolean[] down=new boolean[count];int n=0;
        for(int i=0;i<32;i++)if(dirty[i]&&(active[i]||released[i])&&hasX[i]&&hasY[i]) {
            ids[n]=i;xs[n]=norm(x[i],device.minX,device.maxX);ys[n]=norm(y[i],device.minY,device.maxY);down[n]=active[i];n++;
        }
        Arrays.fill(dirty,false);Arrays.fill(released,false);listener.frame(ids,xs,ys,down);
    }
    static float norm(int v,int min,int max){return Math.max(0,Math.min(1,(v-min)/(float)(max-min)));}
    public static float[] rotate(float x,float y,int rotation){switch(rotation&3){case 1:return new float[]{y,1-x};case 2:return new float[]{1-x,1-y};case 3:return new float[]{1-y,x};default:return new float[]{x,y};}}
}
