package io.bladeflow.app;
import android.content.*;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import java.util.*;

public final class TrailView extends View {
 private static final class Point {float x,y;long time;Point(float x,float y,long t){this.x=x;this.y=y;time=t;}}
 private static final class Spark {float x,y,vx,vy,size,angle;long time;int color;Spark(float x,float y,float vx,float vy,float size,float angle,long time,int color){this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.size=size;this.angle=angle;this.time=time;this.color=color;}}
 private final Map<Integer,ArrayList<Point>> trails=new HashMap<>();private final Map<Integer,Integer> strokeColors=new HashMap<>();private final Set<Integer> ended=new HashSet<>();private final ArrayList<Spark> sparks=new ArrayList<>();
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);private final Random random=new Random();private final boolean preview;private final Path path=new Path();private final RectF rect=new RectF();private final ClassicParticles classicParticles;
 private final PorterDuffXfermode add=new PorterDuffXfermode(PorterDuff.Mode.ADD);private Effect effect=new Effect();private final float density;private float left=0,top=0,right=1,bottom=1;private Bitmap particleBitmap,trailBitmap;private Shader trailShader;private int primary,secondary,strokeIndex;private int[] palette=new int[0];private PorterDuffColorFilter imageTint;private boolean stillPreview;private long stillTime;
 public TrailView(Context c,boolean p){super(c);preview=p;density=getResources().getDisplayMetrics().density;classicParticles=new ClassicParticles(c);if(android.os.Build.VERSION.SDK_INT<29)setLayerType(View.LAYER_TYPE_SOFTWARE,null);setWillNotDraw(false);effect(effect);}
 public TrailView(Context c){this(c,false);}
 private float units(){return effect.reference>0?Math.min(getWidth(),getHeight())/effect.reference:density;}
 /** A deterministic snapshot rendered by the same mesh and particle pipeline as live effects. */
 public static Bitmap thumbnail(Context context,Effect effect,int width,int height){
  width=Math.max(96,Math.min(560,width));height=Math.max(64,Math.min(340,height));
  TrailView v=new TrailView(context,false);v.effect(effect);v.stillPreview=true;v.stillTime=10000;v.random.setSeed(effect.json().hashCode());v.classicParticles.seed(effect.json().hashCode());
  int lw=Math.round(220*v.density),lh=Math.round(130*v.density);v.layout(0,0,lw,lh);ArrayList<Point> points=new ArrayList<>();
  for(int i=0;i<44;i++){float t=i/43f,x=lw*(.12f+.76f*t),y=lh*(.52f+.23f*(float)Math.sin(t*Math.PI*1.7));long time=v.stillTime-(long)((1-t)*effect.life*.98f);points.add(new Point(x,y,time));}v.trails.put(0,points);v.strokeColors.put(0,v.primary);
  if(!effect.emitters.isEmpty())for(int i=0;i<=90;i++){float t=i/90f,x=lw*(.12f+.76f*t),y=lh*(.52f+.23f*(float)Math.sin(t*Math.PI*1.7));v.classicParticles.emit(effect,0,x,y,9400+i*600/90,v.units());}
  int count=Math.min(36,(int)Math.ceil(effect.particles*11));for(int i=0;i<count;i++){float t=.08f+v.random.nextFloat()*.84f,x=lw*(.12f+.76f*t),y=lh*(.52f+.23f*(float)Math.sin(t*Math.PI*1.7));float angle=v.random.nextFloat()*6.283f,speed=effect.speed*v.density*.4f;int color=v.palette.length>0?v.palette[v.random.nextInt(v.palette.length)]:v.secondary;long born=v.stillTime-(long)((.1f+v.random.nextFloat()*.4f)*effect.particleLife);v.sparks.add(new Spark(x,y,(float)Math.cos(angle)*speed*effect.spread,(float)Math.sin(angle)*speed*effect.spread,(.6f+v.random.nextFloat()*.6f)*effect.particleSize*v.density,v.random.nextFloat()*360,born,color));}
  Bitmap image=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(image);Paint bg=new Paint();int bottom=effect.style.equals("ink")?0xFFD9DFE9:0xFF101B2E,top=effect.style.equals("ink")?0xFFF4F1EB:0xFF1B2941;bg.setShader(new LinearGradient(0,0,width,height,top,bottom,Shader.TileMode.CLAMP));canvas.drawRect(0,0,width,height,bg);canvas.scale(width/(float)lw,height/(float)lh);v.draw(canvas);return image;
 }
 @Override public boolean performClick(){super.performClick();return true;}
 public void effect(Effect e){effect=e;primary=Color.parseColor(e.color);secondary=Color.parseColor(e.secondary);palette=new int[e.palette.length];for(int i=0;i<palette.length;i++)palette[i]=Color.parseColor(e.palette[i]);particleBitmap=EffectImages.get(getContext(),e.texture,false);trailBitmap=EffectImages.get(getContext(),e.trailTexture,e.reference<=0);trailShader=trailBitmap==null?null:new BitmapShader(trailBitmap,e.uvLength>0?Shader.TileMode.REPEAT:Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);imageTint=new PorterDuffColorFilter(secondary,PorterDuff.Mode.SRC_IN);strokeIndex=0;clear();}
 public void region(float l,float t,float r,float b){left=l;top=t;right=r;bottom=b;clear();}
 public void clear(){trails.clear();ended.clear();strokeColors.clear();sparks.clear();classicParticles.clear();invalidate();}
 public void point(int id,float x,float y,boolean down){pointAt(id,x,y,down,SystemClock.uptimeMillis());}
 void pointAt(int id,float x,float y,boolean down,long now){
  if(!isShown()&&!stillPreview)return;if(!down){ended.add(id);classicParticles.end(id);return;}if(ended.remove(id)){trails.remove(id);classicParticles.end(id);}
  ArrayList<Point> list=trails.get(id);if(list==null){list=new ArrayList<>();trails.put(id,list);}float distance=0;Point last=list.isEmpty()?null:list.get(list.size()-1);
  if(last!=null){distance=(float)Math.hypot(x-last.x,y-last.y);if(now-last.time>180||distance>Math.max(getWidth(),getHeight())*.65f){list.clear();classicParticles.end(id);last=null;distance=0;}else if(distance<.3f*density)return;}
  if(list.isEmpty())strokeColors.put(id,effect.perStroke&&palette.length>0?palette[(strokeIndex++)%palette.length]:primary);
  list.add(new Point(x,y,now));if(list.size()>220)list.remove(0);classicParticles.emit(effect,id,x,y,now,units());
  float rate=Math.min(6,distance/(5*density))*effect.particles;int count=Math.min(12,(int)rate+(random.nextFloat()<rate%1?1:0));
  for(int i=0;i<count&&sparks.size()<320;i++){float f=(i+.5f)/Math.max(1,count),xx=last==null?x:last.x+(x-last.x)*f,yy=last==null?y:last.y+(y-last.y)*f,speed=effect.speed*density,angle=random.nextFloat()*6.283f;int color=palette.length>0?palette[random.nextInt(palette.length)]:secondary;sparks.add(new Spark(xx,yy,(float)Math.cos(angle)*speed*effect.spread,(float)Math.sin(angle)*speed*effect.spread,(.55f+random.nextFloat()*.8f)*effect.particleSize*density,random.nextFloat()*360,now,color));}invalidate();
 }
 @Override public boolean onTouchEvent(MotionEvent e){if(!preview)return false;int a=e.getActionMasked();if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN){int id=e.getPointerId(e.getActionIndex());trails.remove(id);ended.remove(id);classicParticles.end(id);}for(int h=0;h<e.getHistorySize();h++)for(int i=0;i<e.getPointerCount();i++)pointAt(e.getPointerId(i),e.getHistoricalX(i,h),e.getHistoricalY(i,h),true,e.getHistoricalEventTime(h));for(int i=0;i<e.getPointerCount();i++){pointAt(e.getPointerId(i),e.getX(i),e.getY(i),true,e.getEventTime());if(a==MotionEvent.ACTION_CANCEL||a==MotionEvent.ACTION_UP||(a==MotionEvent.ACTION_POINTER_UP&&i==e.getActionIndex()))pointAt(e.getPointerId(i),e.getX(i),e.getY(i),false,e.getEventTime());}if(a==MotionEvent.ACTION_UP)performClick();return true;}
 private int hue(long time){if(palette.length>0)return palette[(int)(Math.abs(time/70)%palette.length)];return Color.HSVToColor(new float[]{(time/3f)%360,.7f,1});}
 private int layerColor(String value,long time){switch(value){case "primary":return primary;case "secondary":return secondary;case "white":return Color.WHITE;case "rainbow":return hue(time);default:return Color.parseColor(value);}}
 private static float smooth(float a,float b,float c,float d,float t){float t2=t*t,t3=t2*t;return .5f*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t2+(-a+3*b-3*c+d)*t3);}
 private void ribbon(Canvas canvas,ArrayList<Point> points,long now,int color){
  if(points.size()<2)return;int steps=Math.min(192,(points.size()-1)*3),n=steps+1;float[] x=new float[n],y=new float[n],w=new float[n],time=new float[n];int[] colors=new int[n];float unit=units();
  for(int i=0;i<n;i++){float pos=i/(float)steps*(points.size()-1);int k=Math.min(points.size()-2,(int)pos);float t=pos-k;Point a=points.get(Math.max(0,k-1)),b=points.get(k),c=points.get(k+1),d=points.get(Math.min(points.size()-1,k+2));x[i]=smooth(a.x,b.x,c.x,d.x,t);y[i]=smooth(a.y,b.y,c.y,d.y,t);long born=b.time+(long)((c.time-b.time)*t);time[i]=born;float remain=Math.max(0,1-(now-born)/(float)effect.life);w[i]=effect.width*unit*.5f*(effect.reference>0?effect.endWidth+(1-effect.endWidth)*remain:(1-effect.taper+effect.taper*i/(float)steps)*remain);colors[i]=effect.style.equals("rainbow")&&!effect.perStroke?hue(born):color;if(effect.style.equals("lightning")&&i>0&&i<steps){x[i]+=(float)Math.sin(born*.31)*w[i];y[i]+=(float)Math.cos(born*.27)*w[i];}}
  // The tail and leading cap are actual mesh tips, rather than round line caps.
  if(effect.endWidth==0)w[0]=0;float cap=effect.reference>0?2.5f*unit:Math.max(unit,w[n-1]*.8f);
  if(trailBitmap!=null){if(effect.glow>0){mesh(canvas,x,y,w,time,colors,2.5f,0,0,1,effect.opacity*.08f*effect.glow,cap,true);mesh(canvas,x,y,w,time,colors,1.6f,0,0,1,effect.opacity*.16f*effect.glow,cap,true);}mesh(canvas,x,y,w,time,colors,1,0,0,1,effect.opacity,cap,true);return;}
  if(effect.style.equals("pixel")){paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setColorFilter(null);for(int i=0;i<n;i+=3){paint.setColor(colors[i]);paint.setAlpha(Math.round(255*effect.opacity));canvas.drawRect(x[i]-w[i],y[i]-w[i],x[i]+w[i],y[i]+w[i],paint);}return;}
  if(!effect.layers.isEmpty())for(Effect.Layer layer:effect.layers){int[] tint=new int[n];for(int i=0;i<n;i++){int c=layerColor(layer.color,(long)time[i]);if(layer.dash>0&&((int)(i/(float)steps*150/layer.dash)&1)==1)c&=0xffffff;tint[i]=c;}mesh(canvas,x,y,w,time,tint,layer.width,layer.offset*unit,layer.wave*unit,layer.frequency,layer.opacity*effect.opacity,cap,false);}
  else {if(effect.glow>0)mesh(canvas,x,y,w,time,colors,3.2f,0,0,1,effect.opacity*.12f*effect.glow,cap,false);mesh(canvas,x,y,w,time,colors,1.55f,0,0,1,effect.opacity*.28f,cap,false);mesh(canvas,x,y,w,time,colors,1,0,0,1,effect.opacity,cap,false);}
  if(effect.core>0){int[] white=new int[n];Arrays.fill(white,Color.WHITE);mesh(canvas,x,y,w,time,white,effect.core,0,0,1,effect.opacity*.85f,cap,false);}
 }
 private void mesh(Canvas canvas,float[] x,float[] y,float[] widths,float[] times,int[] colors,float scale,float offset,float wave,float frequency,float opacity,float cap,boolean textured){
  float[] w=widths;if(scale!=1){w=widths.clone();for(int i=0;i<w.length;i++)w[i]*=scale;}float tw=textured?trailBitmap.getWidth():1,th=textured?trailBitmap.getHeight():1;
  RibbonGeometry geometry=new RibbonGeometry(x,y,w,times,colors,tw,th,effect.uvLength*units(),cap,offset,wave,frequency);
  if(textured&&effect.flipTexture&&x[x.length-1]<x[0])for(int i=1;i<geometry.uv.length;i+=2)geometry.uv[i]=th-geometry.uv[i];
  paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);paint.setAlpha(Math.round(Math.min(1,opacity)*255));paint.setColorFilter(null);paint.setShader(textured?trailShader:null);paint.setXfermode(effect.additive?add:null);canvas.drawVertices(Canvas.VertexMode.TRIANGLES,geometry.vertices.length,geometry.vertices,0,textured?geometry.uv:null,0,geometry.colors,0,geometry.indices,0,geometry.indices.length,paint);paint.setShader(null);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);long now=stillPreview?stillTime:SystemClock.uptimeMillis();paint.setShader(null);paint.setXfermode(null);paint.setColorFilter(null);paint.setStyle(Paint.Style.FILL);
  if(preview){paint.setColor(0xFF172338);paint.setStrokeWidth(density);for(int x=0;x<getWidth();x+=32*density)c.drawLine(x,0,x,getHeight(),paint);for(int y=0;y<getHeight();y+=32*density)c.drawLine(0,y,getWidth(),y,paint);}
  c.save();c.clipRect(left*getWidth(),top*getHeight(),right*getWidth(),bottom*getHeight());boolean anim=false;Iterator<Map.Entry<Integer,ArrayList<Point>>> it=trails.entrySet().iterator();
  while(it.hasNext()){Map.Entry<Integer,ArrayList<Point>> entry=it.next();ArrayList<Point> list=entry.getValue();while(!list.isEmpty()&&now-list.get(0).time>effect.life)list.remove(0);if(list.isEmpty()){it.remove();strokeColors.remove(entry.getKey());continue;}anim=true;ribbon(c,list,now,strokeColors.getOrDefault(entry.getKey(),primary));}
  paint.setShader(null);paint.setXfermode(effect.additive?add:null);Iterator<Spark> si=sparks.iterator();while(si.hasNext()){Spark s=si.next();float age=(now-s.time)/(float)effect.particleLife;if(age>1){si.remove();continue;}anim=true;float t=(now-s.time)/1000f,x=s.x+s.vx*t,y=s.y+s.vy*t+effect.gravity*density*t*t;float size=s.size*(effect.shape.equals("smoke")?1+age:1-.65f*age);int color=effect.style.equals("rainbow")?hue(s.time):s.color;paint.setColor(color);paint.setAlpha((int)(255*effect.opacity*(1-age)*(effect.shape.equals("smoke")?.23:1)));paint.setStyle(Paint.Style.FILL);paint.setStrokeWidth(Math.max(.8f*density,size*.15f));paint.setColorFilter(null);c.save();c.translate(x,y);c.rotate(s.angle+effect.spin*t);drawParticle(c,size,age);c.restore();}
  anim=classicParticles.draw(c,now,effect.opacity)||anim;c.restore();paint.setXfermode(null);paint.setColorFilter(null);paint.setShader(null);
  if(preview&&!anim){paint.setStyle(Paint.Style.FILL);paint.setColor(0xFF73849B);paint.setTextSize(14*density);paint.setTextAlign(Paint.Align.CENTER);c.drawText("在这里划动，预览你的刀光",getWidth()/2f,getHeight()/2f,paint);paint.setTextAlign(Paint.Align.LEFT);}
  if(anim&&!stillPreview)postInvalidateOnAnimation();
 }
 private void drawParticle(Canvas c,float r,float age){
  if(particleBitmap!=null){paint.setColorFilter(effect.tintTexture?imageTint:null);float aspect=particleBitmap.getWidth()/(float)particleBitmap.getHeight();if(aspect>=1)rect.set(-r,-r/aspect,r,r/aspect);else rect.set(-r*aspect,-r,r*aspect,r);c.drawBitmap(particleBitmap,null,rect,paint);paint.setColorFilter(null);return;}
  path.reset();
  switch(effect.shape){
   case "square":c.drawRect(-r,-r,r,r,paint);return;
   case "diamond":path.moveTo(0,-r*1.4f);path.lineTo(r,0);path.lineTo(0,r*1.4f);path.lineTo(-r,0);path.close();break;
   case "star":for(int i=0;i<10;i++){double a=i*Math.PI/5-Math.PI/2;float n=i%2==0?r:r*.4f;float x=(float)Math.cos(a)*n,y=(float)Math.sin(a)*n;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}path.close();break;
   case "spark":c.drawLine(-r*1.5f,0,r*1.5f,0,paint);c.drawLine(0,-r*1.5f,0,r*1.5f,paint);return;
   case "snow":for(int i=0;i<6;i++){c.save();c.rotate(60*i);c.drawLine(0,0,0,-r,paint);c.drawLine(0,-r*.55f,-r*.25f,-r*.78f,paint);c.drawLine(0,-r*.55f,r*.25f,-r*.78f,paint);c.restore();}return;
   case "heart":path.moveTo(0,r);path.cubicTo(-r*2,-r*.1f,-r,-r*1.6f,0,-r*.5f);path.cubicTo(r,-r*1.6f,r*2,-r*.1f,0,r);break;
   case "leaf":case "petal":path.moveTo(-r,r);path.cubicTo(-r*1.2f,-r*.9f,r*.4f,-r*1.4f,r,-r);path.cubicTo(r*1.4f,r*.3f,-r*.1f,r*1.4f,-r,r);break;
   case "butterfly":{float flap=.4f+.6f*(float)Math.abs(Math.sin(age*22));rect.set(-r*flap,-r,r*.1f,r*.1f);c.drawOval(rect,paint);rect.set(-r*.1f,-r,r*flap,r*.1f);c.drawOval(rect,paint);rect.set(-r*.8f*flap,0,0,r*.7f);c.drawOval(rect,paint);rect.set(0,0,r*.8f*flap,r*.7f);c.drawOval(rect,paint);c.drawLine(0,-r*.6f,0,r*.65f,paint);return;}
   case "flower":for(int i=0;i<5;i++){c.save();c.rotate(i*72);rect.set(-r*.35f,-r,r*.35f,0);c.drawOval(rect,paint);c.restore();}c.drawCircle(0,0,r*.25f,paint);return;
   case "clover":for(int i=0;i<4;i++){c.save();c.rotate(i*90);c.drawCircle(0,-r*.5f,r*.5f,paint);c.restore();}c.drawLine(0,0,r*.6f,r*1.3f,paint);return;
   case "note":c.drawCircle(-r*.5f,r*.6f,r*.4f,paint);c.drawLine(-r*.2f,r*.6f,-r*.2f,-r,paint);c.drawLine(-r*.2f,-r,r*.7f,-r*.5f,paint);return;
   case "bubble":paint.setStyle(Paint.Style.STROKE);c.drawCircle(0,0,r,paint);c.drawArc(-r*.65f,-r*.65f,r*.65f,r*.65f,200,70,false,paint);paint.setStyle(Paint.Style.FILL);return;
   case "feather":paint.setStyle(Paint.Style.STROKE);c.drawLine(-r,r,r,-r,paint);for(int i=-2;i<=2;i++){float t=i*r*.27f;c.drawLine(t,-t,t-r*.5f,-t-r*.2f,paint);c.drawLine(t,-t,t+r*.2f,-t+r*.5f,paint);}paint.setStyle(Paint.Style.FILL);return;
   case "crescent":{path.addCircle(0,0,r,Path.Direction.CW);Path cut=new Path();cut.addCircle(r*.55f,-r*.1f,r*.9f,Path.Direction.CW);path.op(cut,Path.Op.DIFFERENCE);break;}
   case "polygon":if(effect.polygon.length>=6){for(int i=0;i<effect.polygon.length;i+=2){float x=effect.polygon[i]*r,y=effect.polygon[i+1]*r;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}path.close();break;}c.drawCircle(0,0,r,paint);return;
   case "text":paint.setTextSize(r*2);paint.setTextAlign(Paint.Align.CENTER);c.drawText(effect.particleText,0,r*.6f,paint);paint.setTextAlign(Paint.Align.LEFT);return;
   default:c.drawCircle(0,0,r,paint);return;
  }
  c.drawPath(path,paint);
 }
}
