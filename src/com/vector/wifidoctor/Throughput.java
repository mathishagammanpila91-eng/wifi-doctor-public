package com.vector.wifidoctor;

/** Conservative, decimal Mbps rate arithmetic. Counts only measured/acknowledged payload. */
public final class Throughput {
 private static final int MAX_CHUNK=1048576, LIVE_MIN_BYTES=262144;
 private static final double LIVE_MIN_MS=300, FINAL_MIN_MS=50;
 private Throughput(){}
 static double rate(long bytes,double elapsedMs,double linkMbps){
  if(bytes<=0||!Double.isFinite(elapsedMs)||elapsedMs<=0)return Double.NaN;
  double value=bytes*8.0/elapsedMs/1000.0;
  if(!Double.isFinite(value)||(linkMbps>0&&Double.isFinite(linkMbps)&&value>linkMbps))return Double.NaN;
  return value;
 }
 public static double live(long measuredBytes,double elapsedMs,double linkMbps){
  return measuredBytes<LIVE_MIN_BYTES||elapsedMs<LIVE_MIN_MS?Double.NaN:rate(measuredBytes,elapsedMs,linkMbps);
 }
 public static double finish(long measuredBytes,long expectedBytes,double elapsedMs,double linkMbps){
  return measuredBytes!=expectedBytes||elapsedMs<FINAL_MIN_MS?Double.NaN:rate(measuredBytes,elapsedMs,linkMbps);
 }
 public static int chunkSize(int remaining){return Math.max(0,Math.min(remaining,MAX_CHUNK));}
 public static final class Acknowledged{
  private final int cap;private int confirmed;
  public Acknowledged(int cap){if(cap<=0)throw new IllegalArgumentException("Positive payload cap required");this.cap=cap;}
  public int bytes(){return confirmed;}
  public boolean confirm(int payload,int httpCode){
   if(httpCode<200||httpCode>=300||payload<=0||payload>MAX_CHUNK||payload>cap-confirmed)return false;
   confirmed+=payload;return true;
  }
 }
}
