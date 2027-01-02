package com.vector.wifidoctor;
public final class ThroughputTest {
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 static void close(double a,double b){check(Math.abs(a-b)<1e-6,a+" != "+b);}
 public static void main(String... args){
  check(Double.isNaN(Throughput.live(4*1024*1024,10,1000)),"short buffered write must not appear as measured");
  check(Double.isNaN(Throughput.live(1024,500,1000)),"small reads must not produce a live rate");
  check(Double.isNaN(Throughput.live(1024*1024,300,20)),"reject impossible sample, never clamp");
  close(Throughput.live(1024*1024,500,1000),16.777216);
  check(Double.isNaN(Throughput.finish(1024*1024,1024*1024,20,1000)),"final sample too short");
  check(Double.isNaN(Throughput.finish(512,1024,500,1000)),"partial test cannot be final");
  check(Double.isNaN(Throughput.finish(16*1024*1024,16*1024*1024,100,300)),"reject final above link bound");
  close(Throughput.finish(1048576,1048576,200,-1),41.94304);
  Throughput.Acknowledged a=new Throughput.Acknowledged(2*1024*1024);
  check(a.bytes()==0,"nothing is confirmed before HTTP acknowledgment");
  check(!a.confirm(1024*1024,503)&&a.bytes()==0,"rejected POST not counted");
  check(a.confirm(1024*1024,200)&&a.bytes()==1048576,"only acknowledged payload counted");
  check(a.confirm(1024*1024,204)&&a.bytes()==2097152,"two acknowledgments reach cap");
  check(!a.confirm(1,200)&&a.bytes()==2097152,"never count beyond cap");
  check(Throughput.chunkSize(100000)==100000 && Throughput.chunkSize(2000000)==1048576,"bounded POST chunk size");
  System.out.println("14 throughput regression checks passed");
 }
}
