package local.dnd;
public class FlowTest {
 static int count;
 static void check(int source,int prev,int state,int desired,long dt,int expected){
  if(Flow.decide(source,prev,state,desired,dt)!=expected)throw new AssertionError("case "+count);
  count++;
 }
 public static void main(String[] args){
  for(int z=0;z<2;z++){
   check(2,1,z,z,8,1);check(2,2,z,z,10,2);check(3,1,z,z,1800,1);
   check(3,2,z,z,1300,2);check(2,1,z,1-z,240,0);check(2,1,z,1-z,5,z==0?1:0);check(1,1,z,1-z,5,0);check(2,2,z,1-z,4,0);
   check(2,2,z,z,560,0);check(1,2,z,z,12,0);check(3,4,z,z,2,0);check(2,1,z,z,-30,0);
  }
  System.out.println(count+" passed");
 }
}
