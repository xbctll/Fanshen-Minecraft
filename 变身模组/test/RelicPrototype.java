package fanshen;
import java.util.*;
public class RelicPrototype {
    static int count;
    static void check(boolean ok){if(!ok)throw new AssertionError(count);count++;}
    public static void main(String[] args) throws Exception{
        for(String c:new String[]{"GearScreen","Loadout"}) check(Class.forName("fanshen."+c,false,RelicPrototype.class.getClassLoader()).getDeclaredMethods().length>0);
        Anatomy a=new Anatomy();
        check(Arrays.stream(Anatomy.LIMIT).sum()==50);
        check(Anatomy.BODY.length==20);
        check(!a.equip(-1,1)&&!a.equip(80,1)&&!a.equip(0,1));
        a.kills=31;
        Set<String> names=new HashSet<>();
        for(int i=0;i<50;i++){
            for(int v=1;v<=16;v++)names.add(Anatomy.name(i,v));
            int v=1;
            while(v<=16 && !a.equip(i,v))v++;
            check(v<=16);
        }
        check(names.size()==128);
        check(!a.equip(1,1));
        a.stock[1]=30;
        for(int i=50;i<80;i++)check(a.equip(i,1));
        check(a.owned(1)==0);
        check(!a.equip(70,2));
        check(a.equip(70,0)&&a.owned(1)==1);
        check(a.equip(70,1));
        check(Arrays.equals(a.slots,Anatomy.read(a.encode()).slots));
        check(a.totals(true)[0]>a.totals(false)[0]);
        for(int i=70;i<75;i++)check(Anatomy.stat(i,1)==i-70);
        Anatomy b=new Anatomy();b.kills=31;
        check(b.equip(38,1)&&b.equip(0,13)&&b.equip(10,13));
        check(b.totals(true)[5]==.03);
        check(b.equip(11,14)&&b.totals(true)[5]==.06);
        check(b.equip(38,0)&&b.totals(true)[5]==0);
        check(Anatomy.curseBonus(100)==.60);
        check(Anatomy.read("junk").kills==0);
        System.out.println("Equipment checks: "+count);
    }
}
