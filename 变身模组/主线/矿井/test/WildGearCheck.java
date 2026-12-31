package fanshen.mine;

import java.util.HashSet;
import static fanshen.mine.WildRule.*;

public final class WildGearCheck {
    static int tests;
    static void check(boolean ok){
        tests++;
        if(!ok)throw new AssertionError("兽猎断言失败 "+tests);
    }
    public static void main(String[] args) {
        var unique=new HashSet<String>();
        String[] bases={"trident","diamond_hoe","diamond_pickaxe","shield","diamond_chestplate","iron_boots"};
        int[] cds={60,100,80,100,160,120};
        check(ORDER.length==bases.length);
        check(at(-1)==null && at(6)==null && at(Integer.MIN_VALUE)==null);
        for(int i=0;i<ORDER.length;i++){
            WildRule rule=at(i);
            check(unique.add(rule.name));
            check(rule.base.equals("minecraft:"+bases[i]));
            check(rule.cooldown==cds[i]);
            check(rule.description.length==3);
            for(String line:rule.description)check(!line.isBlank()&&line.codePointCount(0,line.length())<=24);
            for(int j=-1;j<=7;j++)check(read(j,rule.base)==(j==i+1?rule:null));
            check(read(i+1,"minecraft:air")==null);
            check(read(i+1,null)==null);
            long t=2_147_483_640L;
            long next=t+cds[i];
            for(int dt=0;dt<cds[i];dt++) check(!ready(t+dt,next));
            check(ready(next,next));
        }
        check(!range(Math.nextDown(4.0)) && range(4.0) && range(3.3*3.3) && !range(11));
        check(!range(Double.NaN) && !range(Double.POSITIVE_INFINITY));
        for(int flags=0;flags<32;flags++){
            boolean grounded=(flags&1)!=0, water=(flags&2)!=0, mounted=(flags&4)!=0, flying=(flags&8)!=0, climbing=(flags&16)!=0;
            check(falling(-.12F,grounded,water,mounted,flying,climbing)==(flags==0));
            check(!falling(-.05F,grounded,water,mounted,flying,climbing));
            check(!falling(.2F,grounded,water,mounted,flying,climbing));
        }
        check(absorb(2.99F)==2.99F && absorb(3F)==1F && absorb(20F)==18F);
        System.out.println("WildGearCheck OK "+tests);
    }
}
