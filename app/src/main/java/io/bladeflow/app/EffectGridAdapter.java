package io.bladeflow.app;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.util.LruCache;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Recycled image cards; thumbnails are cached and generated only for visible items. */
public final class EffectGridAdapter extends BaseAdapter {
 private static final LruCache<String,Bitmap> CACHE=new LruCache<String,Bitmap>(12*1024*1024){@Override protected int sizeOf(String key,Bitmap value){return value.getAllocationByteCount();}};
 private final Context context;private final String selected;private final ArrayList<Effect> items=new ArrayList<>();
 public EffectGridAdapter(Context context,String selected){this.context=context;this.selected=selected;}
 public void setItems(List<Effect> effects){items.clear();items.addAll(effects);notifyDataSetChanged();}
 @Override public int getCount(){return items.size();}
 @Override public Effect getItem(int position){return items.get(position);}
 @Override public long getItemId(int position){return position;}
 private int dp(float n){return Math.round(n*context.getResources().getDisplayMetrics().density);}
 private static final class Holder {ImageView image;TextView name,category;LinearLayout card;}
 public static Bitmap previewImage(Context c,Effect e,int width,int height){String key=e.json()+"@"+width+"x"+height;Bitmap b=CACHE.get(key);if(b==null){b=TrailView.thumbnail(c,e,width,height);CACHE.put(key,b);}return b;}
 @Override public View getView(int position,View recycled,ViewGroup parent){
  Holder h;
  if(recycled==null){h=new Holder();h.card=new LinearLayout(context);h.card.setOrientation(LinearLayout.VERTICAL);h.card.setPadding(dp(7),dp(7),dp(7),dp(10));h.card.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
   h.image=new ImageView(context);h.image.setScaleType(ImageView.ScaleType.FIT_XY);GradientDrawable clip=new GradientDrawable();clip.setColor(0xFF122037);clip.setCornerRadius(dp(10));h.image.setBackground(clip);h.image.setClipToOutline(true);h.card.addView(h.image,new LinearLayout.LayoutParams(-1,dp(100)));
   h.name=new TextView(context);h.name.setTextSize(14);h.name.setTypeface(null,Typeface.BOLD);h.name.setSingleLine(true);h.name.setEllipsize(android.text.TextUtils.TruncateAt.END);h.name.setPadding(dp(3),dp(8),dp(3),0);h.card.addView(h.name);
   h.category=new TextView(context);h.category.setTextSize(10);h.category.setSingleLine(true);h.category.setEllipsize(android.text.TextUtils.TruncateAt.END);h.category.setPadding(dp(3),dp(3),dp(3),0);h.card.addView(h.category);h.card.setTag(h);recycled=h.card;
  }else h=(Holder)recycled.getTag();
  Effect e=getItem(position);boolean active=e.id.equals(selected);GradientDrawable background=new GradientDrawable();background.setColor(active?0xFF18322F:0xFF172236);background.setCornerRadius(dp(15));background.setStroke(dp(active?2:1),active?0xFF70F4CE:0xFF28374D);h.card.setBackground(background);
  String category = EffectCollection.categoryOf(e);
  h.name.setText(e.name);h.name.setTextColor(active?0xFF70F4CE:0xFFE8EFF9);h.category.setText(active?"✓ 正在使用 · "+category:category);h.category.setTextColor(active?0xFF9CE7CD:0xFF8B9BB2);h.card.setContentDescription(e.name+"，"+category+(active?"，正在使用":"，点按选择刀光"));
  int columns=parent instanceof GridView?((GridView)parent).getNumColumns():2;if(columns<1)columns=2;int total=parent.getWidth()>0?parent.getWidth():context.getResources().getDisplayMetrics().widthPixels-dp(40);int width=Math.max(96,Math.min(560,(total-dp(12)*(columns-1))/columns-dp(14)));h.image.setImageBitmap(previewImage(context,new Prefs(context).globals().apply(e),width,dp(100)));return recycled;
 }
}
