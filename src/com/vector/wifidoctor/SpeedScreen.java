package com.vector.wifidoctor;

import android.app.AlertDialog;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.util.Locale;

/** Dedicated, ad-free speed test using measured (not animated or simulated) throughput. */
final class SpeedScreen {
 static final int DARK=0xff0e1020, PANEL=0xff191b2d, TRACK=0xff202940,
   WHITE=0xfff7f8ff, MUTED=0xff9a9db4, TEAL=0xff16bec4, CYAN=0xff00a8df,
   YELLOW=0xfff5df76, PURPLE=0xffc9a7ff;
 final MainActivity a;
 TextView down,up,latency,loadedDown,loadedUp,jitter,phase,status,action,device;
 ProgressBar bar; EditText roomInput;
 Meter meter; Grades grades;
 JSONObject result;
 String currentPhase="Ready";
 double liveRate=Double.NaN, liveDown=Double.NaN, liveUp=Double.NaN;
 long processed=0,total=0;
 int cap=12;
 boolean ownBusy=false,closed=false;
 SpeedScreen(MainActivity a){this.a=a;}
 int dp(float n){return a.dp(n);}
 TextView txt(String value,float size,int color,boolean bold){
  TextView t=a.text(value,size,color,bold);return t;
 }
 GradientDrawable shape(int color,int r,boolean border){
  GradientDrawable g=a.bg(color,r);if(border)g.setStroke(dp(1),MUTED);return g;
 }
 TextView center(String s,float size,int color,boolean bold){TextView v=txt(s,size,color,bold);v.setGravity(Gravity.CENTER);return v;}
 void render(LinearLayout body){
  LinearLayout panel=a.col();panel.setPadding(dp(16),dp(16),dp(16),dp(14));panel.setBackground(shape(PANEL,22,false));a.add(body,panel,-2);
  a.add(panel,center("◴  SPEED TEST",19,MUTED,true),-2);a.space(panel,16);
  LinearLayout cards=a.row();down=metricCard(cards,"↓ Download",TEAL);up=metricCard(cards,"↑ Upload",PURPLE);a.add(panel,cards,-2);
  a.space(panel,14);
  LinearLayout latencyRow=a.row();latency=smallMetric(latencyRow,"Idle",YELLOW);loadedDown=smallMetric(latencyRow,"↓ loaded",TEAL);
  loadedUp=smallMetric(latencyRow,"↑ loaded",PURPLE);jitter=smallMetric(latencyRow,"Jitter",MUTED);
  a.add(panel,latencyRow,-2);a.add(panel,center("HTTPS response time (ms) · not ICMP ping",10,MUTED,false),-2);a.space(panel,12);
  grades=new Grades();a.add(panel,grades,72);meter=new Meter();a.add(panel,meter,290);
  phase=center("Ready",13,TEAL,true);a.add(panel,phase,-2);a.space(panel,10);
  bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(TEAL));a.add(panel,bar,4);a.space(panel,13);
  device=center(Build.MANUFACTURER+" "+Build.MODEL+" · "+NetProbe.transport(a)+"\nCloudflare HTTPS • location chosen by network routing",12,MUTED,false);a.add(panel,device,-2);a.space(panel,12);
  status=center("Select a payload cap and start a real measured test.",12,MUTED,false);a.add(panel,status,-2);a.space(panel,10);
  roomInput=a.input(a.selectedRoom,"Room or location",android.text.InputType.TYPE_CLASS_TEXT);roomInput.setEnabled(!a.busy);a.add(panel,roomInput,44);a.space(panel,8);
  Spinner capSpinner=new Spinner(a);String[] choices={"2 MiB · quick","12 MiB · balanced","32 MiB · detailed","64 MiB · fastest connections"};
  ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,choices);capSpinner.setAdapter(adapter);capSpinner.setSelection(cap==2?0:cap==12?1:cap==32?2:3);
  capSpinner.setBackground(shape(0xffeceef6,12,false));capSpinner.setPadding(dp(10),dp(4),dp(10),dp(4));capSpinner.setEnabled(!a.busy);
  capSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
   public void onItemSelected(AdapterView<?> p,View v,int pos,long id){cap=new int[]{2,12,32,64}[pos];}
   public void onNothingSelected(AdapterView<?> p){}
  });a.add(panel,capSpinner,44);a.space(panel,8);
  action=center("START TEST",15,WHITE,true);action.setPadding(0,dp(13),0,dp(13));action.setBackground(shape(0xff086d9a,15,false));action.setOnClickListener(v->confirm());a.add(panel,action,-2);
  a.space(panel,10);a.add(panel,txt("Payload-limited single HTTPS transfers are estimates. Upload progress reflects bytes written, final rate includes the response. Loaded samples only appear when the probe overlaps the transfer.",11,MUTED,false),-2);
  if(!ownBusy){JSONObject x=a.last();if(x!=null&&(result==null||x.optLong("ts")>result.optLong("ts")))result=x;}
  refresh();
 }
 TextView metricCard(LinearLayout row,String title,int color){
  LinearLayout box=a.col();box.setPadding(dp(12),dp(12),dp(12),dp(9));box.setBackground(shape(PANEL,16,true));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(3),0,dp(3),0);row.addView(box,p);
  a.add(box,txt(title,15,color,true),-2);TextView metric=txt("—",29,WHITE,true);metric.setGravity(Gravity.END);a.add(box,metric,-2);
  TextView units=txt("Mbps",11,MUTED,true);units.setGravity(Gravity.END);a.add(box,units,-2);return metric;
 }
 TextView smallMetric(LinearLayout row,String title,int color){
  LinearLayout box=a.col();box.setGravity(Gravity.CENTER);row.addView(box,new LinearLayout.LayoutParams(0,-2,1));
  a.add(box,center(title,11,color,true),-2);TextView metric=center("—",16,WHITE,true);a.add(box,metric,-2);return metric;
 }
 static String format(double n,int places){return Double.isFinite(n)?String.format(Locale.US,"%."+places+"f",n):"—";}
 double number(String key){return result==null?Double.NaN:result.optDouble(key,Double.NaN);}
 void refresh(){
  if(down==null||closed)return;
  down.setText(format(number("down"),1));up.setText(format(number("up"),1));
  if(ownBusy){down.setText(format(liveDown,1));up.setText(format(liveUp,1));}
  latency.setText(format(number("latency"),0));loadedDown.setText(format(number("loaded"),0));loadedUp.setText(format(number("loadedUpload"),0));jitter.setText(format(number("jitter"),0));
  phase.setText(ownBusy?currentPhase:result!=null?"Latest test · "+History.date(result.optLong("ts")):"Ready");
  int percentage=ownBusy?(currentPhase.equals("Idle latency")?0:currentPhase.equals("Download")?10:currentPhase.equals("Upload")?75:100):result==null?0:100;
  if(ownBusy&&total>0&&(currentPhase.equals("Download")||currentPhase.equals("Upload")))percentage+=(int)(Math.min(1,processed/(double)total)*(currentPhase.equals("Download")?65:25));
  bar.setProgress(Math.min(100,percentage));action.setText(a.busy?"TEST RUNNING":"START TEST");action.setEnabled(!a.busy);if(roomInput!=null)roomInput.setEnabled(!a.busy);
  if(ownBusy)status.setText("Testing "+a.selectedRoom+" · "+NetProbe.transport(a)+" · leave app open");
  else if(result!=null)status.setText(result.optBoolean("changed")?"Network route changed: throughput discarded.": "Recorded in "+result.optString("room")+" · "+result.optString("transport")+" · "+result.optInt("capMB")+" MiB cap");
  meter.invalidate();grades.invalidate();
 }
 void confirm(){
  if(a.busy||closed)return;
  final int allowance=cap;if(roomInput!=null){String label=roomInput.getText().toString().trim();a.selectedRoom=label.isEmpty()?"Unnamed room":label.substring(0,Math.min(60,label.length()));}
  new AlertDialog.Builder(a).setTitle("Start speed test?").setMessage("Use up to "+allowance+" MiB plus small HTTPS and DNS probes on your current "+NetProbe.transport(a)+" connection. Charges may apply.").setNegativeButton("Cancel",null).setPositiveButton("Start",(d,w)->begin(allowance)).show();
 }
 void begin(int allowance){
  if(a.busy||closed)return;
  a.busy=true;ownBusy=true;result=null;currentPhase="Idle latency";liveRate=Double.NaN;liveDown=Double.NaN;liveUp=Double.NaN;processed=0;total=5;refresh();
  final String room=a.selectedRoom;
  a.worker.execute(()->{
   JSONObject sample;
   try{sample=NetProbe.run(a,room,allowance,true,(stage,rate,done,max)->a.runOnUiThread(()->{
    if(!closed&&ownBusy){currentPhase=stage;liveRate=rate;if(Double.isFinite(rate)){if(stage.equals("Download"))liveDown=rate;else if(stage.equals("Upload"))liveUp=rate;}processed=done;total=max;refresh();}
   }));History.save(a,sample);}
   catch(Exception failure){sample=new JSONObject();NetProbe.j(sample,"ts",System.currentTimeMillis());NetProbe.j(sample,"room",room);NetProbe.j(sample,"transport",NetProbe.transport(a));NetProbe.j(sample,"capMB",allowance);}
   final JSONObject finished=sample;a.runOnUiThread(()->{if(closed)return;ownBusy=false;a.busy=false;result=finished;liveRate=Double.NaN;refresh();a.render();});
  });
 }
 void close(){closed=true;}
 class Meter extends View {
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  Meter(){super(a);setContentDescription("Live measured speed gauge");}
  @Override protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),r=Math.min(w*.39f,h*.38f),x=w/2,y=h*.49f;
   RectF oval=new RectF(x-r,y-r,x+r,y+r);double rate=ownBusy?liveRate:number("down");float sweep=258,start=141;
   float fraction=scale(rate);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.BUTT);p.setStrokeWidth(dp(19));p.setColor(TRACK);c.drawArc(oval,start,sweep,false,p);
   if(fraction>0){p.setShader(new LinearGradient(x-r,y,x+r,y,new int[]{CYAN,TEAL,0xff16d4ad},null,Shader.TileMode.CLAMP));c.drawArc(oval,start,sweep*fraction,false,p);p.setShader(null);}
   p.setStyle(Paint.Style.FILL);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(dp(13));p.setTextAlign(Paint.Align.CENTER);
   double[] marks={0,5,10,50,100,250,500,750,1000};
   for(int i=0;i<marks.length;i++){float angle=(float)Math.toRadians(start+sweep*i/(marks.length-1));float rr=r-dp(22);p.setColor(i/(float)(marks.length-1)<=fraction?WHITE:MUTED);c.drawText(i==8?"1k":String.valueOf((int)marks[i]),x+(float)Math.cos(angle)*rr,y+(float)Math.sin(angle)*rr+dp(4),p);}
   if(Double.isFinite(rate)){double ang=Math.toRadians(start+sweep*fraction);float tx=x+(float)Math.cos(ang)*(r-dp(35)),ty=y+(float)Math.sin(ang)*(r-dp(35));Path needle=new Path();float dx=(float)Math.sin(ang)*dp(5),dy=-(float)Math.cos(ang)*dp(5);needle.moveTo(x+dx,y+dy);needle.lineTo(tx,ty);needle.lineTo(x-dx,y-dy);needle.close();p.setShader(new LinearGradient(tx,ty,x,y,WHITE,0xff2c314f,Shader.TileMode.CLAMP));c.drawPath(needle,p);p.setShader(null);}
   p.setColor(WHITE);p.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));p.setTextSize(dp(43));c.drawText(format(rate,2),x,y+r*.78f,p);p.setColor(TEAL);p.setTextSize(dp(13));c.drawText((ownBusy&&currentPhase.equals("Upload")?"↑":"↓")+" Mbps",x,y+r*.78f+dp(20),p);
  }
 }
 static float scale(double rate){
  if(!Double.isFinite(rate)||rate<=0)return 0;
  double[] marks={0,5,10,50,100,250,500,750,1000};for(int i=1;i<marks.length;i++)if(rate<=marks[i])return (float)((i-1+(rate-marks[i-1])/(marks[i]-marks[i-1]))/8.0);return 1;
 }
 class Grades extends View{
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  Grades(){super(a);setContentDescription("Browsing, gaming, streaming and video calling suitability");}
  @Override protected void onDraw(Canvas c){
   float step=getWidth()/4f,z=dp(15),y=dp(21);String[] names={"Browsing","Gaming","Streaming","Call"};
   double d=number("down"),l=number("latency"),f=number("failure");String[] types={"Browsing","Gaming","4K","Video calls"};
   for(int i=0;i<4;i++){float x=step*(i+.5f);String grade=AdvancedCore.profile(new String[]{"Browsing","Gaming","4K streaming","Video call"}[i],d,number("up"),l,number("jitter"),f);p.setColor(grade.equals("Suitable")?TEAL:MUTED);p.setStrokeWidth(dp(1.8f));p.setStyle(Paint.Style.STROKE);
    if(i==0){c.drawRoundRect(x-z,y-z*.75f,x+z,y+z*.75f,dp(3),dp(3),p);c.drawLine(x-z,y-z*.35f,x+z,y-z*.35f,p);c.drawLine(x-z*.6f,y,x+z*.55f,y,p);}
    else if(i==1){c.drawRoundRect(x-z,y-z*.65f,x+z,y+z*.65f,dp(7),dp(7),p);c.drawLine(x-z*.58f,y,x-z*.12f,y,p);c.drawLine(x-z*.35f,y-z*.25f,x-z*.35f,y+z*.25f,p);c.drawCircle(x+z*.4f,y,dp(2),p);}
    else if(i==2){c.drawRoundRect(x-z,y-z*.75f,x+z,y+z*.75f,dp(3),dp(3),p);Path triangle=new Path();triangle.moveTo(x-z*.3f,y-z*.4f);triangle.lineTo(x+z*.4f,y);triangle.lineTo(x-z*.3f,y+z*.4f);triangle.close();c.drawPath(triangle,p);}
    else{c.drawRoundRect(x-z,y-z*.75f,x+z*.42f,y+z*.75f,dp(3),dp(3),p);Path q=new Path();q.moveTo(x+z*.42f,y-z*.3f);q.lineTo(x+z,y-z*.65f);q.lineTo(x+z,y+z*.65f);q.lineTo(x+z*.42f,y+z*.3f);c.drawPath(q,p);}
    p.setStyle(Paint.Style.FILL);p.setTextSize(dp(10));p.setTextAlign(Paint.Align.CENTER);c.drawText(names[i],x,dp(48),p);
    p.setTextSize(dp(9));c.drawText(grade.equals("Not measured")?"—":grade,x,dp(61),p);
   }
  }
 }
}
