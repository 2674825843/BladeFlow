package io.bladeflow.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import rikka.shizuku.Shizuku;

public final class MainActivity extends Activity {
    private static final int BG=0xFF0B101B,CARD=0xFF141E2E,TEXT=0xFFE8EFF9,MUTED=0xFF8B9BB2,ACCENT=0xFF70F4CE;
    private Prefs prefs;private Effect effect;private LinearLayout root;private TrailView preview;private TextView status,effectName,scopeLabel,regionLabel;private Button start;private TextView libraryCount;private EffectStore store;private byte[] pendingExport;
    private final StartupFlow startup=new StartupFlow();private boolean resumed,startingService;private AlertDialog startDialog;private Dialog libraryDialog;
    private final Handler handler=new Handler(Looper.getMainLooper());private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Runnable ticker=new Runnable(){public void run(){updateStatus();advanceStartup();handler.postDelayed(this,1300);}};
    private final Shizuku.OnRequestPermissionResultListener permission=(code,result)->runOnUiThread(()->{if(code!=10)return;boolean granted=result==PackageManager.PERMISSION_GRANTED;startup.permissionResult(granted);if(!granted)toast("未获得触摸权限，已取消启动");updateStatus();advanceStartup();});
    private final Shizuku.OnBinderReceivedListener received=()->runOnUiThread(()->{updateStatus();advanceStartup();});
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs = new Prefs(this);
        prefs.removeLegacyAi();
        store = new EffectStore(this);
        effect = prefs.effect();
        if (!prefs.raw().contains("effect")) {
            effect = store.all().get(0);
            prefs.effect(effect);
        } else if (effect.id.startsWith(EffectCollection.LEGACY_FRUIT_NINJA_PREFIX)) {
            String importedId = "imported." + effect.id;
            List<Effect> catalog = store.all();
            effect = catalog.stream().filter(item -> item.id.equals(importedId)).findFirst().orElse(catalog.get(0));
            prefs.effect(effect);
        }
        if(state!=null)startup.restore(state.getInt("startup",0));Shizuku.addRequestPermissionResultListener(permission);Shizuku.addBinderReceivedListenerSticky(received);build();if(Intent.ACTION_VIEW.equals(getIntent().getAction())&&getIntent().getData()!=null)handler.post(()->importUri(getIntent().getData()));
    }
    private int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(3),1);return t;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private void space(LinearLayout parent,int h){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private void label(LinearLayout parent,String title,String subtitle){TextView t=text(title,19,TEXT);t.setTypeface(null,Typeface.BOLD);parent.addView(t);if(subtitle!=null){space(parent,5);parent.addView(text(subtitle,12,MUTED));}space(parent,12);}
    private LinearLayout card(){LinearLayout c=column();c.setPadding(dp(18),dp(18),dp(18),dp(18));c.setBackground(shape(CARD,20));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(16);root.addView(c,lp);return c;}
    private Button button(String title,boolean primary,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setTextSize(14);b.setTextColor(primary?BG:TEXT);b.setBackground(shape(primary?ACCENT:0xFF25334A,12));b.setMinHeight(dp(46));b.setPadding(dp(10),dp(8),dp(10),dp(8));b.setOnClickListener(v->action.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.topMargin=dp(8);b.setLayoutParams(lp);return b;}
    private EditText input(String hint,String value){EditText e=new EditText(this);e.setTextColor(TEXT);e.setHintTextColor(MUTED);e.setTextSize(14);e.setHint(hint);e.setText(value);e.setPadding(dp(12),dp(10),dp(12),dp(10));e.setBackground(shape(0xFF0D1624,10));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);e.setLayoutParams(lp);return e;}
    private void build(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root=column();root.setPadding(dp(20),dp(25),dp(20),dp(28));scroll.addView(root);setContentView(scroll);
        View decor=getWindow().getDecorView();decor.setOnApplyWindowInsetsListener((v,insets)->{int top=insets.getSystemWindowInsetTop(),bottom=insets.getSystemWindowInsetBottom();root.setPadding(dp(20),dp(22)+top,dp(20),dp(28)+bottom);return insets;});decor.requestApplyInsets();
        TextView brand=text("B L A D E F L O W",11,ACCENT);root.addView(brand);space(root,8);TextView title=text("让每次划动，都有锋芒。",28,TEXT);title.setTypeface(null,Typeface.BOLD);root.addView(title);space(root,8);root.addView(text("刀光 · 离线刀光收藏馆",14,MUTED));space(root,22);
        LinearLayout run=card();label(run,"一键开启刀光","首次自动引导授权，完成后日常点一下即可启动。");
        start=button("一键开启刀光",true,this::toggle);run.addView(start);space(run,12);status=text("",13,MUTED);run.addView(status);
        run.addView(button("启动帮助与权限设置",false,this::startupHelp));
        LinearLayout demo=card();effectName=text(effect.name+" / 实时预览",16,TEXT);demo.addView(effectName);space(demo,12);preview=new TrailView(this,true);preview.setBackground(shape(0xFF0C1525,14));preview.effect(prefs.globals().apply(effect));demo.addView(preview,new LinearLayout.LayoutParams(-1,dp(220)));demo.addView(text("多指触摸 · 发光拖尾 · 抬手渐隐",11,MUTED));
        LinearLayout presets=card();label(presets,"刀光收藏",null);libraryCount=text("",12,MUTED);presets.addView(libraryCount);presets.addView(button("选择刀光",true,this::library));presets.addView(button("全局调节",false,this::editEffect));presets.addView(button("收藏当前刀光",false,this::saveCurrent));
        LinearLayout packs=card();label(packs,"增加新的刀光","在聊天中定制，下载刀光包后导入即可，无需重装。");packs.addView(button("导入刀光包",true,this::openImport));packs.addView(button("导出 / 备份我的刀光",false,this::exportMenu));packs.addView(button("刀光包使用说明",false,this::packHelp));
        LinearLayout range=card();label(range,"选择生效范围","可组合应用范围与屏幕矩形区域。");scopeLabel=text("",13,MUTED);range.addView(scopeLabel);range.addView(button("选择应用范围",false,this::scopeDialog));regionLabel=text("",13,MUTED);range.addView(regionLabel);range.addView(button("设置屏幕区域",false,this::regionDialog));range.addView(button("坐标校准 / 横竖屏设置",false,this::calibrate));
        root.addView(text("读取瞬时触摸坐标，不读取文字或屏幕画面。\n特效与设置保存在本机；本软件不连接 AI 接口。",11,MUTED));refreshLabels();updateCollection();updateStatus();
    }
    private void apply(Effect e){effect=e;prefs.effect(e);preview.effect(prefs.globals().apply(e));effectName.setText(e.name+" / 实时预览");refreshService();}
    private void refreshService(){if(OverlayService.running)startService(new Intent(this,OverlayService.class).setAction("refresh"));}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private boolean granted(){try{return Shizuku.pingBinder()&&Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED;}catch(Exception e){return false;}}
    private void authorize(){try{if(!Shizuku.pingBinder()){new AlertDialog.Builder(this).setTitle("先启动 Shizuku").setMessage("请安装并启动 Shizuku，通过无线调试配对激活。然后回到本软件点击授权。").setPositiveButton("打开 Shizuku",(d,w)->{Intent i=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");if(i!=null)startActivity(i);else startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/download/")));}).setNegativeButton("关闭",null).show();}else if(granted())toast("Shizuku 已授权");else Shizuku.requestPermission(10);}catch(Exception e){toast("授权失败："+e.getMessage());}}
    private boolean binderAvailable(){try{return Shizuku.pingBinder();}catch(Exception e){return false;}}
    private void toggle(){
        if(OverlayService.running||startingService){startup.cancel();startingService=false;stopService(new Intent(this,OverlayService.class));handler.postDelayed(this::updateStatus,250);return;}
        if(startup.pending()){startup.cancel();if(startDialog!=null)startDialog.dismiss();updateStatus();return;}
        startup.begin();advanceStartup();updateStatus();
    }
    private void advanceStartup(){
        if(!resumed||isFinishing()||isDestroyed()||!startup.pending())return;
        boolean available=binderAvailable();
        if(available&&startDialog!=null){startDialog.dismiss();startDialog=null;}
        boolean notification=Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED||prefs.raw().getBoolean("notificationAsked",false);
        StartupFlow.Action action=startup.next(new StartupFlow.State(available,granted(),Settings.canDrawOverlays(this),notification));
        try{
            switch(action){
                case OPEN_SHIZUKU: showActivation();break;
                case REQUEST_SHIZUKU: Shizuku.requestPermission(10);break;
                case OPEN_OVERLAY:
                    toast("请允许悬浮窗；返回后将自动继续启动");
                    startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())),24);break;
                case REQUEST_NOTIFICATIONS:
                    prefs.raw().edit().putBoolean("notificationAsked",true).apply();
                    if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},11);else handler.post(this::advanceStartup);break;
                case START_SERVICE:
                    startingService=true;prefs.raw().edit().putString("status","正在启动触摸引擎…").apply();
                    startForegroundService(new Intent(this,OverlayService.class));handler.postDelayed(()->{startingService=false;updateStatus();},1200);break;
                default:break;
            }
        }catch(Exception e){startup.cancel();startingService=false;toast("启动未完成："+e.getMessage());}
        updateStatus();
    }
    private void showActivation(){
        if(startDialog!=null&&startDialog.isShowing())return;
        Intent manager=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
        startDialog=new AlertDialog.Builder(this).setTitle(manager==null?"首次准备：安装触摸服务":"触摸服务尚未激活")
            .setMessage(manager==null?"全局刀光需要 Shizuku 提供触摸权限。请先从官方网站安装并启动 Shizuku，完成后回到本软件，将自动继续授权和开启。\n\n这项准备无法由普通应用自动确认。":"请在 Shizuku 中激活服务，然后返回本软件，将自动继续开启刀光。\n\n首次需要无线调试配对；手机重启后通常需要重新激活。后续服务运行时，直接点“一键开启刀光”即可。")
            .setPositiveButton(manager==null?"前往安装":"打开 Shizuku",(d,w)->{try{startActivity(manager!=null?manager:new Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/download/")));}catch(Exception e){startup.cancel();toast("无法打开准备页面："+e.getMessage());}})
            .setNegativeButton("取消启动",(d,w)->{startup.cancel();updateStatus();})
            .setOnCancelListener(d->{startup.cancel();updateStatus();}).create();startDialog.show();
    }
    private void startupHelp(){new AlertDialog.Builder(this).setTitle("启动帮助").setItems(new String[]{"打开 Shizuku / 首次激活","打开悬浮窗权限","使用说明与系统适配"},(d,w)->{if(w==0){if(startup.pending())showActivation();else authorize();}else if(w==1)startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));else help();}).setNegativeButton("关闭",null).show();}
    private void updateStatus(){if(status==null)return;String device=Build.MANUFACTURER+" "+Build.MODEL+" · Android "+Build.VERSION.RELEASE;String progress=OverlayService.running?prefs.raw().getString("status","准备中"):startingService?"正在启动刀光…":startup.pending()?(binderAvailable()?"正在完成授权，完成后自动开启…":"等待激活触摸服务；激活后返回即可继续"):"刀光已停止；下方预览无需授权即可使用";status.setText(device+"\n触摸服务 "+(granted()?"就绪":binderAvailable()?"等待授权":"未激活")+" · 悬浮窗 "+(Settings.canDrawOverlays(this)?"已允许":"未允许")+"\n"+progress);if(start!=null)start.setText(OverlayService.running||startingService?"停止刀光":startup.pending()?"取消启动":"一键开启刀光");}
    private LinearLayout dialogLayout(){LinearLayout l=column();l.setPadding(dp(22),dp(8),dp(22),dp(16));return l;}

    private void openImport(){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),22);}
    private void updateCollection(){if(libraryCount!=null)libraryCount.setText("内置 "+(store.all().size()-store.custom().size())+" 款 · 我的刀光 "+store.custom().size()+" 款");}
    private void library(){
        if(libraryDialog!=null)libraryDialog.dismiss();List<Effect> all=store.all();List<Effect> filtered=new ArrayList<>();Dialog dialog=new Dialog(this);libraryDialog=dialog;dialog.setOnDismissListener(d->{if(libraryDialog==dialog)libraryDialog=null;});dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout l=column();l.setPadding(dp(16),dp(18),dp(16),dp(16));l.setBackgroundColor(BG);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);TextView heading=text("选择刀光",23,TEXT);heading.setTypeface(null,Typeface.BOLD);top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));Button done=button("完成",false,dialog::dismiss);top.addView(done,new LinearLayout.LayoutParams(dp(72),dp(42)));l.addView(top);
        TextView count=text("点击图片选择，长按收藏或管理",12,MUTED);space(l,8);l.addView(count);
        EditText search=input("搜索刀光名称…","");search.setSingleLine(true);l.addView(search);
        List<String> categories = new ArrayList<>(Arrays.asList("全部", EffectCollection.CLASSIC));
        if (all.stream().anyMatch(item -> EffectCollection.FRUIT_NINJA.equals(EffectCollection.categoryOf(item)))) {
            categories.add(EffectCollection.FRUIT_NINJA);
        }
        Spinner category = new Spinner(this);
        category.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories));
        l.addView(category);
        space(l,6);
        GridView grid=new GridView(this);grid.setNumColumns(2);grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);grid.setHorizontalSpacing(dp(12));grid.setVerticalSpacing(dp(12));grid.setPadding(0,0,0,dp(10));grid.setClipToPadding(false);grid.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        EffectGridAdapter adapter=new EffectGridAdapter(this,effect.id);grid.setAdapter(adapter);
        FrameLayout frame=new FrameLayout(this);frame.addView(grid,new FrameLayout.LayoutParams(-1,-1));TextView empty=text("没有找到匹配的刀光",15,MUTED);empty.setGravity(Gravity.CENTER);frame.addView(empty,new FrameLayout.LayoutParams(-1,-1));grid.setEmptyView(empty);l.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
        grid.addOnLayoutChangeListener((v,a,b,c,d,aa,bb,cc,dd)->{int cols=c-a>=dp(600)?3:2;if(grid.getNumColumns()!=cols)grid.setNumColumns(cols);});
        Set<String> customIds=new HashSet<>();for(Effect e:store.custom())customIds.add(e.id);
        Runnable filter = () -> {
            String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            int position = Math.max(0, category.getSelectedItemPosition());
            String selected = categories.get(position);
            filtered.clear();
            for (Effect item : all) {
                String group = EffectCollection.categoryOf(item);
                String searchable = (item.name + " " + group + " " + item.category).toLowerCase(Locale.ROOT);
                if ((position == 0 || selected.equals(group)) && searchable.contains(query)) filtered.add(item);
            }
            adapter.setItems(filtered);
            count.setText("显示 " + filtered.size() + " 款 · 点击图片选择 · 长按管理");
        };
        grid.setOnItemClickListener((parent,v,pos,id)->{apply(adapter.getItem(pos));dialog.dismiss();});
        grid.setOnItemLongClickListener((parent,v,pos,id)->{Effect e=adapter.getItem(pos);List<String> actions=new ArrayList<>(Arrays.asList("应用刀光","另存到我的刀光","查看说明"));if(customIds.contains(e.id))actions.add("删除这款刀光");new AlertDialog.Builder(this).setTitle(e.name).setItems(actions.toArray(new String[0]),(d,w)->{if(w==0){apply(e);dialog.dismiss();}else if(w==1){try{store.saveCurrent(e);updateCollection();toast("已加入我的刀光");dialog.dismiss();}catch(Exception ex){toast(ex.getMessage());}}else if(w==2)new AlertDialog.Builder(this).setTitle(e.name).setMessage(EffectCollection.categoryOf(e)+"\n\n"+(e.description.isEmpty()?"本地刀光效果":e.description)).setPositiveButton("确定",null).show();else{try{store.delete(e.id);if(effect.id.equals(e.id))apply(Effect.preset(0));updateCollection();dialog.dismiss();toast("已删除");}catch(Exception ex){toast(ex.getMessage());}}}).show();return true;});
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){filter.run();}public void afterTextChanged(android.text.Editable e){}});
        category.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> p,View v,int position,long id){filter.run();}public void onNothingSelected(android.widget.AdapterView<?> p){}});
        dialog.setContentView(l);Window window=dialog.getWindow();if(window!=null){window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(BG));window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);}
        l.setOnApplyWindowInsetsListener((v,insets)->{l.setPadding(dp(16)+insets.getSystemWindowInsetLeft(),dp(14)+insets.getSystemWindowInsetTop(),dp(16)+insets.getSystemWindowInsetRight(),dp(12)+insets.getSystemWindowInsetBottom());return insets;});
        dialog.show();if(window!=null)window.setLayout(-1,-1);l.requestApplyInsets();grid.requestFocus();filter.run();
    }
    private void importUri(Uri uri){
        if(libraryDialog!=null)libraryDialog.dismiss();
        toast("正在读取刀光包…");worker.submit(()->{try(InputStream in=getContentResolver().openInputStream(uri)){EffectPack pack=EffectPack.read(in);runOnUiThread(()->{if(isFinishing()||isDestroyed())return;StringBuilder names=new StringBuilder();for(int i=0;i<Math.min(pack.effects.size(),14);i++)names.append("· ").append(pack.effects.get(i).name).append('\n');if(pack.effects.size()>14)names.append("…共 ").append(pack.effects.size()).append(" 款");new AlertDialog.Builder(this).setTitle("导入："+pack.name).setMessage(names+"\n同一 id 的已导入刀光会更新，其他收藏保留。").setPositiveButton("导入",(d,w)->installPack(pack)).setNegativeButton("取消",null).show();});}catch(Exception e){runOnUiThread(()->toast("无法导入："+e.getMessage()));}});
    }
    private void installPack(EffectPack pack){worker.submit(()->{try{int count=store.install(pack);String id=pack.effects.get(0).id;if(id.startsWith("builtin."))id="imported."+id.substring(0,Math.min(80,id.length()));Effect first=null;for(Effect e:store.custom())if(e.id.equals(id)){first=e;break;}Effect chosen=first;runOnUiThread(()->{if(isFinishing()||isDestroyed())return;if(chosen!=null)apply(chosen);updateCollection();toast("已添加或更新 "+count+" 款刀光，无需重装");});}catch(Exception e){runOnUiThread(()->toast("导入失败："+e.getMessage()));}});}
    private void saveCurrent(){try{store.saveCurrent(effect);updateCollection();toast("当前刀光已收藏");}catch(Exception e){toast(e.getMessage());}}
    private void exportMenu(){new AlertDialog.Builder(this).setTitle("导出刀光包").setItems(new String[]{"导出当前刀光","备份我的全部刀光"},(d,w)->worker.submit(()->{try{byte[] bytes=store.export(w==1,effect).write();runOnUiThread(()->{if(isFinishing()||isDestroyed())return;pendingExport=bytes;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,w==0?"BladeFlow-effect.bladepack":"BladeFlow-collection.bladepack"),23);});}catch(Exception e){runOnUiThread(()->toast("无法导出："+e.getMessage()));}})).setNegativeButton("取消",null).show();}
    private void packHelp(){new AlertDialog.Builder(this).setTitle("以后怎样增加新刀光？").setMessage("1. 在聊天中告诉我想要的刀光颜色、形状、拖尾和粒子效果。\n\n2. 下载我给你的 .bladepack 刀光包。\n\n3. 点击“导入刀光包”，选择文件。导入后会加入“我的刀光”，不需要重新安装软件。\n\n刀光包支持多层光轨、20 种粒子形状、PNG 粒子图和 PNG 刀光纹理。全程离线，不需要 API。").setPositiveButton("知道了",null).show();}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(Intent.ACTION_VIEW.equals(intent.getAction())&&intent.getData()!=null)importUri(intent.getData());}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==24){boolean allowed=Settings.canDrawOverlays(this);startup.overlayResult(allowed);if(!allowed)toast("悬浮窗未授权，已取消启动");handler.post(this::advanceStartup);updateStatus();return;}
        if(result!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();
        if(request==22){importUri(uri);return;}
        if(request==23){byte[] bytes=pendingExport;pendingExport=null;if(bytes==null){toast("导出准备已失效，请重试");return;}worker.submit(()->{try(OutputStream out=getContentResolver().openOutputStream(uri)){out.write(bytes);runOnUiThread(()->toast("刀光包已导出"));}catch(Exception e){runOnUiThread(()->toast("导出失败："+e.getMessage()));}});}
    }
    private void scopeDialog(){String[] titles={"所有应用","仅指定应用","排除指定应用"};String current=prefs.raw().getString("scope","all");new AlertDialog.Builder(this).setTitle("应用生效范围").setSingleChoiceItems(titles,current.equals("all")?0:current.equals("only")?1:2,(d,w)->{d.dismiss();if(w==0){prefs.raw().edit().putString("scope","all").apply();refreshLabels();refreshService();}else appPicker(w==1?"only":"except");}).setNegativeButton("关闭",null).show();}
    private void appPicker(String mode){toast("正在读取可启动应用…");worker.submit(()->{List<ResolveInfo> apps=getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);TreeMap<String,String> byPackage=new TreeMap<>();for(ResolveInfo r:apps)byPackage.put(r.activityInfo.packageName,r.loadLabel(getPackageManager()).toString());Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);ResolveInfo launcher=getPackageManager().resolveActivity(home,PackageManager.MATCH_DEFAULT_ONLY);if(launcher!=null)byPackage.put(launcher.activityInfo.packageName,"系统桌面");List<Map.Entry<String,String>> list=new ArrayList<>(byPackage.entrySet());list.sort(Comparator.comparing(Map.Entry::getValue));runOnUiThread(()->{if(isFinishing()||isDestroyed())return;String[] labels=new String[list.size()];boolean[] checked=new boolean[list.size()];Set<String> selected=new HashSet<>(prefs.raw().getStringSet("packages",Collections.emptySet()));for(int i=0;i<list.size();i++){labels[i]=list.get(i).getValue()+"\n"+list.get(i).getKey();checked[i]=selected.contains(list.get(i).getKey());}new AlertDialog.Builder(this).setTitle(mode.equals("only")?"只在这些应用显示":"这些应用不显示").setMultiChoiceItems(labels,checked,(d,w,value)->{if(value)selected.add(list.get(w).getKey());else selected.remove(list.get(w).getKey());}).setPositiveButton("保存",(d,w)->{prefs.raw().edit().putString("scope",mode).putStringSet("packages",selected).apply();refreshLabels();refreshService();}).setNegativeButton("取消",null).show();});});}
    private void refreshLabels(){if(scopeLabel==null)return;String s=prefs.raw().getString("scope","all");int n=prefs.raw().getStringSet("packages",Collections.emptySet()).size();scopeLabel.setText(s.equals("all")?"当前：所有应用":s.equals("only")?"当前：仅 "+n+" 个应用":"当前：排除 "+n+" 个应用");regionLabel.setText(String.format(Locale.CHINA,"区域：左 %.0f%% / 上 %.0f%% / 右 %.0f%% / 下 %.0f%%",prefs.raw().getFloat("left",0)*100,prefs.raw().getFloat("top",0)*100,prefs.raw().getFloat("right",1)*100,prefs.raw().getFloat("bottom",1)*100));}
    private void regionDialog(){LinearLayout l=dialogLayout();l.addView(text("以屏幕左上角为 (0%, 0%)，右下角为 (100%, 100%)。横竖屏均按当前屏幕比例计算。",12,MUTED));String[] keys={"left","top","right","bottom"},names={"左边界 %","上边界 %","右边界 %","下边界 %"};EditText[] e=new EditText[4];for(int i=0;i<4;i++){e[i]=input(names[i],String.valueOf(Math.round(prefs.raw().getFloat(keys[i],i<2?0:1)*100)));e[i].setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);l.addView(text(names[i],12,MUTED));l.addView(e[i]);}AlertDialog d=new AlertDialog.Builder(this).setTitle("屏幕生效区域").setView(l).setPositiveButton("保存",null).setNeutralButton("恢复全屏",(a,w)->{prefs.raw().edit().putFloat("left",0).putFloat("top",0).putFloat("right",1).putFloat("bottom",1).apply();refreshLabels();refreshService();}).setNegativeButton("取消",null).create();d.setOnShowListener(x->d.getButton(-1).setOnClickListener(v->{try{float[] f=new float[4];for(int i=0;i<4;i++){f[i]=Float.parseFloat(e[i].getText().toString())/100f;if(!Float.isFinite(f[i])||f[i]<0||f[i]>1)throw new Exception();}if(f[0]>=f[2]||f[1]>=f[3])throw new Exception();SharedPreferences.Editor editor=prefs.raw().edit();for(int i=0;i<4;i++)editor.putFloat(keys[i],f[i]);editor.apply();refreshLabels();refreshService();d.dismiss();}catch(Exception ex){toast("请输入 0–100，且左 < 右、上 < 下");}}));d.show();}
    private void calibrate(){LinearLayout l=dialogLayout();l.addView(text("自动跟随横竖屏。如果刀光与手指方向不一致，可在这里修正触摸面板的自然方向。",12,MUTED));Spinner spinner=new Spinner(this);spinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"自动（默认）","额外旋转 90°","额外旋转 180°","额外旋转 270°"}));spinner.setSelection(prefs.raw().getInt("rotation",0));l.addView(spinner);CheckBox x=new CheckBox(this),y=new CheckBox(this);x.setText("水平镜像");y.setText("垂直镜像");x.setTextColor(TEXT);y.setTextColor(TEXT);x.setChecked(prefs.raw().getBoolean("flipX",false));y.setChecked(prefs.raw().getBoolean("flipY",false));l.addView(x);l.addView(y);new AlertDialog.Builder(this).setTitle("坐标校准").setView(l).setPositiveButton("保存",(d,w)->{prefs.raw().edit().putInt("rotation",spinner.getSelectedItemPosition()).putBoolean("flipX",x.isChecked()).putBoolean("flipY",y.isChecked()).apply();refreshService();}).setNegativeButton("取消",null).show();}
    private void editEffect(){
        GlobalSettings settings=prefs.globals();LinearLayout l=dialogLayout();
        l.addView(text("以下数值对所有刀光共同生效，切换后继续沿用。倍率 100%、附加光晕 0% 为默认值。经典组的宽度、拖尾和粒子配置来自原始资源。",13,MUTED));
        String[] names={"刀锋宽度","拖尾时长","粒子数量","粒子大小","粒子寿命","粒子扩散","粒子速度","整体不透明度","附加光晕"};
        for(int i=0;i<names.length;i++){final int index=i;int min=i==2||i==5||i==8?0:25,max=i>=7?100:300;int value=Math.round(settings.values[i]*100);space(l,14);TextView label=text(names[i]+"："+value+"%",14,TEXT);l.addView(label);SeekBar slider=new SeekBar(this);slider.setMax(max-min);slider.setProgress(value-min);slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int v,boolean user){settings.values[index]=(v+min)/100f;label.setText(names[index]+"："+(v+min)+"%");}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});l.addView(slider);}
        ScrollView scroll=new ScrollView(this);scroll.addView(l);
        new AlertDialog.Builder(this).setTitle("全局调节").setView(scroll).setPositiveButton("应用",(d,w)->{prefs.globals(settings);preview.effect(prefs.globals().apply(effect));refreshService();toast("已应用到所有刀光");}).setNeutralButton("恢复默认",(d,w)->{prefs.globals(new GlobalSettings());preview.effect(prefs.globals().apply(effect));refreshService();toast("已恢复各款刀光的默认参数");}).setNegativeButton("取消",null).show();
    }
    private void help(){new AlertDialog.Builder(this).setTitle("适配与使用说明").setMessage("1. 先安装 Shizuku，用开发者选项中的无线调试配对并启动；重启手机后通常需要重新启动 Shizuku。\n\n2. 点击首页“一键开启刀光”，首次按引导完成授权，返回后自动继续启动。无需开启无障碍服务。\n\n3. ColorOS：如无法监听，可在开发者选项开启“禁止权限监控”（若名称为“权限监控”，则关闭），并允许本软件及 Shizuku 后台运行。\n\n4. 指定应用的切换检测约有 1 秒延迟；未知前台应用时会暂停显示。锁屏时停止绘制。系统安全界面可能主动隐藏悬浮窗。\n\n5. 以 Android 15 为目标编译，支持 Android 8+；全局引擎依赖系统允许 shell 读取触摸输入设备，厂商限制需在真机验证。\n\n6. 从聊天中下载刀光包，点击“导入刀光包”即可增加新刀光，不需要 API 或重装。经典组使用 1.6.1 版本原始纹理和配置；全局调节对所有刀光生效。\n\n本机："+Build.MANUFACTURER+" "+Build.MODEL+"\nAndroid "+Build.VERSION.RELEASE+"\n"+Build.DISPLAY).setPositiveButton("知道了",null).show();}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){super.onRequestPermissionsResult(code,permissions,grants);if(code==11)handler.post(this::advanceStartup);}
    @Override protected void onSaveInstanceState(Bundle out){out.putInt("startup",startup.save());super.onSaveInstanceState(out);}
    @Override protected void onResume(){super.onResume();resumed=true;handler.removeCallbacks(ticker);handler.post(ticker);}
    @Override protected void onPause(){resumed=false;super.onPause();handler.removeCallbacks(ticker);}
    @Override protected void onDestroy(){resumed=false;if(startDialog!=null)startDialog.dismiss();if(libraryDialog!=null)libraryDialog.dismiss();handler.removeCallbacksAndMessages(null);Shizuku.removeRequestPermissionResultListener(permission);Shizuku.removeBinderReceivedListener(received);worker.shutdownNow();super.onDestroy();}
}
