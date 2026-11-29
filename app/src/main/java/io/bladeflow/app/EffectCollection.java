package io.bladeflow.app;
import java.util.*;
import java.io.IOException;
public final class EffectCollection {
 static final String CLASSIC = "经典";
 static final String FRUIT_NINJA = "水果忍者";
 static final String LEGACY_FRUIT_NINJA_PREFIX = "builtin.classic161.";

 static String categoryOf(Effect effect) {
  if (effect.id.startsWith(LEGACY_FRUIT_NINJA_PREFIX)
      || effect.id.startsWith("imported." + LEGACY_FRUIT_NINJA_PREFIX)
      || effect.id.startsWith("authorized.classicplus100.")
      || FRUIT_NINJA.equals(effect.category)) {
   return FRUIT_NINJA;
  }
  return CLASSIC;
 }

 public static LinkedHashMap<String,Effect> merge(List<Effect> existing,List<Effect> incoming,Map<String,String> paths)throws Exception{
  LinkedHashMap<String,Effect> map=new LinkedHashMap<>();for(Effect e:existing)map.put(e.id,e);
  for(Effect item:incoming){Effect e=Effect.fromJson(item.json());if(e.id.startsWith("builtin."))e.id="imported."+e.id.substring(0,Math.min(80,e.id.length()));e.texture=paths.getOrDefault(e.texture,e.texture);e.trailTexture=paths.getOrDefault(e.trailTexture,e.trailTexture);for(ParticleSpec s:e.emitters)s.texture=paths.getOrDefault(s.texture,s.texture);map.put(e.id,e);}
  if(map.size()>256)throw new IOException("最多保存 256 款自定义刀光");return map;
 }
}
