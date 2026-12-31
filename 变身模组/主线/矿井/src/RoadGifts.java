package fanshen.mine;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 掠夺接连狩猎不同目标；成圣接住重伤。只改本次实际伤害，不递归引发攻击。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class RoadGifts {
    private static final String KEY=JourneyData.P+"road.";
    static int strength(int marks){
        int n=Integer.bitCount(marks&2047);
        return n==0?0:n<4?1:n<8?2:3;
    }
    static int chain(int rank,long elapsed,boolean changed,long remaining){
        return changed&&elapsed>0&&elapsed<=80&&remaining<=0?rank:0;
    }
    static float ward(int rank,float health,float maximum,float hit,long remaining){
        return rank>0&&remaining<=0&&health-hit<=maximum*.4f&&hit>=2?Math.min(hit*.5f,rank+1):0;
    }
    static boolean eligible(ServerPlayer p){return p.m_6084_()&&!p.m_5833_()&&!p.m_7500_();}
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void hurt(LivingDamageEvent event){
        if(event.getAmount()<=0)return;
        if(event.getEntity() instanceof ServerPlayer p&&eligible(p)
                &&event.getSource().m_7639_() instanceof Enemy){
            var view=JourneyData.view(p.m_20148_());if(view==null)return;
            var t=JourneyData.data(p);long now=p.m_9236_().m_46467_();
            float blocked=ward(strength(view.roads().pledges()),p.m_21223_(),p.m_21233_(),event.getAmount(),
                t.m_128454_(KEY+"guard")-now);
            if(blocked<=0)return;
            t.m_128356_(KEY+"guard",now+400);JourneyData.save(p,t);
            event.setAmount(event.getAmount()-blocked);
            p.m_5661_(Component.m_237113_("§b众守 · 挡下 "+Math.round(blocked*10)/10f+" 点伤害"),true);
        }
        if(!(event.getSource().m_7639_() instanceof ServerPlayer p)||!eligible(p)
                ||!(event.getEntity() instanceof Mob mob)||!(mob instanceof Enemy)||mob instanceof EndWyrm
                ||mob.m_7307_(p)||p.m_7307_(mob))return;
        var view=JourneyData.view(p.m_20148_());if(view==null)return;
        int rank=strength(view.roads().trophies());if(rank==0)return;
        var t=JourneyData.data(p);long now=p.m_9236_().m_46467_();
        UUID target=mob.m_20148_();String prior=t.m_128461_(KEY+"target");
        int amount=chain(rank,now-t.m_128454_(KEY+"at"),!prior.isEmpty()&&!prior.equals(target.toString()),
            t.m_128454_(KEY+"spent")-now);
        t.m_128359_(KEY+"target",target.toString());t.m_128356_(KEY+"at",now);
        if(amount>0){
            event.setAmount(event.getAmount()+amount);
            t.m_128356_(KEY+"spent",now+100);
            p.m_5661_(Component.m_237113_("§6逐猎 · 转攻 +"+amount),true);
        }
        p.getPersistentData().m_128365_(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG,t);
    }
    private RoadGifts(){}
}
