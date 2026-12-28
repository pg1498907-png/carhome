package com.cleanyourcar.lite;
import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.view.*;
final class Gauge extends View{
 final Paint p=new Paint(3);
 float speed;int target;
 ValueAnimator anim;
 Gauge(Context c,Typeface f){super(c);p.setTypeface(f);p.setTextAlign(Paint.Align.CENTER);setContentDescription("GPS speedometer");}
 void setSpeed(int v){
  if(v==target)return;target=v;
  if(anim!=null)anim.cancel();
  anim=ValueAnimator.ofFloat(speed,v);anim.setDuration(550);
  anim.addUpdateListener(a->{speed=(Float)a.getAnimatedValue();invalidate();});anim.start();
 }
 protected void onDraw(Canvas c){
  float a=Math.min(270,speed*1.5f);
  p.setStyle(Paint.Style.FILL);p.setColor(0x70071729);c.drawCircle(145,145,144,p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(10);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0x55ffffff);
  c.drawArc(17,17,273,273,135,270,false,p);p.setColor(0xff6ae6ca);c.drawArc(17,17,273,273,135,a,false,p);
  c.save();c.rotate(-135,145,145);
  for(int i=0;i<=36;i++){p.setColor(0x99ffffff);p.setStrokeWidth(i%6==0?3:1.6f);c.drawLine(145,29,145,i%6==0?43:36,p);c.rotate(7.5f,145,145);}
  c.restore();c.save();c.rotate(a-135,145,145);p.setColor(0xff99ffe4);p.setStrokeWidth(6);c.drawLine(145,12,145,55,p);c.restore();
  p.setStyle(Paint.Style.FILL);p.setColor(-1);p.setTextSize(76);c.drawText(""+Math.round(speed),145,165,p);p.setTextSize(20);c.drawText("km/h",145,199,p);
 }
}
