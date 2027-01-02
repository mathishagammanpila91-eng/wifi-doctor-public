package com.vector.wifidoctor;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class TopologyScreen {
 static void render(MainActivity a,LinearLayout target){
  LinearLayout c=a.card(target);a.label(c,"Network topology","Drag the schematic router to rotate in 3D. Generic ONT illustration; model and decorative LEDs are not verified device telemetry.");
  a.add(c,new RouterView(a),230);
  a.field(c,"Local Wi-Fi gateway",NetProbe.gateway(a).isEmpty()?"Unavailable":NetProbe.gateway(a));
  a.field(c,"Known network link",NetProbe.transport(a));
  a.field(c,"Observed services",""+a.devices.size());
  a.add(c,new NetworkView(a,new ArrayList<>(a.devices)),Math.max(150,Math.min(420,110+a.devices.size()*38)));
  a.add(c,a.text("Dashed lines represent advertised services seen on the local network, not verified router-client or mesh links. An unnamed or missing service does not imply an unknown device.",12,MainActivity.MUTED,false),-2);
  a.btn(c,a.scanning?"Discovering…":"Refresh advertised network services",false,a::discover);
 }
 static class RouterView extends View {
  final MainActivity a;Paint p=new Paint(3);float yaw=.6f,pitch=.35f,lx,ly;final float[][] v={{-1,-.3f,-.65f},{1,-.3f,-.65f},{1,.3f,-.65f},{-1,.3f,-.65f},{-1,-.3f,.65f},{1,-.3f,.65f},{1,.3f,.65f},{-1,.3f,.65f}};
  final int[][] faces={{0,3,2,1},{4,5,6,7},{0,4,7,3},{1,2,6,5},{0,1,5,4},{3,7,6,2}};
  final int[] colors={0xff83a8a3,0xffe7f0eb,0xffa4c4bd,0xffc0d9d2,0xfff2f7f4,0xff96bab2};
  RouterView(MainActivity a){super(a);this.a=a;setContentDescription("Drag to rotate generic router illustration");}
  float[] rot(float[] u){
   float x=(float)(u[0]*Math.cos(yaw)+u[2]*Math.sin(yaw)),z=(float)(-u[0]*Math.sin(yaw)+u[2]*Math.cos(yaw));
   return new float[]{x,(float)(u[1]*Math.cos(pitch)-z*Math.sin(pitch)),(float)(u[1]*Math.sin(pitch)+z*Math.cos(pitch))};
  }
  float[] project(float[] r){float s=Math.min(getWidth()*.31f,getHeight()*.43f)*4/(4-r[2]);return new float[]{getWidth()/2f+r[0]*s,getHeight()/2f+r[1]*s};}
  protected void onDraw(Canvas c){
   c.drawColor(0xfff6f6f6);
   float[][] r=new float[8][],q=new float[8][];for(int i=0;i<8;i++){r[i]=rot(v[i]);q[i]=project(r[i]);}
   Integer[] order={0,1,2,3,4,5};Arrays.sort(order,Comparator.comparingDouble(i->{double z=0;for(int k:faces[i])z+=r[k][2];return z/4;}));
   for(int i:order){Path path=new Path();for(int j=0;j<4;j++){float[] pt=q[faces[i][j]];if(j==0)path.moveTo(pt[0],pt[1]);else path.lineTo(pt[0],pt[1]);}path.close();p.setColor(colors[i]);p.setStyle(Paint.Style.FILL);c.drawPath(path,p);p.setStyle(Paint.Style.STROKE);p.setColor(0xff778ca3);p.setStrokeWidth(a.dp(1));c.drawPath(path,p);p.setStyle(Paint.Style.FILL);}
   // Only show decorative lights while the front is visible; they are not live readings.
   if(Math.cos(yaw)*Math.cos(pitch)>.15){for(int i=0;i<4;i++){float[] pt=project(rot(new float[]{-.65f+i*.16f,.02f,.655f}));p.setColor(0xff32bca3);c.drawCircle(pt[0],pt[1],a.dp(3),p);}}
   p.setColor(MainActivity.MUTED);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT);p.setTextSize(a.dp(11));c.drawText("DRAG TO ROTATE  •  INDICATIVE MODEL",getWidth()/2f,getHeight()-a.dp(13),p);
  }
  public boolean onTouchEvent(MotionEvent e){switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:lx=e.getX();ly=e.getY();getParent().requestDisallowInterceptTouchEvent(true);return true;
   case MotionEvent.ACTION_MOVE:yaw+=(e.getX()-lx)/a.dp(100);pitch=Math.max(-1.35f,Math.min(1.35f,pitch+(e.getY()-ly)/a.dp(100)));lx=e.getX();ly=e.getY();invalidate();return true;
   case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:getParent().requestDisallowInterceptTouchEvent(false);performClick();return true;
  }return true;}
  public boolean performClick(){super.performClick();return true;}
 }
 static class NetworkView extends View{
  final MainActivity a;final List<String> services;Paint p=new Paint(3);
  NetworkView(MainActivity a,List<String> s){super(a);this.a=a;services=s;setContentDescription("Gateway and observed local service topology");}
  protected void onDraw(Canvas c){
   float w=getWidth(),top=a.dp(8),nodeW=w*.5f,nodeH=a.dp(36);p.setColor(0xff033236);c.drawRoundRect(new RectF(w/2-nodeW/2,top,w/2+nodeW/2,top+nodeH),a.dp(12),a.dp(12),p);p.setColor(-1);p.setTextSize(a.dp(12));p.setTextAlign(Paint.Align.CENTER);c.drawText("Wi-Fi gateway",w/2,top+nodeH*.62f,p);
   if(services.isEmpty()){p.setColor(MainActivity.MUTED);c.drawText("No service advertisements observed",w/2,top+nodeH+a.dp(26),p);return;}
   int max=Math.min(services.size(),8);for(int i=0;i<max;i++){float y=top+nodeH+a.dp(16+i*38);p.setColor(0xff87aaa3);p.setStrokeWidth(a.dp(1));p.setPathEffect(new DashPathEffect(new float[]{6,6},0));c.drawLine(w*.16f,top+nodeH,w*.16f,y+a.dp(15),p);c.drawLine(w*.16f,y+a.dp(15),w*.23f,y+a.dp(15),p);p.setPathEffect(null);p.setColor(0xffe3edf7);c.drawRoundRect(new RectF(w*.23f,y,w*.98f,y+a.dp(30)),a.dp(8),a.dp(8),p);p.setColor(MainActivity.INK);p.setTextAlign(Paint.Align.LEFT);p.setTextSize(a.dp(11));String s=services.get(i);int n=p.breakText(s,true,w*.70f,null);c.drawText(n<s.length()?s.substring(0,Math.max(0,n-1))+"…":s,w*.26f,y+a.dp(19),p);}
   if(services.size()>max){p.setColor(MainActivity.MUTED);p.setTextAlign(Paint.Align.CENTER);c.drawText("+"+(services.size()-max)+" additional advertisements",w/2,top+nodeH+a.dp(25+max*38),p);}
  }
 }
}
