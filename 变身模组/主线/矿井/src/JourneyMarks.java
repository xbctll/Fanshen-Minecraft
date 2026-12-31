package fanshen.mine;

import java.util.Map;
import static java.util.Map.entry;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;

/** 只查图号。制作图鉴和核对任务表时不初始化客户端纹理。 */
final class JourneyIndex {
    private JourneyIndex(){}
    private static final Map<String,Integer> BEASTS=Map.ofEntries(
        entry("twilightforest:snow_guardian",30),
        entry("twilightforest:stable_ice_core",31),
        entry("twilightforest:yeti",32),
        entry("twilightforest:minotaur",33),
        entry("twilightforest:maze_slime",34),
        entry("twilightforest:redcap",35),
        entry("twilightforest:helmet_crab",36),
        entry("twilightforest:carminite_ghastling",37),
        entry("twilightforest:death_tome",38),
        entry("twilightforest:lich_minion",39),
        entry("twilightforest:slime_beetle",40),
        entry("twilightforest:lower_goblin_knight",41),
        entry("twilightforest:upper_goblin_knight",42),
        entry("twilightforest:kobold",43),
        entry("twilightforest:fire_beetle",44),
        entry("twilightforest:pinch_beetle",45),
        entry("twilightforest:swarm_spider",46),
        entry("twilightforest:troll",47),
        entry("twilightforest:armored_giant",48),
        entry("twilightforest:giant_miner",49),
        entry("alexsmobs:bone_serpent",56),
        entry("alexsmobs:crimson_mosquito",57),
        entry("alexsmobs:enderiophage",58),
        entry("alexsmobs:void_worm",59),
        entry("cataclysm:ancient_remnant",60),
        entry("cataclysm:aptrgangr",61),
        entry("cataclysm:clawdian",62),
        entry("cataclysm:deepling",63),
        entry("cataclysm:deepling_angler",64),
        entry("cataclysm:deepling_brute",65),
        entry("cataclysm:deepling_priest",66),
        entry("cataclysm:deepling_warlock",67),
        entry("cataclysm:draugr",68),
        entry("cataclysm:elite_draugr",69),
        entry("cataclysm:ender_golem",70),
        entry("cataclysm:ender_guardian",71),
        entry("cataclysm:endermaptera",72),
        entry("cataclysm:ignis",73),
        entry("cataclysm:ignited_berserker",74),
        entry("cataclysm:ignited_revenant",75),
        entry("cataclysm:kobolediator",76),
        entry("cataclysm:koboleton",77),
        entry("cataclysm:lionfish",78),
        entry("cataclysm:maledictus",79),
        entry("cataclysm:netherite_monstrosity",80),
        entry("cataclysm:royal_draugr",81),
        entry("cataclysm:scylla",82),
        entry("cataclysm:the_harbinger",83),
        entry("cataclysm:the_leviathan",84),
        entry("cataclysm:the_prowler",85),
        entry("cataclysm:the_watcher",86),
        entry("cataclysm:urchinkin",87),
        entry("cataclysm:wadjet",88),
        entry("meetyourfight:bellringer",89),
        entry("meetyourfight:dame_fortuna",90),
        entry("meetyourfight:rosalyne",91),
        entry("meetyourfight:swampjaw",92),
        entry("minecraft:blaze",93),
        entry("minecraft:cave_spider",94),
        entry("minecraft:creeper",95),
        entry("minecraft:drowned",96),
        entry("minecraft:elder_guardian",97),
        entry("minecraft:enderman",98),
        entry("minecraft:evoker",99),
        entry("minecraft:ghast",100),
        entry("minecraft:guardian",101),
        entry("minecraft:hoglin",102),
        entry("minecraft:husk",103),
        entry("minecraft:magma_cube",104),
        entry("minecraft:phantom",105),
        entry("minecraft:piglin_brute",106),
        entry("minecraft:pillager",107),
        entry("minecraft:shulker",108),
        entry("minecraft:silverfish",109),
        entry("minecraft:skeleton",110),
        entry("minecraft:slime",111),
        entry("minecraft:spider",112),
        entry("minecraft:stray",113),
        entry("minecraft:vindicator",114),
        entry("minecraft:witch",115),
        entry("minecraft:wither",116),
        entry("minecraft:wither_skeleton",117),
        entry("minecraft:zombie",118)
    );
    static int beast(String key){return BEASTS.getOrDefault(key,-1);}
    static int map(String key){
        if(key.length()>=3&&key.charAt(0)=='d'&&key.charAt(1)>='0'&&key.charAt(1)<='4'){
            int realm=key.charAt(1)-48;
            String part=key.substring(2);
            int slot=switch(part){
                case "a","ka","in"->0;case "b","kb"->1;case "c","kc"->2;
                case "d","kd"->3;case "e","ke"->4;case "lord","blade","again"->5;
                case "near"->124;case "far"->125;case "loot"->126;case "set"->127;
                default->-1;
            };
            return slot>=0&&slot<6?realm*6+slot:slot;
        }
        return switch(key){
            case "yeti"->32;case "palace"->50;case "labyrinth"->51;case "lair"->52;
            case "tower"->53;case "pedestal"->15;case "knights"->42;
            default->key.startsWith("letter")?54+key.charAt(key.length()-1)%2:-1;
        };
    }
}

/** 原有界纹图集和调用接口。图号与新行卷图标共用同一份索引。 */
final class JourneyMarks {
    private static final ResourceLocation PAGE=new ResourceLocation("fanshen_mine","textures/gui/journey_marks.png");
    private static AbstractTexture current;
    static int beast(String key){return JourneyIndex.beast(key);}
    static int map(String key){return JourneyIndex.map(key);}
    static void draw(GuiGraphics g,int n,int x,int y,int size){
        if(n<0||n>=128)return;
        var page=Minecraft.m_91087_().m_91097_().m_118506_(PAGE);
        if(current!=page){page.m_117960_(true,false);current=page;}
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        g.m_280411_(PAGE,x-size/2,y-size/2,size,size,(n%16)*128f,(n/16)*128f,128,128,2048,1024);
    }
    private JourneyMarks(){}
}
