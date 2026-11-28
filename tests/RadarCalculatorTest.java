import com.motoganancias.flotante.RadarCalculator;
import com.motoganancias.flotante.RadarCalculator.Status;
import java.nio.file.*;
public final class RadarCalculatorTest {
 static int checks;
 static void ok(boolean b,String name){checks++;if(!b)throw new AssertionError(name);}
 static void eq(double e,double a,String name){ok(Double.isFinite(a)&&Math.abs(e-a)<1e-8,name+": "+a);}
 static RadarCalculator.Result eval(double pay,double km,double back,double min){return RadarCalculator.evaluate(pay,km,back,min,6.3,40,.15,25,1.3);}
 public static void main(String[] args)throws Exception{
  var r=eval(16,4,1,20);
  ok(r.valid,"valid order");eq(5,r.totalKm,"all distance");eq(.7875,r.fuelCost,"fuel");eq(.75,r.maintenanceCost,"maintenance");
  eq(14.4625,r.margin,"net");eq(43.3875,r.perHour,"hour");eq(2.8925,r.perKm,"km");ok(r.status==Status.GOOD,"green");
  r=eval(10.5,5,0,25);ok(r.status==Status.CHECK,"yellow exact status");
  r=eval(6,9,5,60);eq(1.695,r.margin,"bad net");ok(r.status==Status.BAD,"red");
  r=eval(1,10,10,60);ok(r.margin<0&&r.status==Status.BAD,"loss is red");
  ok(!eval(0,4,0,20).valid,"zero pay");ok(!eval(-1,4,0,20).valid,"negative pay");
  ok(!eval(12,0,0,20).valid,"zero distance");ok(!eval(12,-1,2,20).valid,"negative distance");
  ok(!eval(12,2,-1,20).valid,"negative return");ok(!eval(12,2,0,0).valid,"zero time");
  ok(!eval(12,2,0,-5).valid,"negative time");ok(!eval(Double.NaN,2,0,20).valid,"NaN");
  ok(!eval(12,Double.POSITIVE_INFINITY,0,20).valid,"infinity");
  double[] base={12,4,1,20,6.3,40,.15,25,1.3,.8};
  for(int i=0;i<base.length;i++){
   double[] a=base.clone();a[i]=Double.NaN;
   ok(!RadarCalculator.evaluate(a[0],a[1],a[2],a[3],a[4],a[5],a[6],a[7],a[8],a[9]).valid,"NaN input "+i);
  }
  ok(!RadarCalculator.evaluate(12,4,1,20,0,40,.15,25,1.3).valid,"zero fuel price");
  ok(!RadarCalculator.evaluate(12,4,1,20,6.3,0,.15,25,1.3).valid,"zero consumption");
  ok(!RadarCalculator.evaluate(12,4,1,20,6.3,40,-.1,25,1.3).valid,"negative maintenance");
  ok(!RadarCalculator.evaluate(12,4,1,20,6.3,40,.1,0,1.3).valid,"zero hour target");
  ok(!RadarCalculator.evaluate(12,4,1,20,6.3,40,.1,25,0).valid,"zero km target");
  ok(!RadarCalculator.evaluate(12,4,1,20,6.3,40,.1,25,1,0).valid,"zero ratio");
  ok(!RadarCalculator.evaluate(12,4,1,20,6.3,40,.1,25,1,1.1).valid,"ratio above one");
  r=RadarCalculator.evaluate(10.25,1,0,30,1,4,0,20,10,.8);ok(r.status==Status.GOOD,"green equality");
  r=RadarCalculator.evaluate(8.25,1,0,30,1,4,0,20,10,.8);ok(r.status==Status.CHECK,"yellow equality");
  r=RadarCalculator.evaluate(8.24,1,0,30,1,4,0,20,10,.8);ok(r.status==Status.BAD,"below yellow");
  r=RadarCalculator.evaluate(10.5,5,0,25,6.3,40,.15,25,1.3,.9);ok(r.status==Status.BAD,"custom yellow ratio");
  ok(eval(16,4,5,20).margin<eval(16,4,0,20).margin,"return lowers net");
  ok(eval(16,4,0,40).perHour<eval(16,4,0,20).perHour,"wait lowers hourly rate");
  ok(!eval(12,Double.MAX_VALUE,Double.MAX_VALUE,20).valid,"distance overflow");
  ok(!RadarCalculator.evaluate(12,4,0,20,6.3,Double.MIN_VALUE,.15,25,1.3).valid,"cost overflow");
  ok(!eval(12,4,0,Double.MIN_VALUE).valid,"hour overflow");
  System.out.println("PASS: "+checks+" assertions; calculations, verdicts, boundaries, invalid inputs, overflow.");
  if(args.length>0){Files.createDirectories(Path.of(args[0]));Files.writeString(Path.of(args[0],"math.json"),"{\"status\":\"passed\",\"assertions\":"+checks+"}\n");}
 }
}
