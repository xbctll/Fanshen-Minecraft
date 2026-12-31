package fanshen.mine;

import java.lang.invoke.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.MethodRemapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.*;
import static fanshen.mine.JourneyData.*;
import static org.objectweb.asm.Opcodes.*;

/** 提前探索只留证据。重读后按当前任务表解锁，不重复发经验或代领路线奖。 */
public final class EarlyProgressCheck {
    private static final String EYE="minecraft:ender_eye",CORE="cataclysm:void_core";
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }

    // 拾取量与背包分开提供，故意让两者不同。模拟库存不合并掉落实体的剩余部分。
    record Stack(String m_41720_,int m_41613_){
        boolean m_41619_(){return m_41613_<=0;}
        boolean m_204117_(String tag){return tag.equals("logs")&&m_41720_.endsWith("_log");}
    }
    static final class Actor {
        final CompoundTag root=new CompoundTag();
        Stack[] slots={};
        boolean spectator;
        boolean m_6084_(){return true;}
        boolean m_5833_(){return spectator;}
        Actor m_150109_(){return this;}
        int m_6643_(){return slots.length;}
        Stack m_8020_(int i){return slots[i];}
        CompoundTag getPersistentData(){return root;}
    }
    record Pickup(Actor getEntity,Stack getStack){}
    interface Registry {String getKey(Object item);}
    static final Registry ITEMS=Object::toString;
    static final String f_13182_="logs";
    static CompoundTag data(Actor p){return p.root.m_128469_("PlayerPersisted");}

    // 沿用铜匣测试的做法。只在内存中替换游戏对象，实际执行本次构建的拾取监听、物品索引和峰值写入。
    private static MethodHandle listener() throws Exception {
        var source=new ClassNode();
        try(var in=JourneyData.class.getResourceAsStream("JourneyData.class")){
            new ClassReader(Objects.requireNonNull(in)).accept(source,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        String name="pickedUp",self=Type.getInternalName(EarlyProgressCheck.class),actor=Type.getInternalName(Actor.class);
        var entry=JourneyData.class.getMethod(name,PlayerEvent.ItemPickupEvent.class);
        check(entry.isAnnotationPresent(SubscribeEvent.class),"缺少入包后事件订阅");
        var m=source.methods.stream().filter(x->x.name.equals(name)&&x.desc.equals(Type.getMethodDescriptor(entry))).findFirst().orElseThrow();
        var map=new HashMap<String,String>();
        for(var key:List.of("server/level/ServerPlayer","world/entity/player/Player","world/entity/player/Inventory","world/entity/Entity","world/entity/LivingEntity"))
            map.put("net/minecraft/"+key,actor);
        for(var key:List.of("world/item/Item","resources/ResourceLocation","tags/TagKey"))
            map.put("net/minecraft/"+key,"java/lang/String");
        map.put("net/minecraft/world/item/ItemStack",Type.getInternalName(Stack.class));
        map.put("net/minecraft/tags/ItemTags",self);
        map.put("net/minecraftforge/registries/ForgeRegistries",self);
        map.put("net/minecraftforge/registries/IForgeRegistry",Type.getInternalName(Registry.class));
        map.put(Type.getInternalName(PlayerEvent.class),Type.getInternalName(Pickup.class));
        map.put(Type.getInternalName(PlayerEvent.ItemPickupEvent.class),Type.getInternalName(Pickup.class));
        var types=new SimpleRemapper(map);
        for(var ins:m.instructions)if(ins instanceof MethodInsnNode call&&call.name.equals("data"))call.owner=self;
        var out=new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        out.visit(V17,ACC_FINAL|ACC_SUPER,self+"$PickupFlow",null,"java/lang/Object",null);
        m.accept(new MethodRemapper(out.visitMethod(ACC_STATIC,name,types.mapMethodDesc(m.desc),null,null),types));
        out.visitEnd();
        var lookup=MethodHandles.privateLookupIn(JourneyData.class,MethodHandles.lookup())
            .defineHiddenClass(out.toByteArray(),true,MethodHandles.Lookup.ClassOption.NESTMATE);
        return lookup.findStatic(lookup.lookupClass(),name,MethodType.methodType(void.class,Pickup.class));
    }

    private static int reward(CompoundTag tag,int n,int live){
        boolean[] done=new boolean[GRAPH.size()];
        for(int i=0;i<done.length;i++)done[i]=tag.m_128471_(CHECKED[i]);
        boolean open=canOpen(n,done,ChapterRoad.scan(tag,i->done[i]));
        int count=remember(tag,n,live,false);
        return settle(tag,n,count,open)?GRAPH.get(n).xp():0;
    }
    private static void eyes(MethodHandle pickup)throws Throwable{
        var p=new Actor();
        var event=new Pickup(p,new Stack(EYE,3));
        pickup.invokeExact(event);
        check(p.root.m_128431_().isEmpty(),"只有掉落物没有入包");
        p.slots=new Stack[]{new Stack(EYE,2),new Stack(EYE,3),new Stack("other:ender_eye",12)};
        p.spectator=true;pickup.invokeExact(event);p.spectator=false;
        pickup.invokeExact(new Pickup(p,new Stack(EYE,0)));
        check(p.root.m_128431_().isEmpty(),"旁观或空拾取被计数");
        pickup.invokeExact(event);pickup.invokeExact(event);
        String main="fanshen.roadmap.max.42",side="fanshen.roadmap.peak.745.i.minecraft:ender_eye";
        check(data(p).m_128451_(main)==5&&data(p).m_128451_(side)==5,"同一批物品重复扔捡或混入同名物品");
        p.slots=new Stack[]{new Stack(EYE,5),new Stack(EYE,7)};
        pickup.invokeExact(new Pickup(p,new Stack(EYE,7)));
        p.slots=new Stack[0]; // 同刻已用完，定时采样还没执行。
        var t=data(p).m_6426_();
        check(t.m_128431_().equals(Set.of(main,side))&&t.m_128451_(main)==12&&t.m_128451_(side)==6,"只记录对应的两个持有目标");
        check(reward(t,42,0)==0&&reward(t,745,0)==0,"未集结就结算");
        record(t,41);
        check(reward(t,745,0)==0&&reward(t,42,0)==60&&reward(t,745,0)==4,"前置补齐后重做或顺序错误");
        var reload=t.m_6426_();
        check(reward(reload,42,0)==0&&reward(reload,745,0)==0&&reload.equals(t),"读档重复发奖");
    }
    private static void crowns(MethodHandle pickup)throws Throwable{
        String[] names={"naga","lich","hydra","ur_ghast","snow_queen"};
        var all=Arrays.stream(names).map(n->new Stack("twilightforest:"+n+"_trophy",1)).toArray(Stack[]::new);
        int n=1115;
        check(Trails.step(n).key().equals("crown")&&GRAPH.get(n).need()==5,"随身奖杯目标发生变化");
        var p=new Actor();
        p.slots=Arrays.copyOfRange(all,1,5);
        pickup.invokeExact(new Pickup(p,p.slots[0]));
        check(data(p).m_128451_(PEAKS[n])==4,"四种不同的奖杯入包后漏记");
        p.slots=new Stack[]{all[0],all[0],new Stack("other:lich_trophy",1),new Stack("twilightforest:alpha_yeti_trophy",1)};
        pickup.invokeExact(new Pickup(p,all[0]));
        check(data(p).m_128451_(PEAKS[n])==4,"分批拾取不能拼出五种奖杯");
        p.slots=all;
        pickup.invokeExact(new Pickup(p,all[0]));
        p.slots=new Stack[0];
        var t=data(p).m_6426_();
        check(t.m_128451_(PEAKS[n])==5&&t.m_128451_(PEAKS[405])==1,"集齐后立刻丢出，组合或单件记录丢失");
        check(reward(t,n,0)==0&&!t.m_128441_(CHECKED[n]),"提前带齐不能跳过奖杯陈列");
        record(t,1113);record(t,23);
        check(reward(t,n,0)>0&&reward(t.m_6426_(),n,0)==0,"陈列后没有结算或重复结算");
        for(int mask=1;mask<32;mask++){
            var actor=new Actor();
            var bag=new ArrayList<Stack>();
            for(int i=0;i<5;i++)if((mask&(1<<i))!=0)bag.add(all[i]);
            bag.add(bag.get(0));
            bag.add(new Stack("other:lich_trophy",1));
            bag.add(new Stack("twilightforest:alpha_yeti_trophy",1));
            actor.slots=bag.toArray(Stack[]::new);
            var e=new Pickup(actor,bag.get(0));
            pickup.invokeExact(e);pickup.invokeExact(e);
            var totals=new HashMap<String,Integer>();
            for(var s:bag)totals.merge(s.m_41720_(),s.m_41613_(),Integer::sum);
            check(Trails.crowns(totals)==Integer.bitCount(mask)&&data(actor).m_128451_(PEAKS[n])==Integer.bitCount(mask),
                "重捡、同名或其他奖杯混入 "+mask);
        }
    }
    private static void fortress(MethodHandle pickup)throws Throwable{
        var p=new Actor();
        p.slots=new Stack[]{new Stack(CORE,1)};
        pickup.invokeExact(new Pickup(p,p.slots[0]));
        var t=data(p);
        // 1041 为末影守卫，使用已归属的击杀统计作为输入，不模拟死亡事件。
        check(Trails.step(1041).kind()=='k'&&Trails.step(1041).key().equals("cataclysm:ender_guardian"),"击杀目标变动");
        check(reward(t,1041,1)==0&&reward(t,1043,0)==0,"旧堡提前发奖");
        var reload=t.m_6426_();
        record(reload,47);
        check(reward(reload,1041,0)==5&&reward(reload,1043,0)==32,"重登丢失提前取得的击杀或虚空核心");
        check(reload.m_128471_("fanshen.roadmap.done.1043")&&!reload.m_128441_("fanshen.trails.paid.162"),"误领虚空铸台补给");
        check(reward(reload,1041,1)==0&&reward(reload,1043,1)==0,"重访重复结算");
    }
    private static void index(){
        var expected=new HashSet<String>();
        var tag=new CompoundTag();
        for(int i=0;i<GRAPH.size();i++){
            String key=GRAPH.get(i).metric();
            if(key.startsWith("#"))key="minecraft:"+key.substring(1);
            else if(i>=Trails.BASE&&Trails.step(i).kind()=='i')key=Trails.step(i).key();
            else if(!key.equals("logs"))continue;
            held(tag,key,100000);
            check(tag.m_128451_(PEAKS[i])==GRAPH.get(i).need(),"漏记或超过目标上限 "+i);
            expected.add(PEAKS[i]);
        }
        check(expected.size()==245&&tag.m_128431_().equals(expected),"普通持有目标范围变化或误记了其他动作");
    }
    public static void main(String[] args)throws Throwable{
        index();
        var pickup=listener();
        eyes(pickup);fortress(pickup);crowns(pickup);
        var p=new Actor();
        p.slots=new Stack[]{new Stack("minecraft:oak_log",2),new Stack("minecraft:birch_log",2)};
        pickup.invokeExact(new Pickup(p,p.slots[0]));
        check(data(p).m_128451_("fanshen.roadmap.max.0")==4&&!data(p).m_128441_("fanshen.roadmap.done.0"),"混合原木计数或提前结算");
        var old=new CompoundTag();
        old.m_128405_(P+"max.745",5);old.m_128405_(P+"max.452",6);
        held(old,EYE,1);
        check(old.m_128451_(PEAKS[745])==5&&remember(old,452,0,true)==0&&old.m_128451_(P+"max.452")==6,"兼容峰值被覆盖或旧动作串入");
        System.out.println("EarlyProgressCheck OK "+checks+" 项，提前探索、瞬时入包、重读与结算");
    }
    private EarlyProgressCheck(){}
}
