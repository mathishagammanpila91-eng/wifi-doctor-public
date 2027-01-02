package com.vector.wifidoctor;
public class UpgradeAdvisorTest {
 static void check(boolean v,String msg){if(!v)throw new AssertionError(msg);}
 public static void main(String[] args){
  check(UpgradeAdvisorCore.costPerMbps(12000,10,40)==400,"cost per incremental Mbps");
  check(UpgradeAdvisorCore.costPerMbps(0,10,40)==0,"free upgrade");
  check(Double.isNaN(UpgradeAdvisorCore.costPerMbps(12000,40,30)),"no gain no ratio");
  check(Double.isNaN(UpgradeAdvisorCore.costPerMbps(-100,10,40)),"reject negative costs");
  check(Double.isNaN(UpgradeAdvisorCore.costPerMbps(10,Double.NaN,40)),"missing baseline");
  check(UpgradeAdvisorCore.comparable("Room","Wi-Fi",1,50,"Room","Wi-Fi",2,80,false,false),"same room and route");
  check(!UpgradeAdvisorCore.comparable("Room","Wi-Fi",1,50,"Room","Mobile",2,80,false,false),"route change");
  check(!UpgradeAdvisorCore.comparable("Room","Wi-Fi",2,50,"Room","Wi-Fi",1,80,false,false),"reverse timestamps");
  check(!UpgradeAdvisorCore.comparable("Room","Wi-Fi",1,50,"Room","Wi-Fi",2,80,true,false),"changed sample");
  check(!UpgradeAdvisorCore.comparable("Room","Wi-Fi",1,Double.NaN,"Room","Wi-Fi",2,80,false,false),"incomplete sample");
  check(UpgradeAdvisorCore.median(new double[]{20,-10,10})==10,"median gains");
  check(UpgradeAdvisorCore.median(new double[]{20,-10})==5,"even median");
  check(Double.isNaN(UpgradeAdvisorCore.median(new double[0])),"empty median");
  System.out.println("UpgradeAdvisorTest passed: 13 checks");
 }
}
