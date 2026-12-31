package fanshen.mine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.Mine.*;
import static fanshen.mine.Shaft.*;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Delve {
    static final String ROOT="hexi.", PHASE=ROOT+"phase", PATH=ROOT+"path", RUN=ROOT+"run", CLEAR=ROOT+"clear",
        ORE=ROOT+"ore", BOONS=ROOT+"boons", HIDDEN=ROOT+"cache", SHELF=ROOT+"shelf", SEED=ROOT+"seed";
    static final String[] CHARMS={"bell","reed","salt","wick","shield","mark","pendulum","twins"};
    static final String[] NAMES={"守门人残铃 · 盾挡反制","归风苇结 · 高处落地保护","渡鸦白盐 · 击杀解毒","沉船灯芯 · 水中击杀换气",
        "誓盾余烬 · 盾挡反击点燃","三连猎印 · 三击减速","血偿钟摆 · 受伤后击杀回血","双魂锁链 · 双杀隐身疾跑"};
    static final String[] GIFTS={"开刃 · 本轮近战伤害 +2","回春 · 本轮杀敌回复 3 点","岩甲 · 本轮受怪物伤害减少 25%",
        "碎骨 · 本轮追击再加 4 点","疾行 · 本轮命中怪物后加速","绝境 · 本轮半血以下近战 +4"};
    enum Page { START,CONTINUE,SMITH,BOON,TROPHY,RESCUE }
    record Menu(Page kind,int serial,BlockPos pos,int phase,String title,String sub,List<String> labels){}
    record Pick(int serial,int button){}
    static final Map<UUID,Menu> view=new ConcurrentHashMap<>();
    static final Map<UUID,Pick> requests=new ConcurrentHashMap<>();
    static final Map<UUID,Menu> active=new HashMap<>();
    private static int serial;
    static int path(ServerPlayer p){
        int chosen=get(p,PATH);
        return chosen==7||chosen==8?chosen:get(p,STAGE);
    }
    static boolean has(ServerPlayer p,int bit){
        return inside(p.m_9236_()) && get(p,PHASE)>0 && get(p,PHASE)<7 && (get(p,BOONS)&(1<<bit))!=0;
    }
    static void show(ServerPlayer p,Page kind,BlockPos pos,String title,String sub,String...labels){
        publish(p.m_20148_(),new Menu(kind,++serial,pos,get(p,PHASE),title,sub,List.of(labels)));
    }
    static void publish(UUID id,Menu next){
        // 长按同一座台子会发来几次交互。内容没变就沿用玩家眼前这张单子。
        Menu old=active.get(id);
        if(old!=null&&old.kind==next.kind&&old.phase==next.phase&&Objects.equals(old.pos,next.pos)
                &&old.title.equals(next.title)&&old.sub.equals(next.sub)&&old.labels.equals(next.labels))next=old;
        active.put(id,next);
        view.put(id,next);
    }
    static Menu take(UUID id,Pick pick){
        Menu menu=active.get(id);
        if(menu==null||menu.serial!=pick.serial||pick.button<0||pick.button>=menu.labels.size())return null;
        active.remove(id);
        view.remove(id,menu);
        return menu;
    }
    static void clear(ServerPlayer p){
        UUID key=p.m_20148_();view.remove(key);requests.remove(key);active.remove(key);
        CopperGallery.clear(p);Quarry.forget(p);fights.remove(key);
    }
    static void travelIn(ServerPlayer p){
        if(p.m_9236_().m_46472_()!=Level.f_46428_ || p.m_20159_() || p.m_5833_())return;
        ServerLevel l=p.m_20194_().m_129880_(KEY);
        if(l==null){say(p,"河西矿井未加载。请使用包含矿井维度的新世界。",false);return;}
        if(!l.m_6907_().isEmpty()){say(p,"当前为单人矿井，已有玩家在内。",false);return;}
        var root=p.getPersistentData();var t=root.m_128469_(Player.PERSISTED_NBT_TAG);
        t.m_128356_(ROOT+"home",p.m_20183_().m_121878_());root.m_128365_(Player.PERSISTED_NBT_TAG,t);
        build(l);
        int phase=get(p,PHASE);
        for(int i=0;i<3;i++)gate(l,i,phase>=i*2+1);
        p.m_8999_(l,0.5,32,0.5,0,0);
        say(p,"§e河西矿井§r · 右击前方制图台选打法，左边铁砧锻造。\n空手潜行点灯笼随时返回。中途离开，未清的房间重打。",false);
    }
    static void back(ServerPlayer p){
        if(!inside(p.m_9236_()))return;
        ServerLevel l=p.m_20194_().m_129783_();
        var t=p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG);
        BlockPos origin=t.m_128441_(ROOT+"home")?BlockPos.m_122022_(t.m_128454_(ROOT+"home")):l.m_220360_();
        BlockPos safe=null;
        outer:for(int radius=0;radius<=5;radius++)for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
            if(Math.max(Math.abs(x),Math.abs(z))!=radius)continue;
            for(int dy:new int[]{0,1,-1,2,-2,3}){
                BlockPos b=origin.m_7918_(x,dy,z);
                if(l.m_46859_(b)&&l.m_46859_(b.m_7494_())&&l.m_8055_(b.m_7495_()).m_280555_()
                  &&!Set.of("minecraft:magma_block","minecraft:campfire","minecraft:cactus").contains(block(l,b.m_7495_()))){safe=b;break outer;}
            }
        }
        if(safe==null)safe=at(origin.m_123341_(),l.m_6924_(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,origin.m_123341_(),origin.m_123343_())+1,origin.m_123343_());
        p.m_8999_(l,safe.m_123341_()+0.5,safe.m_123342_(),safe.m_123343_()+0.5,0,0);
        say(p,"已回到地面。矿心 "+get(p,ORE)+"，讨伐 "+get(p,CLEAR)+" 次。",false);
    }
    static ItemStack item(String id,int count){
        return new ItemStack(Objects.requireNonNull(ForgeRegistries.ITEMS.getValue(new ResourceLocation(id)),id),count);
    }
    static boolean give(ServerPlayer p,ItemStack stack){
        if(stack.m_41619_()||p.m_150109_().m_36062_()<0){say(p,"背包请留一格，腾好再领。",false);return false;}
        return p.m_150109_().m_36054_(stack);
    }
    static void smith(ServerPlayer p,int index){
        int cost=new int[]{4,6,16}[index];
        if(get(p,ORE)<cost){say(p,"还差 "+(cost-get(p,ORE))+" 枚矿心。清房、探支洞、击败矿监都能获得。",false);return;}
        String[] ids={"iron_sword","iron_chestplate","diamond_axe"};
        ItemStack gear=item("minecraft:"+ids[index],1);
        gear.m_41714_(Component.m_237113_(new String[]{"§6缺齿 · 河西长剑","§b护井 · 铆钉胸甲","§d断索 · 矿监战斧"}[index]));
        gear.m_41663_(index==1?Enchantments.f_44965_:Enchantments.f_44977_,index==0?2:3);
        gear.m_41663_(Enchantments.f_44986_,2);
        gear.m_41784_().m_128405_("hexi.forged",index+1);
        if(!give(p,gear))return;
        put(p,ORE,get(p,ORE)-cost);
        say(p,"淬火完成，剩余矿心 "+get(p,ORE)+"。",false);
    }
    static int option(ServerPlayer p,int i){
        int pool=get(p,PHASE)==6?CHARMS.length:6;
        int start=Math.floorMod(get(p,SEED),pool);
        if(pool==CHARMS.length){
            // 未集齐前，每轮至少出现一件还没领过的护符。
            int owned=get(p,SHELF);
            for(int j=0;j<pool;j++)if((owned&(1<<((start+j)%pool)))==0){start+=j;break;}
        }else if(get(p,PHASE)==4)start+=3;
        return (start+i)%pool;
    }
    static void station(ServerPlayer p,BlockPos b){
        int phase=get(p,PHASE);
        if(b.equals(DESK)){
            String totals="矿心 "+get(p,ORE)+"   讨伐 "+get(p,CLEAR)+"   护符 "+Integer.bitCount(get(p,SHELF))+"/8";
            if(phase==0||phase==7)show(p,Page.START,b,"河西矿井  /  选择本轮打法",totals,
                "肉身 · 盾挡近身攻击，回击同一敌人获抗性","血肉 · 潜行近战命中，起身再击同一敌人回血","返回地面");
            else show(p,Page.CONTINUE,b,"第 "+get(p,RUN)+" 趟  /  "+(path(p)==7?"肉身":"血肉"),totals,
                "继续 · 沿主巷向前","返回地面 · 保留进度");
        }else if(b.equals(FORGE)){
            show(p,Page.SMITH,b,"河西铁砧  /  永久装备","可用矿心 "+get(p,ORE)+"    武器与胸甲均带耐久 II",
                "4  缺齿 · 锋利 II 铁剑，追击 +2","6  护井 · 保护 III 铁胸甲，格挡加速","16  断索 · 锋利 III 钻石斧，斩杀 +4");
        }else if(b.equals(CACHE)){
            if(phase<2||phase==7||get(p,HIDDEN)==get(p,RUN)){say(p,"清空第一采场后，每趟可凿开一次。",true);return;}
            put(p,HIDDEN,get(p,RUN));put(p,ORE,get(p,ORE)+2);
            say(p,"车辙下的暗袋 · 矿心 +2。",false);
        }else if(b.equals(TOOL)){
            if(get(p,STAGE)>=5){say(p,Quarry.Notices.cage(get(p,STAGE)),false);return;}
            show(p,Page.RESCUE,b,"支线  /  第六个","墙里的纸又答了一声。铁匠用木楔卡住了绞盘。","拿起撬棍 · 听到“缺齿”就起身靠近笼门","扣紧束带 · 听到“就是现在”再松手");
        }else if(b.equals(GEAR))Quarry.operate(p);
        else if(phase>=2&&phase<=6&&phase%2==0&&b.equals(REWARD[phase/2-1])){
            boolean last=phase==6;
            String[] choices=new String[3];
            for(int i=0;i<3;i++){
                int k=option(p,i);
                choices[i]=last?(((get(p,SHELF)&(1<<k))==0?"新 · ":"重复 · ")+NAMES[k]):GIFTS[k];
            }
            show(p,last?Page.TROPHY:Page.BOON,b,last?"矿监的匣子  /  选一件带走":"矿脉回响  /  三选一",
                last?"护符先入背包，按 K 装备。已有的另得 2 矿心。":"本轮有效，选定后打开下一道闸门。",choices);
        }else say(p,"清场后，右击房间尽头的镶金黑石领取奖励。",true);
    }
    static void choose(ServerPlayer p,Menu menu,int i){
        if(!inside(p.m_9236_())||p.m_5833_()||!p.m_6084_()||i<0||i>=menu.labels.size()
            ||menu.phase!=get(p,PHASE)||p.m_20275_(menu.pos.m_123341_()+0.5,menu.pos.m_123342_()+0.5,menu.pos.m_123343_()+0.5)>36)return;
        ServerLevel l=p.m_284548_();
        switch(menu.kind){
            case START -> {
                if(i==2){back(p);return;}
                if(l.m_46791_()==Difficulty.PEACEFUL){say(p,"和平难度无法生成守卫。请在普通或简单难度挑战。",false);return;}
                put(p,PATH,i+7);put(p,RUN,get(p,RUN)+1);put(p,SEED,l.f_46441_.m_188503_(1000000));
                put(p,BOONS,0);put(p,PHASE,1);fights.remove(p.m_20148_());
                for(int j=0;j<3;j++)gate(l,j,j==0);
                say(p,(i==0?"铁匠：“谁敲的盾，就把这一剑还给谁。”":"你刚一蹲下，束带里的手就攥住了刀柄。")+"\n废轨尽头的粗铁块下有个暗袋。",false);
            }
            case CONTINUE -> {if(i==1)back(p);else say(p,"向前走，沿途可在铁砧花费矿心。",false);}
            case SMITH -> smith(p,i);
            case RESCUE -> {
                // 绞盘可能在开页和提交之间已经撑住，不能把已救出的矿工关回去。
                int stage=get(p,STAGE);
                if(stage>=5){say(p,Quarry.Notices.cage(stage),false);return;}
                put(p,STAGE,i==0?1:3);
                say(p,i==0?"潜行右击砂轮，听到“缺齿”就起身靠近笼门。":"潜行右击砂轮，听到“就是现在”再松开。",false);
            }
            case BOON -> {
                put(p,BOONS,get(p,BOONS)|(1<<option(p,i)));
                put(p,PHASE,menu.phase+1);gate(l,menu.phase/2,true);
                String news="前面就是铸钟矿监。";
                if(menu.phase==2){
                    int stage=get(p,STAGE);
                    news=stage<5?"第二采场的吊笼里有人喊救命。":stage<7?Quarry.Notices.cage(stage):"去第二采场的闸门开了。";
                    if(get(p,CopperGallery.CLAIMED)==0)news+=get(p,CopperGallery.PENDING)>0?
                        "\n铜匣还没取空。腾出背包后再右击粗铜块。":"\n第一采场的废轨旁，右击粗铜块能听见回声。";
                }
                say(p,menu.labels.get(i)+"。"+news,false);
            }
            case TROPHY -> {
                int k=option(p,i),owned=get(p,SHELF);
                if(!give(p,item((k<4?"fanshen_worn:":"fanshen_chain:")+CHARMS[k],1)))return;
                if((owned&(1<<k))!=0)put(p,ORE,get(p,ORE)+2);
                put(p,SHELF,owned|(1<<k));put(p,PHASE,7);put(p,BOONS,0);
                p.m_8999_(l,0.5,32,0.5,0,0);
                say(p,"护符收好了。铁砧能打装备，制图台可以再开一趟。",false);
            }
        }
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||!inside(p.m_9236_()))return;
        var id=p.m_20148_();
        Pick pick=requests.get(id);
        if(pick!=null){
            Menu menu=take(id,pick);
            requests.remove(id,pick);
            if(menu!=null)choose(p,menu,pick.button);
        }
        if(inside(p.m_9236_())&&p.m_6084_()&&!p.m_5833_()){
            Quarry.tick(p);
            CopperGallery.tick(p);
        }else CopperGallery.clear(p);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void touch(PlayerInteractEvent.RightClickBlock e){
        Player user=e.getEntity();BlockPos b=e.getPos();
        if(e.getHand()!=InteractionHand.MAIN_HAND||user.m_5833_())return;
        Level l=user.m_9236_();boolean in=inside(l);
        boolean lamp=user.m_6144_()&&e.getItemStack().m_41619_()&&"minecraft:lantern".equals(block(l,b));
        if(!in&&(!lamp||l.m_46472_()!=Level.f_46428_))return;
        if(in&&CopperGallery.here(b)&&"minecraft:raw_copper_block".equals(block(l,b))){
            e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
            if(user instanceof ServerPlayer p)CopperGallery.touch(p,b);
            return;
        }
        if(!lamp&&!b.equals(DESK)&&!b.equals(FORGE)&&!b.equals(CACHE)&&!b.equals(TOOL)&&!b.equals(GEAR)&&!Arrays.asList(REWARD).contains(b))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(user instanceof ServerPlayer p){
            if(lamp){if(in)back(p);else travelIn(p);}
            else station(p,b);
        }
    }
    @SubscribeEvent public static void stop(net.minecraftforge.event.server.ServerStoppedEvent e){
        view.clear();requests.clear();active.clear();
        CopperGallery.stop();
    }
    @SubscribeEvent public static void protect(BlockEvent.BreakEvent e){
        if(inside(e.getPlayer().m_9236_()))e.setCanceled(true);
    }
    @SubscribeEvent public static void place(BlockEvent.EntityPlaceEvent e){
        if(e.getLevel() instanceof ServerLevel l&&inside(l))e.setCanceled(true);
    }
}
