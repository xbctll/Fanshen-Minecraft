package fanshen.mine;

import java.lang.invoke.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;

/** 从本次成品加载完整交付逻辑，只在测试进程内替换三种游戏对象。 */
public final class TradeRoomCheck {
    private static final String DUST="glowstone_dust",PEARL="ender_pearl",ICE="packed_ice",BUCKET="powder_snow_bucket";
    private static int cases;
    private static MethodHandle exchange;

    private static MethodHandle load() throws Exception {
        var types=new SimpleRemapper(Map.of(
            "fanshen/mine/TradeRoom",Type.getInternalName(TradeRoomCheck.class)+"$Flow",
            "net/minecraft/server/level/ServerPlayer",Type.getInternalName(Actor.class),
            "net/minecraft/world/entity/player/Inventory",Type.getInternalName(Bag.class),
            "net/minecraft/world/item/ItemStack",Type.getInternalName(Stack.class)));
        var out=new ClassWriter(0);
        try(var in=TradeRoomCheck.class.getResourceAsStream("TradeRoom.class")){
            new ClassReader(Objects.requireNonNull(in)).accept(new ClassRemapper(out,types),ClassReader.SKIP_DEBUG);
        }
        var lookup=MethodHandles.lookup().defineHiddenClass(out.toByteArray(),true);
        return lookup.findStatic(lookup.lookupClass(),"exchange",
            MethodType.methodType(boolean.class,Actor.class,Stack.class,int.class,Stack.class));
    }

    static final class Stack {
        static final Stack f_41583_=new Stack("air",0);
        final String id;
        final int count;
        CompoundTag tag;
        int capability;
        Stack(String id,int count){this.id=id;this.count=count;}
        Stack named(String name){tag=new CompoundTag();tag.m_128359_("Name",name);return this;}
        boolean m_41619_(){return count<=0||id.equals("air");}
        int m_41613_(){return m_41619_()?0:count;}
        boolean m_41782_(){return tag!=null&&!tag.m_128456_();}
        int m_41741_(){return id.equals(PEARL)?16:id.equals(BUCKET)?1:64;}
        boolean m_41753_(){return m_41741_()>1;}
        static boolean m_150942_(Stack a,Stack b){
            return a.id.equals(b.id)&&Objects.equals(a.tag,b.tag)&&a.capability==b.capability;
        }
        Stack m_255036_(int n){
            var copy=new Stack(id,n);
            if(tag!=null)copy.tag=tag.m_6426_();
            copy.capability=capability;
            return copy;
        }
        public String toString(){return id+" ×"+count+" "+tag+" "+capability;}
    }
    private static final Stack EMPTY=Stack.f_41583_;

    static final class Bag {
        final Stack[] slots=new Stack[41];
        int f_35977_=8,limit=64,blocked=-1,writes,dirty;
        Bag(){Arrays.setAll(slots,i->i<36?new Stack("stone",64):EMPTY);}
        static boolean m_36045_(int i){return i>=0&&i<9;}
        int m_6643_(){return slots.length;}
        int m_6893_(){return limit;}
        Stack m_8020_(int i){return slots[i];}
        boolean m_7013_(int i,Stack gift){return i!=blocked;}
        void m_6836_(int i,Stack stack){
            check(i>=0&&i<36&&i!=blocked,"写入了受限格 "+i);
            check(stack==EMPTY||stack.count>0&&stack.count<=Math.min(stack.m_41741_(),limit),"越量写入 "+stack);
            writes++;slots[i]=stack;
        }
        void m_6596_(){dirty++;}
        void expect(int i,String id,int n){
            check(slots[i].id.equals(id)&&slots[i].count==n,"第 "+i+" 格实际为 "+slots[i]);
        }
    }
    static final class Actor {
        final Bag bag=new Bag();
        Stack held;
        boolean alive=true,spectator;
        boolean m_6084_(){return alive;}
        boolean m_5833_(){return spectator;}
        Bag m_150109_(){return bag;}
        Stack m_21205_(){return held!=null?held:bag.slots[bag.f_35977_];}
    }

    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError("交换用例 "+cases+"："+why);
    }

    // 未列变化格表示预期拒绝，连原栈引用、标签和背包脏标记也必须不变。
    private static void trial(Actor p,Stack pay,int cost,Stack gift,Integer... changed)throws Throwable{
        cases++;
        Bag b=p.bag;
        var refs=b.slots.clone();
        var values=Arrays.stream(refs).map(Stack::toString).toList();
        int writes=b.writes,dirty=b.dirty;
        String before=String.valueOf(gift);
        Set<Integer> touched=Set.of(changed);
        boolean ok=(boolean)exchange.invokeExact(p,pay,cost,gift);
        check(ok==!touched.isEmpty(),"交付结果 "+ok+"，支付 "+pay+" ×"+cost+"，回礼 "+gift);
        check(before.equals(String.valueOf(gift)),"改动传入的回礼");
        check(b.writes-writes==touched.size()&&b.dirty-dirty==(ok?1:0),"写入或标脏次数错误");
        for(int i=0;i<refs.length;i++){
            check(values.get(i).equals(refs[i].toString()),"改动了第 "+i+" 格的原栈");
            check((refs[i]!=b.slots[i])==touched.contains(i),"替换了错误的格子 "+i);
            if(ok)check(b.slots[i]!=gift,"背包引用了外部回礼");
        }
    }

    private static void capacity()throws Throwable{
        // 复现 run1920：只消耗一份荧石粉，没有珍珠空间时必须原样拒绝。
        var p=new Actor();var b=p.bag;
        var dust=b.slots[8]=new Stack(DUST,3);
        b.slots[40]=new Stack(PEARL,15);
        trial(p,dust,1,new Stack(PEARL,1));
        b.slots[35]=new Stack(PEARL,15);
        trial(p,dust,1,new Stack(PEARL,1),8,35);
        b.expect(8,DUST,2);b.expect(35,PEARL,16);
        b.slots[0]=EMPTY;
        trial(p,dust,1,new Stack(PEARL,1)); // 旧手持引用重放，即使已有空格也拒绝。

        for(int slot=0;slot<41;slot++){
            p=new Actor();b=p.bag;
            for(int i=36;i<41;i++)b.slots[i]=new Stack("stone",64);
            b.slots[slot]=EMPTY;
            if(slot<36){
                trial(p,EMPTY,0,new Stack(ICE,3),slot);
                b.expect(slot,ICE,3);
            }else trial(p,EMPTY,0,new Stack(ICE,3));
        }
        p=new Actor();b=p.bag;
        dust=b.slots[8]=new Stack(DUST,64);
        trial(p,dust,64,new Stack(ICE,64),8);
        b.expect(8,ICE,64);

        // 第 35 格从满叠到只剩一颗，分别保留或耗尽主手，覆盖恰好放下和差一颗。
        for(int room=0;room<16;room++)for(int n=1;n<=16;n++)for(int cost=1;cost<=2;cost++){
            p=new Actor();b=p.bag;
            dust=b.slots[8]=new Stack(DUST,2);
            b.slots[35]=new Stack(PEARL,16-room);
            if(cost==1&&n>room){trial(p,dust,cost,new Stack(PEARL,n));continue;}
            trial(p,dust,cost,new Stack(PEARL,n),room==0?new Integer[]{8}:new Integer[]{8,35});
            b.expect(35,PEARL,16-room+Math.min(room,n));
            if(cost==1)b.expect(8,DUST,1);
            else if(n>room)b.expect(8,PEARL,n-room);
            else check(b.slots[8]==EMPTY,"材料已耗尽却未清空手位");
        }
    }

    private static void merging()throws Throwable{
        var p=new Actor();var b=p.bag;
        b.f_35977_=0;
        var dust=b.slots[0]=new Stack(DUST,4);
        b.slots[1]=new Stack(ICE,63);b.slots[35]=new Stack(ICE,62);
        trial(p,dust,2,new Stack(ICE,4));
        b.slots[2]=EMPTY;
        trial(p,dust,2,new Stack(ICE,3),0,1,35);
        b.expect(0,DUST,2);b.expect(1,ICE,64);b.expect(35,ICE,64);
        b.blocked=2;
        trial(p,EMPTY,0,new Stack(BUCKET,1));
        trial(p,b.slots[0],2,new Stack(BUCKET,1),0);
        b.expect(0,BUCKET,1);
        p=new Actor();b=p.bag;
        var ice=b.slots[8]=new Stack(ICE,64);
        trial(p,ice,3,new Stack(ICE,4));
        trial(p,ice,3,new Stack(ICE,2),8);
        b.expect(8,ICE,63);

        p=new Actor();b=p.bag;
        var gift=new Stack(ICE,3).named("心灯");
        b.slots[0]=new Stack(ICE,60).named("自留");
        b.slots[1]=new Stack(ICE,60).named("心灯");b.slots[1].capability=1;
        trial(p,EMPTY,0,gift);
        b.slots[34]=EMPTY;b.slots[35]=new Stack(ICE,63).named("心灯");
        trial(p,EMPTY,0,gift,34,35);
        b.expect(34,ICE,2);b.expect(35,ICE,64);
        gift.tag.m_128359_("Name","外部改名");
        for(int i:new int[]{34,35})check("心灯".equals(b.slots[i].tag.m_128461_("Name")),"回礼标签被外部修改");
    }

    private static void invalid()throws Throwable{
        var p=new Actor();var b=p.bag;
        b.slots[0]=EMPTY;
        var gift=new Stack(ICE,1);
        var pay=b.slots[8]=new Stack(DUST,3);
        check(!(boolean)exchange.invokeExact((Actor)null,pay,1,gift),"空玩家");
        for(int cost:new int[]{-1,0,4,Integer.MAX_VALUE})trial(p,pay,cost,gift);
        for(int n:new int[]{-1,0,17,Integer.MAX_VALUE})trial(p,pay,1,new Stack(PEARL,n));
        trial(p,pay,1,new Stack(BUCKET,2));trial(p,pay,1,new Stack(ICE,65));
        trial(p,null,0,gift);trial(p,new Stack("air",0),0,gift);
        trial(p,EMPTY,1,gift);trial(p,pay,1,null);trial(p,pay,1,EMPTY);
        trial(p,pay,1,pay);trial(p,EMPTY,0,pay);
        trial(p,pay.m_255036_(3),1,gift);
        p.held=pay.m_255036_(3);
        trial(p,pay,1,gift);trial(p,p.held,1,gift);
        p.held=null;
        b.slots[40]=new Stack(DUST,3);
        trial(p,b.slots[40],1,gift);trial(p,EMPTY,0,b.slots[40]);
        b.slots[40]=pay;trial(p,pay,1,gift);b.slots[40]=EMPTY;
        b.f_35977_=9;b.slots[9]=pay;b.slots[8]=EMPTY;
        trial(p,pay,1,gift);
        b.f_35977_=8;b.slots[9]=EMPTY;b.slots[8]=pay;
        p.alive=false;trial(p,pay,1,gift);
        p.alive=true;p.spectator=true;trial(p,EMPTY,0,gift);p.spectator=false;
        pay.named("留给家人");trial(p,pay,1,gift);
        b.slots[8]=new Stack(DUST,65);trial(p,b.slots[8],1,gift);
        b.limit=16;trial(p,EMPTY,0,new Stack(ICE,17));
    }

    public static void main(String[] args)throws Throwable{
        exchange=load();
        capacity();merging();invalid();
        System.out.println("TradeRoomCheck OK "+cases+" 组，含扣料后容量、标签、重复引用、越量和失败不写入");
    }
    private TradeRoomCheck(){}
}
