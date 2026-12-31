package fanshen.mine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.ShadowRules.*;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class ShadowArt {
    private ShadowArt(){}
    private static final String LEARNED="fanshen.shadow.known", READY="fanshen.shadow.ready";
    public record Scene(int targetId,long start,double x,double y,double z){}
    private record Cast(ResourceKey<Level> world,Scene scene,Mark mark){}
    private record Target(LivingEntity entity,Vec3 hit){}
    private static final Map<UUID,Cast> casts=new HashMap<>();
    private static final Map<UUID,Integer> clocks=new ConcurrentHashMap<>();
    private static final Map<UUID,Scene> visuals=new ConcurrentHashMap<>();
    private static final Set<UUID> requests=ConcurrentHashMap.newKeySet();
    private static final Set<String> DANGER=Set.of("magma_block","cactus","sweet_berry_bush","wither_rose","fire",
        "soul_fire","campfire","soul_campfire","powder_snow","lava","water","bubble_column","pointed_dripstone",
        "nether_portal","end_portal","end_gateway","cobweb");

    public static void request(UUID player){if(clocks.containsKey(player))requests.add(player);}
    public static int remaining(UUID player){return Math.max(0,clocks.getOrDefault(player,0));}
    public static boolean known(UUID player){return clocks.getOrDefault(player,-1)>=0;}
    public static Scene scene(UUID player){return visuals.get(player);}

    private static CompoundTag data(ServerPlayer p){
        return p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG);
    }
    private static void save(ServerPlayer p,CompoundTag t){
        p.getPersistentData().m_128365_(Player.PERSISTED_NBT_TAG,t);
    }
    public static void unlock(ServerPlayer p){
        CompoundTag t=data(p);
        if(!t.m_128471_(LEARNED)){
            t.m_128379_(LEARNED,true);
            save(p,t);
            p.m_5661_(Component.m_237113_("§5万影归刃 §r已习得，瞄准 12 格内的敌怪，在影印消散前连续进攻。"),false);
        }
        sync(p);
    }
    private static void sync(ServerPlayer p){
        CompoundTag t=data(p);
        if(t.m_128471_(LEARNED))
            clocks.put(p.m_20148_(),ShadowRules.remaining(t.m_128454_(READY),p.m_9236_().m_46467_()));
        else clocks.put(p.m_20148_(),-1);
    }
    private static void hint(ServerPlayer p,String msg){p.m_5661_(Component.m_237113_("§d万影归刃 §f"+msg),true);}
    private static void sound(ServerPlayer p,SoundEvent event,float pitch){p.m_6330_(event,SoundSource.PLAYERS,.6F,pitch);}
    private static boolean hostile(ServerPlayer p,LivingEntity m){
        if(m==p||m instanceof Player||!m.m_6084_()||m.m_213877_()||m.m_20147_()||
            m.m_9236_()!=p.m_9236_()||p.m_7307_(m)||m.m_7307_(p))return false;
        if(m instanceof OwnableEntity a&&a.m_21805_()!=null)return false;
        if((m instanceof NeutralMob||m.m_6095_()==EntityType.f_20511_)&&m instanceof Mob mob&&mob.m_5448_()!=p)return false;
        return m instanceof Enemy||m.m_6095_()==EntityType.f_20565_;
    }

    // 瞄准准星穿过的第一个活体。前排是同伴时拒绝施放，不从其背后选中目标。
    private static Target target(ServerPlayer p){
        Vec3 eye=p.m_146892_(),end=eye.m_82549_(p.m_20154_().m_82490_(RANGE));
        ServerLevel world=p.m_284548_();
        var clip=world.m_45547_(new net.minecraft.world.level.ClipContext(eye,end,
            net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p));
        double nearest=clip.m_6662_()==HitResult.Type.MISS?RANGE*RANGE+1e-6:eye.m_82557_(clip.m_82450_());
        Target pick=null;
        for(LivingEntity m:world.m_45976_(LivingEntity.class,new AABB(eye,end).m_82400_(1))){
            if(m==p||!m.m_6084_()||m.m_5833_()||!m.m_6087_())continue;
            var bounds=m.m_20191_();
            Vec3 hit=bounds.m_82390_(eye)?eye:bounds.m_82371_(eye,end).orElse(null);
            if(hit==null||eye.m_82557_(hit)>=nearest)continue;
            nearest=eye.m_82557_(hit);
            pick=new Target(m,hit);
        }
        if(pick==null||!hostile(p,pick.entity)||pick.entity.m_20177_(p)||!p.m_142582_(pick.entity))return null;
        return pick;
    }
    private static boolean dangerous(ServerLevel l,BlockPos pos){
        var key=ForgeRegistries.BLOCKS.getKey(l.m_8055_(pos).m_60734_());
        return key==null||DANGER.contains(key.m_135815_())||!l.m_6425_(pos).m_76178_();
    }
    // 只在已加载地形逐段检查整个人体的扫掠盒。保守拒绝台阶、边缘和部分支撑。
    private static boolean clear(ServerPlayer p,AABB box){
        ServerLevel l=p.m_284548_();
        var border=l.m_6857_();
        if(!inBounds(box.f_82288_,box.f_82291_,box.f_82290_,box.f_82293_,
                border.m_61955_(),border.m_61957_(),border.m_61956_(),border.m_61958_()))return false;
        BlockPos lo=BlockPos.m_274561_(box.f_82288_,box.f_82289_-.01,box.f_82290_);
        BlockPos hi=BlockPos.m_274561_(box.f_82291_,box.f_82292_-.001,box.f_82293_);
        if(l.m_151570_(lo)||l.m_151570_(hi))return false;
        for(int cx=lo.m_123341_()>>4;cx<=(hi.m_123341_()>>4);cx++)
            for(int cz=lo.m_123343_()>>4;cz<=(hi.m_123343_()>>4);cz++)
                if(!l.m_7726_().m_5563_(cx,cz))return false;
        if(!l.m_45756_(p,box))return false;
        var pos=new BlockPos.MutableBlockPos();
        for(int x=lo.m_123341_();x<=hi.m_123341_();x++)
            for(int z=lo.m_123343_();z<=hi.m_123343_();z++){
                pos.m_122178_(x,lo.m_123342_(),z);
                if(!l.m_8055_(pos).m_60783_(l,pos,Direction.UP))return false;
                for(int y=lo.m_123342_();y<=hi.m_123342_();y++)
                    if(dangerous(l,pos.m_122178_(x,y,z)))return false;
            }
        return true;
    }
    private static Vec3 landing(ServerPlayer p,Target target){
        if(!p.m_20096_()||p.m_20159_()||p.m_20160_()||p.m_20072_()||p.m_20077_()||p.m_5803_()||
            p.m_21255_()||p.m_150110_().f_35935_||p.m_6147_()||Math.abs(p.m_20186_()-Math.rint(p.m_20186_()))>.001)return null;
        Vec3 from=p.m_20182_();
        double dx=target.hit.f_82479_-from.f_82479_,dz=target.hit.f_82481_-from.f_82481_;
        double flat=Math.hypot(dx,dz),length=dash(flat);
        if(length<0||Math.abs(target.hit.f_82480_-p.m_146892_().f_82480_)>2.5)return null;
        if(length==0)return clear(p,p.m_20191_())?from:null;
        int steps=steps(dx,dz);
        if(steps==0)return null;
        dx*=length/flat;dz*=length/flat;
        AABB part=p.m_20191_().m_82377_(Math.abs(dx)/(2*steps),0,Math.abs(dz)/(2*steps));
        for(int i=0;i<steps;i++){
            double t=(i+.5)/steps;
            if(!clear(p,part.m_82386_(dx*t,0,dz*t)))return null;
        }
        AABB dest=p.m_20191_().m_82386_(dx,0,dz);
        for(LivingEntity other:p.m_284548_().m_45976_(LivingEntity.class,dest))
            if(other!=p&&other.m_6084_()&&!other.m_5833_())return null;
        return from.m_82520_(dx,0,dz);
    }

    private static void begin(ServerPlayer p,long now){
        UUID id=p.m_20148_();
        CompoundTag t=data(p);
        if(!t.m_128471_(LEARNED)||p.m_5833_()||!p.m_6084_())return;
        if(casts.containsKey(id)){hint(p,"影印已锁定");return;}
        if(now<t.m_128454_(READY)){hint(p,"尚在回气");return;}
        Target pick=target(p);
        if(pick==null){hint(p,"瞄准 12 格内可见的敌怪");return;}
        Vec3 from=p.m_20182_(),to=landing(p,pick);
        if(to==null){hint(p,"需要连续平地，检查路径和落脚点");return;}
        if(from.m_82557_(to)>.0001){
            p.m_6021_(to.f_82479_,to.f_82480_,to.f_82481_);
            if(p.m_20182_().m_82557_(to)>.01)return;
            p.m_20334_(0,0,0);
        }
        t.m_128356_(READY,now+COOLDOWN);
        save(p,t);
        var s=new Scene(pick.entity.m_19879_(),now,from.f_82479_,from.f_82480_,from.f_82481_);
        casts.put(id,new Cast(p.m_9236_().m_46472_(),s,new Mark(pick.entity.m_20148_(),now)));
        visuals.put(id,s);
        clocks.put(id,COOLDOWN);
        for(int k=0;k<8;k++){
            double r=k*.125;
            p.m_284548_().m_8624_(p,ParticleTypes.f_123789_,true,from.f_82479_+(to.f_82479_-from.f_82479_)*r,
                from.f_82480_+.9,from.f_82481_+(to.f_82481_-from.f_82481_)*r,2,.12,.2,.12,.015);
        }
        sound(p,SoundEvents.f_11852_,1.45F);
        hint(p,"影印已锁定 · 2 秒内出招");
    }
    private static void cancel(UUID id){casts.remove(id);visuals.remove(id);requests.remove(id);}
    private static void advance(ServerPlayer p,Cast cast,long now){
        UUID id=p.m_20148_();
        if(now-cast.scene.start>=FADE)visuals.remove(id);
        if(p.m_5833_()||!p.m_6084_()||p.m_9236_().m_46472_()!=cast.world||cast.mark.finished(now)){
            cancel(id);return;
        }
        var target=p.m_284548_().m_8791_(cast.mark.victim);
        if(!(target instanceof LivingEntity m)||m.m_19879_()!=cast.scene.targetId||!hostile(p,m)){
            cancel(id);return;
        }
        long age=now-cast.scene.start;
        if(age>0&&age<WINDOW&&age%10==0){
            p.m_284548_().m_8624_(p,ParticleTypes.f_123771_,true,m.m_20185_(),m.m_20186_()+Math.min(m.m_20206_(),2),m.m_20189_(),5,.2,.15,.2,.02);
        }
        float hit=cast.mark.take(now,m.f_19802_);
        if(hit<=0)return;
        if(m.m_6469_(p.m_269291_().m_269104_(p,p),hit)){
            sound(p,SoundEvents.f_12316_,.78F);
            p.m_284548_().m_8624_(p,ParticleTypes.f_123797_,true,m.m_20185_(),m.m_20186_()+.85,m.m_20189_(),14,.35,.45,.35,.08);
            hint(p,"归刃 · "+String.format(Locale.ROOT,"%.1f",hit)+" 点影伤");
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void record(LivingDamageEvent e){
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p)||e.getEntity()==p||p.m_5833_()||!p.m_6084_())return;
        Cast cast=casts.get(p.m_20148_());
        if(cast==null||p.m_9236_().m_46472_()!=cast.world||e.getEntity().m_19879_()!=cast.scene.targetId)return;
        var m=e.getEntity();
        if(hostile(p,m))cast.mark.credit(m.m_20148_(),p.m_9236_().m_46467_(),e.getAmount(),m.m_21223_());
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        UUID id=p.m_20148_();
        if(!known(id)){if(requests.remove(id))hint(p,"尚未习得");return;}
        long now=p.m_9236_().m_46467_();
        int cd=remaining(id);
        if(cd>0)clocks.put(id,ShadowRules.remaining(data(p).m_128454_(READY),now));
        if(requests.remove(id))begin(p,now);
        Cast cast=casts.get(id);
        if(cast!=null)advance(p,cast,now);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)sync(p);}
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){if(e.getEntity() instanceof ServerPlayer p){cancel(p.m_20148_());sync(p);}}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p){cancel(p.m_20148_());sync(p);}}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p){cancel(p.m_20148_());clocks.remove(p.m_20148_());}}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p)cancel(p.m_20148_());
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){casts.clear();visuals.clear();clocks.clear();requests.clear();}
}
