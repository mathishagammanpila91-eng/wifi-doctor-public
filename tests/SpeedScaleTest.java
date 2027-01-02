package com.vector.wifidoctor;
public final class SpeedScaleTest {
 private static void eq(float expected,float actual){if(Math.abs(expected-actual)>0.00001f)throw new AssertionError("expected "+expected+" but got "+actual);}
 public static void main(String[] args){
  eq(0,SpeedScreen.scale(Double.NaN));eq(0,SpeedScreen.scale(-5));eq(0,SpeedScreen.scale(0));eq(0.125f,SpeedScreen.scale(5));eq(0.5f,SpeedScreen.scale(100));eq(0.5625f,SpeedScreen.scale(175));eq(1f,SpeedScreen.scale(1000));eq(1f,SpeedScreen.scale(2000));
  if(!SpeedScreen.format(Double.NaN,2).equals("—"))throw new AssertionError("missing data must not look like zero");
  if(!SpeedScreen.format(93.79,2).equals("93.79"))throw new AssertionError("precision");
  System.out.println("10 speed visualisation checks passed");
 }
}
