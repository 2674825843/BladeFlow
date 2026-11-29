package io.bladeflow.app;
import org.junit.Test;
import static org.junit.Assert.*;
import java.io.*;
import java.util.*;

public class ClassicBladeTest {
 static EffectPack pack()throws Exception{
  Effect first=Effect.fromJson("{\"id\":\"test.ribbon\",\"name\":\"Ribbon\",\"style\":\"ribbon\",\"width\":18,\"life\":200,\"reference\":320,\"glow\":0,\"particles\":0,\"trailTexture\":\"textures/star.png\"}");
  Effect second=Effect.fromJson(first.json());
  second.id="test.emitters";
  ParticleSpec firstEmitter=new ParticleSpec();
  firstEmitter.texture=first.trailTexture;
  firstEmitter.rate=100;
  ParticleSpec secondEmitter=new ParticleSpec();
  secondEmitter.texture=first.trailTexture;
  secondEmitter.rate=50;
  second.emitters.add(firstEmitter);
  second.emitters.add(secondEmitter);
  EffectPack pack=new EffectPack();
  pack.effects.add(first);
  pack.effects.add(second);
  try(InputStream input=new FileInputStream("../examples/star.png")){
   pack.assets.put(first.trailTexture,EffectPack.readBytes(input,EffectPack.MAX_IMAGE));
  }
  return pack;
 }
 @Test public void emitterDataAndTexturesSurvivePackRoundTrip()throws Exception{
  EffectPack pack=pack();
  EffectPack copy=EffectPack.read(new ByteArrayInputStream(pack.write()));
  assertEquals(pack.effects.size(),copy.effects.size());
  for(int i=0;i<pack.effects.size();i++){
   assertEquals(pack.effects.get(i).json(),copy.effects.get(i).json());
   for(String ref:copy.effects.get(i).assetRefs())assertArrayEquals(pack.assets.get(ref),copy.assets.get(ref));
  }
 }
 @Test public void globalValuesScaleEveryBladeAndLeaveDefaultsIntact()throws Exception{
  List<Effect> originals=pack().effects;GlobalSettings g=GlobalSettings.parse("{\"width\":1.5,\"life\":2,\"particles\":0.5,\"particleSize\":1.7,\"spread\":2,\"speed\":0.5}");
  for(Effect base:originals){String saved=base.json();Effect rendered=g.apply(base);assertEquals(base.width*1.5,rendered.width,.001);assertEquals(base.life*2,rendered.life);assertEquals(saved,base.json());assertEquals(saved,new GlobalSettings().apply(base).json());for(int i=0;i<base.emitters.size();i++){ParticleSpec a=base.emitters.get(i),b=rendered.emitters.get(i);assertEquals(a.rate*.5,b.rate,.001);assertEquals(a.size[0]*1.7,b.size[0],.001);for(int axis=0;axis<2;axis++){assertEquals((a.velocity[axis]+a.velocity[axis+2])*.25,(b.velocity[axis]+b.velocity[axis+2])*.5,.001);assertEquals(a.velocity[axis+2]-a.velocity[axis],b.velocity[axis+2]-b.velocity[axis],.001);}}}
  assertEquals(g.json(),GlobalSettings.parse(g.json()).json());
 }
 @Test public void importedChannelReferencesAreRewrittenAndMissingSpritesRejected()throws Exception{
  Effect e=pack().effects.get(1);Map<String,String> paths=new HashMap<>();for(String p:e.assetRefs())paths.put(p,"textures/new-"+paths.size()+".png");Effect copy=EffectCollection.merge(Collections.emptyList(),Collections.singletonList(e),paths).values().iterator().next();for(String p:copy.assetRefs())assertTrue(p.startsWith("textures/new-"));
  EffectPack broken=new EffectPack();broken.effects.add(e);try{EffectPack.read(new ByteArrayInputStream(broken.write()));fail("Missing channel assets must be rejected");}catch(IOException expected){assertTrue(expected.getMessage().contains("缺少图片"));}
 }
 @Test public void meshHasSinglePointedHeadContinuousUvsAndFiniteReversalJoins(){
  RibbonGeometry g=new RibbonGeometry(new float[]{0,30,60,30,0},new float[]{0,0,0,0,0},new float[]{0,2,4,6,9},new float[]{0,1,2,3,4},new int[]{-1,-1,-1,-1,-1},64,16,0,2.5f,0,0,1);
  int columns=6;for(float f:g.vertices)assertTrue(Float.isFinite(f));for(short i:g.indices)assertTrue(i>=0&&i<columns*3);for(int i=1;i<columns;i++)assertTrue(g.uv[i*2]>=g.uv[(i-1)*2]);assertEquals(g.vertices[10],g.vertices[(columns+5)*2],0);assertEquals(g.vertices[10],g.vertices[(columns*2+5)*2],0);assertEquals(64,g.uv[10],0);
 }
}
