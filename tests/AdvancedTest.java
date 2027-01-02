package com.vector.wifidoctor;
public class AdvancedTest {
 static void ok(boolean v,String what){if(!v)throw new AssertionError(what);}
 public static void main(String[] args){
  ok(Double.isNaN(AdvancedCore.availability(0,0)),"no samples cannot be evidence of uptime");
  ok(AdvancedCore.availability(3,4)==75,"sample availability");
  ok(Double.isNaN(AdvancedCore.availability(5,4)),"invalid sample counts");
  ok(AdvancedCore.standard(6).equals("Wi-Fi 6 / 802.11ax"),"Wi-Fi 6");
  ok(AdvancedCore.standard(8).equals("Wi-Fi 7 / 802.11be"),"Wi-Fi 7");
  ok(AdvancedCore.standard(-1).equals("Unknown"),"unknown standard");
  ok(AdvancedCore.profile("Video call",20,1,40,10,0).equals("Limited"),"upload matters");
  ok(AdvancedCore.profile("Gaming",100,20,20,100,0).equals("Limited"),"jitter matters");
  ok(AdvancedCore.profile("4K streaming",26,2,20,2,0).equals("Suitable"),"streaming down speed");
  ok(AdvancedCore.profile("Browsing",Double.NaN,20,20,2,0).equals("Not measured"),"no invented grade");
  ok(AdvancedCore.profile("Gaming",100,20,20,2,60).equals("Unreliable"),"probe failures matter");
  ok(AdvancedCore.change(20,40).equals("+20.0 Mbps (+100%)"),"before/after");
  ok(AdvancedCore.change(Double.NaN,40).equals("Not comparable"),"invalid baseline");
  ok(AdvancedCore.cause(-85,10,20,0,100,3).contains("Weak Wi-Fi"),"weak signal cause");
  ok(AdvancedCore.cause(-48,20,40,0,100,3).contains("Provider or upstream"),"upstream hypothesis");
  ok(AdvancedCore.cause(-48,Double.NaN,40,0,100,3).contains("No complete"),"unknown cause");
  System.out.println("AdvancedTest passed: 16 checks");
 }
}
