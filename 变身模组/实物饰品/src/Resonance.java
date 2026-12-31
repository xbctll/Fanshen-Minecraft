package fanshen.worn;
import java.util.*;
enum Resonance {
    FROST("霜痕","meetyourfight:spectres_eye","relics:ice_skates",100),
    VEIL("蜕影","meetyourfight:caged_heart","relics:midnight_robe",900),
    ECHO("葬钟","meetyourfight:tomb_planter","relics:hunter_belt",180),
    EMBER("余烬","enigmaticlegacy:blazing_core","meetyourfight:ace_of_iron",600);
    final String title,first,second;
    final int delay;
    Resonance(String title,String first,String second,int delay){
        this.title=title;this.first=first;this.second=second;this.delay=delay;
    }
    boolean ready(Set<String> ids,long now,long last){
        return ids.contains(first)&&ids.contains(second)&&(last<0 || now-last>=delay);
    }
    static boolean threshold(float hp,float max,float damage){
        return hp>max*.35 && hp-damage<=max*.35 && hp>damage;
    }
}
