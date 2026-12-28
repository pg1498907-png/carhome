package com.cleanyourcar.lite;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
public final class Drawer extends Screen {
 static final class Entry{
  ComponentName id;String title;ResolveInfo info;
  Entry(ResolveInfo r,PackageManager pm){info=r;id=new ComponentName(r.activityInfo.packageName,r.activityInfo.name);title=String.valueOf(r.loadLabel(pm));}
  String key(){return id.flattenToString();}
 }
 int slot,page,generation,ink,accent;
 List<Entry> entries=new ArrayList<>();
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 TextView heading;
 protected void onCreate(Bundle b){
  super.onCreate(b);slot=getIntent().getIntExtra("slot",-1);
  ink=dark?WHITE:0xff112840;accent=dark?MINT:0xff14555b;
  stage.setBackground(dark?gradient(0xff15283b,0xff07111c):gradient(0xffdce9f3,0xffadc3d6));
  if(prefs.contains("level")){WindowManager.LayoutParams lp=getWindow().getAttributes();lp.screenBrightness=Math.max(.04f,prefs.getInt("level",100)/100f);getWindow().setAttributes(lp);}
  put(text("Loading apps…",22,ink),300,265,424,70);
 }
 protected void onResume(){super.onResume();load();}
 void load(){
  int token=++generation;
  worker.execute(()->{
   PackageManager pm=getPackageManager();ArrayList<Entry> list=new ArrayList<>();HashSet<ComponentName> seen=new HashSet<>();
   for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
    if(!r.activityInfo.exported||getPackageName().equals(r.activityInfo.packageName))continue;
    try{Entry item=new Entry(r,pm);if(seen.add(item.id))list.add(item);}catch(RuntimeException ignored){}
   }
   List<String> order=Arrays.asList(prefs.getString("order","").split("\\|"));
   java.text.Collator c=java.text.Collator.getInstance();
   Collections.sort(list,(a,b)->{int x=order.indexOf(a.key()),y=order.indexOf(b.key());if(x<0&&y<0)return c.compare(a.title,b.title);return x<0?1:y<0?-1:x-y;});
   runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()&&token==generation){entries=list;drawPage();}});
  });
 }
 void drawPage(){
  stage.removeAllViews();
  int pages=Math.max(1,(entries.size()+17)/18);page=Math.max(0,Math.min(page,pages-1));
  put(text("‹  Home",20,accent),8,4,125,53).setOnClickListener(v->finish());
  heading=put(text(slot<0?"All apps":"Choose shortcut",23,ink),220,4,584,53);
  if(pages>1){
   put(text("‹",32,accent),805,4,58,53).setOnClickListener(v->{page=(page+pages-1)%pages;drawPage();});
   put(text((page+1)+" / "+pages,17,ink),864,4,82,53);
   put(text("›",32,accent),946,4,65,53).setOnClickListener(v->{page=(page+1)%pages;drawPage();});
  }else put(text(entries.size()+" apps",17,accent),882,4,127,53);
  for(int i=0;i<18&&page*18+i<entries.size();i++){
   Entry e=entries.get(page*18+i);
   LinearLayout tile=put(new LinearLayout(this),14+i%6*167,63+i/6*177,159,168);
   tile.setOrientation(1);tile.setGravity(Gravity.CENTER);tile.setBackground(box(dark?0x18ffffff:0x78ffffff,18));
   ImageView icon=new ImageView(this);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);tile.addView(icon,80,80);
   try{icon.setImageDrawable(e.info.loadIcon(getPackageManager()));}catch(Exception ignored){}
   TextView name=text(e.title,17,ink);name.setSingleLine(false);name.setMaxLines(2);name.setPadding(5,7,5,0);tile.addView(name,-1,54);
   tile.setContentDescription(e.title);tile.setOnClickListener(v->choose(e));
   if(slot<0)tile.setOnTouchListener(new Hold(tile,e));
  }
 }
 void choose(Entry e){
  if(slot>=0){store("app"+slot,e.key());finish();return;}
  if(open(Intent.makeMainActivity(e.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)))finish();
 }
 void remove(Entry e){
  new AlertDialog.Builder(this).setTitle(e.title).setMessage("Hold and drag an icon to move it. Android will ask before uninstalling an app.")
    .setPositiveButton("Uninstall",(d,i)->open(new Intent(Intent.ACTION_DELETE,Uri.fromParts("package",e.id.getPackageName(),null))))
    .setNegativeButton("Cancel",null).show();
 }
 final class Hold implements View.OnTouchListener{
  final View tile;final Entry item;
  float x,y;boolean held,moved,cancel;int to;
  final Runnable hold;
  Hold(View v,Entry e){tile=v;item=e;hold=()->{if(!cancel&&tile.isAttachedToWindow()){
   held=true;tile.setAlpha(.78f);tile.setElevation(22);tile.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);heading.setText("Drag to move  ·  Release for options");
  }};}
  public boolean onTouch(View v,MotionEvent e){
   int action=e.getActionMasked();float px=e.getX()+v.getX(),py=e.getY()+v.getY();
   if(action==0){x=px;y=py;held=moved=cancel=false;to=entries.indexOf(item);handler.postDelayed(hold,520);return true;}
   if(action==2){
    if(Math.hypot(px-x,py-y)>12){if(!held){cancel=true;handler.removeCallbacks(hold);}else moved=true;}
    if(moved){v.setTranslationX(px-x);v.setTranslationY(py-y);int col=(int)((px-14)/167),row=(int)((py-63)/177);
     to=px>=14&&py>=63&&col<6&&row<3?Math.min(entries.size()-1,page*18+row*6+col):-1;}
    return true;
   }
   if(action==1||action==3){
    handler.removeCallbacks(hold);v.setAlpha(1);v.setElevation(0);v.setTranslationX(0);v.setTranslationY(0);heading.setText("All apps");
    if(action==3||cancel)return true;
    if(!held)v.performClick();else if(!moved)remove(item);else if(to>=0&&entries.remove(item)){
     entries.add(to,item);StringBuilder value=new StringBuilder();for(Entry a:entries)value.append(a.key()).append('|');store("order",value.toString());drawPage();
    }
   }return true;
  }
 }
 protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
