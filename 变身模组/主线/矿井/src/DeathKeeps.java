package fanshen.mine;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.util.FakePlayer;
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
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.event.DropRulesEvent;
import top.theillusivec4.curios.api.type.capability.ICurio.DropRule;
import top.theillusivec4.curios.common.CuriosConfig;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class DeathKeeps {
    private DeathKeeps(){}

    private static boolean keeping(LivingEntity entity){
        if(!(entity instanceof ServerPlayer p)||p instanceof FakePlayer)return false;
        var server=p.m_20194_();
        return server!=null&&!server.m_6982_()&&server.m_129792_()
            &&server.m_129900_().m_46207_(GameRules.f_46133_);
    }

    // 现行 DEFAULT 和 ON 直接走 Curios。旧档 OFF 只为没有专属规则的普通格补保留。
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void keepCurios(DropRulesEvent event){
        var player=event.getEntity();
        if(!keeping(player)||CuriosConfig.SERVER.keepCurios.get()!=CuriosConfig.KeepCurios.OFF)return;
        var prior=event.getOverrides();
        Set<ItemStack> keep=Collections.newSetFromMap(new IdentityHashMap<>());
        event.getCurioHandler().getCurios().forEach((name,slots)->{
            var rule=CuriosApi.getSlot(name,player.m_9236_()).map(s->s.getDropRule()).orElse(DropRule.DEFAULT);
            if(rule!=DropRule.DEFAULT)return;
            for(boolean cosmetic:new boolean[]{false,true}){
                var bag=cosmetic?slots.getCosmeticStacks():slots.getStacks();
                for(int i=0;i<bag.getSlots();i++){
                    var stack=bag.getStackInSlot(i);
                    if(stack.m_41619_())continue;
                    var render=slots.getRenders();
                    var context=new SlotContext(name,player,i,cosmetic,i<render.size()&&render.get(i));
                    // Curios 采用最后一个匹配项。显式 DEFAULT 仍按普通格处理。
                    DropRule override=null;
                    for(var pair:prior)if(pair.m_14418_().test(stack))override=pair.m_14419_();
                    if(ordinary(override,
                        ()->CuriosApi.getCurio(stack).map(c->c.getDropRule(context,event.getSource(),
                            event.getLootingLevel(),event.isRecentlyHit())).orElse(DropRule.DEFAULT)))keep.add(stack);
                }
            }
        });
        if(!keep.isEmpty())event.addOverride(keep::contains,DropRule.ALWAYS_KEEP);
    }

    static boolean ordinary(DropRule override,Supplier<DropRule> item){
        return (override==null?item.get():override)==DropRule.DEFAULT;
    }

    // 七咒 2.30.1 取回时连零点也会重算。等级曲线与原版一致，乘法和加法必须保留单精度。
    record Experience(int level,int total,float progress){
        static Experience of(ServerPlayer p){return new Experience(p.f_36078_,p.f_36079_,p.f_36080_);}
        boolean empty(){return level==0&&total==0&&progress==0;}
        void restore(ServerPlayer p){
            p.f_36078_=level;
            p.f_36079_=total;
            p.f_36080_=progress;
        }
        private static int base(int n){
            if(n<=16)return n*(n+6);
            return (int)(n<=31?2.5*n*n-40.5*n+360:4.5*n*n-162.5*n+2220);
        }
        private int width(){return level<15?7+level*2:level<30?37+(level-15)*5:112+(level-30)*9;}
        boolean valid(int span){
            return level>=0&&base(level)<Integer.MAX_VALUE&&total>=0&&progress>=0&&progress<1&&width()==span;
        }
        // 铁砧扣到零级时仍可保留累计经验和进度。七咒按当前等级的跨度计算，最后才截断。
        int crystalPoints(){return (int)(base(level)+progress*width());}
        boolean rewrittenAs(Experience after){
            int expected=crystalPoints();
            if(after.total!=expected||equals(after))return false;
            int floor=base(after.level);
            return floor<=expected&&expected<base(after.level+1)
                &&Float.compare(after.progress,(expected-floor)/(float)after.width())==0;
        }
    }
    // 七咒算出零点时没有可核验的扣款，额外要求容器是在本次掉落处理中构造的。
    record Transfer(LivingDropsEvent event,Experience before,Set<UUID> fresh){
        Transfer(LivingDropsEvent event,Experience before){this(event,before,new HashSet<>());}
        void constructed(UUID id){if(before.crystalPoints()==0)fresh.add(id);}
        boolean candidate(UUID id,boolean canceled){
            return before.crystalPoints()>0||!canceled&&fresh.contains(id);
        }
        boolean accept(UUID id,CompoundTag tag,int count,Iterator<CompoundTag> drops){
            if(before.crystalPoints()>0)return release(tag,count,drops);
            return fresh.remove(id)&&Vessel.stored(tag)&&sameDrops(tag,count,drops);
        }
        Experience separate(UUID id,Experience drained,CompoundTag tag,int count,Iterator<CompoundTag> drops){
            // drainPlayerXP(0) 也会重写全部三项。任一项未归零就不能覆盖当前经验。
            return drained.empty()&&accept(id,tag,count,drops)?before:null;
        }
    }
    private static final Map<UUID,Transfer> transfers=new HashMap<>();
    private static final String PERMANENT="com.aizistral.enigmaticlegacy.entities.PermanentItemEntity";
    private static boolean supported(){
        var mod=ModList.get().getModContainerById("enigmaticlegacy");
        return mod.isPresent()&&"2.30.1".equals(mod.get().getModInfo().getVersion().toString());
    }
    private static CompoundTag crystal(Entity entity)throws ReflectiveOperationException{
        if(entity.getClass().getMethod("getItem").invoke(entity) instanceof ItemStack stack&&!stack.m_41619_()
            &&"enigmaticlegacy:storage_crystal".equals(String.valueOf(ForgeRegistries.ITEMS.getKey(stack.m_41720_()))))
            return stack.m_41783_();
        return null;
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void beforeVessel(LivingDropsEvent event){
        if(event.getDrops().isEmpty()||!(event.getEntity() instanceof ServerPlayer p)||!keeping(p)||!supported())return;
        var before=Experience.of(p);
        if(before.valid(p.m_36323_()))transfers.put(p.m_20148_(),new Transfer(event,before));
    }

    @SubscribeEvent public static void constructing(EntityEvent.EntityConstructing event){
        var entity=event.getEntity();
        if(!PERMANENT.equals(entity.getClass().getName()))return;
        var level=entity.m_9236_();
        if(level==null||level.m_5776_()||transfers.isEmpty())return;
        // 构造时尚未设置主人和物品，等入世时再按主人、掉落清单和实体编号逐一核对。
        for(var transfer:transfers.values()){
            if(transfer.event().getPhase()==EventPriority.LOWEST&&transfer.event().getEntity().m_9236_()==level)
                transfer.constructed(entity.m_20148_());
        }
    }

    // 只在本次死亡分离经验。重载时只认本模组写入实体 ForgeData 的标记，不保存死亡时的经验值。
    @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)
    public static void vessel(EntityJoinLevelEvent event){
        if(event.getLevel().m_5776_())return;
        var entity=event.getEntity();
        if(!PERMANENT.equals(entity.getClass().getName()))return;
        var server=event.getLevel().m_7654_();
        // 重载区块时玩家可能尚未登录。真实玩家和单人规则在分离及拾回两端分别核对。
        if(server==null||server.m_6982_()||!supported())return;
        try{
            if(!(entity.getClass().getMethod("getOwnerId").invoke(entity) instanceof UUID owner))return;
            var tag=crystal(entity);
            if(tag==null)return;
            var transfer=event.loadedFromDisk()?null:transfers.get(owner);
            if(transfer!=null&&transfer.event().getPhase()==EventPriority.LOWEST
                &&transfer.candidate(entity.m_20148_(),event.isCanceled())){
                var p=(ServerPlayer)transfer.event().getEntity();
                if(p.m_9236_()!=event.getLevel()||!keeping(p))return;
                var drops=transfer.event().getDrops();
                var original=transfer.separate(entity.m_20148_(),Experience.of(p),tag,drops.size(),drops.stream()
                    .map(drop->drop.m_32055_().m_41739_(new CompoundTag())).iterator());
                if(original==null)return;
                transfers.remove(owner);
                if(!original.empty())original.restore(p);
                Vessel.mark(entity.getPersistentData(),entity.m_20148_(),owner);
            }
            if(event.isCanceled()||!Vessel.stored(tag))return;
            var watch=Vessel.load(entity.getPersistentData(),entity.m_20148_(),owner,tag);
            if(watch!=null)loaded.put(entity,watch);
        }catch(ReflectiveOperationException ex){
            System.getLogger("fanshen_mine").log(System.Logger.Level.WARNING,"无法核对超维容器，保留原结算",ex);
        }
    }

    private static boolean sameDrops(CompoundTag tag,int count,Iterator<CompoundTag> drops){
        if(count<=0||!tag.m_128471_("isStored")||tag.m_128451_("storedStacks")!=count)return false;
        for(int i=0;i<count;i++){
            String key="storedStack"+i;
            if(!tag.m_128425_(key,10)||!drops.hasNext()||!tag.m_128469_(key).equals(drops.next()))return false;
        }
        return !drops.hasNext();
    }
    static boolean release(CompoundTag tag,int count,Iterator<CompoundTag> drops){
        if(tag==null||!tag.m_128425_("storedXP",3)||tag.m_128451_("storedXP")<=0
            ||!sameDrops(tag,count,drops))return false;
        tag.m_128405_("storedXP",0);
        return true;
    }
    // 只保留在场容器的原标签引用。物品换过、容器未取空或别人的容器都不能触发校正。
    static final class Vessel {
        private static final String KEY="fanshen.mine.separated_xp.v1";
        private final UUID owner,id;
        private final CompoundTag contents;
        private Experience before;
        private long tick;
        private Vessel(UUID id,UUID owner,CompoundTag tag){this.id=id;this.owner=owner;contents=tag;}
        static void mark(CompoundTag data,UUID id,UUID owner){data.m_128359_(KEY,id+"/"+owner);}
        static Vessel load(CompoundTag data,UUID id,UUID owner,CompoundTag tag){
            return (id+"/"+owner).equals(data.m_128461_(KEY))&&stored(tag)?new Vessel(id,owner,tag):null;
        }
        private static boolean zero(CompoundTag tag){
            return tag!=null&&tag.m_128425_("storedXP",3)&&tag.m_128451_("storedXP")==0
                &&tag.m_128425_("isStored",1)&&tag.m_128425_("storedStacks",3);
        }
        static boolean stored(CompoundTag tag){
            return zero(tag)&&tag.m_128471_("isStored")&&tag.m_128451_("storedStacks")>0&&tag.m_128425_("storedStack0",10);
        }
        boolean begin(UUID player,long now,Experience xp,int span){
            before=null;
            if(!owner.equals(player)||!stored(contents)||!xp.valid(span))return false;
            tick=now;
            before=xp;
            return true;
        }
        void cancel(){before=null;}
        Experience finish(UUID player,UUID entity,long now,CompoundTag tag,Experience after,int span){
            var prior=before;
            cancel();
            if(prior==null||now!=tick||!owner.equals(player)||!id.equals(entity)||tag!=contents
                ||!zero(tag)||tag.m_128471_("isStored")||tag.m_128451_("storedStacks")!=0)return null;
            for(String key:tag.m_128431_())if(key.startsWith("storedStack")&&!key.equals("storedStacks"))return null;
            return after.valid(span)&&prior.rewrittenAs(after)?prior:null;
        }
    }
    private static final Map<Entity,Vessel> loaded=new WeakHashMap<>();
    private static ServerPlayer touching;

    private static void closeWindow(){
        if(touching==null)return;
        touching=null;
        for(var watch:loaded.values())watch.cancel();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void pickupTick(TickEvent.PlayerTickEvent event){
        if(!(event.player instanceof ServerPlayer p))return;
        if(event.phase==TickEvent.Phase.END){if(touching==p)closeWindow();return;}
        closeWindow();
        if(loaded.isEmpty()||!p.m_6084_()||p.m_5833_()||!keeping(p))return;
        var level=p.m_9236_();
        var now=level.m_46467_();
        var xp=Experience.of(p);
        int span=p.m_36323_();
        for(var it=loaded.entrySet().iterator();it.hasNext();){
            var entry=it.next();
            var entity=entry.getKey();
            // 区块先停止跟踪、再卸载时，离场事件里还没有移除原因。
            if(entity.m_213877_()){it.remove();continue;}
            if(entity.m_9236_()==level&&entry.getValue().begin(p.m_20148_(),now,xp,span))touching=p;
        }
    }
    // 原版经验变化会发布事件。七咒的零点加算只构造事件而未发布。
    @SubscribeEvent(priority=EventPriority.HIGHEST,receiveCanceled=true)
    public static void xpChanged(PlayerXpEvent event){
        if(event.getEntity() instanceof ServerPlayer p){
            if(touching==p)closeWindow();
            if(!transfers.isEmpty())transfers.remove(p.m_20148_());
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getEntity() instanceof ServerPlayer p){
            if(touching==p)closeWindow();
            transfers.remove(p.m_20148_());
        }
    }

    // 容器在取空后同步离场，此时栈数量尚未清零。原版经验球在随后处理，不能等到刻末回写。
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void retrieved(EntityLeaveLevelEvent event){
        if(event.getLevel().m_5776_()||loaded.isEmpty())return;
        var entity=event.getEntity();
        var reason=entity.m_146911_();
        if(reason==null)return;
        var watch=loaded.remove(entity);
        var p=touching;
        if(watch==null||reason!=Entity.RemovalReason.DISCARDED||p==null||p.m_9236_()!=event.getLevel()
            ||!p.m_6084_()||p.m_5833_()||!keeping(p))return;
        try{
            if(!p.m_20148_().equals(entity.getClass().getMethod("getOwnerId").invoke(entity)))return;
            var restore=watch.finish(p.m_20148_(),entity.m_20148_(),event.getLevel().m_46467_(),
                crystal(entity),Experience.of(p),p.m_36323_());
            if(restore!=null)restore.restore(p);
        }catch(ReflectiveOperationException ex){
            System.getLogger("fanshen_mine").log(System.Logger.Level.WARNING,"无法核对拾回的超维容器，保留当前经验",ex);
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event){
        if(event.phase==TickEvent.Phase.END){
            closeWindow();
            if(!transfers.isEmpty())transfers.clear();
        }
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event){
        touching=null;
        loaded.clear();
        transfers.clear();
    }
}
