package fanshen.mine;

import java.util.HashSet;
import java.util.UUID;
import static fanshen.mine.Resonance.*;

public final class RelicsCheck {
    private static int count;
    private static void check(boolean ok,String label){
        if(!ok)throw new AssertionError(label);
        ++count;
    }
    public static void main(String[] args){
        identity();
        combinations();
        cooldowns();
        combat();
        System.out.println("RelicsCheck OK: "+count+" checks, all 256 loadouts");
    }

    private static void identity(){
        String[] ids={"fanshen_worn:bell","fanshen_worn:reed","fanshen_worn:salt","fanshen_worn:wick",
            "fanshen_chain:shield","fanshen_chain:mark","fanshen_chain:pendulum","fanshen_chain:twins"};
        int worn=0;
        for(int i=0;i<ids.length;i++){
            int flag=bit(ids[i]);
            check(flag==(1<<i),"战利品位序 "+ids[i]);
            worn|=flag;
            check((worn|flag)==worn,"重复护符不叠加");
        }
        check(worn==255,"八件齐全");
        for(String id:new String[]{"","minecraft:bell","fanshen_chain:bell","fanshen_worn:shield","other:wick",
            "enigmaticlegacy:cursed_ring","enigmaticlegacy:cursed_scroll","minecraft:air"})
            check(bit(id)==0,"排除其他物品 "+id);
        var names=new HashSet<String>();
        for(Resonance r:ORDER)check(names.add(r.key),"冷却独立");
    }

    private static void combinations(){
        int[][] pair={{1,16},{2,32},{4,64},{8,128}};
        for(int worn=0;worn<256;worn++){
            int used=0;
            for(int i=0;i<4;i++){
                Resonance r=ORDER[i];
                boolean both=(worn&pair[i][0])!=0 && (worn&pair[i][1])!=0;
                boolean on=both && used<2;
                check(r.paired(worn)==both,"配对 "+worn+" "+r);
                check(r.active(worn)==on,"激活 "+worn+" "+r);
                String status=r.line(worn,0);
                check(status.startsWith(!both?"未齐":on?"可用":"候补"),"面板状态");
                check(status.length()<=26 && r.line(worn,400).length()<=26,"面板长度");
                if(on)used++;
            }
            check(used<=2,"最多两组");
        }
        check(GUARD.active(255)&&RUSH.active(255)&&!SALVE.active(255)&&!LANTERN.active(255),"四套按序");
        check(!GUARD.active(254)&&RUSH.active(254)&&SALVE.active(254)&&!LANTERN.active(254),"卸下一件时递补");
        check(LANTERN.active(0x88)&&!LANTERN.active(0x80),"单独启用第四组");
    }

    private static void cooldowns(){
        int[] base={160,160,400,200};
        long now=6_000_000_000L;
        for(Resonance r:ORDER){
            for(int shelf=0;shelf<256;shelf++)
                check(r.duration(shelf)==base[r.ordinal()]-(shelf==255?40:0),"收集奖励 "+r+" "+shelf);
            long end=now+r.duration(0);
            check(r.remaining(now,0)==0,"首次触发");
            check(r.remaining(now,end)==base[r.ordinal()],"同刻不可重复触发");
            check(r.remaining(end-1,end)==1,"最后一刻");
            check(r.remaining(end,end)==0,"期限到达");
            check(r.remaining(end+1,end)==0,"过期");
            int pair=bit(r.left)|bit(r.right);
            check(r.line(pair,21).startsWith("2秒"),"剩余秒数向上取整");
            check(r.line(pair,1).startsWith("1秒"),"不足一秒仍在冷却");
        }
    }

    private static void combat(){
        check(wounded(20,20,10),"伤后恰好半血");
        check(wounded(7,20,1),"半血下受到攻击");
        check(wounded(17,30,3),"使用实际生命上限");
        check(!wounded(20,20,9.9f),"伤后仍高于半血");
        check(!wounded(8,20,8),"致命伤不可触发");
        check(!wounded(8,20,30),"溢出伤害");
        check(!wounded(8,20,0)&&!wounded(8,20,-1),"零伤害或负数");
        UUID a=new UUID(1,9),b=new UUID(1,10);
        Hit first=new Hit(a,100);
        check(!first.matches(a,99),"时间倒退");
        check(!first.matches(a,100),"同一游戏刻");
        check(!first.matches(b,101),"换目标");
        check(first.matches(new UUID(1,9),101),"同一目标");
        check(first.matches(a,140),"窗口边界");
        check(!first.matches(a,141),"超过两秒");
    }
}
