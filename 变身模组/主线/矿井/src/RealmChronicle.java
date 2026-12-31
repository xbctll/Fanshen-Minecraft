package fanshen.mine;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

/**
 * 五界见闻。读取已有建筑，既不生成也不修补方块。
 * 只在玩家名下记口信与首份答谢，不写据点战绩、王印、主线或移植库存。
 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class RealmChronicle {
    static final String KEY="fanshen.chronicle.v1.", RECORD=KEY+"record", TIPS=KEY+"tips", HOME=KEY+"home";
    private static final String ANSWER="fanshen.trails.feat_answer";
    static final int PORT=1, SAND=2, PINE=4, FORGE=8, CLOCK=16, ALL=31;
    static final int PAPER_BOAT=32, LIVE_BOAT=64, GLOVE=128, SEWN=256, TIME=512;
    static final int BOATS=PAPER_BOAT|LIVE_BOAT;
    static final String[] TITLE={"第二条船","陆家的工钱","少一根手指","锤声空了一下","早了一刻"};
    static final String[] SUPPLY={"cooked_cod","gold_nugget","string","iron_ingot","paper"};
    static final int[] COUNT={2,4,3,1,6};
    static final String[] PRIZE={"熟鳕鱼 ×2","金粒 ×4","线 ×3","铁锭 ×1","纸 ×6"};
    static final String[] TACTIC={
        "沉钟司祭催潮，满潮进海灯圈，反潮出圈。",
        "砂柱追着脚印落。双柱齐落时，往南或北移四格。",
        "双环之间会结霜。外圈结冰时，进内圈。",
        "掌火人的十字火道也会斜着烧过来。",
        "星阵会转向。看清三道亮圈，星核就落在那里。"
    };
    private static final DustParticleOptions[] LIGHT={
        dust(.26f,.98f,.89f),dust(1f,.76f,.19f),dust(.58f,.89f,1f),dust(1f,.39f,.09f),dust(.94f,.48f,1f)
    };
    private static DustParticleOptions dust(float r,float g,float b){return new DustParticleOptions(new Vector3f(r,g,b),1.05f);}
    static final int STILL=32;
    record Point(int x,int y,int z){}
    record Target(Point point,String name,Point old){}
    // 站在入口望向正 Z。优先使用美术物件，旧档已建但没有新装饰时，改读它脚下的刻纹。
    static final Target TALL=target(-6,2,12,"stripped_spruce_log",-8,8);
    static final Target SHORT=target(6,2,12,"stripped_spruce_log",8,8);
    static final Target TREE=target(7,1,15,"spruce_log",7,13);
    static final Target FACE=target(0,9,9,"shroomlight",0,4);
    static final Target PAGE=target(7,3,17,"end_stone_bricks",7,13);
    private static Target target(int x,int y,int z,String name,int a,int c){
        return new Target(new Point(x,y,z),"minecraft:"+name,new Point(a,0,c));
    }
    static Target pier(int sign){return sign<0?TALL:SHORT;}
    static Target hammer(int sign){return target(sign*8,2,14,"orange_terracotta",sign*8,12);}
    static Target pillar(int side,int size){int x=side*(9-size*2);return target(x,4,15,"chiseled_sandstone",x,11);}
    private static final Target[][] SALT={
        {pillar(-1,0),pillar(-1,1),pillar(-1,2)},{pillar(1,0),pillar(1,1),pillar(1,2)}
    };
    private static final Target[] IRON={hammer(-1),hammer(1)};
    static boolean has(int value,int mask){return (value&mask)==mask;}
    static int finish(int record,int d,boolean sewn){
        if(d<0||d>4||has(record,1<<d))return record;
        if((d==0&&!has(record,BOATS))||(d==2&&!has(record,GLOVE))||(d==4&&!has(record,TIME)))return record;
        return record|(1<<d)|(d==2&&sewn?SEWN:0);
    }
    static boolean pays(int old,int next,int d){
        return d>=0&&d<5&&(old&(1<<d))==0&&(next&(1<<d))!=0;
    }
    static int unpaidLetter(int record,int delivered){
        int available=record&ALL&~delivered;
        return available==0?-1:Integer.numberOfTrailingZeros(available);
    }
    static int salt(int stage,int size){
        if(stage==2&&size==2)return 2;
        if(stage==1&&size==2)return 2;
        if(stage==2&&size==1)return 3;
        return size==0?1:0;
    }
    static int beat(long age){return age<0?-1:age<16?0:age<32?1:2;}
    static boolean inside(double dx,double dz){return dx*dx+dz*dz<=2.15*2.15;}
    static boolean scene(int d,int s){
        return switch(d){
            case 0->s==0||s==4;
            case 1->s==0||s==2;
            case 2->s==0||s==2;
            case 3->s==0;
            case 4->s==0||s==2||s==4;
            default->false;
        };
    }
    static boolean shelf(Point at,boolean detailed){
        return detailed?at.x==7&&at.y>=3&&at.y<=5&&at.z==17:at.equals(PAGE.old);
    }
    // 出笼后还要亲口应声。重读和回信都按当时的救援进度选词，不改手套的选择。
    private static boolean answered(int stage){return stage==7||stage==8;}
    static String memory(int d,int v){return memory(d,v,0);}
    static String memory(int d,int v,int stage){
        if(d==2&&!answered(stage))return has(v,SEWN)
            ?"我补了虎口。针尖挑出一根旧线，跟那个「六」一个颜色。"
            :"我没拆那道歪缝。隔着里衬，摸得出小指短了一截。";
        return switch(d){
            case 0->"司祭只数了船。守灯人把灯压低，第二条船上有人举起了手。";
            case 1->"刑官把两张收条压在一块。翻过来，底下那行还在。『陆师傅那份，存着。』";
            case 2->has(v,SEWN)?"老六把四根指头伸进手套。「补虎口就成。多一根，我爹该不认得了。」"
                :"老六翻出袖口的歪针脚。「先别拆。我得给我爹瞧瞧，这手艺还认不认得。」";
            case 3->"第二锤落下，齿轮空了一拍。掌火人松开钳子。井底有人敲了回来。";
            case 4->"我把星钟拨回那一刻，在先生的批语底下补了半行。『门外留一条船。』";
            default->"";
        };
    }
    static String homeLine(int d,int v){return homeLine(d,v,0);}
    static String homeLine(int d,int v,int stage){
        if(d==2&&!answered(stage))return has(v,SEWN)
            ?"手套搁在窗台上。虎口那几针是我补的，线头还翘着。"
            :"那只手套摊在桌上，歪歪扭扭的「六」旁边压着一颗蓝扣子。";
        return switch(d){
            case 0->"摆渡人往桌上搁了两只碗。「我儿子回来了。今儿换我掌灯。」";
            case 1->"账房把金粒数到第四颗，推过来。「老陆那份，得让他自己领。」";
            case 2->has(v,SEWN)?"老六从袖子里摸出一截线。「我爹问，这一针是谁教你的？」"
                :"手套原样送回来了。陆师傅在缺指头的地方，缝了一颗蓝扣子。";
            case 3->"铁匠照旧敲了两下。第三下隔了老半天，才从另一把锤子上响起来。";
            case 4->"女儿指着门外那条小船。「爹，轮到我去接人了。」";
            default->"";
        };
    }
    static final class Visit {
        final int d,s;final BlockPos base;
        final long entered;
        long lastTouch=-100,lastWord=-100,hammerAt=-1,started=-1;
        int salt,hammerSide,lastBeat=-1,hand,missed;
        Visit(int d,int s,BlockPos base,long now){this.d=d;this.s=s;this.base=base;entered=now;}
        boolean hold(boolean steady,int type,long now){
            if(!steady||type!=hand){started=-1;hand=type;}
            if(!steady)return false;
            if(started<0)started=now;
            return now-started>=STILL;
        }
        Point local(BlockPos at){
            return new Point(at.m_123341_()-base.m_123341_(),at.m_123342_()-base.m_123342_(),at.m_123343_()-base.m_123343_());
        }
        BlockPos at(Point pt){return base.m_7918_(pt.x,pt.y,pt.z);}
    }
    private static final Map<UUID,Visit> visits=new HashMap<>();
    private static boolean player(ServerPlayer p){return p.m_6084_()&&!p.m_5833_()&&!p.m_7500_()&&!p.m_20159_();}
    private static Visit nearby(ServerPlayer p){
        UUID id=p.m_20148_();
        if(!player(p)||Realms.active.containsKey(id)){visits.remove(id);return null;}
        int d=Realms.index(Waymarks.dim(p));if(d<0){visits.remove(id);return null;}
        int s=Realms.site(d,p.m_20183_(),21);
        if(!scene(d,s)||!Realms.gate(JourneyData.data(p),d).isEmpty()){visits.remove(id);return null;}
        var l=p.m_284548_();var v=visits.get(id);
        if(v==null||v.d!=d||v.s!=s){
            var h=Haven.get(l);if(!h.built(s))return null;
            v=new Visit(d,s,h.floor(l,d,s),l.m_46467_());visits.put(id,v);
        }
        int dy=p.m_146904_()-v.base.m_123342_();
        if(dy<0||dy>8){visits.remove(id);return null;}
        return v;
    }
    private static String block(ServerPlayer p,BlockPos at){
        return String.valueOf(ForgeRegistries.BLOCKS.getKey(p.m_9236_().m_8055_(at).m_60734_()));
    }
    private static Point find(ServerPlayer p,Visit v,Target target){
        return target.name.equals(block(p,v.at(target.point)))?target.point:target.old;
    }
    private static void spark(ServerPlayer p,Visit v,Point point,int amount){
        var at=v.at(point);
        double ax=Math.signum(point.x)*-.08,az=point.z>0?-.58:.58;
        if(point.y==0){ax=0;az=0;}
        p.m_284548_().m_8767_(LIGHT[v.d],at.m_123341_()+.5+ax,at.m_123342_()+(point.y==0?1.12:.58),
            at.m_123343_()+.5+az,amount,.11,.18,.08,.002);
    }
    private static void sound(ServerPlayer p,String name,float pitch){
        var s=ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft",name));
        if(s!=null)p.m_6330_(s,SoundSource.PLAYERS,.72f,pitch);
    }
    private static void whisper(ServerPlayer p,String text){p.m_5661_(Component.m_237113_("§e"+text),true);}
    private static void say(ServerPlayer p,int d,String text){
        p.m_5661_(Component.m_237113_("§6"+TITLE[d]+"  §r"+text),false);
    }
    private static int read(ServerPlayer p){return JourneyData.data(p).m_128451_(RECORD);}
    private static void remember(ServerPlayer p,int bits){
        var t=JourneyData.data(p);t.m_128405_(RECORD,t.m_128451_(RECORD)|bits);JourneyData.save(p,t);
    }
    private static void resolve(ServerPlayer p,Visit visit,boolean sewn){
        int d=visit.d,old=read(p),next=finish(old,d,sewn);
        if(!pays(old,next,d))return;
        remember(p,next);
        Relay.give(p,"minecraft:"+SUPPLY[d],COUNT[d]);
        sound(p,"block.note_block.chime",1.12f);
        say(p,d,memory(d,next,Mine.get(p,Mine.STAGE))+"\n§b"+TACTIC[d]+"  §a"+PRIZE[d]+((old&ALL)==0?"\n§7拿书点遗迹地板可重读。龙皇战后应过声，再敲家门有回信。":""));
        if(d==0)HalfSpan.port(p);
    }
    private static String hint(ServerPlayer p,Visit v,int r){
        if(has(r,1<<v.d))return memory(v.d,r,Mine.get(p,Mine.STAGE));
        return switch(v.d){
            case 0->{
                if(v.s==4)yield has(r,BOATS)?"在双灯塔中间的悬灯下，空手潜行两秒。":"灯塔在等两条船的消息。先去盐沼码头摸两处缆桩。";
                if(has(r,BOATS))yield "去海雾灯塔，在两座塔间的悬灯下空手潜行两秒。";
                if((r&BOATS)!=0)yield "还有一处。去另一根桅杆前，空手点亮光。";
                yield find(p,v,TALL)==TALL.old?"空手右击两条蓝玻璃带上的光点。":"双桅船前，空手右击发光的木桩，各一次。";
            }
            case 1->{
                if(v.s==0)yield "水渠里夹了张欠条。去晒盐祭坛，找日轮下最矮的盐柱。";
                yield find(p,v,SALT[1][0])==SALT[1][0].old?"台阶前的金光，空手右击最外侧。":"日轮下两排盐柱。空手右击最矮的那根。";
            }
            case 2->{
                if(has(r,GLOVE))yield "白鹿山祠鹿角下潜行两秒。手持线补手套，空手留原样。";
                if(v.s==2)yield "鹿角上勾着一截线。先回雪松望楼，找树根下的手套。";
                yield find(p,v,TREE)==TREE.old?"雪松不在了。空手右击台后冰蓝光点。":"去望楼旁的高松，空手右击发蓝光的树根。";
            }
            case 3->{
                if(v.hammerAt>=0)yield "等第二响过后，空手再点刚才那枚铆钉。";
                yield find(p,v,IRON[1])==IRON[1].old?"断锤下有两处红光，空手右击一处。":"断锤下的黑柱各有一枚橙色铆钉，空手点一枚。";
            }
            case 4->{
                if(has(r,TIME))yield "去归零书库，找时针指向的书墙。内侧紫边算第一格，空手右击底排第三格。";
                if(v.s!=4)yield "去停摆星钟，站到中央磁石后，仰看台底的小钟。";
                yield find(p,v,FACE)==FACE.old?"旧钟已拆。站在磁石和高台之间，低头看发亮的星两秒。":"看台底小钟。准星对准钟心，停两秒。";
            }
            default->"";
        };
    }
    private static void sparkGoal(ServerPlayer p,Visit v,int r){
        if(has(r,1<<v.d))return;
        switch(v.d){
            case 0->{
                if(v.s==0){
                    if(!has(r,PAPER_BOAT))spark(p,v,find(p,v,TALL),4);
                    if(!has(r,LIVE_BOAT))spark(p,v,find(p,v,SHORT),4);
                }else if(has(r,BOATS))spark(p,v,new Point(0,0,10),6);
            }
            case 1->{
                if(v.s!=2)return;
                for(var line:SALT)for(int j=0;j<3;j++){
                    if(v.salt==0&&j!=0)continue;
                    spark(p,v,find(p,v,line[j]),2);
                }
            }
            case 2->{
                if(v.s==0&&!has(r,GLOVE))spark(p,v,find(p,v,TREE),5);
                if(v.s==2&&has(r,GLOVE))spark(p,v,new Point(0,0,13),6);
            }
            case 3->{
                for(int sign:new int[]{-1,1})if(v.hammerSide==0||v.hammerSide==sign)spark(p,v,find(p,v,hammer(sign)),4);
            }
            case 4->{
                if(has(r,TIME)&&v.s==2){
                    var spot=find(p,v,PAGE);
                    if(v.missed>0||spot.y==0)spark(p,v,spot,4);
                    else for(int side:new int[]{-1,1})spark(p,v,new Point(side*5,3,15),3);
                }else if(!has(r,TIME)&&v.s==4)spark(p,v,find(p,v,FACE),5);
            }
        }
    }
    private static void paySlip(ServerPlayer p,Visit v,int size){
        int step=salt(v.salt,size);
        if(v.salt==step&&step>0)return;
        v.salt=step;
        switch(step){
            case 1->{sound(p,"block.note_block.hat",.82f);whisper(p,"「个子矮，先领工钱。下一个，叫最高的来。」");}
            case 2->{sound(p,"block.note_block.hat",1.42f);whisper(p,"高个子把钱推了回来。「剩下那根，底下压着收条。」");}
            case 3->resolve(p,v,false);
            default->whisper(p,"记错了？先矮，后高。中间那份留到最后。");
        }
    }
    private static void arm(ServerPlayer p,Visit v,int side,long now){
        if(v.hammerAt<0||v.hammerSide!=side){
            v.hammerAt=now;v.hammerSide=side;v.lastBeat=-1;strike(p,v,now);
        }else if(beat(now-v.hammerAt)==2){
            sound(p,"block.anvil.land",.68f);resolve(p,v,false);
        }else whisper(p,"还咬着齿，别敲！等两响过去。");
    }
    private static void strike(ServerPlayer p,Visit v,long now){
        if(v.hammerAt<0)return;
        int beat=beat(now-v.hammerAt);
        if(beat==v.lastBeat)return;
        v.lastBeat=beat;
        if(beat==2){
            spark(p,v,find(p,v,hammer(v.hammerSide)),13);
            whisper(p,"◆ ◆ ◇  缺一拍。现在空手点刚才的铆钉，慢些也行。");
        }else{
            sound(p,"block.anvil.hit",beat==0?.88f:1.18f);
            spark(p,v,find(p,v,hammer(v.hammerSide)),6);
            whisper(p,beat==0?"◆ ◇ ◇  第一响，等一等。":"◆ ◆ ◇  第二响，马上就松。");
        }
    }
    static boolean mast(Point point,Point chosen){
        if(point.equals(chosen))return true;
        if(chosen.y==0)return false;
        return point.x==chosen.x&&point.z>=12&&point.z<=15&&point.y>=1&&point.y<=4;
    }
    static String mastLine(int record,int boat){
        if(boat==PAPER_BOAT)return has(record,LIVE_BOAT)
            ?"我抹开高桅上的纸灰，绳结底下刻着「留半尺」。"
            :"高桅上的缆绳没湿。我捻了一下，掉下来一手纸灰。";
        return has(record,PAPER_BOAT)
            ?"矮桅的缆绳一紧。两下短的，一下长的。掌心的纸灰印出「留半尺」。"
            :"矮桅上的绳子忽然收紧了。两下短的，一下长的。";
    }
    private static boolean click(ServerPlayer p,Visit v,Point at,long now,int record){
        switch(v.d){
            case 0->{
                if(v.s!=0)return false;
                int boat=at.x<0?PAPER_BOAT:LIVE_BOAT;
                if(!mast(at,find(p,v,pier(at.x))))return false;
                if(has(record,boat)){if(now-v.lastWord>=60){whisper(p,hint(p,v,record));v.lastWord=now;}return true;}
                remember(p,boat);sound(p,"block.wood.hit",boat==LIVE_BOAT?.75f:1.21f);
                say(p,0,mastLine(record,boat)+"\n§b"+hint(p,v,record|boat));return true;
            }
            case 1->{
                if(v.s!=2)return false;
                for(int i=0;i<3;i++){
                    Target marker=SALT[at.x<0?0:1][i];Point target=find(p,v,marker);
                    if(at.equals(target)||target.y>0&&at.x==target.x&&at.z==15&&at.y>=4&&at.y<=5+i){
                        paySlip(p,v,i);return true;
                    }
                }
            }
            case 2->{
                if(v.s!=0)return false;
                var target=find(p,v,TREE);
                if(!at.equals(target)&&!(target.y>0&&at.x==7&&at.z==15&&at.y>0&&at.y<=3))return false;
                if(has(record,GLOVE)){whisper(p,hint(p,v,record));return true;}
                remember(p,GLOVE);sound(p,"block.wool.hit",.78f);
                say(p,2,"雪里露出一只手套。剪短的小指上，绣着个歪歪扭扭的「六」。\n§b"+hint(p,v,record|GLOVE)+"  §7不耗线。");
                return true;
            }
            case 3->{
                int side=at.x<0?-1:1;
                if(!at.equals(find(p,v,hammer(side))))return false;
                arm(p,v,side,now);return true;
            }
            case 4->{
                if(v.s!=2)return false;
                boolean current=find(p,v,PAGE).y!=0;
                if(!shelf(at,current)){
                    if(Math.abs(at.x)<5||Math.abs(at.x)>12||at.z<13||at.z>18||at.y>5)return false;
                    v.missed++;
                    whisper(p,has(record,TIME)?at.x<0?"换一边。面向书墙，去左手边。":"把内侧紫边算第一格，往外数到第三格。":hint(p,v,record));
                    return true;
                }
                if(!has(record,TIME)){whisper(p,hint(p,v,record));return true;}
                resolve(p,v,false);return true;
            }
        }
        return false;
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void touch(PlayerInteractEvent.RightClickBlock e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!(e.getEntity() instanceof ServerPlayer p))return;
        if(!p.m_9236_().m_46472_().m_135782_().m_135827_().equals("fanshen_mine"))return;
        boolean empty=e.getItemStack().m_41619_();
        if(!empty&&!"minecraft:book".equals(String.valueOf(ForgeRegistries.ITEMS.getKey(e.getItemStack().m_41720_()))))return;
        Visit v=nearby(p);if(v==null)return;
        var pos=e.getPos();var at=v.local(pos);long now=p.m_9236_().m_46467_();
        if(p.m_20275_(pos.m_123341_()+.5,pos.m_123342_()+.5,pos.m_123343_()+.5)>36||
            now-v.lastTouch<10||at.y<0||at.y>7||Math.abs(at.x)>18||Math.abs(at.z)>18||
            p.m_9236_().m_8055_(pos).m_60795_()||p.m_9236_().m_8055_(pos).m_155947_())return;
        int record=read(p);
        if(!empty){
            if(at.y!=0||now-v.lastWord<24)return;
            String line=hint(p,v,record);
            if(v.d==0&&has(record,PORT)){
                String recall=HalfSpan.recall(p);
                if(!recall.isBlank())line+="\n"+recall;
            }
            v.lastWord=now;say(p,v.d,line+(has(record,1<<v.d)?"\n§b"+TACTIC[v.d]:""));return;
        }
        if(has(record,1<<v.d)||!click(p,v,at,now,record))return;
        v.lastTouch=now;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
    }
    private static boolean aimedAtClock(ServerPlayer p,Visit v){
        var hit=p.m_19907_(20,1f,false);
        if(!(hit instanceof BlockHitResult b)||hit.m_6662_()!=HitResult.Type.BLOCK)return false;
        Point at=v.local(b.m_82425_()),target=find(p,v,FACE);
        return target.y==0?at.equals(target):Math.abs(at.x)<=2&&at.y>=7&&at.y<=11&&at.z>=9&&at.z<=11;
    }
    private static void watch(ServerPlayer p,Visit v,long now,int record){
        var local=v.local(p.m_20183_());
        double x=p.m_20185_()-v.base.m_123341_()-.5,z=p.m_20189_()-v.base.m_123343_()-.5;
        boolean low=local.y>=0&&local.y<=2;
        if(v.d==0&&v.s==4&&has(record,BOATS)){
            boolean here=low&&inside(x,z-10);
            if(here&&!p.m_6144_()&&now-v.lastWord>=100){whisper(p,"这里能听清船上的话。空手潜行两秒。");v.lastWord=now;}
            if(v.hold(here&&p.m_6144_()&&p.m_21205_().m_41619_(),1,now))resolve(p,v,false);
        }else if(v.d==2&&v.s==2&&has(record,GLOVE)){
            boolean here=low&&inside(x,z-13);
            boolean stitch=here&&"minecraft:string".equals(String.valueOf(ForgeRegistries.ITEMS.getKey(p.m_21205_().m_41720_())));
            boolean valid=here&&p.m_6144_()&&(stitch||p.m_21205_().m_41619_());
            if(here&&!valid&&now-v.lastWord>=100){
                whisper(p,"鹿角下潜行两秒。拿线补虎口，空手留原样。线不消耗。");v.lastWord=now;
            }
            if(v.hold(valid,stitch?2:1,now))resolve(p,v,stitch);
        }else if(v.d==4&&v.s==4&&!has(record,TIME)){
            boolean looking=low&&Math.abs(x)<8&&z>=-6&&z<=13&&aimedAtClock(p,v);
            if(v.hold(looking,1,now)){
                remember(p,TIME);sound(p,"block.note_block.bell",1.3f);
                say(p,4,"小钟快了三格。难怪守夜人每回都比我先把门闩上。\n§b"+hint(p,v,record|TIME));
            }
        }else if(v.d==3)strike(p,v,now);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.f_19797_%4!=0)return;
        if(p.m_9236_().m_46472_()==Level.f_46428_||p.m_9236_().m_46472_()==Level.f_46429_||
            p.m_9236_().m_46472_()==Level.f_46430_||!p.m_9236_().m_46472_().m_135782_().m_135827_().equals("fanshen_mine"))return;
        Visit v=nearby(p);if(v==null)return;
        var t=JourneyData.data(p);int record=t.m_128451_(RECORD);if(has(record,1<<v.d))return;
        long now=p.m_9236_().m_46467_(),age=now-v.entered;
        int flag=1<<(v.d*6+v.s);
        if(age>=60&&!has(t.m_128451_(TIPS),flag)&&now-v.lastTouch>=60&&now-v.lastWord>=60&&v.hammerAt<0){
            t.m_128405_(TIPS,t.m_128451_(TIPS)|flag);JourneyData.save(p,t);
            whisper(p,"见闻 · "+hint(p,v,record));v.lastWord=now;
        }
        if(p.f_19797_%28==0&&age>=24)sparkGoal(p,v,record);
        watch(p,v,now,record);
    }
    // 先于原有叩门结算观察，第三声只留给家人，下一次主动敲门才递交回信。
    @SubscribeEvent(priority=EventPriority.NORMAL)
    public static void reply(PlayerInteractEvent.LeftClickBlock e){
        if(e.getAction()!=PlayerInteractEvent.LeftClickBlock.Action.START||
            !(e.getEntity() instanceof ServerPlayer p)||!player(p)||!p.m_6144_()||
            !p.m_21205_().m_41619_()||p.m_9236_().m_46472_()!=Level.f_46428_)return;
        var pos=e.getPos();
        if(!(p.m_9236_().m_8055_(pos).m_60734_() instanceof DoorBlock)||
            p.m_20275_(pos.m_123341_()+.5,pos.m_123342_()+.5,pos.m_123343_()+.5)>36)return;
        String id=block(p,pos);if(!id.startsWith("minecraft:")||id.equals("minecraft:iron_door"))return;
        CompoundTag t=JourneyData.data(p);if(t.m_128451_(ANSWER)==0)return;
        int rec=t.m_128451_(RECORD),delivered=t.m_128451_(HOME),d=unpaidLetter(rec,delivered);
        long now=p.m_9236_().m_46467_();if(d==-1||now<t.m_128454_(KEY+"next"))return;
        t.m_128405_(HOME,delivered|(1<<d));t.m_128356_(KEY+"next",now+32);JourneyData.save(p,t);
        int left=Integer.bitCount((rec&ALL)&~t.m_128451_(HOME));
        say(p,d,homeLine(d,rec,t.m_128451_(Mine.STAGE))+(left>0?"  §7还剩 "+left+" 封。":""));
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){visits.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void move(PlayerEvent.PlayerChangedDimensionEvent e){visits.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void death(LivingDeathEvent e){if(e.getEntity() instanceof ServerPlayer p)visits.remove(p.m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){visits.clear();}
    private RealmChronicle(){}
}
