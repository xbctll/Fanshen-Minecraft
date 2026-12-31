package fanshen.mine;

import net.minecraft.nbt.CompoundTag;

public final class RedriftCheck {
    static void check(boolean ok,String msg){
        if(!ok)throw new AssertionError(msg);
    }
    public static void main(String[] args){
        var t=new CompoundTag();
        var rack=new CompoundTag();
        var stock=new CompoundTag();
        stock.m_128405_("minecraft:magma_cube/SKIN",1);
        rack.m_128365_("stock",stock);
        t.m_128365_("fanshen.harvest.v1",rack);
        t.m_128405_(Realms.key(1,"ka"),4);
        check(Realms.temper(t,1,0,false)==0,"外皮不可代替内核");
        stock.m_128405_("minecraft:magma_cube/CORE",1);
        check(Realms.temper(t,0,0,false)==0,"其他界域不可领取");
        check(Realms.temper(t,1,5,false)==0,"未追击不能结算王座");
        check(Realms.temper(t,1,0,false)==1,"旧胜场可补领");
        check(Realms.temper(t,1,0,true)==0,"不能重复领");
        check(Realms.won(t,1)==1,"熔砂奖励不改胜场");
        int sum=1;
        for(int i=1;i<5;i++)sum+=Realms.temper(t,1,i,false);
        check(sum==5&&Realms.temper(t,1,5,true)==3,"五处加王座共八枚");
        check(Realms.temper(t,1,5,true)==0&&Realms.hasCore(t),"重打不重复发奖，内核保留");
        for(int i=0;i<=5;i++)check(Realms.progress(i).equals(i<3?i+"/3":"已开"),"王座门槛");
        check(Realms.Battle.field(1,4,0,0,true),"向东四格会撞第二柱");
        for(int z:new int[]{-4,4})for(boolean second:new boolean[]{true,false})
            check(!Realms.Battle.field(1,0,z,0,second),"按提示移动四格应能离开砂柱");
        System.out.println("RedriftCheck OK");
    }
}
