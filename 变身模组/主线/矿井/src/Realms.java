package fanshen.mine;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.JourneyData.*;

/** 五界的地标与遭遇。未踏入阵地时不派怪，战败、远离或退出后可重新挑战。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Realms {
    public record Cue(int realm,int site,long timestamp,int hazard,int ticks,int phase,String title,int won,int altarY,
                      boolean threatened,boolean inCourt,boolean reverse){
        public Cue(int realm,int site,long timestamp,int hazard,int ticks,int phase,String title,int won,int altarY,
                   boolean threatened,boolean inCourt){
            this(realm,site,timestamp,hazard,ticks,phase,title,won,altarY,threatened,inCourt,false);
        }
        String warningText(){
            if(hazard<0||threatened)return title;
            if(site==5&&!inCourt)return "阵外 · 无破绽";
            return "脚下安全";
        }
    }
    public static final Map<UUID,Integer> regalia=new java.util.concurrent.ConcurrentHashMap<>();
    public static final Map<UUID,Cue> cues=new java.util.concurrent.ConcurrentHashMap<>();
    // 音乐只读已发布的不可变快照。到访、战后题签均为阶段零，蓄力间歇仍在战斗中。
    public static boolean crowned(UUID id){
        Cue q=id==null?null:cues.get(id);
        return q!=null&&q.site()==5&&q.phase()>0;
    }
    static final int COUNTER=-2,COUNTER_TICKS=33;
    static final String[] WARNING={"进灯圈内","离开脚印四格","离开双环之间","避开十字火道","避开三个光圈"};
    static void cue(ServerPlayer p,int d,int s,int hazard,int ticks,int phase,String title,boolean fresh){
        var id=p.m_20148_();
        Battle battle=active.get(id);
        // 同一刻可能先开战后发现地标，或因受击身亡而结束。题签与旧战斗均不能覆盖当前状态。
        if(phase==0&&battle!=null)return;
        if(phase>0&&(battle==null||battle.d!=d||battle.s!=s))return;
        Cue old=cues.get(id);
        long time=fresh||old==null||d!=old.realm||s!=old.site?System.nanoTime():old.timestamp;
        var hall=Haven.existing(p.m_284548_());
        if(hall==null||!hall.built(s))return;
        int floor=hall.floor(p.m_284548_(),d,s).m_123342_()+1;
        boolean warning=hazard>=0&&battle!=null;
        cues.put(id,new Cue(d,s,time,hazard,ticks,phase,title,won(data(p),d),floor,
            warning&&battle.inField(p),warning&&battle.inCourt(p),warning&&battle.invert));
        // 血量平时每四刻更新，起招和破绽切换时立即撤掉上一条指令。
        if(battle!=null&&battle.bar!=null&&(old==null||old.hazard()!=hazard)&&!battle.alive.isEmpty())
            battle.refreshBar(battle.alive.values().iterator().next());
    }
    static final String PREFIX="fanshen.trails.", ENEMY="fanshen.siege", CROWN="fanshen.crown.v1";
    static final String[] ID={"tidefall","redrift","rimehigh","embervault","stargrave"};
    static final String[] TITLE={"苔潮列岛","赤砂断层","悬霜天脊","烬海深炉","无昼群星"};
    static final String[] BOSS={"沉钟司祭","赤砂刑官","霜冠猎手","赤炉掌火人","吞星守夜人"};
    static final String[][] SITES={{"盐沼码头","沉钟水门","鲸骨哨礁","水下回廊","海雾灯塔","涡心神庙"},
        {"峡口水渠","井奴岩堡","晒盐祭坛","狼烟栈桥","观砂台","断层王座"},
        {"雪松望楼","断索驿站","白鹿山祠","霜钟山门","流云天梯","冰冠圣堂"},
        {"熄火铸台","运渣车站","红莲风箱","黑铁炼池","熔金栈道","万炉殿"},
        {"砸落的星盘","断弦拱门","归零书库","无光镜厅","停摆星钟","万籁之眼"}};
    static final String[] DONOR={"drowned","husk","stray","wither_skeleton","enderman"};
    static final String[] LOOT={"prismarine_crystals","gold_ingot","packed_ice","blaze_powder","chorus_fruit"};
    static final String[] UNIQUE={"heart_of_the_sea","golden_apple","blue_ice","ghast_tear","end_crystal"};
    static final String[] MECHANIC={"满潮淹外圈，半血后反潮会淹内圈","砂柱追着脚印落下，半血后会有双柱",
        "霜环先封中段，半血后外圈也会结冰","十字火道在半血后会转向","三枚星核同时坠落，半血后落点会转向"};
    static final int[] GATES={22,24,22,29,45}, HP={104,124,156,196,246};
    static final int[][] POS={{8,8},{456,-264},{-392,-440},{-520,216},{328,536},{88,-904}};
    static int x(int d,int s){return POS[s][0]+(s==0?0:64*d);}
    static int z(int d,int s){return POS[s][1]+(s==0?0:32*d);}
    static String world(int d){return "fanshen_mine:"+ID[d];}
    static int index(String id){
        for(int i=0;i<5;i++)if(world(i).equals(id))return i;return -1;
    }
    static String title(String id){int i=index(id);return i<0?id:TITLE[i];}
    static String key(int d,String part){return PREFIX+"d"+d+part;}
    static boolean hasSeal(CompoundTag t,int d){return t.m_128451_(key(d,"loot"))>0;}
    // 只在本场王庭胜利结算时承认旧印代表的首胜。读档与查询进度不补胜场。
    static int nextLordWins(int wins,boolean owned){
        return wins>=100000?100000:Math.max(owned?1:0,wins)+1;
    }
    static boolean recordLordWin(CompoundTag t,int d){
        boolean owned=hasSeal(t,d);
        String wins=key(d,"lord");
        t.m_128405_(wins,nextLordWins(t.m_128451_(wins),owned));
        if(!owned)t.m_128405_(key(d,"loot"),1);
        return owned;
    }
    // 旧档缺胜场或缺印时只补原有记录，不把补记当作第一次打赢神庙。
    static boolean firstPalace(int realm,int site,boolean first,boolean owned,boolean credited){
        return realm==0&&site==5&&first&&!owned&&credited;
    }
    static String sealNotice(int d,boolean owned){
        if(owned)return "再胜"+BOSS[d]+" · 王印已在手。";
        return d==1?"赤砂王印 · 旱魃索命额外回复一颗心。":"已取得"+TITLE[d]+"王印。";
    }
    static int won(CompoundTag t,int d){
        int n=0;for(int j=0;j<5;j++)if(t.m_128451_(key(d,"k"+(char)(97+j)))>0)n++;return n;
    }
    // 用库存判定，已装上的内核也算。旧存档在取得内核后可以重打补领。
    static boolean hasCore(CompoundTag t){
        return t.m_128469_("fanshen.harvest.v1").m_128469_("stock").m_128451_("minecraft:magma_cube/CORE")>0;
    }
    static String sandKey(int site){return key(1,".sand."+site);}
    static int temper(CompoundTag t,int realm,int site,boolean counter){
        if(realm!=1||site<0||site>5||!hasCore(t)||t.m_128471_(sandKey(site)))return 0;
        if(site==5&&!counter)return 0;
        t.m_128379_(sandKey(site),true);
        return site==5?3:1;
    }
    static String progress(int cleared){
        return cleared<3?cleared+"/3":"已开";
    }
    static int total(CompoundTag t,String k){
        int n=0;
        for(int i=0;i<5;i++)if(t.m_128451_(key(i,k.equals("worlds")?"in":k.equals("lords")?"lord":"loot"))>0)n++;
        return n;
    }
    static int metric(ServerPlayer p,CompoundTag t,String k,Map<String,Set<String>> donors){
        int d=k.charAt(1)-48;String part=k.substring(2);
        if(part.equals("ward"))return won(t,d)>0?1:0;
        if(part.equals("again"))return t.m_128451_(key(d,"lord"))>=2?1:0;
        if(part.equals("set"))return t.m_128451_(key(d,"loot"))>0&&donors.getOrDefault("minecraft:"+DONOR[d],Set.of()).size()>=2&&
            t.m_128451_(PREFIX+"borrow.minecraft:"+DONOR[d])>0?1:0;
        return t.m_128451_(PREFIX+k);
    }
    static String gate(CompoundTag t,int d){
        return t.m_128471_(P+"done."+GATES[d])?"":"先完成「"+GRAPH.get(GATES[d]).name()+"」";
    }
    static void entries(ServerPlayer p,List<Waymarks.Entry> list){
        var t=data(p);int here=index(Waymarks.dim(p));
        for(int d=0;d<5;d++)for(int s=0;s<6;s++){
            String lock=gate(t,d);boolean palace=s==5;
            String status=palace?BOSS[d]+" · "+Math.min(3,won(t,d))+"/3":t.m_128451_(key(d,"k"+(char)(97+s)))>0?"已胜 · 可再战":"界域遗迹";
            if(d==1&&lock.isEmpty()&&hasCore(t)&&!t.m_128471_(sandKey(s)))
                status+=palace?" · 追击取膏":" · 可取膏";
            if(here!=d&&s>0&&!lock.isEmpty())status="未开启";
            list.add(new Waymarks.Entry("realm_"+d+"_"+s,TITLE[d]+" · "+SITES[d][s],status,world(d),new BlockPos(x(d,s),0,z(d,s)),lock));
        }
        RealmVault.entries(t,list);
    }
    static void tell(ServerPlayer p,String text){p.m_5661_(Component.m_237113_("§6界路 §r"+text),false);}
    static BlockPos destination(ServerLevel l,Waymarks.Entry e){
        if(RealmVault.matches(e))return RealmVault.destination(l,e);
        if(!e.id().startsWith("realm_"))return e.pos();
        int d=index(e.world());int s=Integer.parseInt(e.id().substring(8));
        var floor=Haven.get(l).floor(l,d,s);
        // 和秘库相同，净空不足时由地点簿取消传送，不向下挤进已有建筑。
        return floor==null?new BlockPos(31000000,0,31000000):floor.m_7918_(0,1,-12);
    }
    static void arrival(ServerPlayer p,Waymarks.Entry e){
        int d=index(e.world());if(d<0||!e.id().startsWith("realm_"))return;
        if(RealmVault.matches(e)){RealmVault.arrive(p,d);return;}
        int s=Integer.parseInt(e.id().substring(8));discover(p,d,s,true);
        var t=data(p);String first=key(d,"brief");
        if(!t.m_128471_(first)){
            t.m_128379_(first,true);save(p,t);
            tell(p,"潜行右击中央磁石。任选三座据点，打开王庭。");
        }
    }
    static void discover(ServerPlayer p,int d,int s,boolean arrival){
        var t=data(p);String site=key(d,s==5?"court":""+(char)(97+s));
        boolean first=t.m_128451_(site)==0;
        if(first){
            t.m_128405_(site,1);t.m_128405_(key(d,"in"),1);save(p,t);
        }
        // 步行和重登共用题签。旧址只指出缺失位置，补回的磁石才成为开战装置。
        Cue current=cues.get(p.m_20148_());
        if(!first&&!arrival&&current!=null&&current.realm()==d&&current.site()==s)return;
        cue(p,d,s,-1,0,0,SITES[d][s],true);
        var l=p.m_284548_();
        var hall=Haven.existing(l);
        if(hall==null||!hall.built(s))return;
        var at=hall.floor(l,d,s).m_7494_();
        if(l.m_46805_(at)&&!altar(l,d,s,at))
            tell(p,SITES[d][s]+"的磁石缺失。请在 "+at.m_123341_()+" "+at.m_123342_()+" "+at.m_123343_()+" 补回磁石。放回后将受保护。");
    }
    static int site(int d,BlockPos at,int range){
        for(int s=0;s<6;s++)if(Math.abs(at.m_123341_()-x(d,s))<=range&&Math.abs(at.m_123343_()-z(d,s))<=range)return s;
        return -1;
    }
    static final Map<UUID,Battle> active=new HashMap<>();
    static final RealmRest lockout=new RealmRest();
    static String challengeBlock(UUID id,int d,int s,int cleared,long now){
        if(s==5&&cleared<3)return "任选三座据点。还差 "+(3-cleared)+" 座，打开地点簿选其他遗迹。";
        long wait=lockout.remaining(id,d,s,now);
        return wait>0?"阵地尚未平静。再等 "+((wait+19)/20)+" 秒，潜行右击磁石。":"";
    }
    static final String[][] GUARD={
        {"drowned","skeleton","drowned","guardian","drowned"},
        {"husk","pillager","spider","husk","vindicator"},
        {"stray","spider","stray","skeleton","vindicator"},
        {"wither_skeleton","blaze","magma_cube","blaze","wither_skeleton"},
        {"endermite","skeleton","enderman","vindicator","enderman"}
    };
    static boolean altar(ServerLevel l,int d,int s,BlockPos at){
        if(!l.m_46805_(at)||d!=index(l.m_46472_().m_135782_().toString()))return false;
        var hall=Haven.existing(l);
        return hall!=null&&hall.altar(d,s,at,String.valueOf(ForgeRegistries.BLOCKS.getKey(l.m_8055_(at).m_60734_())));
    }
    static boolean clientAltar(Cue q,int d,BlockPos at,String block){
        return q!=null&&q.realm()==d&&Haven.matchesAltar(d,q.site(),q.altarY(),at,block);
    }
    @SubscribeEvent public static void awaken(PlayerInteractEvent.RightClickBlock e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!e.getEntity().m_6144_())return;
        var level=e.getLevel();
        int d=index(level.m_46472_().m_135782_().toString());if(d<0)return;
        int s=site(d,e.getPos(),0);if(s<0)return;
        if(level.f_46443_){
            // 单人客户端只认本人的据点快照，不猜高度，也不读取服务端世界。
            var q=cues.get(e.getEntity().m_20148_());
            var block=ForgeRegistries.BLOCKS.getKey(level.m_8055_(e.getPos()).m_60734_());
            if(clientAltar(q,d,e.getPos(),String.valueOf(block))){
                e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        if(!(e.getEntity() instanceof ServerPlayer p)||p.m_284548_()!=level||!altar(p.m_284548_(),d,s,e.getPos()))return;
        ServerLevel l=p.m_284548_();
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(p.m_5833_()||!p.m_6084_()||p.m_20275_(e.getPos().m_123341_()+.5,e.getPos().m_123342_(),e.getPos().m_123343_()+.5)>36)return;
        var t=data(p);String missing=gate(t,d);
        if(!missing.isBlank()){tell(p,missing);return;}
        UUID id=p.m_20148_();long now=l.m_46467_();
        if(l.m_46791_()==Difficulty.PEACEFUL){tell(p,"和平难度下守卫无法出现。");return;}
        if(active.containsKey(id)){tell(p,"先打完当前一战，走远 44 格可撤退。");return;}
        String blocked=challengeBlock(id,d,s,s==5?won(t,d):0,now);
        if(!blocked.isEmpty()){tell(p,blocked);return;}
        Battle battle=new Battle(l,d,s,e.getPos().m_7495_());
        if(!battle.spawn(p)){battle.cleanup();tell(p,"阵地被挡住了。清出磁石附近的空间再试。");return;}
        active.put(id,battle);
        if(d==1&&!t.m_128471_(sandKey(s))&&hasCore(t))
            tell(p,s==5?"内核熔砂 · 破绽追击并获胜，岩浆膏 ×3":"内核熔砂 · 获胜可得岩浆膏 ×1");
        cue(p,d,s,-1,0,1,s==5?BOSS[d]:SITES[d][s],false);
        tell(p,SITES[d][s]+" · "+Battle.objective(d,s)+"  §7离开 44 格撤退");
    }
    static final class Battle {
        final ServerLevel l;final int d,s;final BlockPos pos;
        final Map<UUID,Mob> alive=new LinkedHashMap<>();
        ServerBossEvent bar;
        int ticks,remaining,phase,charge;double aimX,aimZ;
        final double cx,cz,y;
        Battle(ServerLevel l,int d,int s,BlockPos pos){
            this.l=l;this.d=d;this.s=s;this.pos=pos;
            cx=pos.m_123341_()+.5;cz=pos.m_123343_()+.5;y=pos.m_123342_()+1;
        }
        static String objective(int d,int s){return switch(s){
            case 0->"有两拨哨兵";
            case 1->switch(GUARD[d][s]){
                case "spider"->"两只蜘蛛守着驿站，当心十字火道";
                case "blaze"->"两只烈焰人守着车站，当心十字火道";
                default->"两名射手守着阵地，当心十字火道";
            };
            case 2->"两道冰环之间会结霜";
            case 3->"守卫靠近磁石时会回血";
            case 4->"执旗者会锁定脚下，蓄力可打断";
            default->MECHANIC[d];};}
        boolean spawn(ServerPlayer p){
            String kind=s==5?DONOR[d]:GUARD[d][s];
            if(kind.equals("magma_cube")||kind.equals("guardian"))kind=d==0?"drowned":"wither_skeleton";
            int count=s==5||s==4?1:s==1||s==2?2:1;
            for(int i=0;i<count;i++)if(!place(p,kind,i))return false;
            remaining=count;return true;
        }
        boolean place(ServerPlayer p,String kind,int index){
            var et=ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("minecraft",kind));
            if(et==null||!(et.m_20615_(l) instanceof Mob m))return false;
            for(int i=0;i<12;i++){
                double angle=(index*6+i+phase*6)*Math.PI/6;
                double a=cx+Math.cos(angle)*8,c=cz+Math.sin(angle)*8;
                if(p.m_20275_(a,y,c)<10)continue;
                m.m_6034_(a,y+.08,c);
                if(!l.m_45756_(m,m.m_20191_())||!CompassTravel.solid(l,BlockPos.m_274561_(a,y-1,c)))continue;
                var hp=m.m_21051_(Attributes.f_22276_);if(hp==null)return false;
                hp.m_22100_(s==5?HP[d]:(s==4?54:22)+d*5);m.m_21153_(m.m_21233_());
                m.m_6593_(Component.m_237113_(s==5?"§6"+BOSS[d]:SITES[d][s]+(s==4?" · 执旗者":" · 守卫")));
                m.m_20340_(true);m.m_21553_(false);
                if(!kind.equals("enderman")&&!kind.equals("blaze")){
                    Relay.equip(m,EquipmentSlot.HEAD,"iron_helmet");
                    Relay.equip(m,EquipmentSlot.MAINHAND,kind.equals("pillager")?"crossbow":kind.equals("skeleton")||kind.equals("stray")?"bow":"stone_sword");
                }
                m.getPersistentData().m_128359_(ENEMY,p.m_20148_().toString());
                if(s==5)m.getPersistentData().m_128405_(CROWN,d+1);
                m.m_6710_(p);if(!l.m_7967_(m))return false;
                alive.put(m.m_20148_(),m);
                if(s==5){
                    regalia.put(m.m_20148_(),d);
                    bar=new ServerBossEvent(m.m_5446_(),new BossEvent.BossBarColor[]{BossEvent.BossBarColor.BLUE,BossEvent.BossBarColor.YELLOW,BossEvent.BossBarColor.WHITE,BossEvent.BossBarColor.RED,BossEvent.BossBarColor.PURPLE}[d],BossEvent.BossBarOverlay.NOTCHED_10);
                    bar.m_6543_(p);
                }
                return true;
            }
            return false;
        }
        void cleanup(){
            if(bar!=null)bar.m_7706_();
            for(var m:alive.values()){
                regalia.remove(m.m_20148_());
                if(m.m_6084_())m.m_146870_();
            }
            alive.clear();
        }
        boolean gone(ServerPlayer p){return p.m_9236_()!=l||p.m_20275_(cx,y,cz)>44*44||!p.m_6084_()||p.m_5833_()||++ticks>4200;}
        double distance(double a,double b){return Math.hypot(a-cx,b-cz);}
        static final double COURT=24,FIRE_HALF=1.65;
        static final int FIRE_SAMPLES=32;
        static boolean danger(int mode,double dx,double dz){
            double r=Math.hypot(dx,dz);
            return switch(mode){
                case 0->r>6;case 1->r<3.7;case 2->r>4&&r<9;
                case 3->r<COURT&&Math.min(Math.abs(dx),Math.abs(dz))<FIRE_HALF;
                default->r<3||Math.hypot(dx-5,dz-3)<3||Math.hypot(dx+5,dz+3)<3;};
        }
        void dust(double a,double c,boolean strike){
            l.m_8767_(strike?ParticleTypes.f_123744_:ParticleTypes.f_175830_,a,y+(strike?.74:.19),c,strike?4:1,.08,strike?.6:.05,.08,.015);
        }
        int nextWarning=35,cycle,openUntil,mode;boolean invert,counter;double angle;
        static boolean reverseRound(boolean half,int completed){return half&&completed%2==1;}
        String prompt(){return prompt(mode,s==5&&invert);}
        static String prompt(int mode,boolean reverse){
            if(!reverse)return WARNING[mode];
            return switch(mode){
                case 0->"退到灯圈外";
                case 1->"双柱 · 南北移四格";
                case 2->"外圈结冰 · 进内圈";
                case 3->"避开斜向火道";
                default->"星核转向 · 避开光圈";
            };
        }
        static double u(double a,double c,double angle){return Math.cos(angle)*a+Math.sin(angle)*c;}
        static double v(double a,double c,double angle){return Math.cos(angle)*c-Math.sin(angle)*a;}
        static boolean field(int mode,double dx,double dz,double angle,boolean reverse){
            if(!reverse)return danger(mode,dx,dz);
            double a=u(dx,dz,angle),b=v(dx,dz,angle);
            return switch(mode){
                case 0->Math.hypot(a,b)<6;
                case 1->Math.hypot(a,b)<3.7||Math.hypot(a-6,b)<3.7;
                case 2->Math.hypot(a,b)>4;
                case 3->danger(3,a,b);
                default->danger(4,a,b);
            };
        }
        boolean inField(ServerPlayer p){
            return field(mode,p.m_20185_()-aimX,p.m_20189_()-aimZ,angle,invert);
        }
        static boolean inCourt(double dx,double dy,double dz){
            return dx*dx+dy*dy+dz*dz<COURT*COURT&&Math.abs(dy)<4;
        }
        boolean inCourt(ServerPlayer p){
            return inCourt(p.m_20185_()-cx,p.m_20186_()-y,p.m_20189_()-cz);
        }
        // 四臂各画两条边。每轮各边四点，交错补齐中段，始终保留靠外的端点。
        record Edge(double x,double z){}
        static Edge edge(int sample,int pulse,double angle){
            int arm=sample/8,index=sample%4;
            double a=index==3?1:(index+Math.floorMod(pulse,3)/3.)/3;
            double length=Math.sqrt(COURT*COURT-FIRE_HALF*FIRE_HALF);
            double x=FIRE_HALF+(length-FIRE_HALF)*a,z=sample%8<4?FIRE_HALF:-FIRE_HALF;
            double turn=angle+arm*Math.PI/2;
            return new Edge(Math.cos(turn)*x-Math.sin(turn)*z,Math.sin(turn)*x+Math.cos(turn)*z);
        }
        void fire(ServerPlayer p,boolean strike){
            for(int i=0;i<FIRE_SAMPLES;i++){
                Edge q=edge(i,charge/4,angle);
                l.m_8624_(p,strike?ParticleTypes.f_123744_:ParticleTypes.f_175830_,false,
                    aimX+q.x,y+(strike?.50:.14),aimZ+q.z,strike?3:1,.025,strike?.3:.02,.025,.005);
            }
        }
        void spark(double a,double c,boolean impact){
            dust(aimX+Math.cos(angle)*a-Math.sin(angle)*c,aimZ+Math.sin(angle)*a+Math.cos(angle)*c,impact);
        }
        void warning(ServerPlayer p,boolean strike){
            if(mode==3){fire(p,strike);return;}
            for(int j=0;j<32;j++){
                double a=j*Math.PI/16;
                double r=mode==0?6:mode==1?3.7:mode==2?4:3;
                spark(r*Math.cos(a),r*Math.sin(a),strike);
                if(mode==1&&invert)spark(6+r*Math.cos(a),r*Math.sin(a),strike);
                if(mode==2&&!invert)spark(9*Math.cos(a),9*Math.sin(a),strike);
                if(mode==4)for(int sign:new int[]{1,-1})spark(sign*5+3*Math.cos(a),sign*3+3*Math.sin(a),strike);
            }
        }
        void pressure(Mob lead,ServerPlayer p){
            // 岸上的溺尸在白天会失去水下追击目标。磁石战内继续寻路，不改自然生物的行为。
            if(ticks%4==0&&lead.m_6084_()){
                lead.m_21563_().m_24960_(p,30,30);
                lead.m_21391_(p,32,32);
            }
            if(d!=0||!(lead instanceof net.minecraft.world.entity.monster.Drowned))return;
            if(ticks%12==0&&lead.m_20280_(p)>5)lead.m_21573_().m_5624_(p,1.13);
            if(ticks%34==0&&charge==0&&lead.m_20280_(p)<6&&lead.m_142582_(p)&&p.f_19802_<=0){
                lead.m_6674_(InteractionHand.MAIN_HAND);lead.m_7327_(p);
            }
        }
        void refreshBar(Mob lead){
            bar.m_142711_(lead.m_21223_()/lead.m_21233_());
            String action=charge>0?"  ·  "+prompt():ticks<openUntil?"  ·  破绽":"";
            bar.m_6456_(Component.m_237113_(BOSS[d]+"  "+(int)Math.ceil(lead.m_21223_())+" / "+HP[d]+action));
        }
        void move(ServerPlayer p){
            // 击杀未归到挑战者时，失效守卫在下一刻即离场，不把蓄力带到结算帧。
            if(alive.isEmpty()){end(p,"这一场已结束，重新点燃磁石即可。");return;}
            for(var combatant:alive.values()){
                if(!combatant.m_6084_()){end(p,"守卫离开阵地，重新点燃磁石即可。");return;}
            }
            var lead=alive.values().iterator().next();
            pressure(lead,p);
            if(bar!=null&&ticks%4==0)refreshBar(lead);
            if(ticks%20==0)for(var m:alive.values()){
                if(m.m_20275_(cx,y,cz)>26*26||m.m_20186_()<y-5)m.m_6034_(cx+6,y+.1,cz);
                m.m_6710_(p);
            }
            if(s==3&&ticks%40==0&&distance(lead.m_20185_(),lead.m_20189_())<5){
                lead.m_5634_(4);dust(lead.m_20185_(),lead.m_20189_(),false);
            }
            if(s==0||s==3)return;
            if(s==5&&openUntil>0){
                if(ticks<openUntil)cue(p,d,s,COUNTER,openUntil-ticks,lead.m_21223_()<=HP[d]/2f?2:1,"破绽 · 立即还击",false);
                else{openUntil=0;cue(p,d,s,-1,0,1,BOSS[d],false);}
            }
            if(charge==0){
                if(ticks<nextWarning)return;
                boolean half=s==5&&lead.m_21223_()<=HP[d]/2f;
                mode=s==5?d:s==4?1:s==1?3:2;
                invert=reverseRound(half,cycle);
                angle=invert?(mode==3?Math.PI/4:mode==4?Math.PI/2:0):0;
                aimX=mode==1||mode==4?p.m_20185_():cx;aimZ=mode==1||mode==4?p.m_20189_():cz;
                charge=s==5?32:38;
                cycle++;nextWarning=ticks+(s<5?120:half?72:95);
                p.m_6330_(SoundEvents.f_12317_,SoundSource.HOSTILE,.9f,.64f);
            }
            boolean strike=--charge==0;
            boolean half=lead.m_21223_()<=lead.m_21233_()*.5f;
            if(!strike)cue(p,d,s,mode,charge,half?2:1,prompt(),false);
            if(!strike&&charge%4!=0)return;
            warning(p,strike);
            if(!strike)return;
            p.m_6330_(SoundEvents.f_12316_,SoundSource.HOSTILE,1f,.67f);
            boolean danger=inField(p),opening=!danger&&s==5&&inCourt(p);
            if(!opening)cue(p,d,s,-1,0,half?2:1,SITES[d][s],false);
            if(danger)p.m_6469_(p.m_269291_().m_269333_(lead),s==5?8+d:5);
            else{
                if(opening){
                    var t=data(p);t.m_128405_(key(d,"evade"),1);save(p,t);
                    openUntil=ticks+COUNTER_TICKS;
                    cue(p,d,s,COUNTER,COUNTER_TICKS,half?2:1,"破绽 · 立即还击",false);
                }
                lead.m_147240_(.45,cx-lead.m_20185_(),cz-lead.m_20189_());
                p.m_5661_(Component.m_237113_(opening?"§b躲过了！趁现在反打":s==5?"§7已避开 · 阵外无破绽":"§b已避开"),true);
            }
        }
    }
    static void end(ServerPlayer p,String note){
        Battle b=active.remove(p.m_20148_());if(b!=null)b.cleanup();
        cues.remove(p.m_20148_());
        if(!note.isBlank())tell(p,note);
    }
    // 霜裂、镜盾等在伤害事件返回后还会写动作栏。同一刻只在最后发一次本人的判定结果。
    // 击杀界主会先清空战场，仍须留下这一击。换维度、死亡和退出则直接撤下。
    private static final Map<ServerPlayer,String> hitNotes=new IdentityHashMap<>();
    static <P> void flushHits(TickEvent.Phase phase,Map<P,String> notes,java.util.function.BiConsumer<P,String> send){
        if(phase!=TickEvent.Phase.END||notes.isEmpty())return;
        try{notes.forEach(send);}finally{notes.clear();}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void showHits(TickEvent.ServerTickEvent e){
        flushHits(e.phase,hitNotes,(p,text)->{
            if(p.m_6084_()&&!p.m_5833_())p.m_5661_(Component.m_237113_(text),true);
        });
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void hit(LivingDamageEvent e){
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p))return;
        Battle b=active.get(p.m_20148_());
        if(b!=null&&b.s==5&&b.ticks<b.openUntil&&e.getAmount()>0&&b.alive.containsKey(e.getEntity().m_20148_())){
            b.openUntil=0;b.counter=true;
            cue(p,b.d,b.s,-1,0,1,BOSS[b.d],false);
            float extra=Math.min(7f,e.getAmount()*.5f+1);
            e.setAmount(e.getAmount()+extra);
            p.m_6330_(SoundEvents.f_12316_,SoundSource.PLAYERS,.85f,1.26f);
            hitNotes.put(p,"§6破绽追击  +"+String.format(Locale.ROOT,"%.1f",extra));
        }
        if(b!=null&&b.s==4&&b.charge>0&&b.alive.containsKey(e.getEntity().m_20148_())&&e.getAmount()>=5){
            cue(p,b.d,b.s,-1,0,1,SITES[b.d][b.s],false);
            b.charge=0;e.setAmount(e.getAmount()+4);hitNotes.put(p,"§6打断 · 破势 +4");
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent e){
        regalia.remove(e.getEntity().m_20148_());
        if(e.getEntity() instanceof ServerPlayer dead){hitNotes.remove(dead);end(dead,"");return;}
        if(!(e.getEntity() instanceof Monster mob))return;
        var killer=e.getSource().m_7639_();
        // 持续燃烧的最后一跳没有直接攻击者。只认原版仍归功于本场挑战者的守卫。
        if(killer==null&&e.getSource().m_276093_(net.minecraft.world.damagesource.DamageTypes.f_268468_)
                &&mob.m_21232_() instanceof ServerPlayer owner){
            Battle fight=active.get(owner.m_20148_());
            if(fight!=null&&fight.l==mob.m_9236_()&&fight.alive.get(mob.m_20148_())==mob)killer=owner;
        }
        if(!(killer instanceof ServerPlayer p)||p.m_5833_())return;
        int d=index(Waymarks.dim(p));if(d<0)return;
        var t=data(p);String key="d"+d;
        Trails.add(t,key+"mob");
        boolean melee=e.getSource().m_276093_(net.minecraft.world.damagesource.DamageTypes.f_268464_);
        Trails.add(t,key+(melee?"near":"far"));save(p,t);
        Battle b=active.get(p.m_20148_());
        if(b==null||b.l!=p.m_9236_()||b.alive.get(mob.m_20148_())!=mob)return;
        if(!p.m_6084_()||b.d!=d||b.l!=mob.m_9236_()
                ||b.s==5&&!RealmLegacy.owned(mob.getPersistentData(),d,p.m_20148_())){
            end(p,"这一场未记胜，可以重新点燃磁石。");return;
        }
        b.alive.remove(mob.m_20148_());
        if(--b.remaining>0)return;
        if(b.s==0&&b.phase++==0){
            if(!b.spawn(p))end(p,"第二波没有安全落点，请重开。");else tell(p,"第二拨哨兵到了！");
            return;
        }
        String part=b.s==5?"lord":"k"+(char)('a'+b.s);
        boolean first=t.m_128451_(key(d,part))==0;
        boolean owned=false;
        if(b.s==5){
            owned=recordLordWin(t,d);
            if(melee)t.m_128405_(key(d,"blade"),1);
        }else Trails.add(t,key+part);
        int cream=temper(t,d,b.s,b.counter);
        save(p,t);end(p,"");
        lockout.won(p.m_20148_(),b.d,b.s,b.l.m_46467_());
        Relay.give(p,"minecraft:"+(b.s==5?UNIQUE[d]:LOOT[d]),b.s==5?1:first?3:1);
        p.m_6756_(b.s==5?55:first?20:5);
        cue(p,d,b.s,-1,0,0,SITES[d][b.s],false);
        if(cream>0){
            Relay.give(p,"minecraft:magma_cream",cream);
            tell(p,"§6内核熔砂  §f岩浆膏 ×"+cream);
        }else if(d==1&&b.s==5&&hasCore(t)&&!t.m_128471_(sandKey(5)))
            tell(p,"王座熔砂未达成 · 缺少破绽追击");
        if(b.s==5){
            var mark=mob.getPersistentData();
            boolean credited=p.m_6084_()&&RealmLegacy.owned(mark,d,p.m_20148_());
            if(credited)HuntBoard.award(p,mark,DONOR[d],HuntBoard.gain(true,true,melee,false),true);
            tell(p,sealNotice(d,owned));
            if(!owned)tell(p,RealmLegacy.inscription(d));
            if(firstPalace(d,b.s,first,owned,credited))HalfSpan.palace(p);
        }
        else{
            int count=won(t,d);
            tell(p,SITES[d][b.s]+(first?" 首胜":" 再胜")+"  ·  "+(count>=3?
                "可攻"+SITES[d][5]+"  ·  已收复 "+count+"/5":"开门 "+progress(count)));
        }
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        Battle b=active.get(p.m_20148_());
        if(b!=null){if(b.gone(p))end(p,"已离开阵地，保留之前攻破的据点。");else b.move(p);}
        if(p.f_19797_%3==0&&p.m_6084_()&&world(3).equals(Waymarks.dim(p))){
            int site=site(3,p.m_20183_(),22);
            if(site>=0&&Haven.get(p.m_284548_()).built(site)&&Math.abs(Haven.get(p.m_284548_()).floor(p.m_284548_(),3,site).m_123342_()-p.m_20186_())<=8){
                // 炉门挡住从岩浆海飞来的恶魂弹，仍保留地标守卫、熔浆和反弹回去的火球。
                for(var f:p.m_9236_().m_45976_(net.minecraft.world.entity.projectile.LargeFireball.class,p.m_20191_().m_82400_(11))){
                    if(f.m_19749_() instanceof net.minecraft.world.entity.monster.Ghast){
                        p.m_284548_().m_8767_(ParticleTypes.f_175821_,f.m_20185_(),f.m_20186_(),f.m_20189_(),12,.31,.31,.31,.08);
                        f.m_146870_();
                    }
                }
            }
        }
        if(p.f_19797_%20!=0||!p.m_6084_()||p.m_5833_())return;
        int d=index(Waymarks.dim(p));if(d<0||!gate(data(p),d).isEmpty())return;
        int s=site(d,p.m_20183_(),68);if(s<0)return;
        var level=p.m_284548_();var center=Haven.get(level).floor(level,d,s);
        if(center!=null&&p.m_20275_(center.m_123341_()+.5,center.m_123342_()+1,center.m_123343_()+.5)<28*28)discover(p,d,s,false);
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p){hitNotes.remove(p);end(p,"");}
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){hitNotes.remove(p);end(p,"");lockout.remove(p.m_20148_());}
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){active.clear();lockout.clear();cues.clear();regalia.clear();hitNotes.clear();}
    private Realms(){}
}
