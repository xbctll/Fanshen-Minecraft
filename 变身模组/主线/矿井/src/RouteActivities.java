package fanshen.mine;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** 只记生存过程中做过的事。移动、换招和行动组合只跨相邻采样，不跨死亡或换维度。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class RouteActivities {
    static final String PREFIX="fanshen.trails.";
    private static final Map<UUID,Run> runs=new HashMap<>();
    private static final Set<String> KNIGHTS=Set.of("twilightforest:knightmetal_sword","twilightforest:knightmetal_axe","twilightforest:knightmetal_pickaxe");
    private static final Set<String> BOWLS=Set.of("minecraft:mushroom_stew","minecraft:rabbit_stew","minecraft:beetroot_soup",
        "minecraft:suspicious_stew","twilightforest:meef_stroganoff");
    private static final ResourceLocation CONDUIT=new ResourceLocation("minecraft","conduit_power");
    private static final class Run {
        double climb=Double.NaN,high=Double.NaN,rideX,rideZ;
        boolean wet;
        long glide=-1,stalk=-1,mirror=-1;
        int anchorCharge;
        int loans,lastMirror;
        boolean primed;
        String previous="";
        UUID ridden;
        BlockPos anchor;
        String fit;
    }
    private static boolean valid(ServerPlayer p){
        return p.m_6084_()&&!p.m_5833_()&&!p.m_7500_();
    }
    private static Run state(ServerPlayer p){return runs.computeIfAbsent(p.m_20148_(),id->new Run());}
    private static void mark(ServerPlayer p,String name){
        var t=JourneyData.data(p);String key=PREFIX+"feat_"+name;
        if(t.m_128451_(key)!=0)return;
        t.m_128405_(key,1);JourneyData.save(p,t);
    }
    private static String item(ItemStack stack){
        return String.valueOf(ForgeRegistries.ITEMS.getKey(stack.m_41720_()));
    }
    private static String block(ServerPlayer p,BlockPos at){
        return String.valueOf(ForgeRegistries.BLOCKS.getKey(p.m_9236_().m_8055_(at).m_60734_()));
    }
    private static boolean recent(long now,long earlier,int limit){return earlier>=0&&now>=earlier&&now-earlier<=limit;}

    private static void movement(ServerPlayer p,CompoundTag tag,Run r,long tick){
        double y=p.m_20186_();
        if(p.m_20069_()){
            if(!r.wet&&r.high-y>=4)mark(p,"splash");
            r.high=Double.NaN;r.wet=true;
            if(tag.m_128451_(PREFIX+"feat_conduit")==0){
                var effect=ForgeRegistries.MOB_EFFECTS.getValue(CONDUIT);
                if(effect!=null&&p.m_21023_(effect))mark(p,"conduit");
            }
        }else{
            r.wet=false;
            if(p.m_20096_()||p.m_20159_()||p.m_21255_())r.high=y;
            else if(Double.isNaN(r.high)||y>r.high)r.high=y;
        }
        var ride=p.m_20202_();
        if(ride instanceof Strider||ride instanceof AbstractMinecart||ride instanceof Boat){
            if(!ride.m_20148_().equals(r.ridden)){
                r.ridden=ride.m_20148_();r.rideX=p.m_20185_();r.rideZ=p.m_20189_();
            }else{
                double d=Math.hypot(p.m_20185_()-r.rideX,p.m_20189_()-r.rideZ);
                if(ride instanceof Strider&&d>=12)mark(p,"ride_distance");
                if(ride instanceof AbstractMinecart&&d>=10)mark(p,"rail");
                if(ride instanceof Boat&&d>=20)mark(p,"river");
            }
        }else r.ridden=null;
        if(p.m_21255_()){
            if(r.glide<0)r.glide=tick;
            else if(tick-r.glide>=40)mark(p,"glide");
        }else r.glide=-1;
        if(p.f_19862_&&!p.m_20159_()&&tag.m_128461_("fanshen.progress.v1").startsWith("spider|")){
            if(Double.isNaN(r.climb)||y<r.climb)r.climb=y;
            else if(y-r.climb>=4)mark(p,"wall");
        }else if(!p.m_6144_()||p.m_20096_())r.climb=Double.NaN;
        var scene=ShadowArt.scene(p.m_20148_());
        if(scene!=null&&recent(tick,scene.start(),5)&&Math.hypot(p.m_20185_()-scene.x(),p.m_20189_()-scene.z())>=4)
            mark(p,"dash");
        var world=p.m_9236_().m_46472_();
        if(world==Level.f_46428_){
            if(!tag.m_128441_(PREFIX+"feat_portal")&&p.m_9236_().m_8055_(p.m_20183_()).m_60734_() instanceof net.minecraft.world.level.block.NetherPortalBlock)mark(p,"portal");
        }
        if(world==Level.f_46430_){
            if(!tag.m_128441_(PREFIX+"feat_rift")&&item(p.m_21205_()).equals("alexsmobs:dimensional_carver"))mark(p,"rift");
            if(!tag.m_128441_(PREFIX+"feat_quiver")&&p.m_21205_().m_41720_() instanceof ProjectileWeaponItem&&!p.m_6298_(p.m_21205_()).m_41619_())mark(p,"quiver");
            if(!tag.m_128441_(PREFIX+"feat_outer")&&Math.hypot(p.m_20185_(),p.m_20189_())>=950)mark(p,"outer");
            if(p.m_20202_()!=null&&"alexsmobs:endergrade".equals(String.valueOf(
                ForgeRegistries.ENTITY_TYPES.getKey(p.m_20202_().m_6095_()))))mark(p,"float");
        }
        if(y<0&&p.m_6144_()&&p.m_20096_()&&tag.m_128451_(PREFIX+"feat_hush")==0&&block(p,p.m_20183_().m_7495_()).endsWith("_wool"))mark(p,"hush");
        if(world==Level.f_46429_&&r.anchor!=null){
            var pos=r.anchor;r.anchor=null;
            var at=p.m_9236_().m_8055_(pos);
            if(at.m_60734_() instanceof RespawnAnchorBlock&&at.m_61143_(RespawnAnchorBlock.f_55833_)>r.anchorCharge)mark(p,"anchor");
        }
    }
    private static void equipment(ServerPlayer p,CompoundTag tag){
        var r=state(p);String raw=tag.m_128469_("fanshen.harvest.v1").m_128461_("fitted");
        if(tag.m_128451_(PREFIX+"swaps")>=2)mark(p,"wear_switch");
        if(!raw.equals(r.fit)){
            r.fit=raw;int mask=0;var all=new HashMap<String,Set<String>>();
            for(String entry:raw.split(";")){
                int slash=entry.lastIndexOf('/'),at=entry.lastIndexOf('@');
                if(slash<0||at<=slash+1||at+2!=entry.length())continue;
                String kind=entry.substring(slash+1,at);int side=entry.charAt(at+1)-'0';
                all.computeIfAbsent(entry.substring(0,slash),key->new HashSet<>()).add(kind);
                if(kind.equals("DIGIT"))side/=5;
                else if(!kind.equals("PALM")&&!kind.equals("ARM"))continue;
                if(side>=0&&side<=1)mask|=1<<side;
            }
            if(mask==3)mark(p,"hands");
            if(all.values().stream().filter(v->v.size()>=2).count()>=2)mark(p,"wear_two");
        }
        if(tag.m_128451_(PREFIX+"feat_provisions")==0){
            boolean full=false,fruit=false,stew=false;
            for(int j=0;j<9;j++){
                var stack=p.m_150109_().m_8020_(j);
                if(stack.m_41619_())continue;
                String id=item(stack);
                if(id.equals("minecraft:golden_apple")||id.equals("minecraft:enchanted_golden_apple"))fruit=true;
                else if(BOWLS.contains(id))stew=true;
                else if(stack.m_41720_().m_41472_())full=true;
            }
            if(full&&fruit&&stew)mark(p,"provisions");
        }
        var off=p.m_21206_();
        if(!tag.m_128441_(PREFIX+"feat_offhand")&&(off.m_41720_() instanceof ShieldItem||item(off).equals("minecraft:totem_of_undying")))mark(p,"offhand");
        if(Shaft.inside(p.m_9236_())){
            if(item(off).equals("minecraft:torch"))mark(p,"torch");
            if(tag.m_128451_(Delve.BOONS)!=0)mark(p,"boon");
            if(Integer.bitCount(tag.m_128451_(Delve.BOONS))>=2)mark(p,"duo_boon");
            if(tag.m_128451_(Delve.PHASE)>=1&&tag.m_128451_(Delve.PATH)>=7)mark(p,"path");
            int run=tag.m_128451_(Delve.RUN);
            if(run>0&&tag.m_128451_(Delve.HIDDEN)==run)mark(p,"cache");
        }
        if(!tag.m_128441_(PREFIX+"feat_chord")||!tag.m_128441_(PREFIX+"feat_pair_guard")||
            !tag.m_128441_(PREFIX+"feat_pair_rush")||!tag.m_128441_(PREFIX+"feat_pair_salve")||
            !tag.m_128441_(PREFIX+"feat_pair_lantern")){
            int records=0;
            for(var resonance:Resonance.ORDER)if(tag.m_128454_(resonance.key)>0){
                records++;mark(p,"pair_"+resonance.name().toLowerCase(Locale.ROOT));
            }
            if(records>0)mark(p,"chord");
            if(records>1)mark(p,"chords");
        }
        if(p.m_9236_().m_46472_()==Level.f_46428_){
            if(tag.m_128471_(JourneyData.P+"done.56")&&!tag.m_128441_(PREFIX+"feat_signal")){
                String held=item(p.m_21205_());
                if(held.equals("minecraft:ender_pearl")||held.equals("minecraft:amethyst_shard"))mark(p,"signal");
            }
            if(tag.m_128451_(JourneyData.P+"dragon")>=2&&!tag.m_128441_(PREFIX+"feat_dragonfall")){
                for(int i=0;i<p.m_150109_().m_6643_();i++)if(item(p.m_150109_().m_8020_(i)).equals("minecraft:dragon_breath")){
                    mark(p,"dragonfall");break;
                }
            }
        }
        if(p.m_9236_().m_46472_()==Level.f_46430_&&tag.m_128451_(VoidArena.PACT)>0&&!tag.m_128441_(PREFIX+"feat_friend"))
            for(var ally:p.m_9236_().m_45976_(Mob.class,p.m_20191_().m_82400_(16)))if(
                ally.m_6084_()&&ally.getPersistentData().m_128461_(VoidArena.HOST).equals(p.m_20148_().toString())&&
                p.m_20280_(ally)<=256&&p.m_142582_(ally)){mark(p,"friend");break;}
        int letters=tag.m_128451_("fanshen.relay.read")&255;
        if(letters==255&&!tag.m_128441_(PREFIX+"feat_eight_letters"))mark(p,"eight_letters");
    }
    private static void skills(ServerPlayer p,CompoundTag tag,Run r,long tick){
        int current=tag.m_128451_(PREFIX+"counter"),loan=tag.m_128451_("fanshen.bestiary.borrowed");
        if(r.primed){
            if(current>r.lastMirror)r.mirror=tick;
            if(loan>r.loans){
                String name=lastPair(tag);
                if(!name.isBlank()&&!r.previous.isEmpty()&&!name.equals(r.previous)&&recent(tick,r.stalk,600))
                    mark(p,"dual");
                // 旧档七件永久移植后，两个完整借技组合不可能同时装下。
                // 让玩家分开装、实际出招，仍需不同物种。过去的总次数不能拿来补记。
                if(!name.isEmpty()&&LegacySlots.read(tag.m_128461_("fanshen.growth.v1")).onePairOnly()){
                    String old=tag.m_128461_(PREFIX+"legacy.loan");
                    if(!old.equals(name)){
                        if(!old.isEmpty()){
                            mark(p,"wear_two");
                            int count=1+tag.m_128451_(PREFIX+"legacy.changes");
                            tag.m_128405_(PREFIX+"legacy.changes",Math.min(2,count));
                            if(count>=2)mark(p,"wear_switch");
                        }
                        tag.m_128359_(PREFIX+"legacy.loan",name);
                        JourneyData.save(p,tag);
                    }
                }
                r.stalk=tick;r.previous=name;
            }
        }
        r.primed=true;r.lastMirror=current;r.loans=loan;
    }
    static String lastPair(CompoundTag t){
        var seen=new HashMap<String,String>();String name="";
        for(String s:t.m_128469_("fanshen.harvest.v1").m_128461_("fitted").split(";")){
            int slash=s.lastIndexOf('/'),at=s.lastIndexOf('@');if(slash<=0||at<=slash+1)continue;
            String who=s.substring(0,slash),part=s.substring(slash+1,at),old=seen.putIfAbsent(who,part);
            if(old!=null&&!part.equals(old))name=who;
        }
        return name;
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        if(!valid(p)){runs.remove(p.m_20148_());return;}
        if(p.f_19797_%4!=0)return;
        var r=state(p);var t=JourneyData.data(p);long now=p.m_9236_().m_46467_();
        movement(p,t,r,now);skills(p,t,r,now);
        if(p.f_19797_%20==0)equipment(p,t);
    }
    private static void smoke(ServerPlayer p,BlockPos at){
        if(p.m_9236_().m_8055_(at).m_60734_() instanceof BeehiveBlock&&CampfireBlock.m_51248_(p.m_9236_(),at))mark(p,"smoke");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void fireball(AttackEntityEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&valid(p)&&e.getTarget() instanceof LargeFireball ball
            &&ball.m_19749_() instanceof Ghast&&ball.m_6084_()&&p.m_20280_(ball)<36)mark(p,"reflect");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void guardItem(PlayerInteractEvent.RightClickBlock e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!valid(p)||e.getHand()!=InteractionHand.MAIN_HAND
            ||p.m_20275_(e.getPos().m_123341_()+.5,e.getPos().m_123342_()+.5,e.getPos().m_123343_()+.5)>36)return;
        var at=p.m_9236_().m_8055_(e.getPos());
        if(at.m_60734_() instanceof BeehiveBlock)smoke(p,e.getPos());
        if(p.m_9236_().m_46472_()!=Level.f_46429_||!item(e.getItemStack()).equals("minecraft:glowstone"))return;
        if(at.m_60734_() instanceof RespawnAnchorBlock){var r=state(p);r.anchor=e.getPos();r.anchorCharge=at.m_61143_(RespawnAnchorBlock.f_55833_);}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void build(BlockEvent.EntityPlaceEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!valid(p))return;
        var placed=ForgeRegistries.BLOCKS.getKey(e.getPlacedBlock().m_60734_());if(placed==null)return;
        var world=p.m_9236_().m_46472_();String type=placed.toString();
        if(e.getPlacedBlock().m_60734_() instanceof BeehiveBlock)smoke(p,e.getPos());
        if(type.equals("minecraft:lantern")&&block(p,e.getPos().m_7494_()).equals("minecraft:chain"))mark(p,"hung");
        if(world==Level.f_46430_&&p.m_6144_())mark(p,"bridge");
        if(world==Level.f_46429_&&type.equals("minecraft:ender_chest"))mark(p,"depot");
        if(world==Level.f_46428_){
            if(type.equals("minecraft:chorus_flower"))mark(p,"garden");
            if(placed.m_135827_().equals("twilightforest")&&placed.m_135815_().endsWith("_trophy")){
                mark(p,"exhibit");
                if(placed.m_135815_().endsWith("_wall_trophy"))mark(p,"wall_mount");
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void trade(TradeWithVillagerEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&valid(p)&&e.getAbstractVillager() instanceof Villager v
            &&"minecraft:cleric".equals(String.valueOf(ForgeRegistries.VILLAGER_PROFESSIONS.getKey(v.m_7141_().m_35571_()))))
            mark(p,"cleric");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void barter(PlayerInteractEvent.EntityInteract e){
        if(e.getEntity() instanceof ServerPlayer p&&valid(p)&&!p.m_6144_()&&e.getHand()==InteractionHand.MAIN_HAND&&
            e.getTarget() instanceof Piglin mob&&!mob.m_6162_()&&mob.m_6084_()&&p.m_20280_(mob)<=25&&
            item(e.getItemStack()).equals("minecraft:gold_ingot"))mark(p,"barter");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void repair(AnvilRepairEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&valid(p)&&!e.getOutput().m_41619_()
            &&e.getOutput().m_41720_()==e.getLeft().m_41720_()&&e.getOutput().m_41773_()<e.getLeft().m_41773_())
            mark(p,"repair");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void tipped(ArrowLooseEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&valid(p)&&e.hasAmmo()&&e.getCharge()>=5&&
          item(p.m_6298_(e.getBow())).equals("minecraft:tipped_arrow"))mark(p,"potion_arrow");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void crystal(ProjectileImpactEvent e){
        if(e.getProjectile() instanceof AbstractArrow arrow&&arrow.m_19749_() instanceof ServerPlayer p&&valid(p)&&
            p.m_9236_().m_46472_()==Level.f_46430_&&e.getRayTraceResult() instanceof EntityHitResult hit&&hit.m_82443_() instanceof EndCrystal)
            mark(p,"crystal_shot");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void meal(LivingEntityUseItemEvent.Finish e){
        if(e.getEntity() instanceof ServerPlayer p&&valid(p)&&VoidArena.fights.containsKey(p.m_20148_())&&e.getItem().m_41720_().m_41472_())
            mark(p,"dragon_food");
    }
    private static boolean hostile(LivingEntity m,ServerPlayer p){return m instanceof Enemy&&!p.m_7307_(m)&&!m.m_7307_(p);}
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void hurt(LivingDamageEvent e){
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p)||!valid(p)||e.getAmount()<=0||!hostile(e.getEntity(),p))return;
        var m=e.getEntity();var r=state(p);long now=p.m_9236_().m_46467_();
        skills(p,JourneyData.data(p),r,now);
        boolean melee=e.getSource().m_276093_(DamageTypes.f_268464_)&&e.getSource().m_7640_()==p;
        var hand=item(p.m_21205_());
        // 旧形态与万灵谱使用不同的存档键。借技追击沿用五秒窗口，重登时重新取基线。
        var tag=JourneyData.data(p);
        String form=tag.m_128461_("fanshen.progress.v1").startsWith("zombie|")
            ?"minecraft:zombie":tag.m_128461_("fanshen.bestiary.form");
        var chest=p.m_6844_(EquipmentSlot.CHEST);
        var strike=new RouteDeeds.Hit(hand,item(chest),item(p.m_6844_(EquipmentSlot.HEAD)),
            item(p.m_6844_(EquipmentSlot.FEET)),form,String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(m.m_6095_())),
            tag.m_128469_("fanshen.harvest.v1").m_128461_("fitted"),melee,
            e.getSource().m_7640_() instanceof AbstractArrow,p.m_20069_(),
            p.m_9236_().m_46472_()==Level.f_46429_,p.m_9236_().m_46472_()==Level.f_46430_,
            recent(now,r.stalk,100),chest.m_41782_()&&chest.m_41783_().m_128441_("Trim"));
        for(String feat:RouteDeeds.strike(strike))mark(p,feat);
        if(!JourneyData.data(p).m_128441_(PREFIX+"feat_relic")&&Relics.mask(p)!=0)mark(p,"relic");
        if(Relay.runs.containsKey(p.m_20148_())&&Relay.runs.get(p.m_20148_()).foe==m){
            mark(p,"courier");
            if(e.getSource().m_7640_() instanceof Projectile)mark(p,"relay_shot");
            if(m instanceof Witch&&melee)mark(p,"witch_blade");
        }
        if(m instanceof Spider&&e.getSource().m_7640_() instanceof AbstractArrow)mark(p,"web_arrow");
        if(melee&&recent(now,r.mirror,100)&&now>r.mirror)mark(p,"mirror_blade");
        if(melee&&KNIGHTS.contains(hand))mark(p,"knight");
        if((hand.equals("twilightforest:twilight_scepter")||hand.equals("twilightforest:lifedrain_scepter"))&&!melee)mark(p,"wand");
        if(m instanceof EndWyrm&&recent(now,r.stalk,100))mark(p,"dragon_loan");
        if(m instanceof EndWyrm&&melee&&m.m_21223_()<=m.m_21233_()*.32f)mark(p,"last_cut");
        if(melee&&m instanceof Vindicator)mark(p,"axe_duel");
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer player){runs.remove(player.m_20148_());return;}
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p)||!valid(p)||!hostile(e.getEntity(),p))return;
        var m=e.getEntity();var direct=e.getSource().m_7640_();
        if(m instanceof Spider&&Shaft.inside(p.m_9236_()))mark(p,"pit_venom");
        if(m instanceof Vindicator&&direct instanceof Projectile)mark(p,"axe_shot");
        if(m instanceof Pillager&&m.m_6844_(EquipmentSlot.HEAD).m_41720_() instanceof BannerItem)mark(p,"captain");
        var relay=Relay.runs.get(p.m_20148_());
        if(relay!=null&&relay.foe==m&&relay.stage==relay.order.length-1&&
            (JourneyData.data(p).m_128451_("fanshen.relay.read")&(1<<relay.page))!=0)mark(p,"replay");
    }
    private static void reseed(PlayerEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            runs.remove(p.m_20148_());
            if(valid(p))skills(p,JourneyData.data(p),state(p),p.m_9236_().m_46467_());
        }
    }
    @SubscribeEvent public static void join(PlayerEvent.PlayerLoggedInEvent e){reseed(e);}
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){reseed(e);}
    @SubscribeEvent public static void world(PlayerEvent.PlayerChangedDimensionEvent e){
        reseed(e);
        if(e.getEntity() instanceof ServerPlayer p&&valid(p)&&e.getTo()==Level.f_46430_&&JourneyData.data(p).m_128451_(JourneyData.P+"dragon")>0)
            mark(p,"return_end");
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){runs.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){runs.clear();}
    private RouteActivities(){}
}
