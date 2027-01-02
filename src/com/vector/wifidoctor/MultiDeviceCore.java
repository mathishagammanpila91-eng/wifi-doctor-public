package com.vector.wifidoctor;
final class MultiDeviceCore {
 static double parse(String raw,double max){
  try{
   double d=Double.parseDouble(raw.trim().replace(',','.'));
   return Double.isFinite(d)&&d>=0&&d<=max?d:Double.NaN;
  }catch(Exception e){return Double.NaN;}
 }
 static boolean comparable(long phone,long other,long now,boolean matched){
  return matched&&phone>0&&other>0&&phone<=now&&other<=now&&now-phone<=30*60000&&now-other<=30*60000&&Math.abs((double)phone-other)<=10*60000;
 }
 static String hint(double phone,double other,boolean comparable){
  if(!comparable)return "Comparable conditions are not confirmed. Differences are observations only.";
  if(!Double.isFinite(phone)||!Double.isFinite(other))return "Missing download result; no device-specific inference.";
  if(phone+5<other*0.6)return "This phone measured slower; check its Wi-Fi signal, band, background traffic or test method. One pair cannot prove a device fault.";
  if(other+5<phone*0.6)return "The second device measured slower; check its adapter, background traffic or test method. One pair cannot prove a device fault.";
  return "No large download difference in this pair. Both may still be affected by the network; compare with near-router and repeated samples.";
 }
}
