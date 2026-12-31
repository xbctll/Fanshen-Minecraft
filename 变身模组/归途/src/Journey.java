package fanshen.road;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import twilightforest.entity.boss.Lich;

@Mod("fanshen_road")
@Mod.EventBusSubscriber(modid="fanshen_road")
public final class Journey {
    private static final String KEY="fanshen.road.v1";
    private static final String[] PAGES={
        "旧书里夹了张字条。绯雪写道：“我去集市了。村口有人找你，别又捧着书走过了头。”\n按 J 看序章。领到罗盘后，主手持指南针潜行右击方块看续篇。",
        "绯雪把我的袖口缝好了，里头多了一行小字。“小时候你走丢，我就循着你掉的书页找你。这回换你自己认路。”\n村民说，失踪的抄书人最后去了暮色森林。在草地挖 2×2 一格深的水池，灌满水，围一圈花，丢入一颗钻石，退开等雷落。",
        "罗盘指针转个不停。我摸了摸袖口的线，才往林子里迈了一步。水面浮着半页纸，字迹和我小时候的字帖一模一样。纸角画着一座四方庭院，围墙缺了一口。\n寻找娜迦庭院，亲自击杀娜迦。用魔法地图找蛇头标记。",
        "石柱底下压着另半页。“塔里那人拿走了我的名字。若有人捡到这张纸，烦请替我把名字抄回来。”落款处只剩一道刮痕。\n寻找巫妖塔，登顶击杀巫妖本体。试着把珍珠弹打回去破盾。",
        "巫妖的笔记里，密密麻麻全是故乡人的名字。最后一行，是我启蒙先生的笔迹。我撕下那一页，照着旧字帖，补全了他的名字。\n回主世界，主手持指南针潜行右击任意床，读完归家篇。",
        "我在门外站了一会儿。屋里传来绯雪的声音。“闩没插。”\n“你怎么认出我的？”\n“你每次想敲门，又怕吵醒我，总要先在门口蹭三下鞋底。”她拉过我的手，“袖口又破了。先生那页字找着了吗？”\n我把纸铺在灯下。这回，我们一起念完了。\n暮色归途 · 完"
    };
    private static void update(ServerPlayer p,String event,boolean display){
        if(p.m_5833_())return;
        var root=p.getPersistentData();
        var tag=root.m_128469_(Player.PERSISTED_NBT_TAG);
        int old=tag.m_128451_(KEY);
        int bits=Road.step(old,"DONE".equals(tag.m_128461_("fanshen.trail.v1"))?"start":"");
        if("twilightforest:twilight_forest".equals(p.m_9236_().m_46472_().m_135782_().toString()))
            bits=Road.step(bits,"enter");
        bits=Road.step(bits,event);
        if(bits!=old){
            tag.m_128405_(KEY,bits);
            root.m_128365_(Player.PERSISTED_NBT_TAG,tag);
            if(bits==31)p.m_6756_(100);
        }
        int stage=Road.stage(bits);
        if(display || stage!=Road.stage(old))
            p.m_5661_(Component.m_237113_("§6【暮色归途】§r"+PAGES[stage]),false);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p)update(p,"",true);
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p)update(p,"",true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true) public static void talk(PlayerInteractEvent.EntityInteract e){
        if(e.getEntity() instanceof ServerPlayer p && e.getTarget() instanceof net.minecraft.world.entity.npc.Villager)
            update(p,"",false);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void kill(LivingDeathEvent e){
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p))return;
        var victim=e.getEntity();
        String id=String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(victim.m_6095_()));
        if(id.equals("twilightforest:naga"))update(p,"naga",false);
        if(id.equals("twilightforest:lich") && victim instanceof Lich boss && !boss.isShadowClone())
            update(p,"lich",false);
    }
    @SubscribeEvent public static void read(PlayerInteractEvent.RightClickBlock e){
        if(e.getHand()!=InteractionHand.MAIN_HAND || !e.getEntity().m_6144_()
            || e.getItemStack().m_41720_()!=Items.f_42522_)return;
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
        if(e.getEntity() instanceof ServerPlayer p){
            var level=p.m_9236_();
            boolean home=level.m_46472_()==Level.f_46428_
                && level.m_8055_(e.getPos()).m_60734_() instanceof BedBlock;
            update(p,home?"home":"",true);
        }
    }
}
