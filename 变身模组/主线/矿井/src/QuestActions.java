package fanshen.mine;

/** 只负责行动目标。在既有界纹之后查询，实际物品更明确或键未知时交给物品渲染。 */
final class QuestActions {
    private QuestActions(){}

    // 这些目标的物品本身就是关键线索。同一页还会出现其制作或持有任务。
    static int itemAction(String key){
        return switch(key){
            case "feat_root_blade","feat_fire_blade","feat_leaf_edge","feat_full" -> 1;
            case "feat_anchor","feat_conduit" -> 2;
            case "feat_ride","feat_depot","feat_dragon_food" -> 7;
            default -> 0;
        };
    }

    static int symbol(String key){
        if(key==null)return -1;
        // 每组对应画稿一行。两次投喂共用原进度键，feed2 仅标识第二个图案。
        return switch(key){
            // 河西站点、清场与回响
            case "feat_path" -> 2000;
            case "pitwave" -> 2001;
            case "feat_cache","feat_provisions" -> 2002;
            case "feat_foreman" -> 2003;
            case "pitclear" -> 2004;
            case "pitshelf" -> 2005;
            case "pitrescue" -> 2006;
            case "saved" -> 2007;
            case "feat_boon" -> 2008;
            case "feat_chord" -> 2009;
            case "feat_pit_shot","feat_axe_shot","feat_relay_shot","feat_bone_arrow",
                "feat_shell_arrow","feat_blaze_arrow","feat_long_shot","feat_green_archer",
                "feat_potion_arrow" -> 2010;
            case "feat_finisher","feat_riposte","feat_reflect" -> 2011;
            case "feat_duo_boon" -> 2012;
            case "feat_pit_venom","pitspider" -> 2013;
            case "hexi" -> 2014;
            case "pitkill" -> 2015;
            // 五界旧迹、生物与两种交互
            case "d0visit","d0ward","feat_river" -> 2016;
            case "d1visit","d1ward" -> 2017;
            case "d2visit","d2ward","feat_bridge" -> 2018;
            case "d3visit","d3ward","feat_rail" -> 2019;
            case "d4visit","d4ward" -> 2020;
            case "wild0meet" -> 2021;
            case "wild1meet" -> 2022;
            case "wild2meet" -> 2023;
            case "wild3meet" -> 2024;
            case "wild4meet" -> 2025;
            case "d0clue","d1clue","d2clue","d3clue",
                "d4clue" -> 2026;
            case "wild0hunt","wild1hunt","wild2hunt","wild3hunt",
                "wild4hunt" -> 2027;
            case "wild0peace","wild1peace","wild2peace","wild3peace",
                "wild4peace","feat_garden" -> 2028;
            case "d0vault","d1vault","d2vault","d3vault",
                "d4vault" -> 2029;
            case "feat_hung" -> 2030;
            case "powder","feat_hush" -> 2031;
            // 护符、共鸣与锻造
            case "bell" -> 2032;
            case "reed" -> 2033;
            case "salt" -> 2034;
            case "wick" -> 2035;
            case "feat_relic" -> 2036;
            case "feat_mixed" -> 2037;
            case "feat_pair_guard" -> 2038;
            case "feat_pair_rush","d0evade","d1evade","d2evade",
                "d3evade","d4evade" -> 2039;
            case "feat_pair_salve" -> 2040;
            case "feat_pair_lantern" -> 2041;
            case "feat_chords" -> 2042;
            case "feat_three_cuts" -> 2043;
            case "feat_torch" -> 2044;
            case "feat_block","feat_offhand","counter" -> 2045;
            case "feat_forge","feat_repair" -> 2046;
            case "forged","feat_armour_story" -> 2047;
            // 移植、借技与出招
            case "pair" -> 2048;
            case "borrow","feat_dragon_loan","feat_black_loan" -> 2049;
            case "feat_dual" -> 2050;
            case "feat_wear_two" -> 2051;
            case "feat_loan_hit","feat_loan_kill","feat_ambush","feat_ice",
                "feat_frost","feat_breath" -> 2052;
            case "feat_change_form" -> 2053;
            case "feat_wear_switch","trade","feat_barter","feat_cleric" -> 2054;
            case "feat_form_hit","feat_island_cut" -> 2055;
            case "feat_pulse_strike" -> 2056;
            case "feat_whole_arm","feat_dead_hand" -> 2057;
            case "feat_hands" -> 2058;
            case "feat_wing_arrow" -> 2059;
            case "feat_gill_hunt" -> 2060;
            case "feat_tentacle_cut","feat_catch" -> 2061;
            case "feat_jungle_pounce" -> 2062;
            case "arc","feat_wand" -> 2063;
            // 界域、投喂与星门
            case "dragon" -> 2064;
            case "crystal" -> 2065;
            case "feat_crystal_shot" -> 2066;
            case "end" -> 2067;
            case "nether" -> 2068;
            case "feat_portal" -> 2069;
            case "worm" -> 2070;
            case "feed" -> 2071;
            case "feed2" -> 2072;
            case "feat_friend" -> 2073;
            case "pact" -> 2074;
            case "feat_signal" -> 2075;
            case "gate" -> 2076;
            case "arena" -> 2077;
            case "seal" -> 2078;
            case "feat_home" -> 2079;
            // 两条终途、四角星印与龙皇阶段
            case "devour" -> 2080;
            case "feastNW" -> 2081;
            case "feastNE" -> 2082;
            case "feastSW" -> 2083;
            case "feastSE" -> 2084;
            case "feastwin" -> 2085;
            case "rally" -> 2086;
            case "rallyNW" -> 2087;
            case "rallyNE" -> 2088;
            case "rallySW" -> 2089;
            case "rallySE" -> 2090;
            case "rallywin" -> 2091;
            case "encounter" -> 2092;
            case "dragonhit" -> 2093;
            case "feat_star" -> 2094;
            case "feat_last_phase" -> 2095;
            // 战果、回收与奖杯
            case "victory" -> 2096;
            case "dragonbow" -> 2097;
            case "dragonmelee","feat_book_guard","feat_knight","feat_witch_blade" -> 2098;
            case "feat_mirror_blade" -> 2099;
            case "feat_chin" -> 2100;
            case "feat_last_cut" -> 2101;
            case "worlds" -> 2102;
            case "relics" -> 2103;
            case "lords" -> 2104;
            case "allregions" -> 2105;
            case "tough" -> 2106;
            case "both" -> 2107;
            case "museum0" -> 2108;
            case "museum1" -> 2109;
            case "museum2" -> 2110;
            case "crown" -> 2111;
            // 万影归刃、驿路与武器动作
            case "shadow" -> 2112;
            case "shade" -> 2113;
            case "shadowhit" -> 2114;
            case "feat_shadow_blade" -> 2115;
            case "feat_dash","feat_ride_distance" -> 2116;
            case "shadowkill" -> 2117;
            case "feat_replay","feat_courier" -> 2118;
            case "feat_eight_letters" -> 2119;
            case "feat_answer","feat_door" -> 2120;
            case "feat_in_water","feat_splash" -> 2121;
            case "feat_trident" -> 2122;
            case "feat_spear" -> 2123;
            case "feat_switch" -> 2124;
            case "feat_web_arrow" -> 2125;
            case "feat_wall" -> 2126;
            case "feat_close" -> 2127;
            default -> -1;
        };
    }
}
