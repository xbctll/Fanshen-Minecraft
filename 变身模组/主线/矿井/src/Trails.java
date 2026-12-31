package fanshen.mine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.JourneyData.*;

/** 0 至 65 仍用原来的存档号。其余节点按章、路线、节点号追加，改顺序须先迁移。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Trails {
    static final int BASE=66,PER=16,SIZE=6,CHAPTER=PER*SIZE;
    static final String KEY="fanshen.trails.";
    record Step(char kind,String key,int need,String label,String icon){
        String title(){
            String action=switch(kind){
                case 'i'->"带上";case 'm'->"开采";case 'c'->"制作";case 'u'->"使用";
                case 'k'->"击败";case 'n'->"观察";case 'p'->"取蜕·";case 'g'->"移植";
                case 'f'->"化作";case 'a'->"试用";case 'x','s'->"";default->throw new IllegalArgumentException(key);};
            return action+label+(need>1?" ×"+need:"");
        }
        String guide(){
            return switch(kind){
                case 'p'->"亲手击败"+label+"，捡一件金字遗蜕。";
                case 'f'->"化作"+label+"出招，人形借技不算。";
                case 'a'->"化形出招、借技、试接或装上"+label+"的遗蜕，任选一项。";
                case 'g'->"按 G，在异种移植里装上"+label+"。";
                case 'n'->"潜行持书右击"+label+"。";
                case 'i'->"放在随身栏，不扣物品。";
                case 'm'->"用合适的工具采原方块。";
                case 'x'->key.matches("d[0-4]k?[a-e]|d[0-4]lord")?"在指南针地点簿搜据点，潜行右击磁石。":"";
                default->"";
            };
        }
    }
    record Route(int chapter,int gate,String name,String story,List<Step> steps){}
    static final List<Route> ROUTES=loadRoutes();
    static boolean stronghold(int r){return r>=63&&r<=127&&r%16==15;}
    static int route(int node){return node<BASE?-1:(node-BASE)/SIZE;}
    static int first(int route){return BASE+route*SIZE;}
    static int chapter(int node){return node<BASE?node/6:route(node)/PER;}
    static int start(int chapter,int page){return page==0?chapter*6:first(chapter*PER+page-1);}
    static int page(int node){return node<BASE?0:route(node)%PER+1;}
    static Step step(int n){return ROUTES.get(route(n)).steps.get(n%SIZE);}
    static List<Route> loadRoutes(){
        var rows=new ArrayList<Route>();var names=new HashSet<String>();var distinct=new HashSet<String>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(Trails.class.getResourceAsStream("/routes.tsv")),StandardCharsets.UTF_8))){
            for(String line;(line=in.readLine())!=null;){
                String[] a=line.split("[|]",-1);
                if(a.length!=10||Integer.parseInt(a[0])!=1+rows.size()/PER||!names.add(a[2])||a[3].isBlank())throw new IOException("路线格式 "+line);
                var steps=new ArrayList<Step>();
                for(int i=4;i<10;i++){
                    var b=a[i].split("~");
                    if(b.length!=5||!distinct.add(b[0]+"/"+b[1]+"/"+b[2])||b[3].isBlank()||Integer.parseInt(b[2])<1)throw new IOException("重复或无效目标 "+a[i]);
                    var s=new Step(b[0].charAt(0),b[1],Integer.parseInt(b[2]),b[3],b[4]);s.title();steps.add(s);
                }
                int gate=Integer.parseInt(a[1]);
                if(gate< -1||gate>=BASE)throw new IOException("路线入口 "+line);
                rows.add(new Route(rows.size()/PER,gate,a[2],a[3],List.copyOf(steps)));
            }
        }catch(IOException err){throw new UncheckedIOException(err);}
        if(rows.size()!=11*PER)throw new IllegalArgumentException("缺少路线");
        return List.copyOf(rows);
    }
    static void append(List<Spec> out){
        for(Route r:ROUTES){
            int base=out.size();
            for(int i=0;i<SIZE;i++){
                var s=r.steps.get(i);
                int[] before=switch(i){
                    case 0,1->r.gate<0?new int[0]:new int[]{r.gate};
                    case 2,3->new int[]{base+i-2};
                    case 4->new int[]{base+2,base+3};
                    default->new int[]{base+4};
                };
                int line=route(base);
                String links=RouteStory.links(line,i);
                boolean any=i==4;
                if(ChapterRoad.stars(line)&&i==5){
                    before=new int[]{base+1,base+2,base+3,base+4};any=false;
                }else if(stronghold(line)){
                    before=i<5?new int[]{r.gate}:new int[]{base,base+1,base+2,base+3,base+4};
                    any=false;
                }else if(!links.isBlank()){
                    any=links.contains("/");
                    before=links.equals("-")?(r.gate<0?new int[0]:new int[]{r.gate}):
                        Arrays.stream(links.split("[&/]")).mapToInt(x->base+Integer.parseInt(x)).toArray();
                }
                for(int q:before)if(q<0||q>=base+i)throw new IllegalArgumentException("非法路线前置 "+line+" "+i);
                String guide=RouteStory.step(line,i);
                out.add(new Spec(i/2,i%2,s.title(),s.icon,"route",s.need,before,any,guide.isBlank()?s.guide()+r.story:guide,i==5?12+r.chapter*2:2+r.chapter/3));
            }
        }
    }
    static int follow(int index,int style,boolean[] done,boolean[] open){
        if(index>=BASE){
            int base=first(route(index));
            if(ChapterRoad.voyage(route(index))){
                for(int j:new int[]{0,1,2,5})if(!done[base+j]&&open[base+j])return base+j;
                if(!done[base+5])return -1;
            }
            if(!done[base+5]){
                for(int off=5;off>=0;off--)if(!done[base+off]&&open[base+off]){
                    for(int parent:GRAPH.get(base+off).before())if(parent==index)return base+off;
                }
                for(int off=5;off>=0;off--)if(!done[base+off]&&open[base+off])return base+off;
            }
            if(route(index)>=48&&route(index)<54&&route(index)%2==0&&!done[base+11]){
                for(int off=11;off>=6;off--)if(!done[base+off]&&open[base+off])return base+off;
            }
        }
        return Dispatch.follow(index,style,done,open);
    }

    // 两种采样都核对同一批奖杯。位图只在一次检查内使用，不跨背包累加。
    private static final List<String> CROWNS=List.of("twilightforest:naga_trophy","twilightforest:lich_trophy",
        "twilightforest:hydra_trophy","twilightforest:ur_ghast_trophy","twilightforest:snow_queen_trophy");
    static int crownBit(String key){
        int i=CROWNS.indexOf(key);
        return i<0?0:1<<i;
    }
    static int crowns(Map<String,Integer> bag){
        int count=0;
        for(String key:CROWNS)if(bag.getOrDefault(key,0)>0)count++;
        return count;
    }

    // 只在背包和战斗事件或每秒结算时采样。每个部位只解码一次。
    static final class Sample{
        final ServerPlayer p;final CompoundTag t;final Map<String,Integer> bag;
        final Map<String,Set<String>> donors=new HashMap<>();
        final Map<String,Integer> installed=new HashMap<>(),taken=new HashMap<>();
        final int clears,mask,marks;
        Sample(ServerPlayer player,CompoundTag tag,Map<String,Integer> items){
            p=player;t=tag;bag=items;
            var rack=t.m_128469_("fanshen.harvest.v1");var stock=rack.m_128469_("stock");
            var legacy=LegacySlots.read(t.m_128461_("fanshen.growth.v1"));
            for(String id:stock.m_128431_()){
                int cut=id.lastIndexOf('/');int total=stock.m_128451_(id);
                if(cut<=0||total<=0)continue;
                taken.merge(id.substring(0,cut),total,Integer::sum);
                // 只影响收集进度。永久占满相同位置才承认封存样本，不写回装配、不奖励借技。
                String part=id.substring(cut+1);if(legacy.hard(part))installed.merge(part,total,Integer::sum);
            }
            for(String mount:rack.m_128461_("fitted").split(";")){
                int cut=mount.lastIndexOf('/'),end=mount.lastIndexOf('@');if(cut<1||end<=cut)continue;
                String part=mount.substring(cut+1,end);
                installed.merge(part,1,Integer::sum);donors.computeIfAbsent(mount.substring(0,cut),k->new HashSet<>()).add(part);
            }
            clears=t.m_128451_(Delve.CLEAR);mask=t.m_128451_(Delve.SHELF);marks=t.m_128451_(Mine.MASK)&7;
        }
        int value(Step s){
            String k=s.key;
            return switch(s.kind){
                case 'i'->bag.getOrDefault(k,0);
                case 'p'->taken.getOrDefault(k,0);
                case 'g'->installed.getOrDefault(k,0);
                case 'f'->t.m_128451_(KEY+"form."+k);
                case 'a'->donors.containsKey(k)||t.m_128461_("fanshen.bestiary.slot").equals(k)
                    ||t.m_128451_(KEY+"form."+k)>0||t.m_128451_(KEY+"borrow."+k)>0?1:0;
                case 'x'->custom(k);
                default->Orders.value(p,t,new Orders.Goal(s.kind,k,s.need));
            };
        }
        int advancement(String path){
            var adv=p.m_20194_().m_129889_().m_136041_(new ResourceLocation("twilightforest",path));
            return adv!=null&&p.m_8960_().m_135996_(adv).m_8193_()?1:0;
        }
        int carried(String trophy){return bag.getOrDefault("twilightforest:"+trophy+"_trophy",0)>0?1:0;}
        int custom(String k){
            int i=Arrays.asList(Delve.CHARMS).indexOf(k);
            if(i>=0)return mask>>i&1;
            if(k.startsWith("letter"))return t.m_128451_("fanshen.relay.read")>>(k.charAt(6)-'0')&1;
            if(k.length()>2&&k.charAt(0)=='d'&&Character.isDigit(k.charAt(1)))return Realms.metric(p,t,k,donors);
            if((k.startsWith("feast")||k.startsWith("rally"))&&k.length()>5){
                boolean flesh=k.startsWith("feast");
                if(k.endsWith("win"))return (t.m_128451_(P+"wins")&(flesh?1:2))!=0?1:0;
                return t.m_128451_(KEY+k);
            }
            return switch(k){
                case "trade"->Orders.value(p,t,new Orders.Goal('s',"traded_with_villager",1));
                case "hexi"->t.m_128451_(P+"mine");
                case "pitwave"->clears>0||t.m_128451_(Delve.PHASE)>1?1:0;
                case "pitboss","pitclear"->clears;
                case "pitrescue"->t.m_128451_(Mine.STAGE)>0?1:0;
                case "pitshelf"->Integer.bitCount(mask&255);
                case "saved"->t.m_128451_(Mine.STAGE)>=7?1:0;
                case "forged"->bag.getOrDefault("gear",0);
                case "pair"->(int)donors.values().stream().filter(parts->parts.size()>=2).count();
                case "borrow"->t.m_128451_("fanshen.bestiary.borrowed");
                case "skinart"->t.m_128451_("fanshen.bestiary.casts");
                case "palace"->Math.max((marks>>2)&1,t.m_128451_(KEY+k));
                case "tower"->Math.max((marks>>1)&1,t.m_128451_(KEY+k));
                case "lair"->Math.max(marks&1,t.m_128451_(KEY+k));
                case "yeti"->advancement("progress_yeti");
                case "labyrinth"->advancement("progress_labyrinth");
                case "pedestal"->advancement("progress_trophy_pedestal");
                case "knights"->advancement("progress_knights");
                case "nether","end","dragon","pact","worm","victory","devour","rally"->t.m_128451_(P+k);
                case "feed"->t.m_128451_(VoidArena.BITES);
                case "gate"->t.m_128471_(P+"done.56")?1:0;
                case "arena"->t.m_128451_(P+"entered");
                case "encounter"->VoidArena.fights.containsKey(p.m_20148_())?1:0;
                case "seal"->Math.max(t.m_128451_(KEY+"feast"),t.m_128451_(KEY+"rally"));
                case "round"->t.m_128451_(HuntBoard.ROUND);
                case "tough"->t.m_128451_(P+"bosses")+clears;
                case "shadow"->t.m_128471_("fanshen.shadow.known")?1:0;
                case "worlds","relics","lords"->Realms.total(t,k);
                case "crown"->crowns(bag);
                case "museum0","museum1","museum2"->p.m_9236_().m_46472_()!=Level.f_46428_?0:carried(new String[]{"knight_phantom","alpha_yeti","minoshroom"}[k.charAt(6)-48]);
                case "allregions"->marks==7?1:0;
                case "both"->(t.m_128451_(P+"wins")&3)==3?1:0;
                default->t.m_128451_(KEY+k);
            };
        }
    }
    static void add(CompoundTag t,String key){t.m_128405_(KEY+key,Math.min(100000,t.m_128451_(KEY+key)+1));}
    static boolean shadow(ServerPlayer p){
        var s=ShadowArt.scene(p.m_20148_());
        return s!=null&&p.m_9236_().m_46467_()-s.start()<=45;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void kill(LivingDeathEvent e){
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p)||p.m_5833_()||!(e.getEntity() instanceof Monster mob))return;
        var t=data(p);
        if(Shaft.inside(p.m_9236_())){
            add(t,"pitkill");
            if(mob instanceof net.minecraft.world.entity.monster.Spider)add(t,"pitspider");
        }
        if(shadow(p))add(t,"shadowkill");
        save(p,t);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void hit(LivingDamageEvent e){
        if(e.getAmount()<=0||!(e.getSource().m_7639_() instanceof ServerPlayer p)||p.m_5833_()||!(e.getEntity() instanceof Monster))return;
        boolean dragon=e.getEntity() instanceof EndWyrm;
        boolean shade=shadow(p);if(!dragon&&!shade)return;
        var t=data(p);
        if(dragon){
            add(t,"dragonhit");
            if(e.getSource().m_7640_() instanceof net.minecraft.world.entity.projectile.Projectile)add(t,"dragonbow");
            if(e.getSource().m_276093_(net.minecraft.world.damagesource.DamageTypes.f_268464_))add(t,"dragonmelee");
        }
        if(shade)add(t,"shadowhit");
        save(p,t);
    }
    @SubscribeEvent public static void crystal(net.minecraftforge.event.entity.EntityLeaveLevelEvent e){
        var entity=e.getEntity();
        if(!(entity instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal)
            ||!(e.getLevel() instanceof net.minecraft.server.level.ServerLevel level)||level.m_46472_()!=Level.f_46430_||
            entity.m_146911_()!=net.minecraft.world.entity.Entity.RemovalReason.KILLED)return;
        for(var p:level.m_6907_())if(!p.m_5833_()&&p.m_20280_(entity)<128*128){
            var t=data(p);add(t,"crystal");save(p,t);
        }
    }
    static void visit(ServerPlayer p,String key){
        if(key.startsWith("twilightforest:")){
            String k=switch(key.substring(15)){case "aurora_palace"->"palace";case "dark_tower"->"tower";case "hydra_lair"->"lair";default->"";};
            if(!k.isEmpty()){var t=data(p);t.m_128405_(KEY+k,1);save(p,t);}
        }
    }
    private static final String[] TERRITORY={"hydra_lair","dark_tower","aurora_palace"};
    private static final String[] VISIT={"lair","tower","palace"};
    static void process(ServerPlayer p,CompoundTag t){
        if(p.f_19797_%40==0&&"twilightforest:twilight_forest".equals(Waymarks.dim(p))){
            var w=p.m_284548_();
            for(int i=0;i<3;i++){
                if(t.m_128451_(KEY+VISIT[i])>0)continue;
                var id=new ResourceLocation("twilightforest",TERRITORY[i]);
                var st=w.m_9598_().m_175515_(net.minecraft.core.registries.Registries.f_256944_).m_6612_(id);
                if(st.isPresent()&&w.m_215010_().m_220494_(p.m_20183_(),st.get()).m_73603_())t.m_128405_(KEY+VISIT[i],1);
            }
        }
        var sky=VoidArena.skies.get(p.m_20148_());
        if(sky!=null){
            String key=KEY+(sky.flesh()?"feast":"rally");
            t.m_128405_(key,Math.max(t.m_128451_(key),Integer.bitCount(sky.mask())));
        }
        long end=t.m_128454_("fanshen.shadow.ready");
        if(end>t.m_128454_(KEY+"shade.end")){t.m_128356_(KEY+"shade.end",end);add(t,"shade");}
        if(!t.m_128441_(KEY+"powder")&&ForgeRegistries.ITEMS.getKey(p.m_6844_(net.minecraft.world.entity.EquipmentSlot.FEET).m_41720_()).m_135815_().equals("leather_boots")
            &&"minecraft:powder_snow".equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(p.m_9236_().m_8055_(p.m_20183_().m_7495_()).m_60734_()))))t.m_128405_(KEY+"powder",1);
    }
    static final String[] GOODS={"bread","cooked_beef","iron_ingot","golden_carrot","blaze_powder","golden_apple","ender_pearl","firework_rocket","diamond","amethyst_shard","experience_bottle"};
    static final String[] FOOD={"面包","牛排","铁锭","金胡萝卜","烈焰粉","金苹果","末影珍珠","烟花火箭","钻石","紫水晶碎片","附魔之瓶"};
    static final int[] COUNT={3,2,2,3,2,1,2,6,1,4,4};
    static final Map<UUID,Integer> requests=new ConcurrentHashMap<>();
    static void claim(UUID id,int r){if(r>=0&&r<ROUTES.size())requests.putIfAbsent(id,r);}
    record Prize(String id,int count,String name){}
    static final Map<Integer,Prize> supplies=new ConcurrentHashMap<>();
    static Prize supply(int r){
        return supplies.computeIfAbsent(r,n->{
            String s=RouteStory.supply(n);
            int c=n/PER;
            if(s.isBlank())return new Prize("minecraft:"+GOODS[c],COUNT[c],FOOD[c]);
            String[] a=s.split("[*]");
            var item=ForgeRegistries.ITEMS.getValue(new ResourceLocation(a[0]));
            int total=a.length==1?1:Integer.parseInt(a[1]);
            if(item==null||item==Items.f_41852_||total<1||total>new ItemStack(item).m_41741_())throw new IllegalArgumentException("无效路线补给 "+s);
            return new Prize(a[0],total,new ItemStack(item).m_41786_().getString());
        });
    }
    static String prize(int r){
        var gift=supply(r);return gift.name()+" ×"+gift.count();
    }
    static boolean fits(net.minecraft.world.entity.player.Player p,int r){
        var gift=supply(r);int need=gift.count();
        var stack=Delve.item(gift.id(),need);
        for(int i=0;i<36;i++){
            var s=p.m_150109_().m_8020_(i);
            if(s.m_41619_())return true;
            if(ItemStack.m_150942_(s,stack))need-=Math.max(0,s.m_41741_()-s.m_41613_());
        }
        return need<=0;
    }
    static String taken(int r){return KEY+"paid."+r;}
    static String bonus(int n,CompoundTag t){
        if(n<BASE||n%6!=5)return "";
        int r=route(n);
        if(t.m_128471_(taken(r)))return " · 已领";
        if(t.m_128471_(P+"done."+n)&&!t.m_128471_(CHECKED[n]))return " · 旧奖待领";
        return " · "+prize(r);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        var id=p.m_20148_();Integer r=requests.remove(id);
        if(r==null||!p.m_6084_()||p.m_5833_())return;
        var t=data(p);if(!t.m_128471_(P+"done."+(first(r)+5))||t.m_128471_(taken(r)))return;
        if(!fits(p,r)){p.m_5661_(Component.m_237113_("§e补给还在，先腾一个背包格。"),false);return;}
        Prize gift=supply(r);
        t.m_128379_(taken(r),true);save(p,t);
        Relay.give(p,gift.id(),gift.count());
        JourneyData.claimed(id,r,t);
        p.m_5661_(Component.m_237113_("§6"+ROUTES.get(r).name+"  §a"+prize(r)),false);
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){requests.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void stop(net.minecraftforge.event.server.ServerStoppedEvent e){requests.clear();}
    private Trails(){}
}
