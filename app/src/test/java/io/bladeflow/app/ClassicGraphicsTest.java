package io.bladeflow.app;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import android.content.Context;
import android.graphics.*;
import java.io.*;
import java.util.*;
import android.app.*;
import android.widget.*;
import android.view.*;
import org.robolectric.shadows.ShadowDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ClassicGraphicsTest {
 private Effect installEmitterFixture(Context context)throws Exception{
  EffectStore store=new EffectStore(context);
  EffectPack pack=ClassicBladeTest.pack();
  store.install(pack);
  return store.custom().stream().filter(item->item.id.equals("test.emitters")).findFirst().get();
 }
 @Test public void importedEmitterTextureRendersAndParticlesExpire()throws Exception{
  Context context=RuntimeEnvironment.getApplication();
  Effect effect=installEmitterFixture(context);
  Bitmap thumbnail=TrailView.thumbnail(context,effect,400,220);
  int[] pixels=new int[400*220];
  thumbnail.getPixels(pixels,0,400,0,0,400,220);
  assertTrue(Arrays.stream(pixels).anyMatch(pixel->Color.alpha(pixel)>0));
  ClassicParticles engine=new ClassicParticles(context);
  for(int ms=0;ms<=500;ms+=10)engine.emit(effect,0,100+ms/4f,100,ms,1);
  assertTrue(engine.count()>25);
  Bitmap frame=Bitmap.createBitmap(400,300,Bitmap.Config.ARGB_8888);
  assertTrue(engine.draw(new Canvas(frame),500,1));
  assertFalse(engine.draw(new Canvas(frame),10000,1));
  assertEquals(0,engine.count());
 }
 @Test public void catalogAndGlobalSettingsSurviveSelectionAndReload()throws Exception{
  Context context=RuntimeEnvironment.getApplication();
  Prefs prefs=new Prefs(context);
  prefs.raw().edit().clear().commit();
  EffectStore store=new EffectStore(context);
  List<Effect> catalog=store.all();
  assertEquals(60,catalog.size());
  assertTrue(catalog.stream().allMatch(item->EffectCollection.CLASSIC.equals(EffectCollection.categoryOf(item))));
  prefs.globals(GlobalSettings.parse("{\"width\":1.5,\"spread\":2}"));
  prefs.effect(catalog.get(6));
  assertEquals(catalog.get(6).width*1.5,new Prefs(context).renderedEffect().width,.001);
  prefs.effect(catalog.get(9));
  assertEquals(catalog.get(9).width*1.5,new Prefs(context).renderedEffect().width,.001);
  assertEquals(2,new Prefs(context).globals().values[5],0);
  assertEquals(catalog.get(9).width,prefs.effect().width,0);
  Effect textured=installEmitterFixture(context);
  EffectPack exported=store.export(false,textured);
  assertEquals(1,exported.assets.size());
  store.install(EffectPack.read(new ByteArrayInputStream(exported.write())));
  for(String path:textured.assetRefs())assertTrue(store.asset(path).isFile());
 }
 private <T extends View> void collect(View v,Class<T> type,List<T> found){if(type.isInstance(v))found.add(type.cast(v));if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)collect(g.getChildAt(i),type,found);}}
 @Test @Config(qualifiers="w360dp-h800dp-xxhdpi") public void gallerySeparatesClassicFromImportedFruitNinja()throws Exception{
  Context context=RuntimeEnvironment.getApplication();
  new Prefs(context).raw().edit().clear().commit();
  EffectStore store=new EffectStore(context);
  EffectPack pack=new EffectPack();
  Effect archived=Effect.preset(0);
  archived.id="authorized.classicplus100.basic";
  archived.category="经典版+ 1.0.0";
  pack.effects.add(archived);
  org.robolectric.android.controller.ActivityController<MainActivity> controller=Robolectric.buildActivity(MainActivity.class);
  MainActivity activity=controller.create().start().resume().visible().get();
  java.lang.reflect.Method open=MainActivity.class.getDeclaredMethod("library");
  open.setAccessible(true);
  open.invoke(activity);
  Dialog dialog=ShadowDialog.getLatestDialog();
  List<Spinner> filters=new ArrayList<>();
  collect(dialog.getWindow().getDecorView(),Spinner.class,filters);
  assertEquals(2,filters.get(0).getCount());
  dialog.dismiss();
  store.install(pack);
  open.invoke(activity);
  dialog=ShadowDialog.getLatestDialog();
  filters.clear();
  collect(dialog.getWindow().getDecorView(),Spinner.class,filters);
  Spinner filter=filters.get(0);
  assertEquals(3,filter.getCount());
  assertEquals("经典",filter.getItemAtPosition(1));
  assertEquals("水果忍者",filter.getItemAtPosition(2));
  List<GridView> grids=new ArrayList<>();
  collect(dialog.getWindow().getDecorView(),GridView.class,grids);
  GridView grid=grids.get(0);
  assertEquals(61,grid.getCount());
  filter.setSelection(2);
  dialog.getWindow().getDecorView().measure(View.MeasureSpec.makeMeasureSpec(1080,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(2400,View.MeasureSpec.EXACTLY));
  dialog.getWindow().getDecorView().layout(0,0,1080,2400);
  Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
  assertEquals(1,grid.getCount());
  assertEquals(archived.id,((Effect)grid.getItemAtPosition(0)).id);
  dialog.dismiss();
  controller.pause().stop().destroy();
 }
 @Test @Config(qualifiers="w360dp-h800dp-xxhdpi") public void sharedSlidersApplyAcrossBladesAndResetOriginals()throws Exception{
  Prefs prefs=new Prefs(RuntimeEnvironment.getApplication());prefs.raw().edit().clear().commit();org.robolectric.android.controller.ActivityController<MainActivity> controller=Robolectric.buildActivity(MainActivity.class);MainActivity activity=controller.create().start().resume().visible().get();
  java.lang.reflect.Method open=MainActivity.class.getDeclaredMethod("editEffect");open.setAccessible(true);open.invoke(activity);AlertDialog dialog=(AlertDialog)ShadowDialog.getLatestDialog();List<SeekBar> sliders=new ArrayList<>();collect(dialog.getWindow().getDecorView(),SeekBar.class,sliders);assertEquals(9,sliders.size());sliders.get(0).setProgress(150-25);dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();assertEquals(1.5,prefs.globals().values[0],.001);
  Effect base=new EffectStore(activity).all().get(6);java.lang.reflect.Method apply=MainActivity.class.getDeclaredMethod("apply",Effect.class);apply.setAccessible(true);apply.invoke(activity,base);assertEquals(base.width*1.5,prefs.renderedEffect().width,.001);assertEquals(base.width,prefs.effect().width,0);
  open.invoke(activity);dialog=(AlertDialog)ShadowDialog.getLatestDialog();View decor=dialog.getWindow().getDecorView();decor.measure(View.MeasureSpec.makeMeasureSpec(1080,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(2400,View.MeasureSpec.EXACTLY));decor.layout(0,0,1080,2400);Bitmap screenshot=Bitmap.createBitmap(1080,2400,Bitmap.Config.ARGB_8888);decor.draw(new Canvas(screenshot));new File("build/rendered").mkdirs();try(OutputStream out=new FileOutputStream("build/rendered/global-settings.png")){screenshot.compress(Bitmap.CompressFormat.PNG,100,out);}
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).performClick();Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();assertEquals(base.json(),prefs.renderedEffect().json());controller.pause().stop().destroy();
 }

 @Test public void movingInputDrawsTransparentClippedTrailAndReleaseExpires()throws Exception{
  Context context=RuntimeEnvironment.getApplication();Effect effect=installEmitterFixture(context);TrailView view=new TrailView(context,false);view.effect(effect);view.layout(0,0,640,960);view.region(.25f,.25f,.75f,.75f);org.robolectric.util.ReflectionHelpers.setField(view,"stillPreview",true);org.robolectric.util.ReflectionHelpers.setField(view,"stillTime",10000L);
  for(int i=0;i<30;i++)view.pointAt(0,50+i*18,480+(float)Math.sin(i*.15)*40,true,9760+i*8);view.pointAt(0,590,480,false,10000);
  Bitmap b=Bitmap.createBitmap(640,960,Bitmap.Config.ARGB_8888);view.draw(new Canvas(b));int[] pixels=new int[640*960];b.getPixels(pixels,0,640,0,0,640,960);int visible=0;for(int y=0;y<960;y++)for(int x=0;x<640;x++){int alpha=Color.alpha(pixels[y*640+x]);if(x<160||x>=480||y<240||y>=720)assertEquals(0,alpha);visible+=alpha>0?1:0;}assertTrue(visible>100);
  org.robolectric.util.ReflectionHelpers.setField(view,"stillTime",14000L);b.eraseColor(Color.TRANSPARENT);view.draw(new Canvas(b));b.getPixels(pixels,0,640,0,0,640,960);for(int pixel:pixels)assertEquals(Color.TRANSPARENT,pixel);
 }

}
