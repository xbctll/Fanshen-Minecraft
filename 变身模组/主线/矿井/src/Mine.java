package fanshen.mine;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod("fanshen_mine")
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Mine {
    static final String STAGE="fanshen.mine.stage.v1", MASK="fanshen.mine.regions.v1";
    static final Map<UUID,Combat> fights=new HashMap<>();
    static String style(int path){
        return path==7?"肉身 · 盾挡后追击同一目标，获得短暂抗性。":"血肉 · 潜行起手，松开潜行后追击同一目标，恢复 2 点生命。";
    }
    static int forged(net.minecraft.world.item.ItemStack stack){
        var tag=stack.m_41783_();
        return tag==null?0:tag.m_128451_("hexi.forged");
    }
    static int get(ServerPlayer p,String key){
        int n=p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG).m_128451_(key);
        return MASK.equals(key)?n&7:n;
    }
    static void put(ServerPlayer p,String key,int value){
        var root=p.getPersistentData();
        var tag=root.m_128469_(Player.PERSISTED_NBT_TAG);
        tag.m_128405_(key,value);
        root.m_128365_(Player.PERSISTED_NBT_TAG,tag);
    }
    static void say(ServerPlayer p,String text,boolean bar){
        p.m_5661_(Component.m_237113_("§6河西矿井 §r"+text),bar);
    }
    static String regions(int mask){
        return "三境 "+Integer.bitCount(mask)+"/3　"+((mask&1)!=0?"火沼·增伤 ":"")
                +((mask&2)!=0?"高塔·延时 ":"")+((mask&4)!=0?"雪境·回气 ":"")
                +(mask==7?"齐备·追击强化":Rescue.ready(mask)?"已过两境":"任选两境");
    }
    private static void guide(ServerPlayer p){
        if(p.m_5833_())return;
        say(p,"主世界空手潜行右击普通灯笼，下井挑战三个采场。\n矿心 "+get(p,Delve.ORE)+"  护符 "+Integer.bitCount(get(p,Delve.SHELF))+"/8  讨伐 "+get(p,Delve.CLEAR)+" 次。",false);
        if(!Shaft.inside(p.m_9236_()))p.m_5661_(Component.m_237113_("§6战备簿 §r空手潜行右击锻造台 · 选打法、看共鸣、锻造装备"),false);
        if(Delve.path(p)>=7)say(p,style(Delve.path(p))+"\n"+regions(get(p,MASK)),false);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p)guide(p);
    }
    // 归途先处理指南针并取消原版交互。这里只读进度，不重复发放奖励。
    @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)
    public static void bedside(PlayerInteractEvent.RightClickBlock e){
        if(e.getEntity() instanceof ServerPlayer p && e.getHand()==InteractionHand.MAIN_HAND
            && p.m_6144_() && e.getItemStack().m_41720_()==net.minecraft.world.item.Items.f_42522_
            && p.m_9236_().m_46472_()==Level.f_46428_
            && p.m_9236_().m_8055_(e.getPos()).m_60734_() instanceof net.minecraft.world.level.block.BedBlock)
            {guide(p);Letters.read(p);}
    }
    // 只在持续燃烧的最后一跳没有责任实体时，沿用原版认定的击杀者。
    static boolean useBurnCredit(boolean hasSource,boolean burning){
        return !hasSource&&burning;
    }
    static boolean eligible(String dimension,boolean sameLevel,boolean alive,boolean spectator,boolean creative,boolean allied){
        return sameLevel&&alive&&!spectator&&!creative&&!allied&&"twilightforest:twilight_forest".equals(dimension);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=false)
    public static void death(LivingDeathEvent e){
        var victim=e.getEntity();
        if(victim instanceof ServerPlayer dead){Delve.clear(dead);return;}
        var source=e.getSource();
        var killer=source.m_7639_();
        if(useBurnCredit(killer!=null,source.m_276093_(DamageTypes.f_268468_)))killer=victim.m_21232_();
        if(!(killer instanceof ServerPlayer p))return;
        var level=p.m_9236_();
        if(!eligible(level.m_46472_().m_135782_().toString(),level==victim.m_9236_(),
                p.m_6084_(),p.m_5833_(),p.m_7500_(),p.m_7307_(victim)||victim.m_7307_(p)))return;
        int bit=Combat.region(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(victim.m_6095_())));
        if(bit==0)return;
        int old=get(p,MASK), mask=Rescue.learn(old,bit);
        if(old==mask)return;
        put(p,MASK,mask);Letters.lesson(p,bit);
        say(p,regions(mask)+(Delve.path(p)<7?"（在制图台选打法后生效）":""),false);
    }
    private static int strike(ServerPlayer p,Monster m,boolean shield){
        int path=Delve.path(p);
        if(p.m_5833_() || path!=7 && path!=8)return 0;
        UUID id=p.m_20148_();
        Combat old=fights.getOrDefault(id,Combat.IDLE);
        Combat now=old.act(path,get(p,MASK),p.m_9236_().m_46467_(),m.m_20148_(),shield,p.m_6144_());
        fights.put(id,now);
        if(now.bonus()>0){Feedback.finish(p,m,path);Letters.finisher(p,path);}
        if(now.bonus()>0)say(p,(path==7?"借力反击":"松腕追击")+" +"+now.bonus(),true);
        else if(now!=old && now.target()!=null)say(p,path==7?"承重 · 反击！":"定向感知 · 松开潜行追击！",true);
        return now.bonus();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void block(ShieldBlockEvent e){
        if(e.getBlockedDamage()>0 && e.getEntity() instanceof ServerPlayer p
            && e.getDamageSource().m_7640_() instanceof Monster m){
            strike(p,m,true);
            if(forged(p.m_6844_(net.minecraft.world.entity.EquipmentSlot.CHEST))==2)Letters.speed(p);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void hit(LivingHurtEvent e){
        if(e.getAmount()>0 && e.getEntity() instanceof Monster m
            && e.getSource().m_276093_(DamageTypes.f_268464_)
            && e.getSource().m_7640_() instanceof ServerPlayer p){
            int extra=strike(p,m,false);
            if(extra>0&&Delve.has(p,3))extra+=4;
            int weapon=forged(p.m_21205_());
            if(weapon==1&&extra>0)extra+=2;
            if(weapon==3&&m.m_21223_()<=m.m_21233_()*0.3F)extra+=4;
            if(Delve.has(p,0))extra+=2;
            if(Delve.has(p,5)&&p.m_21223_()<=p.m_21233_()/2)extra+=4;
            if(Delve.has(p,4))Letters.speed(p);
            if(extra>0)e.setAmount(e.getAmount()+extra);
        }
    }
    // Delve.tick 在普通优先级处理入包，必须等同一游戏刻的领取结果落定。
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void confirmTrophy(TickEvent.PlayerTickEvent e){
        if(e.phase==TickEvent.Phase.END&&e.player instanceof ServerPlayer p)HalfSpan.afterPick(p);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)Delve.clear(p);}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)Delve.clear(p);}
}
