package com.cleanyourcar.lite;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.text.TextUtils;
import java.util.*;
abstract class Screen extends Activity {
 SharedPreferences prefs;
 FrameLayout stage;
 Typeface font;
 boolean dark;
 static final int WHITE=-1,MINT=0xff92f3da,GREEN=0xff4ade80;
 final Handler handler=new Handler(Looper.getMainLooper());
 protected void onCreate(Bundle b){
  super.onCreate(b);
  prefs=getSharedPreferences("Dash",0);
  dark=prefs.getBoolean("dark",false);
  font=getResources().getFont(0x7f030000);
  stage=new FrameLayout(this);
  FrameLayout frame=new FrameLayout(this){
   protected void onMeasure(int w,int h){
    int x=MeasureSpec.getSize(w),y=MeasureSpec.getSize(h);
    setMeasuredDimension(x,y);
    stage.measure(MeasureSpec.makeMeasureSpec(1024,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(600,MeasureSpec.EXACTLY));
    stage.setPivotX(0);stage.setPivotY(0);stage.setScaleX(x/1024f);stage.setScaleY(y/600f);
   }
   protected void onLayout(boolean c,int l,int t,int r,int b){stage.layout(0,0,1024,600);}
  };
  frame.addView(stage);setContentView(frame);full();
 }
 void full(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)full();}
 <T extends View>T put(T v,int x,int y,int w,int h){FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,h);lp.leftMargin=x;lp.topMargin=y;stage.addView(v,lp);return v;}
 GradientDrawable box(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(radius);return g;}
 GradientDrawable glass(int radius){GradientDrawable g=box(dark?0x99071425:0x7412253d,radius);g.setStroke(1,0x40ffffff);return g;}
 GradientDrawable gradient(int a,int b){return new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});}
 TextView text(String s,int size,int color){
  TextView v=new TextView(this);v.setText(s);v.setTextColor(color);v.setTextSize(0,size);v.setTypeface(font);v.setSingleLine();v.setEllipsize(TextUtils.TruncateAt.END);v.setGravity(Gravity.CENTER);v.setIncludeFontPadding(false);return v;
 }
 void msg(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 boolean open(Intent i){try{startActivity(i);return true;}catch(RuntimeException e){msg("Unavailable on this head unit");return false;}}
 void save(String k,boolean b){prefs.edit().putBoolean(k,b).apply();}
 void store(String k,String v){prefs.edit().putString(k,v).apply();}
 int icon(String key){return getResources().getIdentifier(key,"drawable",getPackageName());}
 protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
