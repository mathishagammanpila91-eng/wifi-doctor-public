package com.vector.wifidoctor;
public final class SpeedScaleTest {
 private static void eq(float expected,float actual){if(Math.abs(expected-actual)>0.00001f)throw new AssertionError("expected "+expected+" but got "+actual);}
 public static void main(String[] args){
  eq(0,SpeedScreen.scale(Double.NaN));eq(0,SpeedScreen.scale(-5));eq(0,SpeedScreen.scale(0));eq(0.125f,SpeedScreen.scale(5));eq(0.5f,SpeedScreen.scale(100));eq(0.5625f,SpeedScreen.scale(175));eq(1f,SpeedScreen.scale(1000));eq(1f,SpeedScreen.scale(2000));
  if(!SpeedScreen.format(Double.NaN,2).equals("—"))throw new AssertionError("missing data must not look like zero");
  if(!SpeedScreen.format(93.79,2).equals("93.79"))throw new AssertionError("precision");
  eq(0,SpeedScreen.percent("Connecting",0,0));eq(4,SpeedScreen.percent("Idle latency",2,5));eq(42,SpeedScreen.percent("Download",50,100));eq(87,SpeedScreen.percent("Upload",50,100));eq(100,SpeedScreen.percent("Complete",1,1));
  if(!SpeedScreen.outcome(false,false,false).equals("Test failed · no throughput measured"))throw new AssertionError("failed checks explicit");
  if(!SpeedScreen.outcome(false,true,false).equals("Partial result · upload unavailable"))throw new AssertionError("partial checks explicit");
  if(!SpeedScreen.outcome(true,true,true).equals("Route changed · run again"))throw new AssertionError("route change takes priority");
  System.out.println("18 speed visualisation checks passed");
 }
}
