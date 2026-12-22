import com.gen5w.launcher.ipc.HybridEconomy;
import java.util.*;
public class FuelTest {
 static int n;
 static void eq(Object a,Object b){n++;if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
    Map<String,Integer> f=new HashMap<>();Map<Integer,Integer> b=new HashMap<>();Map<String,String> out=new HashMap<>();
    new HybridEconomy(f).sample(b::get,out,5);eq(out.get(HybridEconomy.AVG),"--");eq(out.get(HybridEconomy.NOW),"--");
    f.put("AVG_FCU",1); f.put("AVG_FCI",2); f.put("AVG_FCL_DIGIT",46); f.put("AVG_FCL_DRIVE_INFO",22); f.put("AVG_FCI_DIGIT",47);
    b.put(1,2);b.put(2,327);b.put(46,0);b.put(22,41);b.put(47,1);
    new HybridEconomy(f).sample(b::get,out,5);
    eq(out.get(HybridEconomy.AVG),"32.7 MPG");eq(out.get(HybridEconomy.NOW),"41 MPG");eq(out.get(HybridEconomy.TITLE),"Drive Avg");
    f.put("INSTANT_FCI",111);b.put(111,462);
    new HybridEconomy(f).sample(b::get,out,6);eq(out.get(HybridEconomy.TITLE),"Drive Avg");
    f.put("INSTANT_FCI_DIGIT",112);f.put("INSTANT_FCU",113);b.put(112,0);b.put(113,2);
    HybridEconomy e=new HybridEconomy(f);e.sample(b::get,out,9);eq(out.get(HybridEconomy.TITLE),"Instant");eq(out.get(HybridEconomy.NOW),"46.2 MPG");
    HybridEconomy.expire(out,3510);eq(out.get(HybridEconomy.NOW),null);eq(out.get(HybridEconomy.AVG),null);
    e.sample(i->{throw new IllegalArgumentException();},out,10);eq(out.get(HybridEconomy.NOW),"--");eq(out.get(HybridEconomy.AVG),"--");
    for(Integer v:new Integer[]{null,-1,1000,1023,65535})eq(HybridEconomy.format(v,0,2),"--");
    for(Integer v:new Integer[]{null,0,1,255})eq(HybridEconomy.format(327,0,v),"--");
    eq(HybridEconomy.format(42,255,2),"--");eq(HybridEconomy.format(42,0,3),"4.2 MPG");
    System.out.println("HEV host tests OK: "+n);
 }
}
