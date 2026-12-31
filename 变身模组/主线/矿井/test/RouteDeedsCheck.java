package fanshen.mine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** 表中的每一种新战斗动作都须有独立成功样例，并验证换手、场景与装备边界。 */
public final class RouteDeedsCheck {
    private static final Set<String> reached=new HashSet<>();
    private static final String MC="minecraft:",TF="twilightforest:";
    private static int checks;
    private static void hit(String expected,String gear,String form,String fitted,String situation){
        String[] slots=(gear+"   ").split(" ",-1);
        var input=new RouteDeeds.Hit(slots[0],slots[1],slots[2],slots[3],form,
            situation.contains("S")?MC+"silverfish":MC+"zombie",fitted,
            situation.contains("M"),situation.contains("A"),situation.contains("W"),
            situation.contains("N"),situation.contains("E"),situation.contains("L"),situation.contains("T"));
        var found=RouteDeeds.strike(input);
        var want=expected.isEmpty()?Set.<String>of():Set.of(expected.split(" "));
        if(found.size()!=want.size()||!new HashSet<>(found).equals(want))
            throw new AssertionError("判定不符 "+input+" "+found+" 应为 "+expected);
        checks++;
        reached.addAll(found);
    }
    public static void main(String[] args)throws IOException{
        hit("root_blade",TF+"ironwood_sword","","","M");
        hit("fire_blade",TF+"fiery_sword","","","M");
        hit("leaf_edge",TF+"steeleaf_sword","","","M");
        hit("black_edge",MC+"netherite_sword","","","M");
        hit("black_axe",MC+"netherite_axe","","","M");
        hit("",MC+"netherite_axe","","","A");
        hit("whole_arm","","","minecraft:zombie/ARM@0","M");
        hit("whole_arm","","","minecraft:vindicator/FORE@1","M");
        hit("","","","minecraft:vindicator/FORE@1","A");
        hit("tentacle_cut","","","minecraft:squid/TENTACLE@0","MW");
        hit("","","","minecraft:squid/TENTACLE@0","M");
        hit("gill_hunt","","","minecraft:pufferfish/GILL@0","AW");
        hit("pulse_strike","","","twilightforest:hydra/HEART@0","M");
        hit("wing_arrow","","","minecraft:bat/WING@0","A");
        hit("dead_hand","",MC+"zombie","","M");
        hit("bone_arrow","",MC+"skeleton","","A");
        hit("labyrinth_cleave","",TF+"minoshroom","","M");
        hit("jungle_pounce","","alexsmobs:tiger","","M");
        hit("blaze_arrow","",MC+"blaze","","A");
        hit("shell_arrow","",MC+"shulker","","A");
        hit("island_cut","",MC+"enderman","","EM");
        hit("","",MC+"enderman","","M");
        hit("green_archer"," "+TF+"steeleaf_chestplate","","","A");
        hit("phantom_guard"," "+TF+"phantom_chestplate "+TF+"phantom_helmet","","","M");
        hit(""," "+TF+"phantom_chestplate","","","M");
        hit("cinder_step","   "+MC+"netherite_boots","","","AN");
        hit("","   "+MC+"netherite_boots","","","A");
        hit("black_loan"," "+MC+"netherite_chestplate","","","ML");
        hit(""," "+MC+"netherite_chestplate","","","M");
        hit("armour_story"," "+MC+"iron_chestplate","","","T");
        hit("book_guard",MC+"iron_sword","","","MS");
        hit("",MC+"iron_sword","","","M");
        hit("dead_hand fire_blade pulse_strike",TF+"fiery_sword",MC+"zombie","twilightforest:hydra/HEART@0","M");
        String routes;
        try(var in=Objects.requireNonNull(RouteDeedsCheck.class.getResourceAsStream("/routes.tsv"))){
            routes=new String(in.readAllBytes(),StandardCharsets.UTF_8);
        }
        for(String key:reached)if(!routes.contains("~feat_"+key+"~"))throw new AssertionError("无目标 "+key);
        if(reached.size()!=23)throw new AssertionError("新战斗动作总数 "+reached.size());
        System.out.println("RouteDeedsCheck OK "+checks+" 组，覆盖 "+reached.size()+" 个行动");
    }
}
