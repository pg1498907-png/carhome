package com.cleanyourcar.lite;
import android.app.Activity;
import android.content.*;
import android.net.*;
import android.net.wifi.WifiManager;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import android.view.View;
import com.cleanyourcar.home.TetheringHelper.Listener;
public final class Hotspot extends BroadcastReceiver implements View.OnAttachStateChangeListener {
 private final Activity a;
 private final ImageButton icon;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final WifiManager wifi;
 private boolean registered;
 private int desired=-1,serial=0,known=-1;
 private long end;
 private static final String ACTION="android.net.wifi.WIFI_AP_STATE_CHANGED";
 public static void bind(Activity a,ImageButton b,String action){
  if("android.settings.TETHER_SETTINGS".equals(action))new Hotspot(a,b);
 }
 private Hotspot(Activity host,ImageButton b){
  a=host;icon=b;wifi=(WifiManager)a.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
  b.setOnClickListener(v->toggle());
  b.setOnLongClickListener(v->{settings();return true;});
  b.addOnAttachStateChangeListener(this);
  if(b.isAttachedToWindow())onViewAttachedToWindow(b);
 }
 public void onViewAttachedToWindow(View v){
  if(!registered)try{
   IntentFilter filter=new IntentFilter(ACTION);
   if(Build.VERSION.SDK_INT>=33)a.registerReceiver(this,filter,Context.RECEIVER_EXPORTED);
   else a.registerReceiver(this,filter);
   registered=true;
  }catch(RuntimeException ignored){}
  render(state());
 }
 public void onViewDetachedFromWindow(View v){
  if(registered){a.unregisterReceiver(this);registered=false;}
  serial++;desired=-1;main.removeCallbacksAndMessages(null);
 }
 public void onReceive(Context c,Intent i){
  if(ACTION.equals(i.getAction())){int s=state();render(s<0?i.getIntExtra("wifi_state",-1):s);}
 }
 int state(){
  try{return (Integer)WifiManager.class.getMethod("getWifiApState").invoke(wifi);}
  catch(Exception ignored){try{return (Boolean)WifiManager.class.getMethod("isWifiApEnabled").invoke(wifi)?13:11;}
  catch(Exception unavailable){return -1;}}
 }
 void render(int s){
  if(s<0)return;known=s;
  icon.setColorFilter(s==13?0xff4ade80:0xffffffff);
  icon.setContentDescription("Hotspot "+(s==13?"on":s==12?"starting":s==10?"stopping":"off")+". Hold for settings");
  if(s==desired){desired=-1;serial++;main.removeCallbacks(poll);}
 }
 void toast(String msg){Toast.makeText(a,msg,Toast.LENGTH_SHORT).show();}
 boolean open(Intent i){try{a.startActivity(i);return true;}catch(RuntimeException e){return false;}}
 void settings(){
  if(!open(new Intent("android.settings.WIFI_TETHER_SETTINGS")) &&
     !open(new Intent().setClassName("com.android.settings","com.android.settings.Settings$WifiTetherSettingsActivity")) &&
     !open(new Intent("android.settings.TETHER_SETTINGS")) &&
     !open(new Intent().setClassName("com.android.settings","com.android.settings.TetherSettings")) &&
     !open(new Intent(Settings.ACTION_WIRELESS_SETTINGS))) open(new Intent(Settings.ACTION_SETTINGS));
 }
 final Runnable poll=new Runnable(){public void run(){
  if(desired<0)return;
  render(state());
  if(desired<0)return;
  if(SystemClock.elapsedRealtime()>=end)fail();
  else main.postDelayed(this,400);
 }};
 void fail(){
  render(state());if(desired<0)return;
  desired=-1;serial++;main.removeCallbacks(poll);
  toast("Hotspot change unconfirmed. Hold the icon for settings.");
 }
 void toggle(){
  render(state());
  if(desired>=0||known==10||known==12){toast("Hotspot change in progress");return;}
  if(!Settings.System.canWrite(a)){
   toast("Allow Modify system settings, then tap Hotspot again");
   if(!open(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+a.getPackageName()))))
    open(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS));
   return;
  }
  if(known<0){toast("Hotspot state unavailable");settings();return;}
  desired=known==13?11:13;final int id=++serial;end=SystemClock.elapsedRealtime()+8000;
  try{
   ConnectivityManager cm=(ConnectivityManager)a.getSystemService(Context.CONNECTIVITY_SERVICE);
   if(desired==11)ConnectivityManager.class.getMethod("stopTethering",int.class).invoke(cm,0);
   else{
    Class<?> callback=Class.forName("android.net.ConnectivityManager$OnStartTetheringCallback");
    Object cb=Class.forName("com.cleanyourcar.home.TetheringCallback").getConstructor(Listener.class).newInstance(new Listener(){
     public void onStarted(){main.post(()->{if(id==serial)render(state());});}
     public void onFailed(){main.post(()->{if(id==serial)fail();});}
    });
    try{ConnectivityManager.class.getMethod("startTethering",int.class,boolean.class,callback,Handler.class).invoke(cm,0,false,cb,main);}
    catch(NoSuchMethodException missing){ConnectivityManager.class.getMethod("startTethering",int.class,boolean.class,callback).invoke(cm,0,false,cb);}
   }
   main.postDelayed(poll,250);
  }catch(Exception|LinkageError e){android.util.Log.w("CarHome","Tethering unavailable",e);fail();}
 }
}
