package com.motoganancias.flotante;
/** Pure calculations. Include unpaid return travel in both distance and time. */
public final class RadarCalculator {
 private RadarCalculator(){}
 public enum Status {GOOD,CHECK,BAD}
 public static final class Result {
  public final boolean valid;
  public final double margin,perHour,perKm,totalKm,fuelCost,maintenanceCost;
  public final Status status;
  Result(boolean v,double m,double h,double k,double t,double f,double w,Status s){valid=v;margin=m;perHour=h;perKm=k;totalKm=t;fuelCost=f;maintenanceCost=w;status=s;}
 }
 public static Result evaluate(double pay,double km,double back,double mins,double price,double consumption,double wear,double hour,double perKm){return evaluate(pay,km,back,mins,price,consumption,wear,hour,perKm,.8);}
 public static Result evaluate(double pay,double km,double back,double mins,double price,double consumption,double wear,double hour,double perKm,double review){
  for(double v:new double[]{pay,km,back,mins,price,consumption,wear,hour,perKm,review})if(!Double.isFinite(v))return invalid();
  if(pay<=0||km<0||back<0||km+back<=0||mins<=0||price<=0||consumption<=0||wear<0||hour<=0||perKm<=0||review<=0||review>1)return invalid();
  double total=km+back,fuel=total/consumption*price,maintenance=total*wear,net=pay-fuel-maintenance,h=net/mins*60,k=net/total;
  for(double v:new double[]{total,fuel,maintenance,net,h,k})if(!Double.isFinite(v))return invalid();
  Status s=h>=hour&&k>=perKm?Status.GOOD:net>0&&h>=hour*review&&k>=perKm*review?Status.CHECK:Status.BAD;
  return new Result(true,net,h,k,total,fuel,maintenance,s);
 }
 private static Result invalid(){return new Result(false,0,0,0,0,0,0,Status.BAD);}
}
