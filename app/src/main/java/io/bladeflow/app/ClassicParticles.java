package io.bladeflow.app;
import android.content.Context;
import android.graphics.*;
import java.util.*;

/** Original multi-channel sprites: timed emission, velocity ranges and size/color curves. */
final class ClassicParticles {
 private static final int LIMIT=512;
 private static final class State {long start,last;float x,y;float[] credit;boolean[] started;State(long now,float x,float y,int n){start=last=now;this.x=x;this.y=y;credit=new float[n];started=new boolean[n];}}
 private static final class Particle {ParticleSpec spec;Bitmap image;long born;float x,y,vx,vy,gx,gy,unit,angle,spin0,spin1,cx0,cx1,cy0,cy1,phase;float[] size;int[] colors;}
 private final Context context;private final Random random=new Random();private final Map<Integer,State> states=new HashMap<>();private final ArrayList<Particle> particles=new ArrayList<>();private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);private final RectF rect=new RectF();private final PorterDuffXfermode add=new PorterDuffXfermode(PorterDuff.Mode.ADD);
 ClassicParticles(Context c){context=c;}
 void clear(){states.clear();particles.clear();}
 void seed(long n){random.setSeed(n);}
 void end(int id){states.remove(id);}
 private float range(float a,float b){return a+(b-a)*random.nextFloat();}
 private int color(int a,int b){return Color.argb(Math.round(range(Color.alpha(a),Color.alpha(b))),Math.round(range(Color.red(a),Color.red(b))),Math.round(range(Color.green(a),Color.green(b))),Math.round(range(Color.blue(a),Color.blue(b))));}
 void emit(Effect effect,int id,float x,float y,long now,float unit){
  if(effect.emitters.isEmpty())return;State state=states.get(id);boolean first=state==null;if(first){state=new State(now,x,y,effect.emitters.size());states.put(id,state);}float dt=Math.max(0,Math.min(.05f,(now-state.last)/1000f));float age=(now-state.start)/1000f;
  for(int i=0;i<effect.emitters.size();i++){ParticleSpec spec=effect.emitters.get(i);if(age<spec.delay)continue;state.credit[i]+=(!state.started[i]?spec.initial:0)+dt*spec.rate;state.started[i]=true;int count=Math.min(24,(int)state.credit[i]);state.credit[i]-=count;
   for(int k=0;k<count&&particles.size()<LIMIT;k++){float f=(k+.5f)/Math.max(1,count);spawn(spec,state.x+(x-state.x)*f,state.y+(y-state.y)*f,now-(long)((1-f)*dt*1000),unit);}
  }state.x=x;state.y=y;state.last=now;
 }
 private void spawn(ParticleSpec s,float x,float y,long now,float unit){
  Bitmap bitmap=EffectImages.get(context,s.texture,false);if(bitmap==null)return;Particle p=new Particle();p.spec=s;p.image=bitmap;p.x=x;p.y=y;p.born=now;p.unit=unit;
  // The original emitter stores velocity / 2; Android's vertical axis points down.
  p.vx=range(s.velocity[0],s.velocity[2])*.5f*unit;p.vy=-range(s.velocity[1],s.velocity[3])*.5f*unit;p.gx=range(s.gravity[0],s.gravity[2])*unit;p.gy=-range(s.gravity[1],s.gravity[3])*unit;
  p.size=new float[]{range(s.size[0],s.size[1]),range(s.size[2],s.size[3]),range(s.size[4],s.size[5])};p.colors=new int[]{color(s.colors[0],s.colors[1]),color(s.colors[2],s.colors[3]),color(s.colors[4],s.colors[5])};
  p.angle=range(s.angle[0],s.angle[1]);if(s.directional)p.angle+=(float)Math.toDegrees(Math.atan2(p.vy,p.vx));p.spin0=range(s.spin[0],s.spin[1]);p.spin1=range(s.spin[2],s.spin[3]);p.cx0=range(s.cycleX[0],s.cycleX[1]);p.cx1=range(s.cycleX[2],s.cycleX[3]);p.cy0=range(s.cycleY[0],s.cycleY[1]);p.cy1=range(s.cycleY[2],s.cycleY[3]);p.phase=range(0,6.283f);particles.add(p);
 }
 private static float lerp(float a,float b,float t){return a+(b-a)*t;}
 private static int mix(int a,int b,float t){return Color.argb(Math.round(lerp(Color.alpha(a),Color.alpha(b),t)),Math.round(lerp(Color.red(a),Color.red(b),t)),Math.round(lerp(Color.green(a),Color.green(b),t)),Math.round(lerp(Color.blue(a),Color.blue(b),t)));}
 private static float travel(float v,float g,float friction,float seconds){
  if(friction>.9999f)return v*seconds+g*seconds*seconds*.5f;
  if(friction<.0001f)return 0;double k=-Math.log(friction)*60,decay=Math.exp(-k*seconds);return (float)(v*(1-decay)/k+g*(seconds/k-(1-decay)/(k*k)));
 }
 boolean draw(Canvas canvas,long now,float opacity){
  Iterator<Particle> it=particles.iterator();while(it.hasNext()){
   Particle p=it.next();ParticleSpec s=p.spec;float seconds=Math.max(0,(now-p.born)/1000f),age=seconds/s.life;if(age>=1){it.remove();continue;}int segment=age<.5f?0:1;float t=age<.5f?age*2:(age-.5f)*2;
   float size=lerp(p.size[segment],p.size[segment+1],t)*p.unit;int color=mix(p.colors[segment],p.colors[segment+1],t);float x=p.x+travel(p.vx,p.gx,lerp(s.friction[0],s.friction[2],age),seconds),y=p.y+travel(p.vy,p.gy,lerp(s.friction[1],s.friction[3],age),seconds);
   if(s.grid>0){float grid=s.grid*p.unit;x=Math.round(x/grid)*grid;y=Math.round(y/grid)*grid;}
   paint.setColor(Color.WHITE);paint.setAlpha(Math.round(Color.alpha(color)*opacity));paint.setColorFilter(new LightingColorFilter(color&0xffffff,0));paint.setXfermode(s.additive?add:null);float aspect=p.image.getWidth()/(float)p.image.getHeight();
   canvas.save();canvas.translate(x,y);canvas.rotate(p.angle+360*(p.spin0*seconds+(p.spin1-p.spin0)*seconds*age*.5f));float sx=p.cx0==0&&p.cx1==0?1:(float)Math.cos(p.phase+6.283f*(p.cx0*seconds+(p.cx1-p.cx0)*seconds*age*.5f));float sy=p.cy0==0&&p.cy1==0?1:(float)Math.cos(p.phase+6.283f*(p.cy0*seconds+(p.cy1-p.cy0)*seconds*age*.5f));canvas.scale(sx,sy);rect.set(-size*aspect,-size,size*aspect,size);canvas.drawBitmap(p.image,null,rect,paint);canvas.restore();
  }paint.setXfermode(null);paint.setColorFilter(null);return !particles.isEmpty();
 }
 int count(){return particles.size();}
}
