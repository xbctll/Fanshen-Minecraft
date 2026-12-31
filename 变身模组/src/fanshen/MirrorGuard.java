package fanshen;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/** 巫妖的镜盾。只认持有者亲自承受的第一击，不保存到世界，也不替其他生物挡伤。 */
@Mod.EventBusSubscriber(modid="fanshen")
final class MirrorGuard {
    static final Map<UUID,Long> until=new HashMap<>();
    static boolean isLich(Species s){return s!=null&&"twilightforest:lich".equals(s.id());}
    static String hint(Species s){return isLich(s)?"穿刺 12 格，2 秒内反击一次":s.moveText();}
    static void raise(ServerPlayer p){
        until.put(p.m_20148_(),p.m_9236_().m_46467_()+40);
        p.m_6330_(SoundEvents.f_11871_,SoundSource.PLAYERS,.7f,.8f);
    }
    static boolean ready(ServerPlayer p){
        var id=p.m_20148_();Long end=until.get(id);
        if(end==null)return false;
        if(p.m_6084_()&&!p.m_5833_()&&p.m_9236_().m_46467_()<end
            &&isLich(Morph.human(p)?Harvest.art(id):WildBook.current(id)))return true;
        until.remove(id);return false;
    }
    @SubscribeEvent public static void pulse(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||until.isEmpty()||!ready(p))return;
        if(p.f_19797_%4!=0)return;
        double phase=p.f_19797_*.12;
        for(int i=0;i<6;i++){
            double a=phase+i*Math.PI/3;
            p.m_284548_().m_8767_(ParticleTypes.f_175821_,p.m_20185_()+Math.cos(a)*.86,p.m_20186_()+.91+.23*Math.sin(2*a),
                p.m_20189_()+Math.sin(a)*.86,1,0,0,0,0);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void counter(LivingHurtEvent e){
        if(until.isEmpty()||!(e.getEntity() instanceof ServerPlayer p)||e.getAmount()<=0||
            !(e.getSource().m_7639_() instanceof Monster enemy)||!ready(p)||
            !BeastArts.valid(p,enemy)||p.m_20280_(enemy)>24*24)return;
        // 反伤前先消耗镜盾，避免连锁伤害再次触发。
        until.remove(p.m_20148_());
        float stopped=Math.min(8F,e.getAmount());
        e.setAmount(e.getAmount()-stopped);
        if(e.getAmount()<=0)e.setCanceled(true);
        var eye=p.m_146892_();var d=enemy.m_146892_().m_82546_(eye);
        for(int i=1;i<=12;i++){
            var a=eye.m_82549_(d.m_82490_(i/12.0));
            p.m_284548_().m_8767_(ParticleTypes.f_175830_,a.f_82479_,a.f_82480_,a.f_82481_,2,.05,.05,.05,.04);
        }
        p.m_6330_(SoundEvents.f_12316_,SoundSource.PLAYERS,.82f,1.55f);
        boolean hit=enemy.m_6469_(p.m_269291_().m_269333_(p),Math.min(8F,stopped+2));
        p.m_5661_(Component.m_237113_("§b镜盾抵挡 "+String.format(Locale.ROOT,"%.1f",stopped)+(hit?"  §6反击命中":"  对方抵抗了反击")),true);
    }
    private MirrorGuard(){}
}
