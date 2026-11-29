package io.bladeflow.app;
import org.json.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public final class Effect {
 public String id="",name="青锋",category="基础",description="",style="blade",color="#70F4CE",secondary="#A7CCFF";
 public float width=12,glow=.7f,particles=1.1f,core=.24f,taper=.88f;
 public int life=360,particleLife=600;
 public String shape="circle",texture="",trailTexture="",particleText="";
 public float particleSize=4,speed=90,gravity=35,spin=90,spread=1;
 public boolean additive=false,tintTexture=false;
 public float reference=0,endWidth=0,uvLength=0,opacity=1;public boolean flipTexture=false,perStroke=false;public final List<ParticleSpec> emitters=new ArrayList<>();
 public String[] palette=new String[0];public float[] polygon=new float[0];public final List<Layer> layers=new ArrayList<>();
 public static final String[] STYLES={"blade","fire","snow","star","lightning","rainbow","pixel","ink","bubble","neon","comet","dashed","ribbon"};
 public static final String[] SHAPES={"circle","star","snow","heart","butterfly","leaf","petal","square","note","flower","diamond","spark","bubble","clover","feather","smoke","crescent","image","polygon","text"};
 public static final class Layer {
  public String color="primary";public float width=1,opacity=1,offset=0,wave=0,frequency=1,dash=0;
  public JSONObject object()throws JSONException{return new JSONObject().put("color",color).put("width",width).put("opacity",opacity).put("offset",offset).put("wave",wave).put("frequency",frequency).put("dash",dash);}
 }
 public static Effect fromJson(String text)throws JSONException {
  if(text==null||text.length()>65536)throw new JSONException("单款刀光内容不能超过 64KB");
  int a=text.indexOf('{'),b=text.lastIndexOf('}');if(a<0||b<a)throw new JSONException("请提供刀光 JSON 对象");
  return fromObject(new JSONObject(text.substring(a,b+1)));
 }
 public static Effect fromObject(JSONObject o)throws JSONException{
  Effect e=new Effect();e.name=shortText(o.optString("name","自定义刀光"),32);e.category=shortText(o.optString("category","导入刀光"),24);e.description=shortText(o.optString("description",""),180);
  e.id=o.optString("id","");if(!e.id.isEmpty()&&!e.id.matches("[A-Za-z0-9._-]{1,90}"))throw new JSONException("刀光 id 格式不正确");
  e.style=o.optString("style","blade");if(!Arrays.asList(STYLES).contains(e.style))throw new JSONException("不支持的样式："+e.style);
  e.color=validColor(o.optString("color",e.color));e.secondary=validColor(o.optString("secondary",e.secondary));
  e.width=finite(o.optDouble("width",12),2,40);e.life=(int)finite(o.optDouble("life",360),80,1500);e.glow=finite(o.optDouble("glow",.7),0,1);e.particles=finite(o.optDouble("particles",1.1),0,4);
  e.core=finite(o.optDouble("core",.24),0,1);e.taper=finite(o.optDouble("taper",.88),0,1);e.additive=o.optBoolean("additive",false);
  e.shape=o.optString("shape",e.style.equals("star")?"star":e.style.equals("snow")?"snow":"circle");if(!Arrays.asList(SHAPES).contains(e.shape))throw new JSONException("不支持的粒子形状："+e.shape);
  e.particleLife=(int)finite(o.optDouble("particleLife",e.life),80,2500);e.particleSize=finite(o.optDouble("particleSize",4),1,48);e.speed=finite(o.optDouble("speed",90),0,400);e.gravity=finite(o.optDouble("gravity",e.style.equals("fire")?-140:e.style.equals("snow")?80:35),-500,500);e.spin=finite(o.optDouble("spin",90),-720,720);e.spread=finite(o.optDouble("spread",1),0,2);
  e.texture=assetRef(o.optString("texture",""));e.trailTexture=assetRef(o.optString("trailTexture",""));e.tintTexture=o.optBoolean("tintTexture",false);e.particleText=shortText(o.optString("particleText",""),8);
  e.reference=finite(o.optDouble("reference",0),0,1000);e.endWidth=finite(o.optDouble("endWidth",0),0,1);e.uvLength=finite(o.optDouble("uvLength",0),0,2048);e.opacity=finite(o.optDouble("opacity",1),0,1);e.flipTexture=o.optBoolean("flipTexture",false);e.perStroke=o.optBoolean("perStroke",false);
  JSONArray channels=o.optJSONArray("emitters");if(channels!=null){if(channels.length()>8)throw new JSONException("最多八组粒子发射器");for(int i=0;i<channels.length();i++)e.emitters.add(ParticleSpec.parse(channels.getJSONObject(i)));}
  JSONArray p=o.optJSONArray("palette");if(p!=null){if(p.length()>12)throw new JSONException("调色板最多 12 色");e.palette=new String[p.length()];for(int i=0;i<p.length();i++)e.palette[i]=validColor(p.getString(i));}
  JSONArray poly=o.optJSONArray("polygon");if(poly!=null&&poly.length()>0){if(poly.length()<6||poly.length()>128||poly.length()%2!=0)throw new JSONException("多边形需要 3–64 个顶点");e.polygon=new float[poly.length()];for(int i=0;i<poly.length();i++)e.polygon[i]=finite(poly.getDouble(i),-2,2);}
  JSONArray layers=o.optJSONArray("layers");if(layers!=null){if(layers.length()>8)throw new JSONException("刀光最多 8 个图层");for(int i=0;i<layers.length();i++){JSONObject v=layers.getJSONObject(i);Layer l=new Layer();l.color=v.optString("color","primary");if(!Arrays.asList("primary","secondary","white","rainbow").contains(l.color))validColor(l.color);l.width=finite(v.optDouble("width",1),.02f,6);l.opacity=finite(v.optDouble("opacity",1),0,1);l.offset=finite(v.optDouble("offset",0),-48,48);l.wave=finite(v.optDouble("wave",0),-40,40);l.frequency=finite(v.optDouble("frequency",1),0,12);l.dash=finite(v.optDouble("dash",0),0,60);e.layers.add(l);}}
  if(e.id.isEmpty())e.id="user."+UUID.nameUUIDFromBytes(o.toString().getBytes(StandardCharsets.UTF_8)).toString().replace("-","");return e;
 }
 static String shortText(String s,int max){return s.length()>max?s.substring(0,max):s;}
 static float finite(double v,float min,float max){return Double.isFinite(v)?(float)Math.max(min,Math.min(max,v)):min;}
 static String validColor(String v)throws JSONException{if(!v.matches("#[0-9a-fA-F]{6}"))throw new JSONException("颜色应为 #RRGGBB");return v;}
 public static String assetRef(String s)throws JSONException{if(s.isEmpty())return s;if(s.length()>160||s.startsWith("/")||s.contains("\\")||s.contains(":")||!s.toLowerCase(Locale.ROOT).endsWith(".png"))throw new JSONException("图片须为包内 PNG 相对路径");for(String part:s.split("/"))if(part.equals("..")||part.equals(".")||part.isEmpty())throw new JSONException("图片路径不安全");return s;}
 public JSONObject object()throws JSONException{
  JSONObject o=new JSONObject().put("id",id).put("name",name).put("category",category).put("description",description).put("style",style).put("color",color).put("secondary",secondary).put("width",width).put("life",life).put("glow",glow).put("particles",particles).put("core",core).put("taper",taper).put("shape",shape).put("particleLife",particleLife).put("particleSize",particleSize).put("speed",speed).put("gravity",gravity).put("spin",spin).put("spread",spread).put("additive",additive).put("texture",texture).put("trailTexture",trailTexture).put("tintTexture",tintTexture).put("particleText",particleText).put("reference",reference).put("endWidth",endWidth).put("uvLength",uvLength).put("opacity",opacity).put("flipTexture",flipTexture).put("perStroke",perStroke);
  JSONArray channels=new JSONArray();for(ParticleSpec s:emitters)channels.put(s.object());o.put("emitters",channels);
  JSONArray a=new JSONArray();for(String c:palette)a.put(c);o.put("palette",a);a=new JSONArray();for(float f:polygon)a.put(f);o.put("polygon",a);a=new JSONArray();for(Layer l:layers)a.put(l.object());return o.put("layers",a);
 }
 public List<String> assetRefs(){List<String> refs=new ArrayList<>();if(!texture.isEmpty())refs.add(texture);if(!trailTexture.isEmpty())refs.add(trailTexture);for(ParticleSpec s:emitters)if(!s.texture.isEmpty())refs.add(s.texture);return refs;}
 public String json(){try{return object().toString(2);}catch(Exception e){return "{}";}}
 public static Effect preset(int i){Effect e=new Effect();switch(i){case 1:e.name="流焰";e.style="fire";e.color="#FF993D";e.secondary="#FF335E";e.width=16;e.life=440;e.particles=2;e.gravity=-140;break;case 2:e.name="霜雪";e.style="snow";e.shape="snow";e.color="#B5EDFF";e.secondary="#FFFFFF";e.width=8;e.life=650;e.particles=2;break;case 3:e.name="星河";e.style="star";e.shape="star";e.color="#BBA0FF";e.secondary="#FFE59B";e.width=10;e.life=600;e.particles=2;break;case 4:e.name="雷切";e.style="lightning";e.color="#92BAFF";e.secondary="#D7ABFF";e.width=8;e.life=240;e.particles=.4f;break;case 5:e.name="虹刃";e.style="rainbow";e.width=13;e.life=430;break;}e.id="builtin.base."+i;e.particleLife=e.life;return e;}
}
