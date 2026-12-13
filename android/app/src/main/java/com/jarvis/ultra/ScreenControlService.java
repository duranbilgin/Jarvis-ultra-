package com.jarvis.ultra;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;
public final class ScreenControlService extends AccessibilityService {
 private static ScreenControlService active;
 @Override protected void onServiceConnected(){super.onServiceConnected();active=this;}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){}
 @Override public void onInterrupt(){}
 @Override public void onDestroy(){if(active==this)active=null;super.onDestroy();}
 public static boolean available(){return active!=null;}
 public static boolean action(int action){return active!=null&&active.performGlobalAction(action);}
 public static boolean scroll(boolean down){
 if(active==null)return false;
 android.util.DisplayMetrics dm=active.getResources().getDisplayMetrics();
 float x=dm.widthPixels*.5f;float a=dm.heightPixels*.75f;float b=dm.heightPixels*.25f;
 Path p=new Path();p.moveTo(x,down?a:b);p.lineTo(x,down?b:a);
 return active.dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,350)).build(),null,null);
 }
}
