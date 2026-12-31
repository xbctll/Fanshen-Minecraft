package fanshen;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.ForgeRegistries;

record Species(String id,String name,String kind,String offering,String pair,String part,String art,String lore) {
    static final Map<String,Species> ALL=read();
    static Map<String,Species> read(){
        Map<String,Species> rows=new LinkedHashMap<>();
        try(var r=new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(Species.class.getResourceAsStream("/bestiary.tsv")),StandardCharsets.UTF_8))){
            for(String line;(line=r.readLine())!=null;){
                if(line.isBlank())continue;
                String[] s=line.split("\\t",-1);
                if(s.length!=8||s[4].length()!=2||rows.containsKey(s[0]))throw new IOException("图鉴条目无效 "+s[0]);
                rows.put(s[0],new Species(s[0],s[1],s[2],s[3],s[4],s[5],s[6],s[7]));
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        return Collections.unmodifiableMap(rows);
    }
    static Species find(EntityType<?> type){return ALL.get(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(type)));}
    EntityType<?> type(){return ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));}
    Item gift(){return ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft",offering));}
    String giftText(){return gift()==null?"暂无":new ItemStack(gift()).m_41786_().getString();}
    char move(){return pair.charAt(0);}
    char trait(){return pair.charAt(1);}
    boolean boss(){return kind.equals("首领");}
    boolean playable(){return !kind.equals("占位");}
    boolean archive(){return kind.equals("异闻");}
    Form legacy(){
        if(!id.startsWith("minecraft:"))return Form.HUMAN;
        return Form.read(id.substring(10));
    }
    String talent(){return switch(trait()){
        case '刃' -> "攻击 +1"; case '甲' -> "护甲 +2"; case '稳' -> "抗击退 +15%";
        case '捷' -> "移速 +8%"; case '血' -> "生命上限 +2"; case '眼' -> "暗视";
        case '鳃' -> "水下呼吸"; case '采' -> "急迫 I"; case '毒' -> "每秒解毒";
        case '翎' -> "缓降"; case '跳' -> "跳跃提升 I"; case '火' -> "抗火";
        default -> throw new IllegalArgumentException(id);
    };}
    String moveText(){return switch(move()){
        case '噬' -> "近身撕咬，回复 2 点生命"; case '猎' -> "锁定猎物，随后两击追加伤害";
        case '冲' -> "扇面撞击，猛推近敌"; case '缚' -> "缠住前方目标，强减速";
        case '跃' -> "蹬击单体，获得跳跃提升"; case '羽' -> "翼风击退四周敌人并缓降";
        case '震' -> "近身群震，击飞周围敌人"; case '焰' -> "前方火浪，点燃 3 秒";
        case '霜' -> "寒潮扩散，减速并削弱"; case '毒' -> "射入毒素并削弱目标";
        case '电' -> "电弧命中至多三敌"; case '射' -> "朝准星发出 12 格穿刺";
        case '隐' -> "隐身并加速脱离"; case '佑' -> "获得抗性与临时护盾";
        case '潮' -> "水息与海豚之佑，水中疗伤"; case '鸣' -> "显形并削弱附近敌人";
        case '疗' -> "清除中毒，短时再生"; case '爆' -> "冲击四周，不破坏地形";
        default -> throw new IllegalArgumentException(id);
    };}
    int xp(){return boss()?40:kind.equals("敌对")?8:4;}
    int cooldown(){return switch(move()){
        case '疗','佑','隐','潮' -> 240;
        case '爆','震','鸣','霜' -> 150;
        case '射','猎','冲','噬' -> 90;
        default -> 120;
    };}
}
