package com.vector.wifidoctor;

import android.app.AlertDialog;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import org.json.*;
import java.util.*;

final class FloorPlanScreen {
 static final String KEY="floor_plan_v2", FLOOR="floor_plan_selected";
 static JSONObject model(MainActivity a) {
  try { return new JSONObject(History.prefs(a).getString(KEY,"{}")); }
  catch(Exception e){ return new JSONObject(); }
 }
 static JSONObject emptyFloor(){
  JSONObject f=new JSONObject(); NetProbe.j(f,"points",new JSONArray());NetProbe.j(f,"rooms",new JSONArray());return f;
 }
 static JSONArray arr(JSONObject f,String k){
  JSONArray r=f.optJSONArray(k);if(r==null){r=new JSONArray();NetProbe.j(f,k,r);}return r;
 }
 static LinkedHashMap<String,JSONObject> readings(MainActivity a){
  LinkedHashMap<String,JSONObject> out=new LinkedHashMap<>();
  JSONArray h=History.load(a);
  for(int i=0;i<h.length();i++){
   JSONObject o=h.optJSONObject(i);if(o==null)continue;
   int r=o.optInt("rssi",0);String n=o.optString("room").trim();
   if(r<0&&r>-127&&!n.isEmpty())out.putIfAbsent(n,o);
  }return out;
 }
 static void save(MainActivity a,JSONObject m,String floor){
  History.prefs(a).edit().putString(KEY,m.toString()).putString(FLOOR,floor).apply();
 }
 static int colour(int r){
  if(r>=-60)return 0xff31b18a;if(r>=-70)return 0xffe8af45;return 0xffdf646a;
 }
 static void render(MainActivity a,LinearLayout target){
  JSONObject m=model(a);if(m.length()==0)NetProbe.j(m,"Ground floor",emptyFloor());
  String selected=History.prefs(a).getString(FLOOR,"Ground floor");
  if(!m.has(selected))selected=m.keys().next();
  final String floor=selected;
  JSONObject f=m.optJSONObject(floor);if(f==null){f=emptyFloor();NetProbe.j(m,floor,f);}
  final JSONObject selectedData=f;save(a,m,floor);
  LinkedHashMap<String,JSONObject> measured=readings(a);
  LinearLayout c=a.card(target);a.label(c,"Interactive floor plan","Sketch rectangular rooms and add survey points using saved room readings. Layout is schematic, not a scaled architectural drawing.");
  ArrayList<String> floors=new ArrayList<>();m.keys().forEachRemaining(floors::add);
  a.btn(c,"Floor: "+floor+" ▾",false,()->new AlertDialog.Builder(a).setTitle("Select floor").setItems(floors.toArray(new String[0]),(d,i)->{save(a,m,floors.get(i));a.render();}).show());
  a.btn(c,"+ Add floor",false,()->{
   EditText e=a.input("","e.g. First floor",InputType.TYPE_CLASS_TEXT);
   new AlertDialog.Builder(a).setTitle("New floor").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Create",(d,w)->{String n=e.getText().toString().trim();if(n.isEmpty()||m.has(n)||n.length()>40){a.toast("Enter a new floor name, up to 40 characters.");return;}if(m.length()>=20){a.toast("Maximum 20 floors.");return;}NetProbe.j(m,n,emptyFloor());save(a,m,n);a.render();}).show();
  });
  PlanView view=new PlanView(a,m,floor,selectedData,measured);
  a.add(c,view,330);
  TextView modes=a.text("Tap a survey location to associate a measured room.",12,MainActivity.MUTED,false);a.add(c,modes,-2);a.space(c,8);
  a.btn(c,"Draw room outline",false,()->{view.drawing=true;modes.setText("Drag from one corner to the opposite corner.");});
  a.btn(c,"Place measured point",false,()->{view.drawing=false;modes.setText("Tap a survey location to choose a measured room.");});
  a.btn(c,"Undo last point / room",false,()->new AlertDialog.Builder(a).setTitle("Remove latest item").setItems(new String[]{"Survey point","Room outline"},(d,i)->{JSONArray r=arr(selectedData,i==0?"points":"rooms");if(r.length()>0)r.remove(r.length()-1);save(a,m,floor);a.render();}).show());
  a.add(c,a.text("Green ≥ −60 dBm   •   Amber ≥ −70   •   Red < −70\nFaded tiles are interpolated only between nearby samples. Blank means unsurveyed. Readings may be from different times or APs.",11,MainActivity.MUTED,false),-2);
  LinearLayout mesh=a.card(target);a.label(mesh,"Mesh placement advisor","Measured survey candidates only. Retest beside your existing router and halfway toward the weak room.");
  int best=-128;String bestName="";ArrayList<String> weak=new ArrayList<>();
  JSONArray pts=arr(selectedData,"points");
  for(int i=0;i<pts.length();i++){
   JSONObject p=pts.optJSONObject(i);if(p==null)continue;
   String n=p.optString("room");JSONObject o=measured.get(n);if(o==null)continue;
   int r=o.optInt("rssi");if(r>=-67&&r>best){best=r;bestName=n;}
   if(r<-70&&!weak.contains(n))weak.add(n);
  }
  if(bestName.isEmpty())a.add(mesh,a.text("No point on this floor has a measured signal of −67 dBm or better. Capture more readings closer to the router.",14,MainActivity.INK,false),-2);
  else a.add(mesh,a.text("Strongest candidate: "+bestName+" ("+best+" dBm). Choose a position along the route to the weak room, not merely the strongest reading; verify it connects to the intended upstream AP.",14,MainActivity.INK,false),-2);
  a.space(mesh,7);
  a.add(mesh,a.text(weak.isEmpty()?"No weak mapped points below −70 dBm.":"Weak mapped points: "+String.join(", ",weak),13,MainActivity.MUTED,false),-2);
  a.add(mesh,a.text("A mesh recommendation cannot guarantee throughput. Consider wired backhaul if walls or floors block the signal.",12,MainActivity.MUTED,false),-2);
 }
 static final class PlanView extends View{
  final MainActivity a;final JSONObject model,f;final String floor;final Map<String,JSONObject> readings;
  final Paint p=new Paint(3);boolean drawing=false,dragging=false;float sx,sy,ex,ey;
  PlanView(MainActivity a,JSONObject m,String floor,JSONObject f,Map<String,JSONObject> r){super(a);this.a=a;this.model=m;this.floor=floor;this.f=f;this.readings=r;setLayerType(View.LAYER_TYPE_SOFTWARE,null);setContentDescription("Interactive schematic floor plan");}
  float normX(float v){return Math.max(0,Math.min(1,v/getWidth()));}
  float normY(float v){return Math.max(0,Math.min(1,v/getHeight()));}
  float fx(JSONObject p,String k){return (float)p.optDouble(k,0)*getWidth();}
  float fy(JSONObject p,String k){return (float)p.optDouble(k,0)*getHeight();}
  void rect(Canvas c,float x1,float y1,float x2,float y2,String label,boolean preview){
   RectF r=new RectF(Math.min(x1,x2),Math.min(y1,y2),Math.max(x1,x2),Math.max(y1,y2));
   p.setColor(0x18355C7D);p.setStyle(Paint.Style.FILL);c.drawRect(r,p);
   p.setColor(preview?MainActivity.BLUE:0xff466763);p.setStrokeWidth(a.dp(2));p.setStyle(Paint.Style.STROKE);c.drawRect(r,p);p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.LEFT);p.setTextSize(a.dp(11));c.save();c.clipRect(r);c.drawText(label,r.left+a.dp(4),r.top+a.dp(14),p);c.restore();
  }
  protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
   c.drawColor(0xfff6f6f6);p.setStrokeWidth(1);p.setColor(0xffe0ebe5);
   for(int x=0;x<w;x+=a.dp(16))c.drawLine(x,0,x,h,p);for(int y=0;y<h;y+=a.dp(16))c.drawLine(0,y,w,y,p);
   JSONArray points=arr(f,"points"),rooms=arr(f,"rooms");
   // Small survey cells: estimate only when supported by at least two local measured points within 18% of the canvas.
   for(int y=0;y<30;y++)for(int x=0;x<30;x++){
    double cx=(x+.5)/30,cy=(y+.5)/30,sum=0,weights=0;int count=0;
    for(int i=0;i<points.length();i++){JSONObject o=points.optJSONObject(i);if(o==null)continue;JSONObject r=readings.get(o.optString("room"));if(r==null)continue;double d=Math.hypot(o.optDouble("x")-cx,o.optDouble("y")-cy);if(d>.18)continue;double wt=1/Math.max(.0001,d*d);sum+=wt*r.optInt("rssi");weights+=wt;count++;}
    if(count>=2&&weights>0){p.setColor((colour((int)Math.round(sum/weights))&0x00ffffff)|0x43000000);c.drawRect(x*w/30,y*h/30,(x+1)*w/30,(y+1)*h/30,p);}
   }
   for(int i=0;i<rooms.length();i++){JSONObject o=rooms.optJSONObject(i);if(o!=null)rect(c,fx(o,"x1"),fy(o,"y1"),fx(o,"x2"),fy(o,"y2"),o.optString("name"),false);}
   for(int i=0;i<points.length();i++){JSONObject o=points.optJSONObject(i);if(o==null)continue;String n=o.optString("room");JSONObject r=readings.get(n);int rss=r==null?0:r.optInt("rssi");float x=fx(o,"x"),y=fy(o,"y");p.setColor(0xffFFFFFF);c.drawCircle(x,y,a.dp(9),p);p.setColor(rss==0?MainActivity.MUTED:colour(rss));c.drawCircle(x,y,a.dp(7),p);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(a.dp(10));p.setTypeface(Typeface.DEFAULT_BOLD);p.setColor(MainActivity.INK);float tx=Math.max(a.dp(38),Math.min(w-a.dp(38),x));c.drawText(n,tx,Math.max(a.dp(12),y-a.dp(13)),p);p.setTypeface(Typeface.DEFAULT);c.drawText(rss==0?"No reading":rss+" dBm",tx,Math.min(h-a.dp(4),y+a.dp(20)),p);}
   if(dragging&&drawing)rect(c,sx,sy,ex,ey,"New room",true);
  }
  public boolean onTouchEvent(android.view.MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:sx=ex=e.getX();sy=ey=e.getY();dragging=true;getParent().requestDisallowInterceptTouchEvent(true);invalidate();return true;
    case MotionEvent.ACTION_MOVE:ex=e.getX();ey=e.getY();invalidate();return true;
    case MotionEvent.ACTION_UP:
     ex=e.getX();ey=e.getY();dragging=false;getParent().requestDisallowInterceptTouchEvent(false);
     if(drawing){if(Math.abs(ex-sx)<a.dp(20)||Math.abs(ey-sy)<a.dp(20)){a.toast("Drag a larger room outline.");invalidate();return true;}
      JSONObject o=new JSONObject();NetProbe.j(o,"x1",normX(sx));NetProbe.j(o,"y1",normY(sy));NetProbe.j(o,"x2",normX(ex));NetProbe.j(o,"y2",normY(ey));EditText name=a.input("","Room name",InputType.TYPE_CLASS_TEXT);
      new AlertDialog.Builder(a).setTitle("Name room outline").setView(name).setNegativeButton("Cancel",null).setPositiveButton("Add",(d,w)->{String n=name.getText().toString().trim();if(n.isEmpty()||n.length()>40){a.toast("Enter a room name up to 40 characters.");return;}JSONArray data=arr(f,"rooms");if(data.length()>=80){a.toast("Maximum 80 outlines.");return;}NetProbe.j(o,"name",n);data.put(o);save(a,model,floor);invalidate();}).show();
     }else{if(readings.isEmpty()){a.toast("Save a measured room signal first.");return true;}String[] n=readings.keySet().toArray(new String[0]);final float x=normX(ex),y=normY(ey);
      new AlertDialog.Builder(a).setTitle("Associate measured room").setItems(n,(d,i)->{JSONObject o=new JSONObject();NetProbe.j(o,"room",n[i]);NetProbe.j(o,"x",x);NetProbe.j(o,"y",y);JSONArray data=arr(f,"points");for(int j=data.length()-1;j>=0;j--){JSONObject old=data.optJSONObject(j);if(old!=null&&n[i].equals(old.optString("room")))data.remove(j);}if(data.length()>=80){a.toast("Maximum 80 survey points.");return;}data.put(o);save(a,model,floor);a.render();}).show();}
     invalidate();performClick();return true;
    case MotionEvent.ACTION_CANCEL:dragging=false;getParent().requestDisallowInterceptTouchEvent(false);invalidate();return true;
   }return true;
  }
  @Override public boolean performClick(){super.performClick();return true;}
 }
}
