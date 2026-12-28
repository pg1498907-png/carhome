package com.cleanyourcar.lite;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.bluetooth.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.location.*;
import android.media.*;
import android.media.session.*;
import android.media.session.MediaController;
import android.net.*;
import android.net.wifi.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
public final class Home extends Screen implements LocationListener {
 TextView name,greeting,phase,time,date;
 ImageButton wifi,bt;
 ImageView wallpaper;
 View top,base,controls,centre;
 Gauge gauge;
 WifiManager wm;
 LocationManager lm;
 boolean visible;
 int previous=-1;
 final String[] defaults={"com.google.android.apps.maps","com.shihab.diplay","com.google.android.youtube",""};
 final String[] labels={"Maps","DiPlay","YouTube","All apps"};
 ImageView[] icons=new ImageView[4];TextView[] titles=new TextView[4];
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final int[] a={0xff33678a,0xff845874,0xff434956},b={0xff11504e,0xff121c38,0xff101820};
 final String[] walls={"Default","Ocean","Dusk","Graphite","Choose photo…"};
 Bitmap photo;
 int wallToken;
 protected void onCreate(Bundle state){
  super.onCreate(state);
  wm=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);
  lm=(LocationManager)getSystemService(LOCATION_SERVICE);
  wallpaper=put(new ImageView(this),0,0,1024,600);wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
  top=put(new View(this),32,15,245,58);
  greeting=put(text("",12,MINT),53,21,166,19);greeting.setGravity(19);greeting.setLetterSpacing(.1f);
  name=put(text("",22,WHITE),53,39,166,28);name.setGravity(19);
  phase=put(text("",24,WHITE),220,18,46,50);phase.setTypeface(Typeface.DEFAULT);
  top.setContentDescription("Tap for theme, hold for greeting name");
  top.setOnClickListener(v->{dark=!dark;save("dark",dark);paint();});
  top.setOnLongClickListener(v->{editName();return true;});
  controls=put(new View(this),721,18,271,52);
  wifi=radio(0,"wifi","Wi-Fi");
  wifi.setOnClickListener(v->{try{if(wm==null||!wm.setWifiEnabled(!wm.isWifiEnabled()))settings(Settings.ACTION_WIFI_SETTINGS);}catch(Exception e){settings(Settings.ACTION_WIFI_SETTINGS);}});
  wifi.setOnLongClickListener(v->{settings(Settings.ACTION_WIFI_SETTINGS);return true;});
  ImageButton ap=radio(1,"hotspot","Hotspot");Hotspot.bind(this,ap,"android.settings.TETHER_SETTINGS");
  bt=radio(2,"bluetooth","Bluetooth");
  bt.setOnClickListener(v->settings(Settings.ACTION_BLUETOOTH_SETTINGS));
  radio(3,"sun","Brightness").setOnClickListener(v->brightness());
  ImageButton gear=radio(4,"settings","Android settings");
  gear.setOnClickListener(v->settings(Settings.ACTION_SETTINGS));
  gear.setOnLongClickListener(v->{options();return true;});
  centre=put(new View(this),32,82,960,320);
  time=put(text("",130,WHITE),42,138,510,160);time.setLetterSpacing(-.045f);
  date=put(text("",20,WHITE),42,300,510,42);
  gauge=put(new Gauge(this,font),616,97,290,290);
  gauge.setOnClickListener(v->toggleGps());
  base=put(new View(this),32,416,960,164);
  View.OnLongClickListener picker=v->{pickWall();return true;};
  wallpaper.setOnLongClickListener(picker);centre.setOnLongClickListener(picker);base.setOnLongClickListener(picker);
  for(int i=0;i<4;i++){
   int left=44+234*i; final int j=i;
   icons[i]=put(new ImageView(this),left+81,447,72,72);
   titles[i]=put(text("",20,WHITE),left+6,527,222,34);
   View button=put(new View(this),left,426,234,144);button.setBackgroundResource(android.R.drawable.list_selector_background);
   button.setContentDescription(labels[i]);button.setOnClickListener(v->{if(j==3)drawer(-1);else launch(j);});
   if(i<3)button.setOnLongClickListener(v->{drawer(j);return true;});
  }
  icons[3].setImageResource(icon("grid"));titles[3].setText("All apps");
  buildPlayer();paint();
 }
 void settings(String action){open(new Intent(action));}
 ImageButton radio(int i,String key,String desc){
  ImageButton v=put(new ImageButton(this),726+52*i,19,52,50);v.setBackgroundResource(android.R.drawable.list_selector_background);
  v.setContentDescription(desc);v.setImageResource(icon(key));int k=i==2?14:10;
  v.setScaleType(ImageView.ScaleType.FIT_CENTER);v.setPadding(k,k,k,k);v.setColorFilter(WHITE);return v;
 }
 void radios(){
  try{wifi.setColorFilter(wm!=null&&wm.isWifiEnabled()?GREEN:WHITE);}catch(Exception e){}
  boolean linked=false;
  try{BluetoothAdapter d=BluetoothAdapter.getDefaultAdapter();if(d!=null&&d.isEnabled()){
   for(int profile:new int[]{BluetoothProfile.HEADSET,BluetoothProfile.A2DP,16,11})
    try{if(d.getProfileConnectionState(profile)==2)linked=true;}catch(Exception e){}
   if(!linked)for(BluetoothDevice dev:d.getBondedDevices())if(Boolean.TRUE.equals(BluetoothDevice.class.getMethod("isConnected").invoke(dev))){linked=true;break;}
  }}catch(Exception e){}
  bt.setColorFilter(linked?GREEN:WHITE);
 }
 void paint(){
  name.setText(prefs.getString("name","GAHLOT"));
  phase.setText(dark?"☾":"☀");phase.setTextColor(dark?0xffc3dcff:0xffffda93);
  top.setBackground(glass(29));controls.setBackground(glass(26));base.setBackground(glass(32));centre.setBackground(glass(32));
  int i=prefs.getInt("wall",0);
  wallpaper.setColorFilter(dark&&i>0?0x57051125:0,PorterDuff.Mode.SRC_ATOP);
  if(i>=1&&i<=3)wallpaper.setImageDrawable(gradient(a[i-1],b[i-1]));
  else if(i==4&&photo!=null)wallpaper.setImageBitmap(photo);
  else wallpaper.setImageResource(icon(dark?"night":"day"));
  if(i==4&&photo==null)loadPhoto(null);
 }
 void editName(){
  EditText field=new EditText(this);field.setSingleLine();field.setText(name.getText());field.selectAll();
  new AlertDialog.Builder(this).setTitle("Greeting name").setView(field).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,i)->{
   String s=field.getText().toString().trim();if(!s.isEmpty()){store("name",s);name.setText(s);}
  }).show();
 }
 void pickWall(){
  new AlertDialog.Builder(this).setTitle("Wallpaper").setItems(walls,(d,i)->{
   if(i==4){try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),32);}catch(Exception e){msg("No photo picker installed");}}
   else{wallToken++;prefs.edit().putInt("wall",i).apply();paint();}
  }).show();
 }
 void loadPhoto(Uri uri){
  int token=++wallToken;
  worker.execute(()->{
   File f=new File(getFilesDir(),"wall.jpg");
   try{
    BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
    try(InputStream in=uri==null?new FileInputStream(f):getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,o);}
    o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>2048)o.inSampleSize*=2;
    o.inJustDecodeBounds=false;Bitmap bm;
    try(InputStream in=uri==null?new FileInputStream(f):getContentResolver().openInputStream(uri)){bm=BitmapFactory.decodeStream(in,null,o);}
    if(bm==null)throw new IOException();
    if(uri!=null){File tmp=new File(getFilesDir(),"pending.jpg");try(FileOutputStream out=new FileOutputStream(tmp)){if(!bm.compress(Bitmap.CompressFormat.JPEG,90,out))throw new IOException();}if(!tmp.renameTo(f))throw new IOException();}
    runOnUiThread(()->{if(token!=wallToken||isDestroyed())return;photo=bm;prefs.edit().putInt("wall",4).apply();paint();});
   }catch(Exception|OutOfMemoryError e){runOnUiThread(()->msg("Could not load wallpaper"));}
  });
 }
 void drawer(int index){startActivityForResult(new Intent(this,Drawer.class).putExtra("slot",index),31);}
 String saved(int i){return prefs.getString("app"+i,getPreferences(0).getString("app"+i,defaults[i]));}
 Intent target(int i){
  String key=saved(i);ComponentName c=ComponentName.unflattenFromString(key);
  if(c!=null)return Intent.makeMainActivity(c);
  Intent intent=getPackageManager().getLaunchIntentForPackage(key);
  if(intent==null&&key.equals("com.shihab.diplay"))intent=getPackageManager().getLaunchIntentForPackage("com.shihab.dpmany");
  return intent;
 }
 void shortcuts(){
  for(int i=0;i<3;i++){
   try{
    Intent in=target(i);ResolveInfo r=in.resolveActivityInfo(getPackageManager(),0)==null?null:getPackageManager().resolveActivity(in,0);
    icons[i].setImageDrawable(r.loadIcon(getPackageManager()));titles[i].setText(r.loadLabel(getPackageManager()));
   }catch(Exception e){icons[i].setImageResource(android.R.drawable.ic_input_add);titles[i].setText("Choose app");}
  }
 }
 void launch(int i){Intent in=target(i);if(in==null||!open(in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)))drawer(i);}
 protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req==32&&res==RESULT_OK&&data!=null&&data.getData()!=null)loadPhoto(data.getData());}
 void brightness(){
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(18,12,18,12);panel.setBackground(box(0xff142d40,22));
  TextView cap=text("",19,WHITE);panel.addView(cap,-1,38);
  SeekBar bar=new SeekBar(this);bar.setMax(99);panel.addView(bar,-1,58);
  int actual=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,180);
  int start=prefs.getInt("level",Math.max(1,Math.round(actual/2.55f)));
  bar.setProgress(start-1);cap.setText("Brightness    "+start+"%");
  bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int v,boolean user){cap.setText("Brightness    "+(v+1)+"%");applyLight(v+1,false);}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){applyLight(s.getProgress()+1,true);}
  });
  LinearLayout row=new LinearLayout(this);panel.addView(row,-1,50);
  for(int value:new int[]{25,50,75,100}){TextView t=text(value+"%",17,MINT);row.addView(t,new LinearLayout.LayoutParams(0,-1,1));t.setOnClickListener(v->{bar.setProgress(value-1);applyLight(value,true);});}
  if(!Settings.System.canWrite(this)){TextView grant=text("Allow system brightness",16,MINT);panel.addView(grant,-1,46);grant.setOnClickListener(v->open(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+getPackageName()))));}
  PopupWindow pop=new PopupWindow(panel,Math.min(380,stage.getRootView().getWidth()),-2,true);pop.setBackgroundDrawable(new ColorDrawable(0));pop.setOutsideTouchable(true);pop.showAtLocation(stage,Gravity.TOP|Gravity.RIGHT,24,80);
 }
 void applyLight(int percent,boolean commit){
  WindowManager.LayoutParams lp=getWindow().getAttributes();lp.screenBrightness=Math.max(.04f,percent/100f);getWindow().setAttributes(lp);
  if(commit){
   prefs.edit().putInt("level",percent).apply();
   if(Settings.System.canWrite(this))try{
    Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,0);
    Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,Math.max(10,Math.round(percent*2.55f)));
   }catch(Exception e){msg("Brightness applied to Dash only");}
  }
 }
 long lastFix;
 void toggleGps(){
  if(prefs.getBoolean("gps",false)){save("gps",false);stopGps();msg("Speedometer off");return;}
  if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=0){requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION},20);return;}
  save("gps",true);startGps();if(prefs.getBoolean("gps",false))msg("Waiting for GPS");
 }
 void startGps(){
  if(!visible||!prefs.getBoolean("gps",false))return;
  try{
   if(!lm.isProviderEnabled("gps")){save("gps",false);msg("Enable GPS in Android settings");return;}
   lm.requestLocationUpdates("gps",1000,0,this);
  }catch(Exception e){save("gps",false);msg("GPS unavailable");}
 }
 void stopGps(){try{lm.removeUpdates(this);}catch(Exception e){} gauge.setSpeed(0);}
 public void onLocationChanged(Location l){lastFix=SystemClock.elapsedRealtime();gauge.setSpeed(l.hasSpeed()?Math.max(0,Math.round(l.getSpeed()*3.6f)):0);}
 public void onProviderDisabled(String provider){gauge.setSpeed(0);}
 public void onProviderEnabled(String provider){}
 public void onStatusChanged(String p,int s,Bundle b){}
 public void onRequestPermissionsResult(int req,String[] names,int[] results){
  if(req==20){boolean ok=checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==0;save("gps",ok);if(ok)startGps();else msg("GPS speed requires precise location");}
  if(req==21)radios();
 }
 LinearLayout music;
 ImageView art;TextView track,artist,play;
 MediaController active;
 Bitmap cover;
 MediaSessionManager sessions;
 void buildPlayer(){
  sessions=getSystemService(MediaSessionManager.class);
  music=put(new LinearLayout(this),431,116,240,252);
  music.setOrientation(1);music.setGravity(Gravity.CENTER);music.setBackground(glass(24));music.setPadding(10,8,10,8);
  art=new ImageView(this);art.setScaleType(ImageView.ScaleType.CENTER_CROP);music.addView(art,98,98);
  track=text("",20,WHITE);artist=text("",15,MINT);music.addView(track,-1,34);music.addView(artist,-1,26);
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);music.addView(row,-1,64);
  for(int i=0;i<3;i++){final int j=i;TextView v=text(i==0?"◀":i==1?"Ⅱ":"▶",21,WHITE);v.setTypeface(Typeface.DEFAULT);
   row.addView(v,new LinearLayout.LayoutParams(62,56));v.setContentDescription(new String[]{"Previous","Play or pause","Next"}[i]);
   if(i==1){play=v;v.setBackground(box(MINT,28));v.setTextColor(0xff163249);}
   v.setOnClickListener(x->control(j));
  }
  music.setVisibility(View.GONE);
 }
 void control(int i){
  if(active==null)return;
  try{MediaController.TransportControls c=active.getTransportControls();if(i==0)c.skipToPrevious();else if(i==2)c.skipToNext();else if(active.getPlaybackState().getState()==3)c.pause();else c.play();}
  catch(Exception e){msg("Player unavailable");}
 }
 boolean access(){return getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,MusicAccess.class));}
 void options(){
  String[] entries={(prefs.getBoolean("music",true)&&access()?"Disable":"Enable")+" music card","Wallpaper","Bluetooth settings","Android settings"};
  new AlertDialog.Builder(this).setTitle("Dash").setItems(entries,(d,i)->{
   if(i==1)pickWall();else if(i==2)settings(Settings.ACTION_BLUETOOTH_SETTINGS);else if(i==3)settings(Settings.ACTION_SETTINGS);
   else if(!access()){
    new AlertDialog.Builder(this).setTitle("Music controls").setMessage("Android requires notification access to show active media sessions. This permission also allows reading notifications. Dash uses media sessions only. Enable Dash music controls in Android settings if you want this feature.").setNegativeButton("Cancel",null).setPositiveButton("Open settings",(x,j)->{save("music",true);settings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);}).show();
   }else{save("music",!prefs.getBoolean("music",true));refreshMusic();}
  }).show();
 }
 void refreshMusic(){
  MediaController found=null;
  try{
   if(prefs.getBoolean("music",true)&&access())
    for(MediaController c:sessions.getActiveSessions(new ComponentName(this,MusicAccess.class))){
     PlaybackState ps=c.getPlaybackState();if(ps==null)continue;
     if(ps.getState()==PlaybackState.STATE_PLAYING){found=c;break;}
     if(ps.getState()==PlaybackState.STATE_PAUSED&&active!=null&&active.getSessionToken().equals(c.getSessionToken()))found=c;
    }
   if(found!=null){
    MediaMetadata metadata=found.getMetadata();
    MediaDescription md=metadata==null?null:metadata.getDescription();
    track.setText(md!=null&&md.getTitle()!=null?md.getTitle():"Now playing");
    artist.setText(md==null?"":md.getSubtitle());
    Bitmap image=md==null?null:md.getIconBitmap();
    if(image!=null&&!image.isRecycled()&&image.getByteCount()<16000000){if(image!=cover)art.setImageBitmap(image);cover=image;}
    else{cover=null;art.setImageDrawable(getPackageManager().getApplicationIcon(found.getPackageName()));}
    play.setText(found.getPlaybackState().getState()==3?"Ⅱ":"▶");
   }
  }catch(Exception e){found=null;}
  active=found;boolean show=found!=null;
  if(show!=(music.getVisibility()==View.VISIBLE)){
   music.setVisibility(show?View.VISIBLE:View.GONE);
   if(!show){cover=null;art.setImageDrawable(null);}
   time.setTextSize(0,show?110:130);
   time.getLayoutParams().width=date.getLayoutParams().width=show?380:510;
   time.requestLayout();date.requestLayout();gauge.setTranslationX(show?70:0);
  }
 }
 final Runnable tick=new Runnable(){public void run(){
  if(!visible)return;
  Calendar now=Calendar.getInstance();int min=now.get(Calendar.MINUTE),hour=now.get(Calendar.HOUR_OF_DAY);
  if(previous!=hour*60+min){previous=hour*60+min;
   time.setText(String.format(Locale.US,"%02d:%02d",hour,min));
   date.setText(new java.text.SimpleDateFormat("EEEE  d MMMM",Locale.getDefault()).format(now.getTime()));
   greeting.setText(hour<12?"GOOD MORNING":hour<18?"GOOD AFTERNOON":"GOOD EVENING");
  }
  if(SystemClock.elapsedRealtime()-lastFix>5000)gauge.setSpeed(0);
  refreshMusic();handler.postDelayed(this,1200);
 }};
 final BroadcastReceiver changes=new BroadcastReceiver(){public void onReceive(Context c,Intent i){handler.removeCallbacks(checkRadio);handler.postDelayed(checkRadio,350);}};
 final Runnable checkRadio=()->radios();
 boolean listening;
 protected void onResume(){
  super.onResume();visible=true;shortcuts();radios();startGps();
  if(prefs.contains("level"))applyLight(prefs.getInt("level",100),false);
  IntentFilter f=new IntentFilter(WifiManager.WIFI_STATE_CHANGED_ACTION);f.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);f.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);f.addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED);
  try{if(Build.VERSION.SDK_INT>=33)registerReceiver(changes,f,Context.RECEIVER_EXPORTED);else registerReceiver(changes,f);listening=true;}catch(Exception ignored){}
  handler.removeCallbacks(tick);tick.run();
 }
 protected void onPause(){visible=false;handler.removeCallbacks(tick);handler.removeCallbacks(checkRadio);if(listening){unregisterReceiver(changes);listening=false;}stopGps();super.onPause();}
 protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
 public void onBackPressed(){}
}
