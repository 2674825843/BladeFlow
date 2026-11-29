package io.bladeflow.app;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
public final class EffectPack {
 public static final int MAX_FILE=12*1024*1024,MAX_IMAGE=512*1024,MAX_JSON=1024*1024,MAX_EFFECTS=256;
 public String name="导入刀光";public final List<Effect> effects=new ArrayList<>();public final Map<String,byte[]> assets=new LinkedHashMap<>();
 public static byte[] readBytes(InputStream in,int limit)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>limit)throw new IOException("文件超过大小限制");out.write(b,0,n);}return out.toByteArray();}
 public static EffectPack read(InputStream input)throws Exception{
  byte[] raw=readBytes(input,MAX_FILE);EffectPack pack=new EffectPack();String json;
  if(raw.length>3&&raw[0]=='P'&&raw[1]=='K'){
   json=null;int total=0,count=0;Set<String> names=new HashSet<>();
   try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(raw))){ZipEntry entry;while((entry=zip.getNextEntry())!=null){if(++count>600)throw new IOException("刀光包文件过多");String path=entry.getName();safePath(path);if(entry.isDirectory())continue;if(!names.add(path))throw new IOException("刀光包含重复路径");boolean image=path.toLowerCase(Locale.ROOT).endsWith(".png"),manifest=path.equals("manifest.json")||path.equals("pack.json");byte[] data=readBytes(zip,image?MAX_IMAGE:MAX_JSON);total+=data.length;if(total>MAX_FILE)throw new IOException("刀光包解压后过大");if(image){validatePng(data);pack.assets.put(path,data);}else if(manifest){if(json!=null)throw new IOException("刀光包只能有一个清单");json=new String(data,StandardCharsets.UTF_8);}}}
   if(json==null)throw new IOException("刀光包内缺少 manifest.json");
  }else{if(raw.length>MAX_JSON)throw new IOException("JSON 超过 1MB");json=new String(raw,StandardCharsets.UTF_8);}
  String s=json.trim();JSONArray array;
  if(s.startsWith("["))array=new JSONArray(s);
  else {if(s.startsWith("```")){int first=s.indexOf('{'),last=s.lastIndexOf('}');if(first<0||last<first)throw new JSONException("刀光数据无效");s=s.substring(first,last+1);}JSONObject root=new JSONObject(s);if(root.has("effects")){if(root.optInt("version",1)!=1)throw new IOException("刀光包格式版本暂不支持");pack.name=Effect.shortText(root.optString("name",pack.name),60);array=root.getJSONArray("effects");}else array=new JSONArray().put(root);}
  if(array.length()<1||array.length()>MAX_EFFECTS)throw new IOException("每个刀光包应包含 1–256 款刀光");Set<String> ids=new HashSet<>();
  for(int i=0;i<array.length();i++){Effect e=Effect.fromObject(array.getJSONObject(i));if(!ids.add(e.id))throw new IOException("刀光包内存在重复 id");for(String ref:e.assetRefs())if(!ref.isEmpty()&&!pack.assets.containsKey(ref))throw new IOException("缺少图片："+ref);pack.effects.add(e);}return pack;
 }
 static void safePath(String path)throws IOException{if(path.length()>180||path.startsWith("/")||path.contains("\\")||path.contains(":"))throw new IOException("刀光包路径不安全");for(String p:path.split("/"))if(p.equals("..")||p.equals("."))throw new IOException("刀光包路径不安全");}
 public static void validatePng(byte[] b)throws IOException{byte[] sig={(byte)137,80,78,71,13,10,26,10};if(b.length<33)throw new IOException("PNG 图片不完整");for(int i=0;i<8;i++)if(b[i]!=sig[i])throw new IOException("仅支持 PNG 图片");int w=integer(b,16),h=integer(b,20);if(w<1||h<1||w>1024||h>1024||(long)w*h>1048576)throw new IOException("PNG 图片最大为 1024 × 1024");}
 private static int integer(byte[] b,int i){return (b[i]&255)<<24|(b[i+1]&255)<<16|(b[i+2]&255)<<8|(b[i+3]&255);}
 public byte[] write()throws Exception{
  if(effects.isEmpty()||effects.size()>MAX_EFFECTS)throw new IOException("每包最多 256 款刀光");
  JSONObject root=new JSONObject().put("format","bladeflow-pack").put("version",1).put("name",name);JSONArray a=new JSONArray();for(Effect e:effects)a.put(e.object());root.put("effects",a);int total=root.toString(2).getBytes(StandardCharsets.UTF_8).length;if(total>MAX_JSON)throw new IOException("刀光清单超过 1MB");for(byte[] data:assets.values()){total+=data.length;if(total>MAX_FILE)throw new IOException("备份超过 12MB，请分批导出单款刀光");}
  ByteArrayOutputStream out=new ByteArrayOutputStream();try(ZipOutputStream zip=new ZipOutputStream(out)){zip.putNextEntry(new ZipEntry("manifest.json"));zip.write(root.toString(2).getBytes(StandardCharsets.UTF_8));zip.closeEntry();for(Map.Entry<String,byte[]> asset:assets.entrySet()){safePath(asset.getKey());zip.putNextEntry(new ZipEntry(asset.getKey()));zip.write(asset.getValue());zip.closeEntry();}}return out.toByteArray();
 }
}
