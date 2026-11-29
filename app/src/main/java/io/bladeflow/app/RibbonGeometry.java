package io.bladeflow.app;

/** Continuous, arc-length mapped, three-row ribbon with a pointed head.
 * No segment caps, no repeated texture stamps, and bounded joins at reversals.
 */
final class RibbonGeometry {
 final float[] vertices,uv;final int[] colors;final short[] indices;
 RibbonGeometry(float[] x,float[] y,float[] halfWidth,float[] times,int[] tint,float texWidth,float texHeight,float uvLength,float capLength,float offset,float wave,float frequency){
  int n=x.length,columns=n+1;vertices=new float[columns*3*2];uv=new float[vertices.length];colors=new int[columns*3];indices=new short[(columns-1)*12];float[] arc=new float[n];
  for(int i=1;i<n;i++)arc[i]=arc[i-1]+(float)Math.hypot(x[i]-x[i-1],y[i]-y[i-1]);float total=Math.max(.001f,arc[n-1]);
  for(int i=0;i<columns;i++){
   int k=Math.min(i,n-1),a=Math.max(0,k-1),b=Math.min(n-1,k+1);float dx=x[b]-x[a],dy=y[b]-y[a],len=(float)Math.hypot(dx,dy);if(len<.001f){dx=1;dy=0;len=1;}float nx=-dy/len,ny=dx/len;
   float hw=i==n?0:halfWidth[k],cx=x[k],cy=y[k];if(i==n){cx+=dx/len*capLength;cy+=dy/len*capLength;}float off=offset+(float)Math.sin(times[k]*.015f*frequency)*wave;cx+=nx*off;cy+=ny*off;
   float u=i==n?1:(uvLength>0?.98f-(total-.98f*arc[k])/uvLength:arc[k]/total*.98f);
   for(int row=0;row<3;row++){int v=row*columns+i,j=v*2;vertices[j]=cx+nx*hw*(row-1);vertices[j+1]=cy+ny*hw*(row-1);uv[j]=u*texWidth;uv[j+1]=row*.5f*texHeight;colors[v]=tint[k];}
  }
  int q=0;for(int row=0;row<2;row++)for(int i=0;i<columns-1;i++){int a=row*columns+i,b=a+1,c=a+columns,d=c+1;for(int v:new int[]{a,b,c,b,d,c})indices[q++]=(short)v;}
 }
}
