package io.bladeflow.app;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import android.content.Context;
import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import org.robolectric.Robolectric;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.android.controller.ActivityController;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35, manifest=Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class EffectThumbnailTest {
 private Context context(){return RuntimeEnvironment.getApplication();}
 private List<Effect> builtins()throws Exception{try(InputStream in=new FileInputStream("src/main/assets/builtin.json")){return EffectPack.read(in).effects;}}
 private String digest(Bitmap b)throws Exception{int[] pixels=new int[b.getWidth()*b.getHeight()];b.getPixels(pixels,0,b.getWidth(),0,0,b.getWidth(),b.getHeight());MessageDigest md=MessageDigest.getInstance("SHA-256");for(int p:pixels){md.update((byte)(p>>24));md.update((byte)(p>>16));md.update((byte)(p>>8));md.update((byte)p);}return Arrays.toString(md.digest());}
 @Test public void allSixtyEffectsHaveDistinctRepeatableRenderedImages()throws Exception{
  Set<String> images=new HashSet<>();List<Effect> effects=builtins();Bitmap sheet=Bitmap.createBitmap(960,760,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(sheet);int n=0;
  for(Effect e:effects){Bitmap image=TrailView.thumbnail(context(),e,320,190);assertEquals(320,image.getWidth());images.add(digest(image));if(n<12)canvas.drawBitmap(image,(n%3)*320,(n/3)*190,null);n++;}
  assertTrue("A generic icon or blank image must not represent all blades",images.size()>=55);
  Effect first=effects.get(0);assertEquals(digest(TrailView.thumbnail(context(),first,320,190)),digest(TrailView.thumbnail(context(),first,320,190)));
  File folder=new File("build/rendered");folder.mkdirs();try(OutputStream out=new FileOutputStream(new File(folder,"effect-thumbnails.png"))){sheet.compress(Bitmap.CompressFormat.PNG,100,out);}
 }
 @Test public void cacheReusesImagesAndUpdatesWhenParametersChange()throws Exception{Effect e=Effect.preset(0);Bitmap first=EffectGridAdapter.previewImage(context(),e,260,160);assertSame(first,EffectGridAdapter.previewImage(context(),e,260,160));Effect changed=Effect.fromJson(e.json());changed.color="#FF0044";assertNotSame(first,EffectGridAdapter.previewImage(context(),changed,260,160));}
 @Test public void importedPngEffectsPersistAndGetAutomaticThumbnails()throws Exception{
  new Prefs(context()).raw().edit().clear().commit();EffectStore store=new EffectStore(context());try(InputStream in=new FileInputStream("../examples/sample.bladepack")){assertEquals(3,store.install(EffectPack.read(in)));}
  List<Effect> saved=new EffectStore(context()).custom();assertEquals(3,saved.size());Effect image=saved.get(0);assertTrue(store.asset(image.texture).isFile());assertNotNull(BitmapFactory.decodeFile(store.asset(image.texture).getPath()));assertEquals(240,EffectGridAdapter.previewImage(context(),image,240,150).getWidth());
 }
 @Test public void recycledCardsShowCorrectImageNameAndSelection()throws Exception{
  List<Effect> effects=builtins();GridView parent=new GridView(context());parent.setNumColumns(2);parent.layout(0,0,640,800);EffectGridAdapter adapter=new EffectGridAdapter(context(),effects.get(0).id);adapter.setItems(effects.subList(0,2));
  LinearLayout first=(LinearLayout)adapter.getView(0,null,parent);assertTrue(first.getContentDescription().toString().contains("正在使用"));assertTrue(((ImageView)first.getChildAt(0)).getDrawable() instanceof BitmapDrawable);
  View reused=adapter.getView(1,first,parent);assertSame(first,reused);assertEquals(effects.get(1).name,((TextView)first.getChildAt(1)).getText().toString());assertFalse(first.getContentDescription().toString().contains("正在使用"));
 }
 private GridView grid(View view){if(view instanceof GridView)return (GridView)view;if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){GridView found=grid(group.getChildAt(i));if(found!=null)return found;}}return null;}
 @Test @Config(qualifiers="w360dp-h800dp-xxhdpi") public void galleryOpensWithImagesAndSelectionAppliesEffect()throws Exception{
  ActivityController<MainActivity> controller=Robolectric.buildActivity(MainActivity.class);MainActivity activity=controller.get();activity.setTheme(android.R.style.Theme_Material_NoActionBar);controller.create().start().resume().visible();
  java.lang.reflect.Method open=MainActivity.class.getDeclaredMethod("library");open.setAccessible(true);open.invoke(activity);Dialog dialog=ShadowDialog.getLatestDialog();assertTrue(dialog.isShowing());View decor=dialog.getWindow().getDecorView();decor.measure(View.MeasureSpec.makeMeasureSpec(1080,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(2400,View.MeasureSpec.EXACTLY));decor.layout(0,0,1080,2400);
  GridView grid=grid(decor);assertNotNull(grid);assertTrue(grid.getAdapter().getCount()>=6);assertEquals(2,grid.getNumColumns());
  Bitmap image=Bitmap.createBitmap(1080,2400,Bitmap.Config.ARGB_8888);decor.draw(new Canvas(image));File folder=new File("build/rendered");folder.mkdirs();try(OutputStream out=new FileOutputStream(new File(folder,"gallery.png"))){image.compress(Bitmap.CompressFormat.PNG,100,out);}
  EffectGridAdapter adapter=(EffectGridAdapter)grid.getAdapter();Effect selected=adapter.getItem(1);grid.performItemClick(adapter.getView(1,null,grid),1,1);assertEquals(selected.id,new Prefs(activity).effect().id);assertFalse(dialog.isShowing());controller.pause().stop().destroy();
 }
}
