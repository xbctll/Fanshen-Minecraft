package fanshen;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="fanshen")
public final class WildBook {
    static final String PREFIX="fanshen.bestiary.", ACTIVE=PREFIX+"form",SLOT=PREFIX+"slot",
        TOTAL=PREFIX+"total", SEALS="fanshen.battle.seals";
    static final int SEEN=1,KNOWN=2,PART=4,KILLED=8;
    static final int SPECIES_COUNT=(int)Species.ALL.values().stream().filter(Species::playable).count();
    static final Map<UUID,View> views=new ConcurrentHashMap<>();
    static final Map<UUID,Choice> commands=new ConcurrentHashMap<>();
    static final Set<UUID> casts=ConcurrentHashMap.newKeySet();
    static final Map<UUID,String> focus=new ConcurrentHashMap<>();
    static final FormMotion flashes=new FormMotion();
    record Choice(String id,int action){}
    record View(Map<String,Integer> entries,Species active,Species slot,int count,int seals,long ready){
        int flags(Species s){return entries.getOrDefault(s.id(),0);}
    }
    static CompoundTag data(ServerPlayer p){return p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG);}
    static void store(ServerPlayer p,CompoundTag data){p.getPersistentData().m_128365_(Player.PERSISTED_NBT_TAG,data);}
    static void note(ServerPlayer p,String text){p.m_5661_(Component.m_237113_("§6万灵谱 §r"+text),false);}
    static int flags(CompoundTag data,Species s){return data.m_128451_(PREFIX+s.id());}
    static void sync(ServerPlayer p){
        var t=data(p);var unlocked=Morph.load(p);
        Map<String,Integer> map=new HashMap<>();int count=0;
        for(Species s:Species.ALL.values()){
            int f=flags(t,s);
            if(s.legacy()!=Form.HUMAN&&unlocked.known.contains(s.legacy()))f|=KNOWN;
            if((f&KNOWN)!=0)count++;
            if(f!=0)map.put(s.id(),f);
        }
        Species current=Species.ALL.get(t.m_128461_(ACTIVE));
        if(unlocked.active!=Form.HUMAN)current=Species.ALL.get("minecraft:"+unlocked.active.id());
        Species slot=Species.ALL.get(t.m_128461_(SLOT));
        t.m_128405_(TOTAL,count);t.m_128405_(PREFIX+"seen",map.size());store(p,t);
        views.put(p.m_20148_(),new View(Map.copyOf(map),current,slot,count,t.m_128451_(SEALS),t.m_128454_(PREFIX+"ready")));
    }
    static Species slot(ServerPlayer p){return Species.ALL.get(data(p).m_128461_(SLOT));}
    static Species slot(UUID id){View state=views.get(id);return state==null?null:state.slot;}
    static Species current(UUID id){
        View view=views.get(id);
        return view==null?null:view.active;
    }
    static void grant(ServerPlayer p,Species s,boolean kill){
        var t=data(p);
        int old=flags(t,s);
        if(kill&&(old&KILLED)!=0||!kill&&(old&PART)!=0)return;
        t.m_128405_(PREFIX+s.id(),old|SEEN|KNOWN|PART|(kill?KILLED:0));
        store(p,t);
        if(s.legacy()!=Form.HUMAN){
            Progress progress=Morph.load(p);
            if(progress.unlock(s.legacy()))Morph.save(p,progress);
        }
        sync(p);
        var v=views.get(p.m_20148_());
        if(kill)p.m_6756_(s.xp());
        note(p,grantText(s,old,kill,v.count()));
    }
    static String grantText(Species s,int old,boolean kill,int count){
        String title=(kill?"首次讨伐 · ":"结契 · ")+s.name()+"  "+count+"/"+SPECIES_COUNT;
        if(kill)title+="   经验 +"+s.xp();
        if((old&PART)==0)title+="\n解锁试接 · "+s.part()+"（"+s.talent()+"）";
        return title+(s.legacy()==Form.HUMAN?"\n按减号查看形态和试接。":
            "\n按减号查看试接。按 G 变成"+s.name()+"，再猎同类可取永久部位。");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void collect(LivingDeathEvent e){
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p)||p.m_5833_())return;
        var victim=e.getEntity();
        Species s=Species.find(victim.m_6095_());
        if(s==null||!s.playable()||victim instanceof Player||victim instanceof TamableAnimal animal&&animal.m_21824_())return;
        if(s.id().equals("twilightforest:lich")&&phantom(victim))return;
        if(s.id().equals("alexsmobs:void_worm")){
            try{if(Boolean.TRUE.equals(victim.getClass().getMethod("isSplitter").invoke(victim)))return;}
            catch(ReflectiveOperationException ex){return;}
        }
        if(MirrorGuard.isLich(s))note(p,"巫妖已倒下。先捡脚边的遗蜕，权杖与奖杯请回塔顶大厅找宝箱。");
        Harvest.mark(p,victim);
        grant(p,s,true);
    }
    static boolean phantom(LivingEntity entity){
        try{return Boolean.TRUE.equals(entity.getClass().getMethod("isShadowClone").invoke(entity));}
        catch(ReflectiveOperationException ignored){return true;}
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void bond(PlayerInteractEvent.EntityInteract e){
        Player user=e.getEntity();
        if(!user.m_6144_()||e.getHand()!=InteractionHand.MAIN_HAND||user.m_5833_()
            ||!(e.getTarget() instanceof LivingEntity mob)||!mob.m_6084_()||mob instanceof Player)return;
        Species s=Species.find(mob.m_6095_());
        if(s==null||!s.playable())return;
        ItemStack stack=e.getItemStack();
        boolean book=stack.m_150930_(ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft:book")));
        if(!book&&!stack.m_150930_(s.gift()))return;
        // 共用信物交给同族交易页。不足八件或已有认可时也不能转去结契扣料。
        if(!book&&Kin.sharedGift(Kin.tradeForm(user),s))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(!(user instanceof ServerPlayer p)||p.m_20280_(mob)>25||!p.m_142582_(mob))return;
        var t=data(p);int f=flags(t,s);
        if(book&&(!s.offering().equals("book")||(f&SEEN)==0)){
            t.m_128405_(PREFIX+s.id(),f|SEEN);store(p,t);sync(p);
            focus.put(p.m_20148_(),s.id());return;
        }
        if((f&PART)!=0){note(p,"已收录，信物保留。");return;}
        if(s.boss()){note(p,"须击败首领本体。可以先拿书观察。");return;}
        if(stack.m_41782_()){note(p,"请用普通信物，保留带标签的装备。");return;}
        if(!p.m_7500_())stack.m_41774_(1);
        grant(p,s,false);
    }
    static void select(ServerPlayer p,Species s){
        Progress base=Morph.load(p);
        Form form=s==null?Form.HUMAN:s.legacy();
        if(!base.choose(form))return;
        if(current(p.m_20148_())!=s)flashes.remove(p.m_20148_());
        var t=data(p);
        t.m_128359_(ACTIVE,s==null||form!=Form.HUMAN?"":s.id());store(p,t);
        Morph.save(p,base);Morph.apply(p,form);sync(p);
        BeastArts.resetCombo(p);
        note(p,s==null?"已恢复人形":s.name()+" · "+s.art()+"  "+MirrorGuard.hint(s)+(form==Form.SPIDER?"  贴墙前进攀爬，按住潜行抓墙。":""));
    }
    static void process(ServerPlayer p,Choice c){
        View v=views.get(p.m_20148_());
        if(v==null||p.m_5833_()||!p.m_6084_())return;
        if(c.action==0){select(p,null);return;}
        Species s=Species.ALL.get(c.id);
        if(s==null||!s.playable())return;
        int flags=v.flags(s);
        if(c.action==1&&(flags&KNOWN)!=0)select(p,s);
        else if(c.action==2&&(flags&PART)!=0){
            CompoundTag t=data(p);boolean remove=s==slot(p);
            var preview=FleshRules.account(Kin.read(p),Loadout.read(p),s);
            if(!remove&&!preview.preview()){note(p,preview.obstacle());return;}
            String why=Harvest.preview(p.m_20148_(),Kin.read(p),Loadout.read(p),remove?null:s);
            if(!remove&&!why.isEmpty()){note(p,why);return;}
            t.m_128359_(SLOT,remove?"":s.id());store(p,t);sync(p);BeastArts.refresh(p);Harvest.sync(p,"");
            note(p,remove?"已卸下试接部位":"试接 "+s.part()+" · "+s.talent()+"  "+FleshRules.describe(s.trait())+"  暂占 "+FleshRules.trial(s.trait())+" 意识。");
        }else if(c.action==3&&s.archive()&&(flags&KNOWN)==0){
            var t=data(p);int seals=t.m_128451_(SEALS);
            if(seals<3){note(p,"复原异闻需要 3 枚战印。");return;}
            t.m_128405_(SEALS,seals-3);store(p,t);grant(p,s,false);
        }
    }
    @SubscribeEvent public static void update(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        UUID id=p.m_20148_();
        Choice c=commands.remove(id);
        if(c!=null)process(p,c);
        if(casts.remove(id)&&!p.m_5833_()&&p.m_6084_())BeastArts.cast(p);
        if(p.f_19797_%20==0&&p.m_6084_())BeastArts.passive(p);
    }
    static void join(ServerPlayer p){
        flashes.remove(p.m_20148_());
        BeastArts.resetCombo(p);sync(p);BeastArts.refresh(p);
    }
    static boolean needsIntro(View v){
        // 只观察过的物种已有记录，但还没有解锁形态。
        return v!=null&&v.entries().isEmpty()&&v.active()==null&&v.slot()==null;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        join(p);
        if(needsIntro(views.get(p.m_20148_())))
            note(p,"按减号查图鉴，按等号或鼠标侧键 5 发动战技。\n手持书潜行右击生物可观察，结契信物见图鉴。");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void respawn(PlayerEvent.PlayerRespawnEvent e){if(e.getEntity() instanceof ServerPlayer p)join(p);}
    static void clear(ServerPlayer p){
        UUID id=p.m_20148_();commands.remove(id);casts.remove(id);focus.remove(id);flashes.remove(id);BeastArts.resetCombo(p);
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)clear(p);}
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p){clear(p);views.remove(p.m_20148_());}}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){views.clear();commands.clear();casts.clear();focus.clear();flashes.clear();BeastArts.hunts.clear();MirrorGuard.until.clear();}
}
