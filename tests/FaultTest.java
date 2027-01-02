package com.vector.wifidoctor;
import java.util.*;
public class FaultTest {
 static void ok(boolean b,String m){if(!b)throw new AssertionError(m);}
 static FaultCore.Sample s(int offset,int successes,double ms){return new FaultCore.Sample(2_000_000_000L-offset*30*60_000L,successes,ms);}
 public static void main(String[] args){
  ok(FaultCore.detect(List.of(s(0,0,0),s(1,0,0))).equals("COLLECTING"),"only two checks");
  ok(FaultCore.detect(List.of(s(0,0,0),s(1,1,100),s(2,0,0))).equals("FAILURES"),"three degraded checks");
  ok(FaultCore.detect(List.of(s(0,3,40),s(1,0,0),s(2,3,50))).equals("HEALTHY"),"one outage not actionable");
  ok(FaultCore.detect(List.of(s(0,0,0),s(7,0,0),s(14,0,0))).equals("COLLECTING"),"not consecutive recently");
  List<FaultCore.Sample> slow=new ArrayList<>(List.of(s(0,3,220),s(1,3,200),s(2,3,210)));
  for(int i=3;i<8;i++)slow.add(s(i,3,50));
  ok(FaultCore.detect(slow).equals("LATENCY"),"sustained elevated latency");
  slow.set(1,s(1,3,55));ok(FaultCore.detect(slow).equals("HEALTHY"),"one normal sample breaks trend");
  ok(FaultCore.detect(List.of(s(0,3,1000),s(1,3,1000),s(2,3,1000))).equals("COLLECTING"),"no baseline means no latency assertion");
  ok(!FaultCore.shouldAlert("FAILURES","FAILURES"),"deduplicate same episode");
  ok(FaultCore.shouldAlert("LATENCY","HEALTHY"),"new episode");
  ok(!FaultCore.shouldAlert("HEALTHY","FAILURES"),"no normal notifications");
  ok(FaultCore.detect(List.of(new FaultCore.Sample(2_000_000_000L,0,0),new FaultCore.Sample(1_999_999_000L,0,0),new FaultCore.Sample(1_999_998_000L,0,0))).equals("COLLECTING"),"rapid repeat checks do not count");
  ok(!FaultCore.recovered("LATENCY",slow),"one normal latency does not clear episode");
  slow.set(0,s(0,3,55));slow.set(2,s(2,3,55));ok(FaultCore.recovered("LATENCY",slow),"three normal latency samples clear episode");
  System.out.println("FaultTest passed: 13 checks");
 }
}
