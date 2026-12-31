package fanshen;

import java.util.UUID;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod("fanshen")
public final class Morph {
    static final Appearance VIEW=new LocalAppearance();
    private static final String KEY="fanshen.progress.v1";
    private static final UUID BONUS=UUID.fromString("7572a1c8-2117-42e1-ace9-5f205afc3b7a");
    public Morph() { MinecraftForge.EVENT_BUS.register(this); }

    static EntityType<?> type(Form f) {
        return switch(f) {
            case ZOMBIE -> EntityType.f_20501_;
            case SPIDER -> EntityType.f_20479_;
            case COW -> EntityType.f_20557_;
            case WOLF -> EntityType.f_20499_;
            case RABBIT -> EntityType.f_20517_;
            case CHICKEN -> EntityType.f_20555_;
            case IRON_GOLEM -> EntityType.f_20460_;
            default -> null;
        };
    }
    static Progress load(ServerPlayer p) {
        return Progress.decode(p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG).m_128461_(KEY));
    }
    static void save(ServerPlayer p,Progress state) {
        CompoundTag root=p.getPersistentData();
        CompoundTag keep=root.m_128469_(Player.PERSISTED_NBT_TAG);
        keep.m_128359_(KEY,state.encode());
        VIEW.update(p.m_20148_(),state);
        root.m_128365_(Player.PERSISTED_NBT_TAG,keep);
    }
    static void tell(ServerPlayer p,String text) {
        p.m_5661_(Component.m_237113_(text),false);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void kill(LivingDeathEvent event) {
        if(!(event.getSource().m_7639_() instanceof ServerPlayer p)) return;
        if(p.m_5833_()||event.getEntity() instanceof net.minecraft.world.entity.TamableAnimal pet&&pet.m_21824_())return;
        Kin.hunt(p,event.getEntity());
        for(Form f:Form.values()) {
            if(type(f)!=event.getEntity().m_6095_()) continue;
            Progress state=load(p);
            Loadout.harvest(p,f);
            if(state.unlock(f)) {
                save(p,state);
                tell(p,"已解锁"+f.title+"。按 G 变成同类再狩猎，可取永久移植部位。");
            }
            return;
        }
    }
    static void bonus(ServerPlayer p,Attribute a,double amount,AttributeModifier.Operation op) {
        AttributeInstance stat=p.m_21051_(a);
        if(stat==null) return;
        if(stat.m_22111_(BONUS)!=null) stat.m_22120_(BONUS);
        if(amount!=0) stat.m_22118_(new AttributeModifier(BONUS,"fanshen",amount,op));
    }
    static boolean human(ServerPlayer p){
        return load(p).active==Form.HUMAN&&WildBook.data(p).m_128461_(WildBook.ACTIVE).isEmpty();
    }
    static void apply(ServerPlayer p,Form f) {
        Growth g=Kin.read(p);
        Kin.cache.put(p.m_20148_(),g);
        boolean human=f==Form.HUMAN&&WildBook.data(p).m_128461_(WildBook.ACTIVE).isEmpty();
        Homebound.apply(p,g,human);
        Loadout.apply(p,human);
        bonus(p,Attributes.f_22281_,human?g.damage():f.damage,AttributeModifier.Operation.ADDITION);
        bonus(p,Attributes.f_22279_,human?g.speed()+PathPower.speed(g.training)+FleshRules.pace(g):f.speed,AttributeModifier.Operation.MULTIPLY_BASE);
        bonus(p,Attributes.f_22284_,human?g.armor()+FleshRules.plate(g)+PathPower.armor(g.training,Homebound.pieces(p)):f.armor,AttributeModifier.Operation.ADDITION);
        bonus(p,Attributes.f_22278_,human?.6*g.power(Form.IRON_GOLEM):f==Form.IRON_GOLEM?0.6:0,AttributeModifier.Operation.ADDITION);
        bonus(p,Attributes.f_22283_,human?FleshRules.tempo(g):0,AttributeModifier.Operation.ADDITION);
        VIEW.update(p.m_20148_(),load(p));
        boolean changed=VIEW.lookup(p.m_20148_())!=f;
        VIEW.publish(p.m_20148_(),f);
        if(changed && !human) {
            for(var mob:p.m_9236_().m_45976_(net.minecraft.world.entity.Mob.class,p.m_20191_().m_82400_(48)))
                if(mob.m_5448_()==p && Kin.same(p,mob)) {
                    mob.m_6710_(null);
                    mob.m_21573_().m_26573_();
                }
        }
    }
    private static void move(Player p,boolean jump) {
        Form f=VIEW.lookup(p.m_20148_());
        Growth g=f==Form.HUMAN&&WildBook.current(p.m_20148_())==null?Kin.cache.get(p.m_20148_()):null;
        if(g!=null && g.power(Form.SPIDER)==0 && g.power(Form.CHICKEN)==0 && !jump) return;
        if(g==null && f!=Form.SPIDER && f!=Form.CHICKEN && f!=Form.RABBIT) return;
        if(p.m_5833_() || p.m_20159_() || p.m_20069_() ||
           p.m_20077_() || p.m_21255_() || p.m_150110_().f_35935_) return;
        var v=p.m_20184_();
        if(p.m_6144_()){
            // 松开前进键时水平碰撞标记会消失。仅用躯干附近的实体方块判定抓附，排除脚下与头顶。
            if(!p.m_20096_()&&!jump&&(f==Form.SPIDER||g!=null&&g.power(Form.SPIDER)>0)){
                var b=p.m_20191_();
                var grip=new net.minecraft.world.phys.AABB(b.f_82288_-.07,b.f_82289_+.12,b.f_82290_-.07,
                    b.f_82291_+.07,b.f_82292_-.12,b.f_82293_+.07);
                if(p.m_9236_().m_186434_(p,grip).iterator().hasNext()){
                    p.m_20334_(v.f_82479_,0,v.f_82481_);p.f_19789_=0;
                }
            }
            return;
        }
        double y=g!=null?g.vertical(v.f_82480_,p.f_19862_,jump):f.vertical(v.f_82480_,p.f_19862_,jump);
        if(y!=v.f_82480_) p.m_20334_(v.f_82479_,y,v.f_82481_);
        if((g!=null && (g.power(Form.CHICKEN)>0 || (p.f_19862_ && g.power(Form.SPIDER)>0))) || f==Form.CHICKEN || (f==Form.SPIDER && p.f_19862_)) p.f_19789_=0;
    }
    @SubscribeEvent public void tick(net.minecraftforge.event.TickEvent.PlayerTickEvent e) {
        if(e.phase==net.minecraftforge.event.TickEvent.Phase.END) move(e.player,false);
    }
    @SubscribeEvent public void jump(net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent e) {
        if(e.getEntity() instanceof Player p) move(p,true);
    }
    @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if(e.getEntity() instanceof ServerPlayer p) apply(p,load(p).active);
    }
    @SubscribeEvent public void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if(e.getEntity() instanceof ServerPlayer p) apply(p,load(p).active);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if(e.getEntity() instanceof ServerPlayer p) { Loadout.cache.remove(p.m_20148_()); VIEW.forget(p.m_20148_()); Kin.cache.remove(p.m_20148_()); }
    }
    @SubscribeEvent public void register(RegisterCommandsEvent event) {
        var root=LiteralArgumentBuilder.<CommandSourceStack>literal("fanshen").executes(ctx->{
            ServerPlayer p=ctx.getSource().m_81375_();
            Progress state=load(p);
            StringBuilder text=new StringBuilder("当前形态 "+state.active.title+"，可选");
            for(Form f:state.known) text.append(" ").append(f.title).append("(").append(f.id()).append(")");
            tell(p,text.toString());
            return 1;
        });
        for(Form f:Form.values()) root.then(LiteralArgumentBuilder.<CommandSourceStack>literal(f.id()).executes(ctx->{
            ServerPlayer p=ctx.getSource().m_81375_();
            Progress state=load(p);
            if(!state.choose(f)) { tell(p,"尚未解锁，请先击杀"+f.title); return 0; }
            WildBook.select(p,f==Form.HUMAN?null:Species.ALL.get("minecraft:"+f.id()));

            return 1;
        }));
        root.then(LiteralArgumentBuilder.<CommandSourceStack>literal("growth").executes(ctx->Kin.status(ctx.getSource().m_81375_())));
        var graft=LiteralArgumentBuilder.<CommandSourceStack>literal("graft");
        for(Form f:Form.values()) if(f!=Form.HUMAN)
            graft.then(LiteralArgumentBuilder.<CommandSourceStack>literal(f.id()).executes(ctx->Kin.graft(ctx.getSource().m_81375_(),f)));
        root.then(graft);
        root.then(LiteralArgumentBuilder.<CommandSourceStack>literal("exchange").then(
            com.mojang.brigadier.builder.RequiredArgumentBuilder.<CommandSourceStack,Integer>argument(
                "target",com.mojang.brigadier.arguments.IntegerArgumentType.integer()).executes(ctx->{
                    Kin.exchange(ctx.getSource().m_81375_(),ctx.getArgument("target",Integer.class));
                    return 1;
                })));
        Loadout.commands(root);
        event.getDispatcher().register(root);
    }
}
