package io.bladeflow.app;
import org.json.*;

/** A data-only emitter channel. Distances use the blade's reference coordinate space. */
public final class ParticleSpec {
 public String texture="";
 public float rate=20,delay=0,life=.5f,initial=0;
 public float[] velocity={-100,-100,100,100},gravity={0,0,0,0},size={10,15,5,7,0,0},angle={0,0},spin={0,0,0,0},cycleX={0,0,0,0},cycleY={0,0,0,0},friction={1,1,1,1};
 public int[] colors={0xffffffff,0xffffffff,0xffffffff,0xffffffff,0xffffffff,0xffffffff};
 public float grid=0;public boolean directional=false,additive=false;
 private static float[] array(JSONObject o,String key,float[] fallback,float min,float max)throws JSONException{
  JSONArray a=o.optJSONArray(key);if(a==null)return fallback;if(a.length()!=fallback.length)throw new JSONException("粒子参数长度错误："+key);
  float[] out=new float[a.length()];for(int i=0;i<out.length;i++)out[i]=Effect.finite(a.getDouble(i),min,max);return out;
 }
 public static ParticleSpec parse(JSONObject o)throws JSONException{
  ParticleSpec s=new ParticleSpec();s.texture=Effect.assetRef(o.optString("texture",""));s.rate=Effect.finite(o.optDouble("rate",20),0,300);s.delay=Effect.finite(o.optDouble("delay",0),0,5);s.initial=Effect.finite(o.optDouble("initial",0),0,30);s.life=Effect.finite(o.optDouble("life",.5),.05f,5);
  s.velocity=array(o,"velocity",s.velocity,-3000,3000);s.gravity=array(o,"gravity",s.gravity,-2000,2000);s.size=array(o,"size",s.size,0,128);s.angle=array(o,"angle",s.angle,-360,360);s.spin=array(o,"spin",s.spin,-20,20);s.cycleX=array(o,"cycleX",s.cycleX,-20,20);s.cycleY=array(o,"cycleY",s.cycleY,-20,20);s.friction=array(o,"friction",s.friction,0,1);s.grid=Effect.finite(o.optDouble("grid",0),0,64);s.directional=o.optBoolean("directional",false);s.additive=o.optBoolean("additive",false);
  JSONArray c=o.optJSONArray("colors");if(c!=null){if(c.length()!=6)throw new JSONException("粒子颜色需要六个端点");for(int i=0;i<6;i++){String v=c.getString(i);if(!v.matches("#[A-Fa-f0-9]{8}"))throw new JSONException("粒子颜色应为 #AARRGGBB");s.colors[i]=(int)Long.parseLong(v.substring(1),16);}}return s;
 }
 public JSONObject object()throws JSONException{
  JSONObject o=new JSONObject().put("texture",texture).put("rate",rate).put("delay",delay).put("initial",initial).put("life",life).put("grid",grid).put("directional",directional).put("additive",additive);
  String[] names={"velocity","gravity","size","angle","spin","cycleX","cycleY","friction"};float[][] arrays={velocity,gravity,size,angle,spin,cycleX,cycleY,friction};for(int n=0;n<names.length;n++){JSONArray a=new JSONArray();for(float f:arrays[n])a.put(f);o.put(names[n],a);}JSONArray c=new JSONArray();for(int v:colors)c.put(String.format(java.util.Locale.ROOT,"#%08X",v));return o.put("colors",c);
 }
}
