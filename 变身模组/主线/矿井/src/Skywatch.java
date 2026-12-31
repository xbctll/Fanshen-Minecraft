package fanshen.mine;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import static fanshen.mine.JourneyData.*;

/** 只在暮色森林内与幽冥高塔的空中敌人交手时生效。右击方块仍然能正常陈列奖杯。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Skywatch {
    static final String TROPHY="twilightforest:knight_phantom_trophy",LITTLE="twilightforest:carminite_ghastling",
        GUARD="twilightforest:carminite_ghastguard", LORD="twilightforest:ur_ghast", KEY="fanshen.skywatch.";
    static final int CAP=6,RELOAD=54;
    record Arc(UUID target,Vec3 source,long start,int duration,boolean strong){}
    record Trap(BlockPos pos,BlockPos plate){}
    static final Map<UUID,Long> linger=new HashMap<>();
    static final Map<UUID,Arc> arcs=new HashMap<>();
    static final Map<UUID,List<Trap>> traps=new HashMap<>();
    static boolean holds(ServerPlayer p){return TROPHY.equals(String.valueOf(ForgeRegistries.ITEMS.getKey(p.m_21205_().m_41720_())));}
    static boolean enabled(ServerPlayer p){
        return p.m_6084_()&&!p.m_5833_()&&Waymarks.dim(p).equals("twilightforest:twilight_forest");
    }
    static String species(Entity e){return String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(e.m_6095_()));}
    static boolean tower(String id){return LITTLE.equals(id)||GUARD.equals(id)||LORD.equals(id);}
    static boolean veteran(ServerPlayer p){
        return hasAward(p);
    }
    static boolean hasAward(ServerPlayer p){
        var adv=p.m_20194_().m_129889_().m_136041_(new ResourceLocation("twilightforest:progress_knights"));
        return adv!=null&&p.m_8960_().m_135996_(adv).m_8193_();
    }
    static int charges(long due,long now){
        if(due<=now)return CAP;
        return (int)Math.max(0,CAP-(due-now+RELOAD-1)/RELOAD);
    }
    static long spend(long due,long now){return Math.max(due,now)+RELOAD;}
    static void status(ServerPlayer p,String text){p.m_5661_(Component.m_237113_(text),true);}
    static LivingEntity pick(ServerPlayer p){
        LivingEntity best=null;double top=-2;
        var eyes=p.m_146892_();var aim=p.m_20154_();
        for(var mob:p.m_9236_().m_45976_(LivingEntity.class,p.m_20191_().m_82400_(48))){
            if(!mob.m_6084_()||p.m_20280_(mob)>48*48||p.m_7307_(mob)||!p.m_142582_(mob))continue;
            String name=species(mob);if(!tower(name))continue;
            double dot=mob.m_20191_().m_82399_().m_82546_(eyes).m_82541_().m_82526_(aim);
            if(dot<(LORD.equals(name)?.94:.965))continue;
            double score=dot+(LITTLE.equals(name)?.08:0);
            if(score>top){top=score;best=mob;}
        }
        return best;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void use(PlayerInteractEvent.RightClickItem e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!(e.getEntity() instanceof ServerPlayer p)||!enabled(p)||!holds(p)||!veteran(p))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        // 右击被战技接管时服务端物品没有变，常规差量同步不会纠正客户端预判的空格。
        // 只回传本次主手和头盔的真实状态，绝不往背包补物品。方块上的摆放事件不走这里。
        var bag=p.m_150109_();
        for(int slot:new int[]{bag.f_35977_,39})
            p.f_8906_.m_9829_(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(-2,0,slot,bag.m_8020_(slot)));
        long now=p.m_9236_().m_46467_();var t=data(p);UUID id=p.m_20148_();
        if(t.m_128454_(KEY+"cool")>now||arcs.containsKey(id))return;
        long due=t.m_128454_(KEY+"due");
        if(charges(due,now)<1){if(!linger.containsKey(id))status(p,"§b六骑正在归阵");return;}
        var target=pick(p);
        if(target==null){
            if(!linger.containsKey(id))status(p,"§7朝 48 格内的高塔恶魂举起奖杯");
            return;
        }
        boolean strong=t.m_128451_(KEY+"echo")>0&&LORD.equals(species(target));
        if(strong)t.m_128405_(KEY+"echo",0);
        t.m_128356_(KEY+"due",spend(due,now));t.m_128356_(KEY+"cool",now+17);save(p,t);
        var start=p.m_146892_();arcs.put(id,new Arc(target.m_20148_(),start,now,Math.max(5,(int)Math.ceil(Math.sqrt(p.m_20280_(target))/4.)),strong));
        p.m_6330_(SoundEvents.f_12317_,SoundSource.PLAYERS,.71f,strong?.87f:1.36f);
    }
    static void fly(ServerPlayer p,Arc shot,long now){
        var l=p.m_284548_();Entity a=l.m_8791_(shot.target);
        if(!(a instanceof LivingEntity mob)||!a.m_6084_()||!tower(species(a))||p.m_20280_(a)>56*56||!enabled(p)){
            arcs.remove(p.m_20148_());return;
        }
        var end=mob.m_20191_().m_82399_();var delta=end.m_82546_(shot.source);
        int age=(int)(now-shot.start);
        for(int i=0;i<3;i++){
            double t=Math.min(1,(age+i*.333)/shot.duration),angle=t*5;
            for(int side:new int[]{-1,1}){
                double r=side*Math.sin(Math.PI*t)*(shot.strong?1.9:1.05);
                var pt=shot.source.m_82549_(delta.m_82490_(t));
                l.m_8767_(shot.strong?ParticleTypes.f_123744_:ParticleTypes.f_175830_,pt.f_82479_+r*Math.cos(angle),pt.f_82480_+r*.56,pt.f_82481_+r*Math.sin(angle),1,0,0,0,0);
            }
        }
        if(age<shot.duration)return;
        arcs.remove(p.m_20148_());
        if(!p.m_142582_(mob)||p.m_7307_(mob))return;
        // 走原首领受击流程。暴怒减伤与吞噬回血保留，不能跳过诱敌和陷阱。
        float amount=shot.strong?24:LORD.equals(species(mob))?11:9;
        if(mob.m_6469_(p.m_269291_().m_269104_(p,p),amount)){
            l.m_8767_(ParticleTypes.f_175821_,end.f_82479_,end.f_82480_,end.f_82481_,18,.7,.7,.7,.05);
            p.m_6330_(SoundEvents.f_12316_,SoundSource.PLAYERS,.54f,shot.strong?.9f:1.64f);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void slain(LivingDeathEvent e){
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p)||!enabled(p)||!LITTLE.equals(species(e.getEntity()))||!veteran(p))return;
        var t=data(p);long now=p.m_9236_().m_46467_();
        t.m_128356_(KEY+"due",Math.max(now,t.m_128454_(KEY+"due")-2L*RELOAD));
        t.m_128405_(KEY+"echo",1);save(p,t);
        status(p,"§6两骑归阵  ·  下一击合围高塔之主");
    }
    static BlockPos plate(ServerPlayer p,BlockPos trap){
        var world=p.m_284548_();
        var found=SkyCircuit.plate(trap.m_123341_(),trap.m_123343_(),(x,z)->{
            var pos=new BlockPos(x,trap.m_123342_(),z);
            if(!world.m_46805_(pos))return SkyCircuit.Part.OTHER;
            var block=world.m_8055_(pos).m_60734_();
            if(block instanceof net.minecraft.world.level.block.RedStoneWireBlock)return SkyCircuit.Part.WIRE;
            if(block instanceof net.minecraft.world.level.block.PressurePlateBlock)return SkyCircuit.Part.PLATE;
            return SkyCircuit.Part.OTHER;
        });
        return found==null?null:new BlockPos(found.x(),trap.m_123342_(),found.z());
    }
    static boolean overhead(ServerPlayer p,BlockPos pos){
        // 暮色 4.3.2508 的捕获区从陷阱本层向上 33 格，水平向四边各扩六格。
        var zone=new net.minecraft.world.phys.AABB(pos.m_6630_(16)).m_82377_(6,16,6);
        for(var mob:p.m_284548_().m_45976_(net.minecraft.world.entity.monster.Ghast.class,zone))
            if(mob.m_6084_()&&LORD.equals(species(mob)))return true;
        return false;
    }
    static boolean active(ServerPlayer p,BlockPos pos){
        for(var property:p.m_284548_().m_8055_(pos).m_61148_().entrySet())
            if("active".equals(property.getKey().m_61708_()))return Boolean.TRUE.equals(property.getValue());
        return false;
    }
    static List<Trap> scan(ServerPlayer p){
        var w=p.m_284548_();List<Trap> list=new ArrayList<>();
        for(int i=-2;i<=2;i++)for(int k=-2;k<=2;k++){
            var chunk=w.m_7726_().m_7131_((p.m_146903_()>>4)+i,(p.m_146907_()>>4)+k);if(chunk==null)continue;
            for(var obj:chunk.m_62954_().values()){
                if(!obj.getClass().getSimpleName().equals("GhastTrapBlockEntity"))continue;
                BlockPos v=obj.m_58899_();if(Math.abs(v.m_123342_()-p.m_146904_())>12)continue;
                list.add(new Trap(v,plate(p,v)));
            }
        }
        return List.copyOf(list);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        var id=p.m_20148_();long now=p.m_9236_().m_46467_();
        var shot=arcs.get(id);if(shot!=null)fly(p,shot,now);
        if(p.f_19797_%10!=0)return;
        boolean armed=holds(p);
        var list=traps.get(id);
        if(!enabled(p)||(!armed&&(list==null||now>linger.getOrDefault(id,0L)))){
            traps.remove(id);linger.remove(id);return;
        }
        if(armed&&!veteran(p))return;
        if(armed&&(list==null||p.f_19797_%40==0)){
            list=scan(p);traps.put(id,list);
        }
        if(list==null||list.isEmpty()){
            if(linger.remove(id)!=null&&armed)status(p,"§7已离开陷阱层");
            return;
        }
        var w=p.m_284548_();
        double best=Double.MAX_VALUE;
        String label="";BlockPos mark=null;
        for(Trap trap:list){
            var v=trap.pos;
            if(Math.abs(v.m_123342_()-p.m_146904_())>3||!w.m_46805_(v))continue;
            var obj=w.m_7702_(v);
            if(obj==null||!obj.getClass().getSimpleName().equals("GhastTrapBlockEntity"))continue;
            boolean charged;
            try{charged=(Boolean)obj.getClass().getMethod("isCharged").invoke(obj);}
            catch(ReflectiveOperationException ignored){continue;}
            boolean running=active(p,v);
            var tile=charged&&!running?trap.plate:null;
            if(tile!=null&&(!w.m_46805_(tile)||!(w.m_8055_(tile).m_60734_() instanceof net.minecraft.world.level.block.PressurePlateBlock)))tile=null;
            BlockPos target=tile==null?v:tile;
            double dx=target.m_123341_()+.5-p.m_20185_(),dz=target.m_123343_()+.5-p.m_20189_(),r=Math.hypot(dx,dz);
            if(r>48)continue;
            double score=r+(running?0:tile!=null?64:charged?128:192);
            if(score>=best)continue;
            best=score;mark=tile;
            String heading=r<.8?"脚下":EchoPath.WIND[EchoPath.direction(dx,dz)]+" "+Math.round(r)+"格";
            if(running)label="§6陷阱已启动 "+heading+(overhead(p,v)?" · 换刀反击":" · 盯住塔主");
            else if(!charged)label="§f在陷阱旁击杀小恶魂 · "+heading;
            else if(tile==null)label="§e陷阱已满 "+heading+" · 检查红石线";
            else if(r>3)label="§a木板 "+heading+" · 先站到板边";
            else if(overhead(p,v))label="§6塔主入阵 · 快踩木板 "+heading;
            else label="§e木板 "+heading+" · 等塔主飞到陷阱上方";
        }
        if(label.isEmpty()){
            if(linger.remove(id)!=null&&armed)status(p,"§7已离开陷阱层");
            return;
        }
        if(armed)linger.put(id,now+60);
        if(mark!=null)w.m_8624_(p,ParticleTypes.f_175830_,false,mark.m_123341_()+.5,mark.m_123342_()+.35,mark.m_123343_()+.5,5,.11,.22,.11,.015);
        if(!armed)return;
        var t=data(p);int ammo=charges(t.m_128454_(KEY+"due"),now);
        status(p,"§6六骑  §b"+"◆".repeat(ammo)+"§8"+"◇".repeat(CAP-ammo)+(t.m_128451_(KEY+"echo")>0?"  §6合围":"")+"  "+label);
    }
    static void leave(UUID id){arcs.remove(id);traps.remove(id);linger.remove(id);}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){leave(e.getEntity().m_20148_());}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){leave(e.getEntity().m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){arcs.clear();traps.clear();linger.clear();}
    private Skywatch(){}
}
