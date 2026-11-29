package io.bladeflow.app;
import android.content.*;
import android.graphics.*;
import org.json.*;
import java.io.*;
import java.security.*;
import java.util.*;
public final class EffectStore {
 private final Context context;private final Prefs prefs;
 public EffectStore(Context c){context=c.getApplicationContext();prefs=new Prefs(c);}
 public List<Effect> custom(){List<Effect> out=new ArrayList<>();try{JSONArray a=new JSONArray(prefs.raw().getString("collection","[]"));for(int i=0;i<a.length();i++)out.add(Effect.fromObject(a.getJSONObject(i)));}catch(Exception ignored){}return out;}
 public List<Effect> all(){List<Effect> all=new ArrayList<>();try(InputStream in=context.getAssets().open("builtin.json")){all.addAll(EffectPack.read(in).effects);}catch(Exception e){for(int i=0;i<6;i++)all.add(Effect.preset(i));}all.addAll(custom());return all;}
 public synchronized int install(EffectPack pack)throws Exception{
  Map<String,String> paths=new HashMap<>();
  for(Map.Entry<String,byte[]> item:pack.assets.entrySet()){
   byte[] data=item.getValue();EffectPack.validatePng(data);BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,options);if(options.outWidth<1||options.outHeight<1||options.outWidth>1024||options.outHeight>1024)throw new IOException("图片无法解码："+item.getKey());paths.put(item.getKey(),"textures/"+digest(data)+".png");
  }
  LinkedHashMap<String,Effect> map=EffectCollection.merge(custom(),pack.effects,paths);
  for(Map.Entry<String,byte[]> item:pack.assets.entrySet()){
   File target=asset(paths.get(item.getKey()));target.getParentFile().mkdirs();if(!target.exists()){File temp=new File(target.getPath()+".tmp");try(FileOutputStream out=new FileOutputStream(temp)){out.write(item.getValue());}if(!temp.renameTo(target))throw new IOException("保存图片失败");}
  }
  save(map.values());return pack.effects.size();
 }
 private void save(Collection<Effect> values)throws Exception{JSONArray a=new JSONArray();for(Effect e:values)a.put(e.object());if(!prefs.raw().edit().putString("collection",a.toString()).commit())throw new IOException("刀光保存失败");}
 public synchronized void saveCurrent(Effect original)throws Exception{Effect e=Effect.fromJson(original.json());e.id="user."+UUID.randomUUID().toString().replace("-","");e.category=EffectCollection.categoryOf(original);List<Effect> list=custom();if(list.size()>=256)throw new IOException("刀光数量已达上限");list.add(e);save(list);}
 public synchronized void delete(String id)throws Exception{List<Effect> list=custom();list.removeIf(e->e.id.equals(id));save(list);}
 public File asset(String path){try{Effect.assetRef(path);return new File(new File(context.getFilesDir(),"effects"),path);}catch(Exception e){return new File(context.getFilesDir(),"invalid-effect-asset");}}
 public EffectPack export(boolean allCustom,Effect current)throws Exception{EffectPack pack=new EffectPack();pack.name=allCustom?"我的刀光备份":current.name;if(allCustom)pack.effects.addAll(custom());else pack.effects.add(current);if(pack.effects.isEmpty())throw new IOException("还没有自定义刀光可导出");for(Effect e:pack.effects)for(String path:e.assetRefs())if(!path.isEmpty()&&!pack.assets.containsKey(path)){try(InputStream in=new FileInputStream(asset(path))){pack.assets.put(path,EffectPack.readBytes(in,EffectPack.MAX_IMAGE));}}return pack;}
 static String digest(byte[] data)throws Exception{byte[] bytes=MessageDigest.getInstance("SHA-256").digest(data);StringBuilder s=new StringBuilder();for(byte b:bytes)s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();}
}
