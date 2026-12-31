package fanshen.mine;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;
import static fanshen.mine.FaunaRules.*;
import static fanshen.mine.RealmFauna.*;

/** 每人同时只维持一场相遇。沿用原有遗迹与天然地面，不改方块，不给远处区块加票。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class FaunaEncounters {
    private static final Map<UUID,Visit> visits=new HashMap<>();
    static String item(ItemStack stack){
        var id=ForgeRegistries.ITEMS.getKey(stack.m_41720_());
        return id!=null&&id.m_135827_().equals("minecraft")?id.m_135815_():"";
    }
    private static boolean stand(ServerLevel l,BlockPos at){
        if(l.m_7726_().m_7131_(at.m_123341_()>>4,at.m_123343_()>>4)==null||!l.m_6857_().m_61937_(at))return false;
        return CompassTravel.solid(l,at.m_7495_())&&CompassTravel.clear(l,at)&&CompassTravel.clear(l,at.m_7494_());
    }
    static boolean room(ServerLevel level,BlockPos at,int d){
        return clearsWalk(d,(i,j)->stand(level,at.m_7918_(i,0,j)));
    }
    static BlockPos habitat(ServerPlayer p,int d){
        var l=p.m_284548_();
        BlockPos nearest=null;
        double best=LOCATE*LOCATE;
        for(int side=0;side<2;side++){
            var pad=RealmVault.habitat(l,d,side);
            if(pad==null)continue;
            double dist=p.m_20275_(pad.m_123341_()+.5,pad.m_123342_(),pad.m_123343_()+.5);
            if(dist<best&&dist>4&&room(l,pad,d)&&l.m_45976_(RealmFauna.class,new AABB(pad).m_82400_(9)).isEmpty()){
                nearest=pad;best=dist;
            }
        }
        if(nearest!=null)return nearest;
        // 登陆台距兽径约 35 格，不让入口附近的临时刷点把整场相遇抢进廊柱里。
        if(nearVault(p.m_146903_()-RealmVault.x(d),p.m_146907_()-RealmVault.z(d)))return null;
        // 五界旧据点也有栖息位置。仅在确已建成的据点读取台高。
        int site=Realms.site(d,p.m_20183_(),24);
        if(site>=0&&site<5){
            var hall=Haven.get(l);
            if(hall.built(site)){
                var floor=hall.floor(l,d,site);
                if(Math.abs(p.m_20186_()-floor.m_123342_())<6){
                    for(int x:new int[]{7,-7,4,-4})for(int z:new int[]{-8,-5,5}){
                        var pad=floor.m_7918_(x,1,z);
                        if(p.m_20275_(pad.m_123341_()+.5,pad.m_123342_(),pad.m_123343_()+.5)>9&&room(l,pad,d))return pad;
                    }
                }
            }
        }
        // 野外只试脚下同一高度附近的少数列，避开玩家面前突然刷出。
        if(site>=0)return null;
        double angle=p.m_9236_().m_46467_()*.013;
        for(int i=0;i<8;i++,angle+=Math.PI/4){
            var column=p.m_20183_().m_7918_((int)Math.round(Math.cos(angle)*12),0,(int)Math.round(Math.sin(angle)*12));
            for(int y:new int[]{0,1,-1,2,-2}){
                var pad=column.m_7918_(0,y,0);
                if(room(l,pad,d))return pad;
            }
        }
        return null;
    }
    static RealmFauna spawn(ServerPlayer p,int d,BlockPos pad,boolean young){
        var l=p.m_284548_();RealmFauna a=type(d).m_20615_(l);
        if(a==null)return null;
        a.host=p.m_20148_();
        a.m_6034_(pad.m_123341_()+.5,pad.m_123342_()+(a.airborne()?.75:.02),pad.m_123343_()+.5);
        if(young)a.signal(YOUNG);
        if(!l.m_45756_(a,a.m_20191_())||!l.m_45976_(RealmFauna.class,a.m_20191_()).isEmpty()||!l.m_7967_(a))return null;
        return a;
    }
    static void start(ServerPlayer p,int d,BlockPos pad){
        var l=p.m_284548_();
        if(!l.m_45976_(RealmFauna.class,new AABB(pad).m_82400_(9)).isEmpty())return;
        BlockPos child=null;
        if(d==2){
            outer: for(int n:new int[]{5,4,3,2})for(int[] step:new int[][]{{1,0},{0,1},{-1,0},{0,-1}}){
                for(int i=1;i<=n;i++){
                    var pos=pad.m_7918_(step[0]*i,0,step[1]*i);
                    if(!stand(l,pos))break;
                    if(i==n){child=pos;break outer;}
                }
            }
            if(child==null)return;
        }
        var a=spawn(p,d,pad,false);
        if(a==null)return;
        var fawn=child==null?null:spawn(p,d,child,true);
        if(child!=null&&fawn==null){a.m_146870_();return;}
        visits.put(p.m_20148_(),new Visit(p,d,a,fawn));
    }
    static void leave(UUID id){
        var v=visits.remove(id);
        if(v==null)return;
        if(v.adult.m_6084_())v.adult.m_146870_();
        if(v.fawn!=null&&v.fawn.m_6084_())v.fawn.m_146870_();
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.f_19797_%4!=0)return;
        var id=p.m_20148_();Visit v=visits.get(id);
        if(v==null&&p.f_19797_%100!=0)return;
        int d=Realms.index(Waymarks.dim(p));
        if(d<0||!p.m_6084_()||p.m_5833_()||Realms.active.containsKey(id)){if(v!=null)leave(id);return;}
        if(v!=null){
            if(v.d!=d||!v.adult.m_6084_()||v.adult.m_9236_()!=p.m_9236_()||p.m_20280_(v.adult)>LEAVE*LEAVE||
                    v.fawn!=null&&!v.fawn.m_6084_()||v.age>VISIT_LIMIT||v.finishedAt>0&&v.age-v.finishedAt>=STAY_AFTER_HELP)leave(id);
            else v.tick(p);
            return;
        }
        var t=JourneyData.data(p);
        if(rests(t,d,p.m_9236_().m_46467_())||!Realms.gate(t,d).isEmpty())return;
        var pad=habitat(p,d);
        if(pad!=null)start(p,d,pad);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p){leave(p.m_20148_());return;}
        if(!(e.getEntity() instanceof RealmFauna a)||!(e.getSource().m_7639_() instanceof ServerPlayer p))return;
        Visit v=visits.get(p.m_20148_());
        if(v!=null&&v.adult==a&&p.m_6084_()&&!p.m_5833_()&&!p.m_7500_())v.reward(p,true);
    }
    // 扣完最后一份材料后，回礼可能就在主手。两端都结束本次实体交互，
    // 避免继续使用珍珠、食物等。这里不发奖，也不拦截指向空气或方块的操作。
    private static boolean keepReturn(PlayerInteractEvent e,RealmFauna a){
        if(!guardReturn(a.kind,a.young(),e.getHand()==InteractionHand.MAIN_HAND,
                e.getEntity().m_6144_(),item(e.getItemStack())))return false;
        if(e.getEntity() instanceof ServerPlayer p){
            Visit v=visits.get(p.m_20148_());
            if(v!=null)v.gifts.cancel();
        }
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        return true;
    }
    @SubscribeEvent public static void interactAt(PlayerInteractEvent.EntityInteractSpecific e){
        if(e.getTarget() instanceof RealmFauna a)keepReturn(e,a);
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.EntityInteract e){
        if(!(e.getTarget() instanceof RealmFauna a)||keepReturn(e,a)||
                e.getHand()!=InteractionHand.MAIN_HAND||e.getEntity().m_6144_())return;
        // 客户端点中受礼者后不再额外向空气抛出雪球或吃掉紫颂果。实际扣料只在服务器判定。
        if(e.getLevel().f_46443_){
            if(e.getItemStack().m_41619_()||KINDS[previous(a.kind)].yieldId().equals(item(e.getItemStack()))){
                e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        if(!(e.getEntity() instanceof ServerPlayer p)||!p.m_6084_()||p.m_5833_()||p.m_7500_())return;
        Visit v=visits.get(p.m_20148_());
        if(v==null)return;
        if((a!=v.adult&&a!=v.fawn)||!owns(p.m_20148_(),a.host,v.d,a.kind)||!a.m_6084_()||
                a.m_9236_()!=p.m_9236_()||p.m_20280_(a)>25||!p.m_142582_(a)){
            v.gifts.cancel();return;
        }
        if(v.touch(p,a)){e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);}
    }
    @SubscribeEvent public static void frost(ProjectileImpactEvent e){
        if(!(e.getProjectile() instanceof Snowball snow)||!(snow.m_19749_() instanceof ServerPlayer p)
                ||!(e.getRayTraceResult() instanceof EntityHitResult hit)||p.m_5833_()||p.m_7500_()||!p.m_6084_())return;
        var v=visits.get(p.m_20148_());
        if(v!=null&&v.d==3&&hit.m_82443_()==v.adult&&v.adult.m_6084_()&&!v.adult.hunted&&hot(v.age))v.reward(p,false);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)leave(p.m_20148_());
    }
    @SubscribeEvent public static void changed(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p)leave(p.m_20148_());
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){visits.clear();}

    static final class Visit {
        final int d;
        final RealmFauna adult,fawn;
        final ServerLevel level;
        final Vec3 home;
        final Kind kind;
        final GiftSession gifts;
        final DustParticleOptions light;
        int age,stage,calm,combat,finishedAt,stuck;
        boolean met,leading,arrived;
        double lastX,lastZ;
        Vec3 target;
        Visit(ServerPlayer p,int d,RealmFauna adult,RealmFauna fawn){
            this.d=d;this.adult=adult;this.fawn=fawn;level=p.m_284548_();
            kind=KINDS[d];gifts=new GiftSession(d);target=home=adult.m_20182_();int c=kind.color();
            light=new DustParticleOptions(new Vector3f((c>>16)/255f,((c>>8)&255)/255f,(c&255)/255f),1.15f);
        }
        void note(ServerPlayer p,String text){p.m_5661_(Component.m_237113_("§b"+kind.name()+" §r"+text),true);}
        void chime(ServerPlayer p,float pitch){
            var s=ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft",kind.sound()));
            if(s!=null)p.m_6330_(s,SoundSource.PLAYERS,.65f,pitch);
        }
        void glint(Vec3 at,int count){
            level.m_8767_(light,at.f_82479_,at.f_82480_+.52,at.f_82481_,count,.25,.13,.25,.01);
        }
        void locate(ServerPlayer p){
            Vec3 delta=adult.m_20182_().m_82546_(p.m_20182_());
            double distance=adult.m_20182_().m_82554_(p.m_20182_());
            if(age==4||age%80==0)note(p,bearing(delta.f_82479_,delta.f_82481_)+" · "+Math.round(distance)+" 格");
            // 只向本场来客显示几步内的方向，避开远端粒子裁剪和其他玩家的视野。
            if(age%20==0&&distance>4)for(int i=2;i<=4;i++){
                var dot=p.m_20182_().m_82549_(delta.m_82490_(i/distance));
                level.m_8624_(p,light,false,dot.f_82479_,dot.f_82480_+.28,dot.f_82481_,1,.02,.03,.02,0);
            }
        }
        void tide(ServerPlayer p){
            if(stage==0){
                if(p.m_20280_(adult)>16)return;
                stage=1;target=tidePoint(home,stage,home.f_82479_>lastX?-1:1);
                note(p,"第 1 道潮迹 · 靠近地上的光圈");chime(p,1);
            }
            // 鳐先抵达后可让开身位，不要求玩家和它同时挤在一个碰撞箱内。
            double distance=adult.m_20182_().m_82554_(target);
            if(distance<1)arrived=true;
            if(crossed(target,adult.m_20182_(),p.m_20182_(),arrived,p.m_142582_(adult))){
                note(p,"潮迹 "+stage+"/3");chime(p,.88f+stage*.17f);
                if(stage==3){reward(p,false);return;}
                target=tidePoint(home,++stage,home.f_82479_>lastX?-1:1);
                arrived=false;stuck=0;
            }
            // 卡在新放的障碍前或被玩家挤出水道时放弃本次相遇，不挪人、不拆墙、不发奖励。
            if(distance>=1&&(!arrived||distance>=2.65))stuck+=4;else stuck=0;
            if(stuck>=120){
                note(p,"它游不回来了。让开潮道，等它再来。");
                leave(p.m_20148_());return;
            }
            approach(adult,target,.16);
            if(age%12==0)for(int i=0;i<8;i++){
                double a=i*Math.PI/4;
                level.m_8624_(p,light,false,target.f_82479_+.57*Math.cos(a),home.f_82480_-.65,
                        target.f_82481_+.57*Math.sin(a),1,.015,.01,.015,0);
            }
        }
        void reward(ServerPlayer p,boolean kill){
            if(adult.finished||p.m_7500_()||p.m_5833_())return;
            gifts.cancel();
            adult.finished=true;adult.signal(TRUST);finishedAt=Math.max(1,age);
            var t=JourneyData.data(p);
            boolean first=resolve(t,d,kill,level.m_46467_());
            JourneyData.save(p,t);
            Relay.give(p,"minecraft:"+kind.yieldId(),first?3:1);
            if(first)p.m_6756_(12);
            chime(p,1.4f);glint(adult.m_20182_(),14);
            int next=(d+1)%KINDS.length;
            String route=first&&!knows(t,next,"gift")?" §7"+Realms.TITLE[next]+"的"+KINDS[next].name()+"喜欢这份礼。":"";
            Realms.tell(p,(kill?kind.name()+"留下了"+kind.material()+"。":TALE[d])+" §b"+kind.material()+" ×"+(first?3:1)+route);
        }
        // 统一按主世界的游戏刻计时，换界、睡觉或重登不重新计时。
        long clock(ServerPlayer p){return p.m_20194_().m_129783_().m_46467_();}
        Hand hand(ServerPlayer p,ItemStack stack){
            return new Hand(item(stack),stack.m_41613_(),p.m_150109_().f_35977_,stack.m_41782_());
        }
        void offer(ServerPlayer p,ItemStack stack){
            var t=JourneyData.data(p);
            long now=clock(p);
            var result=gifts.press(t,now,hand(p,stack),age,finishedAt,deal->
                TradeRoom.exchange(p,stack,deal.cost(),Delve.item("minecraft:"+deal.item(),deal.count())));
            String material=KINDS[previous(d)].material();
            switch(result){
                case SILENT->{}
                case COOL->{
                    // 降温属于原有救助，不占首礼或补给次数。
                    stack.m_41774_(1);reward(p,false);
                    note(p,"背甲退火了。等白汽散了再送礼。");
                }
                case STEAM->note(p,"白汽还没散，雪球留在手里。");
                case HOT->note(p,"雪球还在。等背甲退热再确认。");
                case CANCELLED->note(p,"报价已失效。雪球还在，再右击才会降温。");
                case LEAVING->note(p,"它快走了，等下次相遇再换补给。");
                case TAGGED->note(p,"这份留着，换普通"+material+"。");
                case UNMET->note(p,d==3?"等背甲发红，再用雪球降温。":"还缺与"+KINDS[previous(d)].name()+"的相助或狩猎记录。");
                case GIVEN->note(p,"已收过这份礼。收齐五界回礼后，可以换补给。");
                case SHORT->note(p,SUPPLY[d].price(d)+"，手里还差一份。");
                case REST->note(p,"五界补给还要等 "+waitSeconds(t,now)+" 秒。");
                case QUOTE->Realms.tell(p,SUPPLY[d].price(d)+"。松开半秒，"+gifts.quoteSeconds()+" 秒内再右击确认。");
                case FULL->note(p,"背包装不下，材料还在。腾出空位再来。");
                case FIRST_GIFT,FIFTH_GIFT,TRADE->{
                    JourneyData.save(p,t);
                    boolean first=result!=Result.TRADE;
                    if(first)p.m_6756_(result.giftXp());
                    chime(p,1.6f);glint(adult.m_20182_(),10);
                    Offer gift=first?FIRST[d]:SUPPLY[d];
                    String line=first?kind.name()+"收下了"+material+"，回赠"+gift.name()+" ×1。":
                        "换得"+gift.name()+" ×"+gift.count()+"。五界共用一次，约 20 分钟后再来。";
                    if(result==Result.FIFTH_GIFT)line+=" 五份回礼齐了。约 20 分钟后，任选一界，用两份原来的礼物换补给。";
                    Realms.tell(p,line);
                }
            }
        }
        boolean touch(ServerPlayer p,RealmFauna animal){
            var stack=p.m_21205_();
            if(animal==adult&&!adult.hunted&&!stack.m_41619_()&&KINDS[previous(d)].yieldId().equals(item(stack))){
                offer(p,stack);return true;
            }
            gifts.cancel();
            if(!stack.m_41619_()||adult.hunted||adult.finished)return false;
            // 最后一枚雪球送出后，持续按键产生的空手动作也不能转成背后泄压。
            if(d==3&&gifts.rapid(clock(p)))return true;
            if(animal==fawn){leading=true;chime(p,1.7f);glint(fawn.m_20182_(),4);}
            else if(d==3&&hot(age)&&behind(p.m_20185_()-adult.m_20185_(),p.m_20189_()-adult.m_20189_(),adult.m_146908_()))reward(p,false);
            else note(p,HINT[d]);
            return true;
        }
        // 只改变运动速度，不穿墙或瞬移。落差与断崖处停步，飞行只在已加载区块内进行。
        void approach(RealmFauna a,Vec3 point,double speed){
            double x=a.m_20185_(),z=a.m_20189_(),dx=point.f_82479_-x,dz=point.f_82481_-z;
            double dist=Math.hypot(dx,dz);
            double dy=a.airborne()?Math.max(-.12,Math.min(.12,(point.f_82480_-a.m_20186_())*.2)):a.m_20184_().f_82480_;
            if(dist<.38){a.m_20334_(0,dy,0);return;}
            float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
            a.m_146922_(yaw);a.m_5618_(yaw);a.m_5616_(yaw);
            var next=BlockPos.m_274561_(x+dx/dist,a.m_20186_(),z+dz/dist);
            if(level.m_7726_().m_7131_(next.m_123341_()>>4,next.m_123343_()>>4)==null)return;
            if(!a.airborne()&&!stand(level,next)){
                if(a.m_20096_()&&stand(level,next.m_7494_()))dy=.4;
                else if(!stand(level,next.m_7495_()))speed=0;
            }
            a.m_20334_(speed*dx/dist,dy,speed*dz/dist);
        }
        void defend(ServerPlayer p){
            // 先出现一次完整预警。只惩罚主动攻击者，绕开预警后留出追击时间。
            int beat=combat%kind.period();combat+=4;
            int wind=kind.period()-20;
            if(beat==wind){target=p.m_20182_();chime(p,.65f);}
            boolean charging=beat>=wind;
            adult.signal((charging?ATTACK:0)|(d==3&&hot(age)?SIGNAL:0));
            if(!charging){
                if(d!=3&&adult.m_20280_(p)>4)approach(adult,p.m_20182_(),d==2?.22:.15);
                return;
            }
            Vec3 here=adult.m_20182_();
            boolean ring=d==3||d==0;
            double radius=d==3?4:2.8;
            for(int i=0;i<12;i++){
                double a=i*Math.PI/6;
                glint(ring?here.m_82520_(radius*Math.cos(a),0,radius*Math.sin(a)):
                    d==4?target.m_82520_(1.9*Math.cos(a),0,1.9*Math.sin(a)):
                    warningPoint(here,target,i),1);
            }
            if(beat!=kind.period()-4||!p.m_142582_(adult))return;
            double range=here.m_82554_(p.m_20182_());
            boolean hit=ring?range<=radius:d==4?range<=10&&target.m_82554_(p.m_20182_())<1.9:
                range<=(d==2?6:4)&&target.m_82554_(p.m_20182_())<1.6;
            if(hit)p.m_6469_(p.m_269291_().m_269333_(adult),kind.strength());
        }
        void tick(ServerPlayer p){
            age+=4;
            if(gifts.pending())gifts.check(clock(p),hand(p,p.m_21205_()),!adult.hunted&&!p.m_7500_()&&!p.m_6144_()
                &&p.m_20280_(adult)<=25&&p.m_142582_(adult));
            if(adult.finished)return;
            if(adult.hunted){defend(p);return;}
            double range=p.m_20280_(adult);
            if(range>100||!met&&!p.m_142582_(adult))locate(p);
            if(age%20==0&&range>9)glint(adult.m_20182_(),2);
            if(!met){
                if(range>100||!p.m_142582_(adult))return;
                met=true;chime(p,1);
                var t=JourneyData.data(p);
                boolean newMeet=mark(t,d,"meet"),returning=legacyHint(t);
                if(newMeet||returning)JourneyData.save(p,t);
                if(newMeet)note(p,HINT[d]);
                if(returning)Realms.tell(p,"五份回礼已齐。现在可以用两份原来的礼物换补给。"+SUPPLY[d].price(d)+"。");
                lastX=p.m_20185_();lastZ=p.m_20189_();
            }
            switch(d){
                case 0->tide(p);
                case 1->{
                    int t=age%100;
                    if(t==20){chime(p,.9f);glint(adult.m_20182_(),6);}
                    adult.signal(t>=20&&t<80?SIGNAL:0);
                    calm=still(calm,p.m_20185_()-lastX,p.m_20189_()-lastZ,
                        t>=20&&t<80&&range<20&&p.m_142582_(adult));
                    lastX=p.m_20185_();lastZ=p.m_20189_();
                    if(calm>=40)reward(p,false);
                    else if(t<20)approach(adult,home.m_82520_((age/100)%2==0?1.6:-1.6,0,0),.19);
                }
                case 2->{
                    if(!leading){if(age%16==0)glint(fawn.m_20182_(),4);return;}
                    if(p.m_20280_(fawn)<64&&p.m_142582_(fawn))approach(fawn,p.m_20182_(),.21);
                    if(fawn.m_20280_(adult)<3.5&&range<9&&p.m_142582_(adult))reward(p,false);
                }
                case 3->{
                    if(age%120==48){chime(p,.95f);glint(adult.m_20182_(),10);}
                    adult.signal(hot(age)?SIGNAL:0);
                    if(!hot(age))approach(adult,p.m_20182_(),0);
                }
                case 4->{
                    adult.signal(light(age)?SIGNAL:0);
                    if(age%48==0)chime(p,light(age)?1.4f:.7f);
                    approach(adult,home.m_82520_(1.3*Math.sin(age*.043),.4*Math.sin(age*.06),1.2*Math.cos(age*.043)),.13);
                    if(range>36||!p.m_142582_(adult))return;
                    int next=answer(stage,light(age),item(p.m_21205_()).equals("torch"),p.m_21205_().m_41619_());
                    if(next>stage){stage=next;glint(adult.m_20182_(),6);chime(p,.9f+stage*.25f);}
                    if(stage==3)reward(p,false);
                }
            }
        }
    }
    private FaunaEncounters(){}
}
