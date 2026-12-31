package fanshen;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import static fanshen.OrganRules.*;

/** 按角色保存实物库存，界面只提交意图，物种、占位与意识由服务端复核。 */
@Mod.EventBusSubscriber(modid="fanshen")
public final class Harvest {
    static final String KEY="fanshen.harvest.v1";
    static final String TICKET=KEY+".drop";
    static final ResourceLocation SAMPLE=new ResourceLocation("fanshen","specimen");
    static final UUID MOD=UUID.fromString("0d914b6f-c628-4910-969c-0773dad9222e");
    record Rack(Map<Piece,Integer> stock,List<Mount> fitted){
        int owned(Piece p){return stock.getOrDefault(p,0);}
        int spare(Piece p){return owned(p)-(int)fitted.stream().filter(m->m.piece().equals(p)).count();}
    }
    static final Rack EMPTY=new Rack(Map.of(),List.of());
    record View(Rack rack,Context context,State plan,boolean human,String tip,Species art){}
    record Intent(Mount mount,boolean remove,boolean select){}
    static final Map<UUID,View> views=new ConcurrentHashMap<>();
    static final Map<UUID,Intent> requests=new ConcurrentHashMap<>();
    static View view(UUID id){return views.get(id);}
    static String label(Piece p){return Species.ALL.get(p.donor()).name()+" · "+p.part().title;}
    static class Sample extends Item{
        Sample(){super(new Item.Properties().m_41487_(1).m_41486_());}
        public Component m_7626_(ItemStack s){
            Piece p=parse(s);
            return Component.m_237113_(p==null?"异种遗蜕":label(p));
        }
    }
    @Mod.EventBusSubscriber(modid="fanshen",bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class Items {
        @SubscribeEvent public static void register(RegisterEvent event){
            event.register(ForgeRegistries.Keys.ITEMS,SAMPLE,Sample::new);
        }
    }
    static Piece parse(ItemStack s){
        return s.m_41720_() instanceof Sample&&s.m_41782_()?Piece.read(s.m_41783_().m_128461_("part")):null;
    }
    static ItemStack stack(Piece p){
        ItemStack s=new ItemStack(Objects.requireNonNull(ForgeRegistries.ITEMS.getValue(SAMPLE)));
        s.m_41784_().m_128359_("part",p.key());return s;
    }
    static Rack read(ServerPlayer p){
        CompoundTag t=WildBook.data(p).m_128469_(KEY),counts=t.m_128469_("stock");
        Map<Piece,Integer> stock=new LinkedHashMap<>();
        String fresh=t.m_128461_("fresh");
        var ordered=new ArrayList<>(counts.m_128431_());
        ordered.sort(Comparator.<String>comparingInt(k->k.startsWith(fresh+"/")?0:1).thenComparing(Comparator.naturalOrder()));
        for(String key:ordered){
            Piece piece=Piece.read(key);int count=counts.m_128451_(key);
            if(piece!=null&&count>0)stock.put(piece,Math.min(STOCK,count));
        }
        List<Mount> fitted=new ArrayList<>();
        Map<Piece,Integer> used=new HashMap<>();
        for(String key:t.m_128461_("fitted").split(";")){
            Mount m=Mount.read(key);
            if(m==null||fitted.contains(m)||fitted.size()>=48)continue;
            if(used.merge(m.piece(),1,Integer::sum)<=stock.getOrDefault(m.piece(),0))fitted.add(m);
        }
        return new Rack(Collections.unmodifiableMap(stock),List.copyOf(fitted));
    }
    static Context context(Growth g,Anatomy a,Species trial){
        var legacy=FleshRules.account(g,a,trial);
        long mask=0;var blocked=new HashSet<String>();
        for(Form f:g.grafts){
            mask|=1L<<(FleshRules.site(f)-50);
            blocked.add("minecraft:"+f.id());
        }
        if(trial!=null&&legacy.preview()){
            blocked.add(trial.id());
            if(trial.legacy()!=Form.HUMAN)mask|=1L<<(FleshRules.site(trial.legacy())-50);
        }
        for(int i=50;i<80;i++)if(legacy.active()[i]){
            mask|=1L<<(i-50);blocked.add("minecraft:"+Form.values()[a.slots[i]].id());
        }
        return new Context(legacy.free(),mask,Set.copyOf(blocked));
    }
    static Context context(ServerPlayer p){return context(Kin.read(p),Loadout.read(p),WildBook.slot(p));}
    static String checkChange(Rack rack,Context old,Context next){
        State a=resolve(old,rack.fitted),b=resolve(next,rack.fitted);
        for(Mount m:a.active())if(!b.active().contains(m))return "先卸下"+m.piece().part().where(m.side())+" · "+b.suspended().get(m);
        return "";
    }
    static String preview(UUID id,Growth g,Anatomy a,Species trial){
        View v=views.get(id);return v==null?"":checkChange(v.rack,v.context,context(g,a,trial));
    }
    static String equipWhy(UUID id,Growth g,Anatomy a,Species trial,int slot,int choice){
        String why=FleshRules.equip(g,a,trial,slot,choice);
        if(slot<50||choice==0||!why.isEmpty())return why;
        var next=Anatomy.read(a.encode());next.equip(slot,choice);
        return preview(id,g,next,trial);
    }
    static String graftWhy(UUID id,Growth g,Anatomy a,Species trial,Form f){
        var why=FleshRules.graft(g,a,trial,f);if(!why.isEmpty())return why;
        Growth next=Growth.read(g.encode());next.grafts.add(f);
        return preview(id,next,a,trial);
    }
    static int free(UUID id,int fallback){var v=view(id);return v==null?fallback:v.plan.free();}
    static int after(UUID id,Growth g,Anatomy a,Species trial){
        var v=view(id);var c=context(g,a,trial);
        return v==null?c.free():resolve(c,v.rack.fitted).free();
    }
    static void sync(ServerPlayer p,String message){
        Rack r=read(p);Context c=context(p);State plan=resolve(c,r.fitted);boolean human=Morph.human(p);
        Species art=Species.ALL.get(learned(r.fitted,plan.active()));
        views.put(p.m_20148_(),new View(r,c,plan,human,message,art));
        var attrs=List.of(Attributes.f_22281_,Attributes.f_22284_,Attributes.f_22279_,Attributes.f_22283_,Attributes.f_22285_,Attributes.f_22276_,Attributes.f_22278_);
        for(int i=0;i<attrs.size();i++){
            var a=p.m_21051_(attrs.get(i));if(a==null)continue;
            if(a.m_22111_(MOD)!=null)a.m_22120_(MOD);
            if(human&&plan.gains()[i]!=0){
                var mod=new AttributeModifier(MOD,"fanshen.harvest",plan.gains()[i],i==2?AttributeModifier.Operation.MULTIPLY_BASE:AttributeModifier.Operation.ADDITION);
                // 读档先按已存上限装载当前血量。登录、化形时仍会移除旧值再按装备重算。
                if(i==5)a.m_22125_(mod);else a.m_22118_(mod);
            }
        }
        if(p.m_21223_()>p.m_21233_())p.m_21153_(p.m_21233_());
    }
    /** 击杀归属与万灵谱共享，分裂体、幻影与驯服宠物不再单独判断。 */
    static void mark(ServerPlayer p,LivingEntity victim){
        if(p.m_6084_()&&!p.m_7500_())victim.getPersistentData().m_128359_(TICKET,p.m_20148_().toString());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void drops(LivingDropsEvent e){
        var mob=e.getEntity();
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p)||!mob.getPersistentData().m_128461_(TICKET).equals(p.m_20148_().toString()))return;
        mob.getPersistentData().m_128473_(TICKET);
        var s=Species.find(mob.m_6095_());if(s==null||!s.playable())return;
        boolean same=WildBook.current(p.m_20148_())==s;
        int mark=mob.getPersistentData().m_128451_("fanshen.crown.v1");
        boolean squad=s.id().equals("twilightforest:knight_phantom");
        // 骑士一组有六名。每副铠甲掉一件，保留同形狩猎的额外机会。
        var batch=roll(s.id(),!squad&&s.boss()||mark>0,same,ThreadLocalRandom.current());
        if(squad&&!same&&batch.size()>1)batch=List.of(batch.get(0));
        if(!s.boss()&&mark==0&&!batch.isEmpty()){
            var counts=WildBook.data(p).m_128469_(KEY).m_128469_("stock");
            var owned=EnumSet.noneOf(Part.class);
            for(Part kind:POOLS.get(s.id()).pool())
                if(counts.m_128451_(new Piece(s.id(),kind).key())>0)owned.add(kind);
            batch=firstPair(batch,owned,ThreadLocalRandom.current());
        }
        // 第一次猎杀首领时不让两件相互排斥的整肢把借技锁死。重复讨伐优先补齐库存缺口。
        if(s.boss()||mark>0){
            var pool=new ArrayList<>(POOLS.get(s.id()).pool());
            var rack=read(p);Collections.shuffle(pool);
            pool.sort(Comparator.comparingInt(kind->rack.owned(new Piece(s.id(),kind))));
            var picks=new ArrayList<Piece>();
            if(batch.size()==1)picks.add(new Piece(s.id(),pool.get(0)));
            else for(Part a:pool){
                for(Part b:pool){
                    if(a==b)continue;
                    if((a.mask(0)&b.mask(b.bits.length-1))!=0)continue;
                    picks.add(new Piece(s.id(),a));picks.add(new Piece(s.id(),b));break;
                }
                if(!picks.isEmpty())break;
            }
            for(Part a:pool)if(picks.size()<batch.size()&&!picks.contains(new Piece(s.id(),a)))picks.add(new Piece(s.id(),a));
            if(picks.size()==batch.size())batch=picks;
        }
        for(Piece piece:batch){
            ItemStack stack=stack(piece);
            stack.m_41784_().m_128359_("owner",p.m_20148_().toString());
            var drop=new ItemEntity(p.m_9236_(),mob.m_20185_(),mob.m_20186_()+.25,mob.m_20189_(),stack);
            drop.m_6593_(Component.m_237113_("§6"+label(piece)));drop.m_20340_(true);
            e.getDrops().add(drop);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void collect(EntityItemPickupEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        ItemEntity drop=e.getItem();ItemStack stack=drop.m_32055_();Piece piece=parse(stack);
        if(piece==null)return;
        e.setCanceled(true);
        if(!drop.m_6084_()||p.m_5833_()||!p.m_6084_()||!p.m_20148_().toString().equals(stack.m_41783_().m_128461_("owner")))return;
        var data=WildBook.data(p);var root=data.m_128469_(KEY);var counts=root.m_128469_("stock");
        int n=Math.max(0,counts.m_128451_(piece.key()));
        if(n<STOCK){
            counts.m_128405_(piece.key(),n+1);root.m_128365_("stock",counts);
            root.m_128359_("fresh",piece.donor());
            data.m_128365_(KEY,root);WildBook.store(p,data);sync(p,"");
        }else p.m_6756_(2);
        drop.m_146870_();
        PairNotice notice=n==0?PairNotice.pickup(piece,view(p.m_20148_())):null;
        boolean pair=notice!=null&&notice.firstPair();
        p.m_6330_(SoundEvents.f_11871_,SoundSource.PLAYERS,pair?.82f:.43f,pair?1.91f:n==0?1.49f:1.23f);
        if(pair)p.m_284548_().m_8767_(net.minecraft.core.particles.ParticleTypes.f_175830_,p.m_20185_(),p.m_20186_()+.82,p.m_20189_(),18,.41,.53,.41,.05);
        // 拾取只报信，不打开万灵谱或改动在身部位。
        if(notice!=null)Morph.tell(p,notice.text());
        else{
            String summary=n>=STOCK?"  已满，转为 2 经验":"  ×"+(n+1);
            p.m_5661_(Component.m_237113_("§6"+label(piece)+summary),true);
        }
    }
    static Species art(UUID id){
        View v=view(id);return v==null||!v.human?null:v.art;
    }
    static void act(ServerPlayer p,Intent req){
        if(!p.m_6084_()||p.m_5833_())return;
        if(!Morph.human(p)){sync(p,"请先恢复人形");return;}
        var r=read(p);var c=context(p);var m=req.mount;
        if(m==null||m.mask()==0||!m.piece().valid()||req.remove&&req.select)return;
        List<Mount> fitted=new ArrayList<>(r.fitted);
        if(req.select){
            var change=OrganSelection.switchTo(c,fitted,m);
            if(!change.allowed()){sync(p,change.reason());return;}
            fitted=change.order();
        }else if(req.remove){
            if(!fitted.remove(m)){sync(p,"该部位已卸下");return;}
        }else{
            String why=OrganSelection.fitReason(c,resolve(c,fitted),m,r.owned(m.piece()),r.spare(m.piece()));
            if(!why.isEmpty()){sync(p,why);return;}
            fitted.add(m);
        }
        var t=WildBook.data(p);var detail=t.m_128469_(KEY);
        var encoded=new StringJoiner(";");for(Mount el:fitted)encoded.add(el.key());
        detail.m_128359_("fitted",encoded.toString());t.m_128365_(KEY,detail);WildBook.store(p,t);
        Species was=art(p.m_20148_());
        sync(p,(req.select?"切换借技 ":req.remove?"已卸下 ":"已移植 ")+label(m.piece()));
        Species now=art(p.m_20148_());
        // switchTo 已按服务端实际装配排除重复切换，不能依赖可能过期的界面缓存计数。
        if(req.select&&now!=null&&now.id().equals(m.piece().donor())){
            var tag=WildBook.data(p);String k="fanshen.trails.swaps";tag.m_128405_(k,tag.m_128451_(k)+1);WildBook.store(p,tag);
        }
        if(now!=was&&now!=null)Morph.tell(p,"§6人形借技  §f"+now.name()+" · "+now.art()+"    按等号或鼠标侧键 5");
        p.m_6330_(SoundEvents.f_11871_,SoundSource.PLAYERS,.52f,req.remove?.85f:1.25f);
    }
    static boolean has(ServerPlayer p,Part part){
        var v=view(p.m_20148_());return v!=null&&v.human&&p.m_6084_()&&!p.m_5833_()&&v.plan.has(part);
    }
    static boolean ready(ServerPlayer p,Part kind,int ticks){
        var t=WildBook.data(p);String key=KEY+".cool."+kind.name();long now=p.m_9236_().m_46467_();
        if(t.m_128454_(key)>now)return false;
        t.m_128356_(key,now+ticks);WildBook.store(p,t);return true;
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        var id=p.m_20148_();
        Intent cmd=requests.get(id);
        // 先发布新视图，再允许下一次操作，避免界面误把取走请求当成操作完成。
        if(cmd!=null)try{act(p,cmd);}finally{requests.remove(id,cmd);}
        if(p.f_19797_%20!=0)return;
        if(has(p,Part.EYE)||has(p,Part.HEAD))p.m_7292_(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.f_19611_,225,0,false,false,false));
        if(p.m_20069_()&&(has(p,Part.GILL)||has(p,Part.LUNG)))p.m_7292_(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.f_19608_,42,0,false,false,false));
        if(has(p,Part.WING)&&!p.m_6144_()&&!p.m_20096_())p.m_7292_(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.f_19591_,28,0,false,false,false));
        if(has(p,Part.LIVER)&&p.m_21023_(net.minecraft.world.effect.MobEffects.f_19614_)&&ready(p,Part.LIVER,240))p.m_21195_(net.minecraft.world.effect.MobEffects.f_19614_);
        if(has(p,Part.GUT)&&p.m_21023_(net.minecraft.world.effect.MobEffects.f_19612_)&&ready(p,Part.GUT,240))p.m_21195_(net.minecraft.world.effect.MobEffects.f_19612_);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void feed(LivingDeathEvent e){
        if(!(e.getEntity() instanceof Enemy)||!(e.getSource().m_7639_() instanceof ServerPlayer p))return;
        if(has(p,Part.HEART)&&p.m_21223_()<p.m_21233_()&&ready(p,Part.HEART,160))p.m_5634_(2);
        if(has(p,Part.MOUTH)&&e.getSource().m_276093_(net.minecraft.world.damagesource.DamageTypes.f_268464_)&&p.m_36324_().m_38702_()<20&&ready(p,Part.MOUTH,120))p.m_36324_().m_38707_(1,.2f);
    }
    @SubscribeEvent public static void meal(LivingEntityUseItemEvent.Finish e){
        if(e.getEntity() instanceof ServerPlayer p&&e.getItem().m_41720_().m_41472_()&&has(p,Part.STOMACH)&&ready(p,Part.STOMACH,160))p.m_36324_().m_38707_(1,.4f);
    }
    @SubscribeEvent public static void land(LivingFallEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&has(p,Part.FOOT))e.setDamageMultiplier(e.getDamageMultiplier()*.75f);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void lash(LivingDamageEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&e.getSource().m_7640_() instanceof Mob m&&m instanceof Enemy&&e.getAmount()>0&&has(p,Part.TAIL)&&ready(p,Part.TAIL,100))m.m_147240_(1.45,p.m_20185_()-m.m_20185_(),p.m_20189_()-m.m_20189_());
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        UUID id=e.getEntity().m_20148_();views.remove(id);requests.remove(id);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){views.clear();requests.clear();}
    private Harvest(){}
}
