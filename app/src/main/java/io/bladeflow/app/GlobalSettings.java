package io.bladeflow.app;
import org.json.*;

/** Multipliers are stored once, independently of the selected, unmodified preset. */
public final class GlobalSettings {
 public static final String[] KEYS={"width","life","particles","particleSize","particleLife","spread","speed","opacity","extraGlow"};
 public final float[] values={1,1,1,1,1,1,1,1,0};
 public static GlobalSettings parse(String json){GlobalSettings g=new GlobalSettings();try{JSONObject o=new JSONObject(json);for(int i=0;i<KEYS.length;i++)g.values[i]=Effect.finite(o.optDouble(KEYS[i],i==8?0:1),i==2||i==5||i==8?0:.25f,i>=7?1:3);}catch(Exception ignored){}return g;}
 public String json(){try{JSONObject o=new JSONObject();for(int i=0;i<KEYS.length;i++)o.put(KEYS[i],values[i]);return o.toString();}catch(Exception ignored){return "{}";}}
 public Effect apply(Effect base){try{
  Effect e=Effect.fromJson(base.json());boolean defaults=true;for(int i=0;i<values.length;i++)defaults&=values[i]==(i==8?0:1);if(defaults)return e;e.width*=values[0];e.life=Math.round(e.life*values[1]);e.particles*=values[2];e.particleSize*=values[3];e.particleLife=Math.round(e.particleLife*values[4]);e.spread*=values[5];e.speed*=values[6];e.opacity*=values[7];e.glow+=(1-e.glow)*values[8];
  for(ParticleSpec s:e.emitters){s.rate*=values[2];s.initial*=values[2];s.life*=values[4];for(int i=0;i<s.size.length;i++)s.size[i]*=values[3];for(int axis=0;axis<2;axis++){float center=(s.velocity[axis]+s.velocity[axis+2])*.5f;s.velocity[axis]=(center+(s.velocity[axis]-center)*values[5])*values[6];s.velocity[axis+2]=(center+(s.velocity[axis+2]-center)*values[5])*values[6];}}
  return e;
 }catch(JSONException ex){throw new IllegalArgumentException("刀光参数无效",ex);}}
}
