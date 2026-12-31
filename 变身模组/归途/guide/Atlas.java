package fanshen.atlas;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod("fanshen_atlas")
@Mod.EventBusSubscriber(modid="fanshen_atlas")
public final class Atlas {
    static final String KEY="fanshen.atlas.v1";
    static final String[] IDS={"ancient_remnant","the_harbinger","maledictus","the_leviathan","scylla","netherite_monstrosity","ignis","ender_guardian"};
    static final String[] NAMES={"远古遗魂","先驱者","咒翼灵骸","利维坦","斯库拉","下界合金巨兽","焰魔","末影守卫"};
    static final String[] EYES={"desert","mech","cursed","abyss","storm","monstrous","flame","void"};
    static final String[] GRID={
        "gold_ingot chiseled_sandstone emerald dead_bush ender_eye cactus rotten_flesh chiseled_sandstone bone",
        "redstone_block iron_ingot redstone_block iron_ingot ender_eye iron_ingot redstone_block iron_ingot redstone_block",
        "gold_ingot bone gold_ingot phantom_membrane ender_eye phantom_membrane gold_ingot rotten_flesh gold_ingot",
        "crying_obsidian obsidian crying_obsidian obsidian ender_eye obsidian crying_obsidian obsidian crying_obsidian",
        "prismarine_shard lightning_rod prismarine_shard diamond ender_eye diamond prismarine_crystals water_bucket prismarine_crystals",
        "lava_bucket netherite_scrap lava_bucket blackstone ender_eye blackstone lava_bucket netherite_scrap lava_bucket",
        "blaze_powder blaze_powder blaze_powder netherite_scrap ender_eye netherite_scrap soul_sand soul_sand soul_sand",
        "purpur_pillar shulker_shell purpur_pillar end_stone_bricks ender_eye end_stone_bricks purpur_block shulker_shell purpur_block",
    };
    record Progress(int chapter,int kills){}
    // 单人内置服只在翻开手记时向界面传递不可变快照。
    static final Set<UUID> queries=ConcurrentHashMap.newKeySet();
    static final Map<UUID,Progress> pages=new ConcurrentHashMap<>();
    static int chapter(String trail,int road){
        return switch(trail){
            case "HUNT" -> 1;
            case "DISGUISE" -> 2;
            case "RETURN" -> 3;
            case "DONE" -> (road&2)==0?4:(road&4)==0?5:(road&8)==0?6:(road&16)==0?7:8;
            default -> 0;
        };
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !queries.remove(p.m_20148_()))return;
        var t=p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG);
        pages.put(p.m_20148_(),new Progress(chapter(t.m_128461_("fanshen.trail.v1"),t.m_128451_("fanshen.road.v1")),t.m_128451_(KEY)&255));
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        var id=e.getEntity().m_20148_();
        queries.remove(id);
        pages.remove(id);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void slain(LivingDeathEvent e){
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p) || p.m_5833_())return;
        var key=ForgeRegistries.ENTITY_TYPES.getKey(e.getEntity().m_6095_());
        if(key==null || !"cataclysm".equals(key.m_135827_()))return;
        int i=Arrays.asList(IDS).indexOf(key.m_135815_());
        if(i<0)return;
        var root=p.getPersistentData();
        var t=root.m_128469_(Player.PERSISTED_NBT_TAG);
        int old=t.m_128451_(KEY)&255, now=old|(1<<i);
        if(now==old)return;
        t.m_128405_(KEY,now);
        root.m_128365_(Player.PERSISTED_NBT_TAG,t);
        p.m_5661_(Component.m_237113_("§6八方行记 · "+NAMES[i]+"  "+Integer.bitCount(now)+"/8"+
            (now==255?"\n绯雪翻到最后一页，提笔替你添了一行。『今日，两人无事，去河边钓鱼。』":"")),false);
    }
}
