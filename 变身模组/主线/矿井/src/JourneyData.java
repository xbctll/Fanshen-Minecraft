package fanshen.mine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class JourneyData {
    static final String P="fanshen.roadmap.",STYLE=P+"style",TRACK=P+"track";
    // 只表示矿监死亡时的有效装配。旧档的通关、补给和普通讨伐记录继续独立保留。
    static final String FOREMAN_GRAFT=P+"foremanGraft";
    static final String[] CHAPTERS={"开荒","四艺","河西","暮色","下界","灾变","集结","末地","百炼","终焉","万界"};
    static final String[] STYLES={"战士","美食家","法师","变身"};
    static final String[] PERKS={
        "怪物近战伤害 +1。盾挡后短暂加速，接盾反或蓄势冲锋。",
        "尝过的菜越多越强。潜行右击普通食物可饱腹试吃。每三种近战 +1，上限 +4。",
        "对准敌怪右击木棍、烈焰棒或紫水晶，分别施放灵矢、火弹和电弧。命中可升级。",
        "化形攻击附加伤害。收录越多越强，达到 5、12、24 种再各加 1。"
    };
    public record Node(int index,int chapter,int col,int row,String name,String icon,String text,String reward,
            int have,int need,int[] before,boolean any,boolean unlocked,boolean done){}
    public record View(String[] chapters,List<Node> nodes,int style,int tracked,String[] styles,String[] perks,String message,ChapterRoad.Progress roads){}
    record Spec(int col,int row,String name,String icon,String metric,int need,int[] before,boolean any,String tip,int xp){}
    static final List<Spec> GRAPH=load();
    // 对照 7d28b41 和 8c801af 的 routes.tsv，只有动作或对象改变的编号不能直接沿用无名峰值。
    // 已领取、已完成和原计数全部保留。以后改任务时，版本化的峰值跟随动作和对象。
    private static final Set<Integer> REASSIGNED=Set.of(
        75,77,84,96,97,98,99,100,101,104,111,114,115,116,117,118,
        119,125,137,143,153,159,164,167,169,171,176,177,179,185,189,193,
        195,200,221,224,225,233,248,250,251,254,257,266,269,271,275,277,
        281,282,288,289,290,294,296,297,302,308,310,311,322,323,329,332,
        333,335,338,339,342,343,344,345,346,347,350,356,368,374,376,378,
        380,381,382,388,400,412,429,433,434,435,438,439,440,441,442,443,
        452,456,457,458,459,460,461,466,472,473,478,482,496,502,507,508,
        512,527,532,537,551,555,557,563,564,565,566,567,568,574,579,581,
        582,583,584,585,586,587,597,603,609,612,614,625,627,629,630,631,
        632,633,634,635,646,647,652,653,654,659,662,664,665,668,669,671,
        672,673,677,680,681,682,683,689,697,702,703,704,705,706,707,714,
        716,719,724,728,729,742,743,744,750,751,758,761,766,767,769,776,
        780,785,789,790,792,793,794,795,796,797,799,800,801,807,812,818,
        824,834,839,845,848,851,854,855,857,859,863,869,874,875,876,881,
        887,893,895,896,897,898,899,901,902,903,905,906,910,911,917,918,
        919,920,921,923,930,931,932,933,934,937,946,947,948,955,956,957,
        958,961,962,963,964,968,970,974,976,977,992,993,994,995,998,999,
        1000,1001,1003,1004,1005,1006,1007,1008,1014,1019,1020,1021,1022,1023,1024,1025,
        1033,1035,1036,1040,1050,1052,1056,1062,1068,1074,1080,1086,1087,1092,1093,1098,
        1099,1104,1105,1106,1107,1108,1113,1114,1116,1119,1121);
    // 8c801af 之后的换义格子用新的完成位。旧位只保留通关和领取资格，不充当新事件。
    static final Set<Integer> RETOLD=Set.of(
        118,119,248,250,251,438,439,440,441,442,443,456,457,458,459,460,461,
        630,631,632,633,634,635,662,664,665,668,669,671,680,681,682,683,
        702,703,704,705,706,707,743,792,793,794,795,796,797,845,851,854,
        855,857,863,881,887,893,895,896,897,898,899,901,902,903,905,917,
        955,956,957,958,961,962,963,964,1049,1086,1087,1092,1093,1098,1099);
    static String checked(int n){return P+(RETOLD.contains(n)?"deed.":"done.")+n;}
    static final String[] CHECKED=java.util.stream.IntStream.range(0,GRAPH.size()).mapToObj(JourneyData::checked).toArray(String[]::new);
    static boolean record(CompoundTag tag,int n){
        if(tag.m_128471_(CHECKED[n]))return false;
        tag.m_128379_(CHECKED[n],true);
        if(!RETOLD.contains(n))return true;
        if(tag.m_128471_(P+"done."+n))return false;
        tag.m_128379_(P+"done."+n,true);
        return true;
    }
    static String peakKey(int n){
        if(n<Trails.BASE)return P+"max."+n;
        var step=Trails.step(n);
        return P+"peak."+n+"."+step.kind()+"."+step.key();
    }
    static final String[] PEAKS=java.util.stream.IntStream.range(0,GRAPH.size()).mapToObj(JourneyData::peakKey).toArray(String[]::new);
    static int progress(int n,int need,int live,int peak,int legacy,boolean finished){
        if(finished)return need;
        return Math.min(need,Math.max(live,Math.max(peak,REASSIGNED.contains(n)?0:legacy)));
    }
    // 与定时检查共用峰值和旧档迁移规则。前置只限制结算，不限制留下探索记录。
    static int remember(CompoundTag t,int n,int live,boolean migrate){
        String metric=PEAKS[n];
        int prev=t.m_128451_(metric);
        int legacy=migrate&&n>=Trails.BASE&&prev==0&&!REASSIGNED.contains(n)?t.m_128451_(P+"max."+n):0;
        boolean finished=t.m_128441_(CHECKED[n]);
        int count=progress(n,GRAPH.get(n).need,live,prev,legacy,finished);
        if(count>prev&&!finished)t.m_128405_(metric,count);
        return count;
    }
    static boolean settle(CompoundTag t,int n,int count,boolean open){
        return open&&count==GRAPH.get(n).need&&!t.m_128441_(CHECKED[n])&&record(t,n);
    }

    // 索引能由一次入包确认的持有目标。原木按标签合计，五种领主奖杯按同一背包去重。
    private static final Map<String,List<Integer>> HELD=heldIndex();
    private static Map<String,List<Integer>> heldIndex(){
        var out=new HashMap<String,List<Integer>>();
        for(int n=0;n<GRAPH.size();n++){
            String key;
            if(n<Trails.BASE){
                String metric=GRAPH.get(n).metric;
                if(metric.startsWith("#"))key="minecraft:"+metric.substring(1);
                else if(metric.equals("logs"))key=metric;
                else continue;
            }else{
                var step=Trails.step(n);
                if(step.kind()!='i'&&!(step.kind()=='x'&&step.key().equals("crown")))continue;
                key=step.key();
            }
            out.computeIfAbsent(key,k->new ArrayList<>()).add(n);
        }
        return Map.copyOf(out);
    }
    static boolean held(CompoundTag t,String key,int amount){
        var ids=HELD.get(key);
        if(ids==null||amount<=0)return false;
        boolean changed=false;
        for(int n:ids){
            if(t.m_128441_(CHECKED[n])||t.m_128451_(PEAKS[n])>=Math.min(amount,GRAPH.get(n).need))continue;
            remember(t,n,amount,t.m_128451_(P+"roadEdition")<2);
            changed=true;
        }
        return changed;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void pickedUp(PlayerEvent.ItemPickupEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!p.m_6084_()||p.m_5833_())return;
        var picked=e.getStack();
        if(picked.m_41619_())return;
        var id=ForgeRegistries.ITEMS.getKey(picked.m_41720_());
        if(id==null)return;
        String key=id.toString();
        boolean logs=picked.m_204117_(ItemTags.f_13182_);
        boolean crown=Trails.crownBit(key)!=0;
        if(!logs&&!crown&&!HELD.containsKey(key))return;
        // 事件只指出哪种物品发生变化。部分捡起、反复扔捡都以此刻随身总量为准。
        var bag=p.m_150109_();
        int same=0,wood=0,crowns=0;
        for(int i=0;i<bag.m_6643_();i++){
            var stack=bag.m_8020_(i);
            if(stack.m_41619_())continue;
            if(stack.m_41720_()==picked.m_41720_())same+=stack.m_41613_();
            if(logs&&stack.m_204117_(ItemTags.f_13182_))wood+=stack.m_41613_();
            if(crown){
                var other=ForgeRegistries.ITEMS.getKey(stack.m_41720_());
                if(other!=null)crowns|=Trails.crownBit(other.toString());
            }
        }
        if(same==0)return;
        var t=data(p);
        boolean changed=held(t,key,same);
        if(logs)changed|=held(t,"logs",wood);
        if(crown)changed|=held(t,"crown",Integer.bitCount(crowns));
        // 不触发整图重算。保留原来的刷新节奏，统一在 update 内发奖。
        if(changed)p.getPersistentData().m_128365_(Player.PERSISTED_NBT_TAG,t);
    }
    static final Map<UUID,View> snapshots=new ConcurrentHashMap<>();
    static final Map<UUID,Integer> change=new ConcurrentHashMap<>(),targets=new ConcurrentHashMap<>();
    static final Map<UUID,Long> danger=new HashMap<>();
    static final Set<UUID> dirty=new HashSet<>();
    static List<Spec> load(){
        ArrayList<Spec> out=new ArrayList<>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
            JourneyData.class.getResourceAsStream("/expedition.tsv")),StandardCharsets.UTF_8))){
            for(String line;(line=in.readLine())!=null;){
                if(line.isBlank())continue;
                String[] a=line.split("[|]",-1);
                int[] parents=a[5].equals("-")?new int[0]:Arrays.stream(a[5].split("[&/]")).mapToInt(Integer::parseInt).toArray();
                for(int k:parents)if(k<0||k>=out.size())throw new IOException("非法前置 "+line);
                out.add(new Spec(a[0].charAt(0)-48,a[0].charAt(1)-48,a[1],"minecraft:"+a[2],a[3],Integer.parseInt(a[4]),
                    parents,a[5].contains("/"),a[6],Integer.parseInt(a[7])));
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        if(out.size()!=CHAPTERS.length*6)throw new IllegalArgumentException("远征图缺行");
        Trails.append(out);
        return List.copyOf(out);
    }
    static boolean canOpen(int id,boolean[] done,ChapterRoad.Progress roads){
        return done[id]||complete(id,GRAPH.get(id),done)&&roads.open(ChapterRoad.chapter(id));
    }
    public static View view(UUID p){return snapshots.get(p);}

    private static Node node(int n,Spec spec,CompoundTag t,int count,boolean open,boolean done){
        String reward=RETOLD.contains(n)&&!done&&t.m_128471_(P+"done."+n)?"旧功保留":"经验 +"+spec.xp+extras(n);
        return new Node(n,Trails.chapter(n),spec.col,spec.row,spec.name,spec.icon,goalText(spec),
            reward+Trails.bonus(n,t),count,spec.need,spec.before,spec.any,open,done);
    }
    // 只由服端在补给交付后调用。下一刻会复用已完成的节点，须先换掉末项的旧奖励文字。
    static void claimed(UUID player,int route,CompoundTag t){
        JourneyNotice.claimed(player,route);
        snapshots.computeIfPresent(player,(id,view)->{
            int n=Trails.first(route)+5;
            Node end=view.nodes().get(n);
            var nodes=new ArrayList<>(view.nodes());
            nodes.set(n,node(n,GRAPH.get(n),t,end.have(),end.unlocked(),end.done()));
            return new View(view.chapters(),List.copyOf(nodes),view.style(),view.tracked(),view.styles(),view.perks(),view.message(),view.roads());
        });
    }
    public static void choose(UUID p,int style){if(style>=0&&style<4)change.putIfAbsent(p,style);}
    public static void track(UUID p,int index){if(index>=-1&&index<GRAPH.size())targets.put(p,index);}
    static CompoundTag data(ServerPlayer p){return p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG);}
    static void save(ServerPlayer p,CompoundTag t){
        p.getPersistentData().m_128365_(Player.PERSISTED_NBT_TAG,t);dirty.add(p.m_20148_());
    }
    static int oreReward(int i){return switch(i){case 5,10,15,19,27,36,44 -> 2;case 41,47,53 -> 5;default -> 0;};}
    static int sealReward(int i){return switch(i){case 17,23,29,35,41,47,49,52 -> 1;case 53 -> 3;default -> 0;};}
    static String extras(int i){return (oreReward(i)>0?" 矿心 +"+oreReward(i):"")+(sealReward(i)>0?" 战印 +"+sealReward(i):"");}
    static void grow(CompoundTag tag,String key){
        int n=tag.m_128451_(P+key);if(n<100000)tag.m_128405_(P+key,n+1);
    }
    static void seen(CompoundTag t,String key){t.m_128405_(P+key,1);}
    static boolean complete(int id,Spec s,boolean[] done){
        if(id>=Trails.BASE&&id%6==5){
            int r=Trails.route(id);
            if(ChapterRoad.voyage(r)||ChapterRoad.stars(r))return ChapterRoad.special(id,done);
        }
        if(s.before.length==5&&s.metric.equals("route")){
            int n=0;for(int parent:s.before)if(done[parent])n++;return n>=3;
        }
        for(int k:s.before)if(done[k]==s.any)return s.any;
        return !s.any;
    }

    // 任务卡和资源表使用同一句目标。战斗预警由对应遭遇单独发出。
    static String goalText(Spec spec){return spec.tip();}
    // 同刻补录时，先报完成的章末，免得后面章节的库存目标盖掉这条消息。
    static int headline(int previous,int candidate){
        if(candidate<0||candidate>=Trails.BASE||previous>=0&&previous%6==5)return previous;
        return previous==22&&candidate%6!=5?previous:candidate;
    }
    // 章末可以占用回执，双界开放仍须单独告知。首次读档和迁移只补记进度。
    static boolean announceRealms(int node,boolean live){return node==22&&live;}

    // 只在事件或每秒检查一次背包，收集进度取历史峰值，不按同一物品反复累计。
    static void update(ServerPlayer p,String message){
        UUID id=p.m_20148_();
        CompoundTag t=data(p);
        String dim=p.m_9236_().m_46472_().m_135782_().toString();
        if(dim.equals("twilightforest:twilight_forest"))seen(t,"twilight");
        if(dim.equals("fanshen_mine:hexi"))seen(t,"mine");
        if(p.m_9236_().m_46472_()==Level.f_46429_)seen(t,"nether");
        if(p.m_9236_().m_46472_()==Level.f_46430_)seen(t,"end");
        Map<String,Integer> bag=new HashMap<>();
        for(int i=0;i<p.m_150109_().m_6643_();i++){
            ItemStack item=p.m_150109_().m_8020_(i);
            if(item.m_41619_())continue;
            if(item.m_204117_(ItemTags.f_13182_))bag.merge("logs",item.m_41613_(),Integer::sum);
            if(item.m_41782_()&&(item.m_41783_().m_128441_("hexi.forged")||item.m_41783_().m_128441_("fanshen.arsenal.v1")))bag.put("gear",1);
            var key=ForgeRegistries.ITEMS.getKey(item.m_41720_());
            if(key!=null)bag.merge(key.toString(),item.m_41613_(),Integer::sum);
            if(key!=null&&"minecraft".equals(key.m_135827_()))bag.merge("#"+key.m_135815_(),item.m_41613_(),Integer::sum);
        }
        int atlas=t.m_128451_("fanshen.atlas.v1")&255;
        Trails.process(p,t);
        int idx=0,xp=0,num=0,ore=0,seals=0,major=-1,recent=-1,parcel=-1;String last="";
        boolean imported=!t.m_128441_(P+"roadEdition")&&t.m_128441_(P+"done.0");
        boolean migrate=t.m_128451_(P+"roadEdition")<2;
        if(migrate)t.m_128405_(P+"roadEdition",2);
        var sample=new Trails.Sample(p,t,bag);
        boolean[] done=new boolean[GRAPH.size()];
        View previous=snapshots.get(id);
        boolean live=previous!=null&&!migrate&&!imported;
        // 章节可以引用后面的路线。先读上次已结清的事实，新增成果下一刻回算，不递归发奖。
        for(int i=0;i<done.length;i++)done[i]=previous==null?t.m_128471_(CHECKED[i]):previous.nodes().get(i).done();
        var roads=ChapterRoad.scan(t,i->done[i]);
        boolean changed=previous==null||!previous.roads().equals(roads);
        var nodes=new ArrayList<Node>(GRAPH.size());
        for(Spec spec:GRAPH){
            int n=idx++;
            Node cached=previous==null?null:previous.nodes().get(n);
            if(cached!=null&&cached.done()&&t.m_128471_(CHECKED[n])){
                done[n]=true;nodes.add(cached);continue;
            }
            boolean open=canOpen(n,done,roads);
            // 路线不重复扫描背包。锁定的目标先保存已经做到的事，开放时才结算。
            int count=switch(spec.metric){
                case "route" -> sample.value(Trails.step(n));
                case "auto" -> open?1:0;
                case "oreEarned" -> t.m_128451_(Delve.ORE);
                case "clears" -> t.m_128451_(Delve.CLEAR);
                case "shelf" -> Integer.bitCount(t.m_128451_(Delve.SHELF)&255);
                case "realms" -> Integer.bitCount(t.m_128451_(Mine.MASK)&7);
                case "atlas" -> Integer.bitCount(atlas);
                case "both" -> Integer.bitCount(t.m_128451_(P+"wins")&3);
                case "sand" -> atlas&1;
                case "sea" -> (atlas&24)!=0?1:0;
                case "forge" -> (atlas&96)!=0?1:0;
                case "prison" -> (atlas&6)!=0?1:0;
                case "guardian" -> (atlas>>7)&1;
                case "sealsEver" -> t.m_128451_(HuntBoard.ROUND);
                case "species" -> t.m_128451_("fanshen.bestiary.total");
                case "seen" -> t.m_128451_("fanshen.bestiary.seen");
                case "arts" -> t.m_128451_("fanshen.bestiary.casts");
                case "tough" -> t.m_128451_(P+"bosses")+t.m_128451_(Delve.CLEAR);
                case "extra" -> Integer.bitCount(t.m_128451_(P+"extraMask"));
                default -> bag.getOrDefault(spec.metric,t.m_128451_(P+spec.metric));
            };
            count=remember(t,n,count,migrate);
            if(settle(t,n,count,open)){
                xp+=spec.xp;last=spec.name;recent=n;num++;
                ore+=oreReward(n);seals+=sealReward(n);
                major=headline(major,n);
                if(announceRealms(n,live))p.m_5661_(Component.m_237113_("§6攻破巫塔  §a"+JourneyNotice.REALMS),false);
                if(n>=Trails.BASE&&n%6==5&&!t.m_128471_(Trails.taken(Trails.route(n)))){
                    parcel=n;
                    p.m_5661_(Component.m_237113_("§6"+Trails.ROUTES.get(Trails.route(n)).name()+" §a可领 "+Trails.prize(Trails.route(n))+"  §7远征图 › 路线"),false);
                }
            }
            done[n]=t.m_128471_(CHECKED[n]);
            if(cached!=null&&cached.have()==count&&cached.unlocked()==open&&cached.done()==done[n]){
                nodes.add(cached);continue;
            }
            changed=true;
            nodes.add(node(n,spec,t,count,open,done[n]));
        }
        int style=t.m_128451_(STYLE);if(style<0||style>3)style=0;
        int tracked=t.m_128451_(TRACK)-1;
        if(tracked<0||tracked>=GRAPH.size())tracked=-1;
        if(tracked>=0&&done[tracked]){
            boolean[] unlocked=new boolean[done.length];
            for(Node node:nodes)unlocked[node.index()]=node.unlocked();
            tracked=Trails.follow(tracked,style,done,unlocked);
            t.m_128405_(TRACK,tracked+1);
        }
        if(ore>0)t.m_128405_(Delve.ORE,t.m_128451_(Delve.ORE)+ore);
        if(seals>0)t.m_128405_(BattleData.SEALS,t.m_128451_(BattleData.SEALS)+seals);
        p.getPersistentData().m_128365_(Player.PERSISTED_NBT_TAG,t);
        if(done[63]&&!t.m_128471_("fanshen.shadow.known")){
            ShadowArt.unlock(p);
            p.m_5661_(Component.m_237113_("§d绝技 · 万影归刃    按 End 突进，接两秒连击后引爆。"),false);
        }
        if(xp>0){
            p.m_6756_(xp);
            // 初次建立快照和旧进度补录只记账。密集达成时由同一回执合并声音与角标。
            if(live){
                var ticket=JourneyNotice.make(major,parcel,recent,num,xp,p.m_9236_().m_46467_());
                String sound=JourneyNotice.post(id,ticket);
                if(!sound.isEmpty()&&!CopperGallery.busy(p)&&!Realms.crowned(id)&&!VoidArena.here(p.m_9236_()))
                    Score.cue(p,sound,1f);
            }
            if(imported&&num>3)p.m_5661_(Component.m_237113_("§6远征图 · 补记 "+num+" 个已完成的目标  §a经验 +"+xp+(ore>0?" 矿心 +"+ore:"")+(seals>0?" 战印 +"+seals:"")),false);
            else
            p.m_5661_(Component.m_237113_("§6远征完成 · "+(major<0?last:GRAPH.get(major).name)+(num>1?" 等 "+num+" 项":"")+"  §a经验 +"+xp+(ore>0?" 矿心 +"+ore:"")+(seals>0?" 战印 +"+seals:"")),false);
        }
        if(changed||previous.style()!=style||previous.tracked()!=tracked||!previous.message().equals(message))
            snapshots.put(id,new View(CHAPTERS,List.copyOf(nodes),style,tracked,STYLES,PERKS,message,roads));
        if(changed)dirty.add(id);else dirty.remove(id);
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||!p.m_6084_()||p.m_5833_())return;
        UUID id=p.m_20148_();long now=p.m_9236_().m_46467_();
        Integer style=change.remove(id),tracked=targets.remove(id);
        String msg="";
        if(style!=null){
            if(now-danger.getOrDefault(id,-1000L)<160)msg="脱战 8 秒后可换流派";
            else{Mine.put(p,STYLE,style);msg="已选 "+STYLES[style];}
        }
        if(tracked!=null){Mine.put(p,TRACK,tracked+1);msg=tracked==-1?"已取消追踪":"已追踪 "+GRAPH.get(tracked).name;}
        if(!msg.isEmpty()||!snapshots.containsKey(id)||p.f_19797_%20==0||dirty.contains(id))update(p,msg);
    }
    // 史莱姆、岩浆怪和幻翼都属于 Enemy，但不继承 Monster。
    static boolean hostileType(Class<?> type){return Enemy.class.isAssignableFrom(type);}
    static boolean claimDefeat(CompoundTag flags,String id,Object victim,boolean allied){
        if(allied||flags.m_128441_(P+"counted"))return false;
        if(id.equals("twilightforest:lich")){
            try{if(!Boolean.FALSE.equals(victim.getClass().getMethod("isShadowClone").invoke(victim)))return false;}
            catch(ReflectiveOperationException ex){return false;}
        }
        flags.m_128379_(P+"counted",true);
        return true;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void boss(LivingDeathEvent e){
        var victim=e.getEntity();
        var source=e.getSource();
        var killer=source.m_7639_();
        // 暮色三境与巫妖本体沿用矿井的持续燃烧归属，不外推至其他生物。
        if(Mine.useBurnCredit(killer!=null,source.m_276093_(net.minecraft.world.damagesource.DamageTypes.f_268468_))){
            String kind=String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(victim.m_6095_()));
            if(!kind.equals("twilightforest:lich")&&Combat.region(kind)==0)return;
            if(!(victim.m_21232_() instanceof ServerPlayer owner)||!Mine.eligible(
                    owner.m_9236_().m_46472_().m_135782_().toString(),owner.m_9236_()==victim.m_9236_(),
                    owner.m_6084_(),owner.m_5833_(),owner.m_7500_(),owner.m_7307_(victim)||victim.m_7307_(owner)))return;
            killer=owner;
        }
        if(!(killer instanceof ServerPlayer p)||p.m_5833_())return;
        String id=String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(victim.m_6095_()));
        if(!claimDefeat(victim.getPersistentData(),id,victim,p.m_7307_(victim)||victim.m_7307_(p)))return;
        var tag=data(p);
        if(hostileType(victim.getClass()))grow(tag,"enemies");
        if(id.equals("twilightforest:naga"))seen(tag,"naga");
        if(id.equals("twilightforest:lich"))seen(tag,"lich");
        if(id.equals("minecraft:ender_dragon"))grow(tag,"dragon");
        int extra=List.of("meetyourfight:swampjaw","meetyourfight:bellringer","meetyourfight:dame_fortuna","meetyourfight:rosalyne").indexOf(id);
        if(extra>=0)tag.m_128405_(P+"extraMask",tag.m_128451_(P+"extraMask")|(1<<extra));
        if(Set.of("twilightforest:naga","twilightforest:lich","twilightforest:hydra","twilightforest:ur_ghast","twilightforest:snow_queen","cataclysm:ancient_remnant","cataclysm:the_harbinger","cataclysm:maledictus","cataclysm:the_leviathan","cataclysm:scylla","cataclysm:netherite_monstrosity","cataclysm:ignis","cataclysm:ender_guardian").contains(id))grow(tag,"bosses");
        save(p,tag);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)
    public static void table(PlayerInteractEvent.RightClickBlock e){
        if(e.getEntity() instanceof ServerPlayer p&&!p.m_5833_()&&p.m_6144_()&&e.getItemStack().m_41619_()&&!Shaft.inside(p.m_9236_())&&
          p.m_9236_().m_8055_(e.getPos()).m_60713_(net.minecraft.world.level.block.Blocks.f_50625_)){
            Mine.put(p,P+"bench",1);dirty.add(p.m_20148_());
        }
    }
    static String welcomeText(CompoundTag t){
        String ledger="§6远征图 §r按反斜杠打开。";
        if(!t.m_128471_(P+"done.0")&&!t.m_128471_(P+"done.1")&&!t.m_128471_(P+"done.5"))return ledger+"带齐四块原木，或先对付三只敌怪。";
        if(!t.m_128471_(P+"done.5"))return ledger+"完成「锻造台」，取得普通灯笼和一枚本章章印。";
        if(!t.m_128471_(P+"done.11")){
            if(ChapterRoad.used(t))return ledger+"人形借技已记入第二章。进度见「四艺」里的「两途」。";
            return ledger+"第二章「四艺」任选一门训练。想借技，装上同种生物的两种部位，以人形出招。";
        }
        return ledger+"「两途」查章节目标，「路线」领补给。";
    }
    @SubscribeEvent public static void welcome(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            update(p,"");
            p.m_5661_(Component.m_237113_(welcomeText(data(p))),false);
        }
    }
    static void remove(UUID id){JourneyNotice.remove(id);snapshots.remove(id);danger.remove(id);change.remove(id);targets.remove(id);dirty.remove(id);}
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){JourneyNotice.clear();snapshots.clear();danger.clear();change.clear();targets.clear();dirty.clear();}
}
