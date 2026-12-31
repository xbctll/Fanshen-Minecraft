package fanshen.chain;
import static fanshen.chain.Chain.*;
public class Checks {
    static int count;
    static void test(boolean pass){if(!pass) throw new AssertionError(count);count++;}
    public static void main(String[] args)throws Exception{
        for(String name:new String[]{"Hunt","Hunt$Seal"})
            test(Class.forName("fanshen.chain."+name,false,Checks.class.getClassLoader()).getDeclaredConstructors().length>0);
        for(int gap=1;gap<=121;gap++){
            Chain shield=new Chain(),mark=new Chain(),revenge=new Chain(),pair=new Chain();
            test(!shield.fire(0,0,BLOCK,1));test(shield.fire(0,gap,HIT,1)==(gap<=60));
            test(!mark.fire(1,0,HIT,1));test(!mark.fire(1,0,HIT,1));
            test(!mark.fire(1,gap,HIT,1));test(mark.fire(1,2L*gap,HIT,1)==(gap<=40));
            test(!revenge.fire(2,0,HURT,1));test(revenge.fire(2,gap,KILL,2)==(gap<=100));
            test(!pair.fire(3,0,KILL,1));test(!pair.fire(3,0,KILL,2));
            test(pair.fire(3,gap,KILL,2)==(gap<=100));
        }
        Chain c=new Chain();
        test(!c.fire(1,1,HIT,1));test(!c.fire(1,2,HIT,1));test(!c.fire(1,3,HIT,2));
        test(!c.fire(1,4,HIT,2));test(!c.fire(1,4,REMOVE,0));test(!c.fire(1,5,HIT,2));
        test(!c.fire(1,6,HIT,2));test(c.fire(1,7,HIT,2));test(!c.fire(1,8,REMOVE,0));
        test(!c.fire(1,126,HIT,2));test(!c.fire(1,127,HIT,2));test(!c.fire(1,128,HIT,2));test(c.fire(1,129,HIT,2));
        System.out.println("Chain checks OK: "+count);
    }
}
