package io.bladeflow.app;
import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import java.io.*;

final class EffectImages {
 private static final LruCache<String,Bitmap> CACHE=new LruCache<String,Bitmap>(16*1024*1024){@Override protected int sizeOf(String key,Bitmap b){return b.getAllocationByteCount();}};
 static Bitmap get(Context context,String ref,boolean rotate){
  if(ref.isEmpty())return null;String key=ref+(rotate?"|ribbon":"|particle");Bitmap b=CACHE.get(key);if(b!=null)return b;
  try{File file=new EffectStore(context).asset(ref);if(!file.isFile()||file.length()>EffectPack.MAX_IMAGE)return null;BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(file.getPath(),o);if(o.outWidth<1||o.outHeight<1||o.outWidth>1024||o.outHeight>1024)return null;b=BitmapFactory.decodeFile(file.getPath());if(b!=null){if(rotate&&b.getHeight()>b.getWidth()*2){Matrix m=new Matrix();m.postRotate(90);b=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),m,true);}CACHE.put(key,b);}return b;}catch(Exception ignored){return null;}
 }
}
