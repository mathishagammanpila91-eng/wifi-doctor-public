package com.vector.wifidoctor;
import java.util.*;
final class FaultCore {
 record Sample(long ts,int successes,double latency){}
 static String detect(List<Sample> newest){
  if(newest.size()<3)return "COLLECTING";
  List<Sample> last=newest.subList(0,3);long gap=3*3600000L;
  for(int i=0;i<2;i++){long g=last.get(i).ts()-last.get(i+1).ts();if(g<5*60000L||g>gap)return "COLLECTING";}
  if(last.stream().allMatch(x->x.successes()<=1))return "FAILURES";
  if(last.stream().anyMatch(x->x.successes()<2))return "HEALTHY";
  List<Double> base=new ArrayList<>();
  long cutoff=last.get(0).ts()-14*86400000L;
  for(int i=3;i<newest.size()&&base.size()<30;i++){Sample x=newest.get(i);if(x.ts()<cutoff)break;if(x.successes()==3&&Double.isFinite(x.latency())&&x.latency()>=0)base.add(x.latency());}
  if(base.size()<5)return "COLLECTING";
  Collections.sort(base);double median=base.get(base.size()/2),threshold=Math.max(median*2,median+100);
  if(last.stream().allMatch(x->Double.isFinite(x.latency())&&x.latency()>=threshold))return "LATENCY";
  return "HEALTHY";
 }
 static boolean recovered(String previous,List<Sample> newest){
  if(newest.size()<3||newest.subList(0,3).stream().anyMatch(x->x.successes()!=3))return false;
  if("FAILURES".equals(previous))return true;
  List<Double> base=new ArrayList<>();for(int i=3;i<newest.size()&&base.size()<30;i++){Sample x=newest.get(i);if(x.successes()==3&&Double.isFinite(x.latency())&&x.latency()>=0)base.add(x.latency());}
  if(base.size()<5)return false;Collections.sort(base);double m=base.get(base.size()/2),threshold=Math.max(2*m,m+100);
  return newest.subList(0,3).stream().allMatch(x->Double.isFinite(x.latency())&&x.latency()<threshold);
 }
 static boolean shouldAlert(String current,String previous){return ("FAILURES".equals(current)||"LATENCY".equals(current))&&!current.equals(previous);}
}
