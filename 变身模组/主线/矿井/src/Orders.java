package fanshen.mine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** 在同一份生存统计上核对委托。采集看当前随身物品，战斗与制作记历史，读档不重发。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Orders {
    static final String P="fanshen.orders.";
    record Goal(char kind,String key,int count){}
    record Job(String key,int chapter,String group,String title,String text,List<Goal> goals,Goal prize){}
    record Info(List<Integer> progress,boolean paid,boolean open,boolean met){}
    record Request(int group,String claim){}
    record Report(int group,Map<String,Info> jobs,int paid,String message){}
    static final List<List<Job>> BOOK=load();
    static final int[] GATE={-1,4,5,11,11,22,11,41,47,47,59};
    static final Map<UUID,Report> reports=new ConcurrentHashMap<>();
    private static final Map<UUID,Request> requests=new ConcurrentHashMap<>();
    static final Map<String,Job> byKey=new HashMap<>();
    static { for(var group:BOOK)for(Job j:group)byKey.put(j.key(),j); }
    static String full(String name){return name.contains(":")?name:"minecraft:"+name;}
    private static Goal parse(String text){
        String[] a=text.split("\\*");
        int count=a.length==1?1:Integer.parseInt(a[1]);
        if(count<=0||a.length>2||a[0].length()<2||"icumbksntqrl".indexOf(a[0].charAt(0))<0)throw new IllegalArgumentException(text);
        return new Goal(a[0].charAt(0),a[0].substring(1),count);
    }
    private static List<List<Job>> load(){
        var grouped=new LinkedHashMap<String,List<Job>>();var seen=new HashSet<String>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(Orders.class.getResourceAsStream("/field_notes.tsv")),StandardCharsets.UTF_8))){
            for(String line;(line=in.readLine())!=null;){
                if(line.isBlank()||line.startsWith("#"))continue;
                String[] a=line.split("[|]",-1);
                if(a.length!=7||!seen.add(a[0]))throw new IllegalArgumentException(line);
                int chapter=Integer.parseInt(a[1])-1;
                var goals=Arrays.stream(a[5].split(" ")).map(Orders::parse).toList();
                var gift=parse("i"+a[6]);
                if(chapter<0||chapter>10||goals.size()>4||goals.isEmpty())throw new IllegalArgumentException(line);
                grouped.computeIfAbsent(chapter+":"+a[2],unused->new ArrayList<>()).add(new Job(a[0],chapter,a[2],a[3],a[4],goals,gift));
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        return grouped.values().stream().map(List::copyOf).toList();
    }
    static boolean gate(int chapter,CompoundTag tag){
        if(GATE[chapter]<0||tag.m_128471_(JourneyData.P+"done."+GATE[chapter]))return true;
        return chapter==5&&tag.m_128471_(JourneyData.P+"done.29");
    }
    static int value(ServerPlayer p,CompoundTag tag,Goal goal){
        String key=goal.key();String path=full(key);
        var stats=p.m_8951_();
        switch(goal.kind()){
            case 'r':return (tag.m_128451_("fanshen.relay.read")>>Integer.parseInt(key))&1;
            case 'q':return tag.m_128471_(JourneyData.P+"done."+key)?1:0;
            case 'n':return (tag.m_128451_("fanshen.bestiary."+path)&1)!=0?1:0;
            case 't':return (tag.m_128451_("fanshen.bestiary."+path)&2)!=0?1:0;
            case 'l':return key.equals("saved")?(tag.m_128451_(Mine.STAGE)>=7?1:0):tag.m_128451_(JourneyData.P+key);
            case 's':{
                // 自定义统计按注册对象标识取值。相同文本的新对象不能直接传给 StatType。
                var kind=net.minecraft.core.registries.BuiltInRegistries.f_256771_.m_6612_(new ResourceLocation(path));
                return kind.isPresent()?stats.m_13015_(Stats.f_12988_.m_12902_(kind.get())):0;
            }
            case 'k':{
                var e=ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(path));
                return e==null?0:Math.max(stats.m_13015_(Stats.f_12986_.m_12902_(e)),(tag.m_128451_("fanshen.bestiary."+path)&8)>0?1:0);
            }
            case 'm':{
                var block=ForgeRegistries.BLOCKS.getValue(new ResourceLocation(path));
                return block==null?0:stats.m_13015_(Stats.f_12949_.m_12902_(block));
            }
        }
        var item=ForgeRegistries.ITEMS.getValue(new ResourceLocation(path));
        if(item==null)return 0;
        return switch(goal.kind()){
            case 'i'->p.m_150109_().m_18947_(item);
            case 'c'->stats.m_13015_(Stats.f_12981_.m_12902_(item));
            case 'u'->stats.m_13015_(Stats.f_12982_.m_12902_(item));
            case 'b'->stats.m_13015_(Stats.f_12983_.m_12902_(item));
            default->0;
        };
    }
    static Info check(ServerPlayer p,CompoundTag t,Job job){
        boolean paid=t.m_128471_(P+job.key()),ok=gate(job.chapter(),t),met=true;
        List<Integer> progress=new ArrayList<>();
        for(Goal goal:job.goals()){
            int n=paid?goal.count():Math.min(goal.count(),Math.max(0,value(p,t,goal)));
            progress.add(n);met&=n>=goal.count();
        }
        return new Info(List.copyOf(progress),paid,ok,met);
    }
    static void open(UUID id,int group,String key){requests.putIfAbsent(id,new Request(group,key));}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        UUID id=p.m_20148_();Request req=requests.remove(id);
        if(req==null||req.group()<0||req.group()>=BOOK.size()||p.m_5833_()||!p.m_6084_())return;
        var t=JourneyData.data(p);var list=BOOK.get(req.group());String tip="";
        if(!req.claim().isBlank()){
            Job job=byKey.get(req.claim());
            if(job==null||!list.contains(job)||p.m_7500_())return;
            var status=check(p,t,job);
            if(status.paid())tip="已经交过差了";
            else if(!status.open()||!status.met())tip="条件尚未满足，收集品请带在身上";
            else{
                ItemStack s=Delve.item(full(job.prize().key()),job.prize().count());
                if(s.m_41619_()||s.m_41613_()>s.m_41741_())return;
                if(p.m_150109_().m_36062_()<0)tip="背包请留一格，再点交付";
                else if(p.m_150109_().m_36054_(s)){
                    t.m_128379_(P+job.key(),true);JourneyData.save(p,t);
                    p.m_6756_(8);tip="交付成功，报酬已入包";
                    p.m_6330_(SoundEvents.f_11871_,SoundSource.PLAYERS,.55f,1.3f);
                }
            }
        }
        var out=new HashMap<String,Info>();int paid=0;
        for(Job job:list){var state=check(p,t,job);out.put(job.key(),state);if(state.paid())paid++;}
        reports.put(id,new Report(req.group(),Map.copyOf(out),paid,tip));
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        UUID id=e.getEntity().m_20148_();reports.remove(id);requests.remove(id);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){reports.clear();requests.clear();}
}
