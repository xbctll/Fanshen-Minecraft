package fanshen.mine;

import java.util.List;
import java.util.UUID;
import fanshen.mine.DeathKeeps.Experience;
import fanshen.mine.DeathKeeps.Vessel;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import top.theillusivec4.curios.api.event.DropRulesEvent;
import top.theillusivec4.curios.api.type.capability.ICurio.DropRule;

/** 仅验证规则、事件接线和容器标签处理，不创建玩家或启动游戏。 */
public final class DeathKeepsCheck {
    private static void check(boolean result,String message){
        if(!result)throw new AssertionError(message);
    }
    private static void priority(String name,Class<?> type,EventPriority expected)throws Exception{
        var annotation=DeathKeeps.class.getMethod(name,type).getAnnotation(SubscribeEvent.class);
        check(annotation!=null&&annotation.priority()==expected,name);
    }
    private static final UUID OWNER=new UUID(47,1),ID=new UUID(47,2),OTHER=new UUID(47,3);
    private static final Experience BEFORE=new Experience(3,31,.3076921f),AFTER=new Experience(3,30,.23076923f);

    // 物品和灵魂由七咒自行取回。这里只模拟离场回调发生时可见的容器标签。
    private static void empty(CompoundTag tag){
        int count=tag.m_128451_("storedStacks");
        for(int i=0;i<count;i++)tag.m_128473_("storedStack"+i);
        tag.m_128379_("isStored",false);
        tag.m_128405_("storedStacks",0);
        tag.m_128405_("storedXP",0);
    }
    private static void pickup(CompoundTag data,CompoundTag saved,Experience prior,Experience result,int span){
        var tag=saved.m_6426_();
        var watch=Vessel.load(data.m_6426_(),ID,OWNER,tag);
        check(watch!=null&&watch.begin(OWNER,80,prior,span),"重载后漏记 "+prior);
        empty(tag);
        var delivered=tag.m_6426_();
        var restore=watch.finish(OWNER,ID,80,tag,result,span);
        check(prior.equals(restore),"未原样保留拾回前经验 "+prior);
        check(delivered.equals(tag),"校正经验时动了容器或灵魂");
        // 原版在后面才给经验球。迟到或重复的离场不得再返回旧快照。
        var orb=new Experience(restore.level(),restore.total()+1,restore.progress()+1f/span);
        check(watch.finish(OWNER,ID,80,tag,orb,span)==null,"覆盖了同刻的经验球");
        check(watch.finish(OWNER,ID,80,tag,result,span)==null,"重复校正");
    }
    private static void rejected(CompoundTag data,CompoundTag saved){
        check(Vessel.load(new CompoundTag(),ID,OWNER,saved)==null,"旧容器误认");
        check(Vessel.load(data,OTHER,OWNER,saved)==null,"复制标记到另一实体");
        check(Vessel.load(data,ID,OTHER,saved)==null,"容器归属改变");
        var positive=saved.m_6426_();
        positive.m_128405_("storedXP",1);
        check(Vessel.load(data,ID,OWNER,positive)==null,"正经验容器被接管");
        var bad=saved.m_6426_();
        bad.m_128473_("storedXP");
        check(Vessel.load(data,ID,OWNER,bad)==null,"缺少经验字段");
        bad.m_128359_("storedXP","0");
        check(Vessel.load(data,ID,OWNER,bad)==null,"经验字段类型错误");

        var t=saved.m_6426_();
        var watch=Vessel.load(data,ID,OWNER,t);
        check(!watch.begin(OTHER,1,BEFORE,13),"旁人拾取");
        check(!watch.begin(OWNER,1,BEFORE,14),"其他模组的经验曲线");
        check(!watch.begin(OWNER,1,new Experience(3,31,Float.NaN),13),"无效进度");
        t.m_128405_("storedXP",2);
        check(!watch.begin(OWNER,1,BEFORE,13),"入世后改成正经验");
        t.m_128405_("storedXP",0);
        check(watch.begin(OWNER,1,BEFORE,13),"开始拾回");
        check(watch.finish(OWNER,ID,1,t,AFTER,13)==null,"未取空便离场");
        check(watch.begin(OWNER,2,BEFORE,13),"重新接近");
        watch.cancel();
        empty(t);
        check(watch.finish(OWNER,ID,2,t,AFTER,13)==null,"真实经验事件或断线后沿用旧快照");

        for(String reason:List.of("跨刻","旁人","异物","换标签","余物","缺字段","等级","总数","进度","正经验","经验球","曲线")){
            var tag=saved.m_6426_();
            var v=Vessel.load(data,ID,OWNER,tag);
            check(v.begin(OWNER,3,BEFORE,13),"反例起点 "+reason);
            empty(tag);
            if(reason.equals("余物"))tag.m_128365_("storedStack1",new CompoundTag());
            if(reason.equals("缺字段"))tag.m_128473_("isStored");
            var result=switch(reason){
                case "等级"->new Experience(4,30,AFTER.progress());
                case "总数"->new Experience(3,29,AFTER.progress());
                case "进度"->new Experience(3,30,Math.nextUp(AFTER.progress()));
                case "正经验"->new Experience(3,31,4f/13);
                case "经验球"->new Experience(3,32,5f/13);
                default->AFTER;
            };
            check(v.finish(reason.equals("旁人")?OTHER:OWNER,reason.equals("异物")?OTHER:ID,
                reason.equals("跨刻")?4:3,reason.equals("换标签")?tag.m_6426_():tag,
                result,reason.equals("曲线")?14:13)==null,"错误校正 "+reason);
        }
    }
    private static void afterAnvil(CompoundTag saved,List<CompoundTag> drops){
        // 先得 7 点再得 1 点，铁砧扣掉整级后留下 0 级、累计 8 点和原来 1/9 的进度。
        var anvil=new Experience(0,8,1f/9);
        var drained=new Experience(0,0,0);
        check(!anvil.empty()&&anvil.crystalPoints()==0&&anvil.rewrittenAs(drained),"铁砧后的零点重算");
        var t=new DeathKeeps.Transfer(null,anvil);
        var tag=saved.m_6426_();
        check(!t.candidate(ID,false)&&t.separate(ID,drained,tag,1,drops.iterator())==null,"未核对本次构造");
        t.constructed(ID);
        check(t.candidate(ID,false)&&!t.candidate(ID,true)&&!t.candidate(OTHER,false),"取消入世或同主旧容器");
        check(t.separate(OTHER,drained,tag,1,drops.iterator())==null,"同主旧容器误认");
        for(var pending:List.of(new Experience(1,0,0),new Experience(0,8,0),new Experience(0,0,1f/9))){
            check(t.separate(ID,pending,tag,1,drops.iterator())==null,"经验未清空就恢复 "+pending);
        }
        var original=t.separate(ID,drained,tag,1,drops.iterator());
        check(anvil.equals(original)&&tag.equals(saved),"必须保留铁砧后全部字段，不得把累计 8 点再发一遍");
        check(t.separate(ID,drained,tag,1,drops.iterator())==null,"重复分离");
        var data=new CompoundTag();
        Vessel.mark(data,ID,OWNER);
        pickup(data,tag,anvil,drained,7);
        // 原版从恢复后的进度一次增加 31 点，经过前三次升级。累计值是 39，七咒只会算出 31。
        float bar=original.progress()+31f/7;
        for(int width=7;width<=11;width+=2)bar=(bar-1)*width/(width+2);
        var gained=new Experience(3,original.total()+31,bar);
        check(gained.total()==39&&gained.crystalPoints()==31,"铁砧后升级样例失效");
        pickup(data,tag,gained,new Experience(3,31,4f/13),13);
        pickup(data,tag,BEFORE,AFTER,13);

        for(var edge:List.of(new Experience(0,7,0),new Experience(0,0,Math.nextDown(1f/7)))){
            var zero=new DeathKeeps.Transfer(null,edge);
            zero.constructed(ID);
            check(edge.equals(zero.separate(ID,drained,tag,1,drops.iterator())),"不足一点的原始字段丢失 "+edge);
        }
        for(var edge:List.of(new Experience(0,0,1f/7),new Experience(1,0,0))){
            var positive=new DeathKeeps.Transfer(null,edge);
            positive.constructed(ID);
            check(positive.separate(ID,drained,tag,1,drops.iterator())==null,"累计为零不能替代实际经验");
            var stored=tag.m_6426_();
            stored.m_128405_("storedXP",edge.level()==0?1:7);
            check(edge.equals(positive.separate(ID,drained,stored,1,drops.iterator()))&&stored.equals(tag),
                "正经验分离错误 "+edge);
        }
    }
    private static void zeroAtDeath(){
        var zero=new Experience(0,0,0);
        var transfer=new DeathKeeps.Transfer(null,zero);
        var lasso=new CompoundTag();
        lasso.m_128359_("id","alexsmobs:vine_lasso");
        lasso.m_128405_("Count",1);
        var items=List.of(lasso);
        var tag=new CompoundTag();
        tag.m_128379_("isStored",true);
        tag.m_128405_("storedStacks",1);
        tag.m_128365_("storedStack0",lasso.m_6426_());
        tag.m_128405_("storedXP",0);
        var original=tag.m_6426_();
        afterAnvil(tag,items);

        // 同主人、同一根套索也不能认领旁边的旧容器，失败后仍能认出本次的新容器。
        transfer.constructed(ID);
        check(!transfer.accept(OTHER,tag.m_6426_(),1,items.iterator()),"同主旧物被标记");
        check(!DeathKeeps.release(tag,1,items.iterator()),"零经验不应再次返还");
        check(transfer.accept(ID,tag,1,items.iterator()),"零经验死亡漏记新容器");
        check(!transfer.accept(ID,tag,1,items.iterator()),"同一实体被重复认领");
        check(tag.equals(original),"零经验死亡改写了容器");
        var data=new CompoundTag();
        Vessel.mark(data,ID,OWNER);
        pickup(data,tag,BEFORE,AFTER,13); // 死亡后重登，另得 31 点再取回套索。
        var watch=Vessel.load(data,ID,OWNER,tag);
        check(watch.begin(OWNER,90,BEFORE,13),"拾回前未记录新经验");
        watch.cancel(); // 同刻真实经验事件使本次记录失效。
        empty(tag);
        check(watch.finish(OWNER,ID,90,tag,AFTER,13)==null,"覆盖了同刻经验变更");

        transfer.constructed(ID);
        check(!transfer.accept(ID,original,1,List.of(new CompoundTag()).iterator()),"不同掉落物被认领");
        transfer.constructed(ID);
        check(!transfer.accept(ID,original,0,List.<CompoundTag>of().iterator()),"空掉落被认领");
        var positive=new DeathKeeps.Transfer(null,BEFORE);
        check(!positive.accept(ID,original,1,items.iterator()),"非零死亡误用零经验通道");
        transfer.constructed(ID);
        original.m_128405_("storedXP",31);
        check(!transfer.accept(ID,original,1,items.iterator())&&original.m_128451_("storedXP")==31,"零经验死亡误扣正经验");
        check(positive.accept(ID,original,1,items.iterator())&&original.m_128451_("storedXP")==0,"原有正经验分离失效");
    }
    private static void retrieval(CompoundTag saved){
        var data=new CompoundTag();
        Vessel.mark(data,ID,OWNER);
        var original=saved.m_6426_();
        // run1861、1863、1866 的三个现场值。第二组只改变进度的低位。
        pickup(data,saved,BEFORE,AFTER,13);
        pickup(data,saved,new Experience(2,19,.27272722f),new Experience(2,19,.27272728f),11);
        pickup(data,saved,new Experience(12,241,.8064513f),new Experience(12,240,.7741935f),31);
        // 同一容器标记，死亡后玩家已经升级。逐点累积的误差超过千分之一点。
        float p=0;
        for(int i=0;i<323;i++)p+=1f/382;
        check(323-p*382>.001f&&(int)(8670+p*382)==8992,"六十级反例失效");
        pickup(data,saved,new Experience(60,8993,p),new Experience(60,8992,322f/382),382);
        // 第二次进入拾取范围时玩家已有新经验，前一刻的记录不得用来恢复。
        var tag=saved.m_6426_();
        var watch=Vessel.load(data,ID,OWNER,tag);
        check(watch.begin(OWNER,70,BEFORE,13),"第一次接近");
        watch.cancel();
        var gained=new Experience(60,8993,p);
        check(watch.begin(OWNER,71,gained,382),"升级后重采样");
        empty(tag);
        check(gained.equals(watch.finish(OWNER,ID,71,tag,new Experience(60,8992,322f/382),382)),"升级后回滚到死亡经验");
        rejected(data,saved);
        check(saved.equals(original),"验收过程中改写了旧容器");
    }
    public static void main(String[] args)throws Exception{
        priority("keepCurios",DropRulesEvent.class,EventPriority.LOWEST);
        priority("beforeVessel",LivingDropsEvent.class,EventPriority.LOW);
        priority("constructing",EntityEvent.EntityConstructing.class,EventPriority.NORMAL);
        priority("vessel",EntityJoinLevelEvent.class,EventPriority.LOWEST);
        priority("pickupTick",TickEvent.PlayerTickEvent.class,EventPriority.LOWEST);
        priority("xpChanged",PlayerXpEvent.class,EventPriority.HIGHEST);
        priority("retrieved",EntityLeaveLevelEvent.class,EventPriority.HIGHEST);
        priority("logout",PlayerEvent.PlayerLoggedOutEvent.class,EventPriority.NORMAL);
        priority("tick",TickEvent.ServerTickEvent.class,EventPriority.NORMAL);
        priority("stop",ServerStoppedEvent.class,EventPriority.NORMAL);
        for(var rule:DropRule.values()){
            var event=new DropRulesEvent(null,null,null,0,false);
            event.addOverride(stack->true,rule);
            DeathKeeps.keepCurios(event);
            check(event.getOverrides().size()==1&&event.getOverrides().get(0).m_14419_()==rule,"非玩家被修改");
            check(DeathKeeps.ordinary(null,()->rule)==(rule==DropRule.DEFAULT),"覆盖了物品规则 "+rule);
            check(DeathKeeps.ordinary(rule,()->{throw new AssertionError("重复查询物品规则");})
                ==(rule==DropRule.DEFAULT),"覆盖了事件规则 "+rule);
        }

        var item=new CompoundTag();
        item.m_128359_("id","test:keepsake");
        item.m_128405_("Count",1);
        var second=item.m_6426_();
        second.m_128359_("id","test:second");
        var stored=new CompoundTag();
        stored.m_128379_("isStored",true);
        stored.m_128405_("storedStacks",2);
        stored.m_128405_("storedXP",57);
        stored.m_128365_("storedStack0",item);
        stored.m_128365_("storedStack1",second);
        stored.m_128365_("embeddedSoul",item.m_6426_());
        var original=stored.m_6426_();
        var drops=List.of(item,second);
        check(!DeathKeeps.release(null,2,drops.iterator()),"空标签");
        check(!DeathKeeps.release(stored,1,drops.iterator()),"数量不符");
        check(!DeathKeeps.release(stored,2,List.of(item).iterator()),"少物品");
        check(!DeathKeeps.release(stored,2,List.of(item,second,item).iterator()),"多物品");
        check(!DeathKeeps.release(stored,2,List.of(item,item).iterator()),"同批不同物品");
        check(original.equals(stored),"失败时改动了容器");
        check(DeathKeeps.release(stored,2,drops.iterator()),"未让经验随玩家重生");
        original.m_128405_("storedXP",0);
        check(original.equals(stored),"误改灵魂或物品");
        check(!DeathKeeps.release(stored,2,drops.iterator()),"重复返还经验");
        check(!new DeathKeeps.Experience(0,1,0).empty(),"总经验");
        check(!new DeathKeeps.Experience(1,0,0).empty(),"等级");
        check(!new DeathKeeps.Experience(0,0,.25f).empty(),"等级进度");
        check(new DeathKeeps.Experience(0,0,0).empty(),"经验已转出");
        retrieval(stored);
        zeroAtDeath();
        System.out.println("Curios 特殊规则、超维容器经验分离与拾回校正检查通过");
    }
}
