package fanshen.mine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.JourneyData.*;

/** 用实际护甲、口粮、武器和已达成的前置推荐下一站。指引不参与通行资格。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class TravelAdvice {
    private record Pack(int armor,int meals,boolean range,boolean block,boolean milk,boolean fire,boolean arrow,
            boolean axe,boolean bottle,boolean bucket,int parts,int pairs,int wins,int skill){}
    private static final Map<UUID,Pack> packs=new ConcurrentHashMap<>();
    static Pack sample(ServerPlayer p){
        int food=0;boolean range=false,shield=false,milk=false,fire=p.m_21023_(net.minecraft.world.effect.MobEffects.f_19607_);
        boolean arrow=false,axe=false,bottle=false,bucket=false;
        for(int i=0;i<p.m_150109_().m_6643_();i++){
            ItemStack s=p.m_150109_().m_8020_(i);if(s.m_41619_())continue;
            var key=ForgeRegistries.ITEMS.getKey(s.m_41720_());if(key==null)continue;
            String k=key.m_135815_();
            if(s.m_41614_()&&!Set.of("rotten_flesh","spider_eye","poisonous_potato","pufferfish").contains(k))food+=s.m_41613_();
            range|=k.endsWith("bow")||k.equals("trident")||k.endsWith("scepter");
            arrow|=k.endsWith("arrow");shield|=k.endsWith("shield");axe|=k.endsWith("_axe");
            fire|=s.m_41782_()&&s.m_41783_().m_128461_("Potion").endsWith("fire_resistance");
            milk|=k.equals("milk_bucket");bucket|=k.equals("water_bucket");bottle|=k.equals("glass_bottle");
        }
        var t=data(p);
        range|=t.m_128451_(STYLE)==2&&p.m_150109_().m_18947_(net.minecraft.world.item.Items.f_42398_)>0;
        var rack=new Trails.Sample(p,t,Map.of());
        return new Pack((int)p.m_21133_(Attributes.f_22284_),food,range,shield,milk,fire,arrow,axe,bottle,bucket,
            rack.installed.values().stream().mapToInt(n->n).sum(),rack.custom("pair"),t.m_128451_(Mine.MASK)&7,t.m_128451_("fanshen.bestiary.borrowed"));
    }
    static boolean have(View v,int r,int i){
        int n=Trails.first(r)+i;if(n>=v.nodes().size())return false;
        var a=v.nodes().get(n);return a.have()>=a.need();
    }
    public static String brief(UUID id,int chapter,int route){
        if(id==null||chapter<0||chapter>=11)return "";
        Pack b=packs.get(id);View v=view(id);if(b==null||v==null)return "";
        if(route>=0&&route<Trails.ROUTES.size()){
            if(Trails.stronghold(route)){
                int d=(route-63)/16;
                if(b.armor<7+d*2)return "先补胸甲，再试外围据点";
                return switch(d){case 0->"涨潮别跑远，靠近磁石";case 1->"地面发亮就横移";case 2->"躲开冰环再贴身";case 3->"十字将落，斜着走";default->"别往刚落过星的地方退";};
            }
            if(route==48)return b.armor<8?"先拿盾，靠墙打雪怪":"留体力躲第二轮落冰";
            if(route==49)return !have(v,49,0)?"先去雪怪洞窟":b.range?"退两步，别打冰盾底面":"带弓或权杖进冰宫";
            if(route==50)return b.axe?"听到菌香就找木栅栏":"带斧头拆蘑菇房栅栏";
            if(route==51)return !have(v,51,0)?"吃下米诺菇的沙拉酱肉":!b.fire?"先备抗火，别顶着吐息":"反弹火球，等它张嘴";
            if(route==52)return "带一座奖杯，别落在背包里";
            if(route==53)return have(v,53,0)?"先清小恶魂给陷阱充能":"黑松骑士要塞还没打通";
        }
        if(chapter==0)return b.armor<5?"铁不够，优先做盾":"折枝哨能在白天引敌";
        if(chapter==1)return b.parts>=2&&b.pairs==0?"同种不同部位才能借技":b.pairs>0&&b.skill==0?"人形按等号试用借技":"训练只需任选一门";
        if(chapter==2)return b.meals<2?"走前先烤点肉":"矿监抡锤时先离开红圈";
        if(chapter==3){
            if(!v.nodes().get(22).done())return b.range?"反弹珍珠先拆巫妖护盾":"带上木棍，法师能破盾";
            if(Integer.bitCount(b.wins)>=2)return b.wins==7?"三境已通，去高原或下界":"可去下界，暮色高原需三胜";
            if((b.wins&4)==0&&have(v,49,0))return "雪原已开，去极光宫殿";
            if((b.wins&1)==0&&have(v,51,0))return b.fire?"火沼已开，去九头蛇巢穴":"可进火沼，带上抗火药水";
            if((b.wins&2)==0&&have(v,53,0))return "骑士已败，去幽冥高塔";
            return b.armor>=11?"先试雪原，或去牛头人迷宫":"护甲偏薄，先清巫塔补给";
        }
        if(b.meals<2)return "背包里的口粮先拿到身上";
        return switch(chapter){
            case 4->b.fire?"抗火已备，去要塞找烈焰人":"带金靴，猪灵蛮兵仍会攻击";
            case 5->b.armor<13?"先探沙漠，近战带盾":"按 O 看各地首领唤醒线索";
            case 6->b.pairs<1?"开万灵谱挑两种同源部位":"挑好借技再出发";
            case 7->!b.bucket?"带桶水，防末影人围攻":!b.bottle?"带空瓶收龙息":"先拆水晶，再守祭坛";
            case 8->"没练满也能先去终焉";
            case 9->"哭泣黑曜石前拿信物选路";
            case 10->"回乡也好，留下再战也行";
            default->"";
        };
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase==TickEvent.Phase.END&&e.player instanceof ServerPlayer p&&(p.f_19797_%20==0||!packs.containsKey(p.m_20148_())))packs.put(p.m_20148_(),sample(p));
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){packs.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){packs.clear();}
    private TravelAdvice(){}
}
