package fanshen.mine;

import java.util.*;

/** 只在敌对目标实际受伤后试算。装配条件指安装记录，不把出招之外的动作算成发动借技。 */
final class RouteDeeds {
    record Hit(String hand,String chest,String head,String feet,String form,String enemy,String fitted,
               boolean melee,boolean missile,boolean water,boolean nether,boolean end,boolean loan,boolean trimmed){}

    static List<String> strike(Hit h){
        List<String> out=new ArrayList<>();
        if(h.melee){
            switch(h.hand){
                case "twilightforest:ironwood_sword" -> out.add("root_blade");
                case "twilightforest:fiery_sword" -> out.add("fire_blade");
                case "twilightforest:steeleaf_sword" -> out.add("leaf_edge");
                case "minecraft:netherite_sword" -> out.add("black_edge");
                case "minecraft:netherite_axe" -> out.add("black_axe");
            }
            if(h.fitted.contains("/ARM@")||h.fitted.contains("/FORE@"))out.add("whole_arm");
            if(h.water&&h.fitted.contains("/TENTACLE@"))out.add("tentacle_cut");
            if(h.form.equals("alexsmobs:tiger"))out.add("jungle_pounce");
            if(h.form.equals("minecraft:zombie"))out.add("dead_hand");
            if(h.form.equals("twilightforest:minoshroom"))out.add("labyrinth_cleave");
            if(h.form.equals("minecraft:enderman")&&h.end)out.add("island_cut");
        }
        if(h.missile){
            if(h.form.equals("minecraft:skeleton"))out.add("bone_arrow");
            if(h.form.equals("minecraft:shulker"))out.add("shell_arrow");
            if(h.form.equals("minecraft:blaze"))out.add("blaze_arrow");
            if(h.fitted.contains("/WING@"))out.add("wing_arrow");
            if(h.chest.equals("twilightforest:steeleaf_chestplate"))out.add("green_archer");
        }
        if(h.water&&h.fitted.contains("/GILL@"))out.add("gill_hunt");
        if(h.fitted.contains("/HEART@")&&h.melee)out.add("pulse_strike");
        if(h.chest.equals("twilightforest:phantom_chestplate")&&h.head.equals("twilightforest:phantom_helmet"))out.add("phantom_guard");
        if(h.nether&&h.feet.equals("minecraft:netherite_boots"))out.add("cinder_step");
        if(h.chest.equals("minecraft:netherite_chestplate")&&h.loan)out.add("black_loan");
        if(h.trimmed)out.add("armour_story");
        if(h.enemy.equals("minecraft:silverfish")&&h.hand.equals("minecraft:iron_sword")&&h.melee)out.add("book_guard");
        return out;
    }
    private RouteDeeds(){}
}
