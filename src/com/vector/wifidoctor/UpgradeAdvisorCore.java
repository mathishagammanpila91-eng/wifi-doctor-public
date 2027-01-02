package com.vector.wifidoctor;
import java.util.Arrays;
final class UpgradeAdvisorCore {
 static double costPerMbps(double cost,double baseline,double expected){return Double.isFinite(cost)&&cost>=0&&Double.isFinite(baseline)&&baseline>=0&&Double.isFinite(expected)&&expected>baseline?cost/(expected-baseline):Double.NaN;}
 static boolean comparable(String room,String route,long ts,double speed,String room2,String route2,long ts2,double speed2,boolean changed,boolean changed2){
  return !changed&&!changed2&&room!=null&&!room.isBlank()&&room.equals(room2)&&route!=null&&!route.isBlank()&&!route.equals("Offline")&&route.equals(route2)&&ts>0&&ts2>ts&&Double.isFinite(speed)&&Double.isFinite(speed2)&&speed>=0&&speed2>=0;
 }
 static double median(double[] v){if(v.length==0)return Double.NaN;double[] a=v.clone();for(double d:a)if(!Double.isFinite(d))return Double.NaN;Arrays.sort(a);return a.length%2==1?a[a.length/2]:a[a.length/2-1]/2+a[a.length/2]/2;}
}
