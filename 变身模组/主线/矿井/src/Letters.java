package fanshen.mine;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import static fanshen.mine.Mine.*;

final class Letters {
    static void speed(ServerPlayer p){p.m_7292_(new MobEffectInstance(MobEffects.f_19596_,50,0));}
    static void finisher(ServerPlayer p,int path){
        if(path==7)p.m_7292_(new MobEffectInstance(MobEffects.f_19606_,50,0));
        else p.m_5634_(2);
    }
    // 首胜由 Mine 去重。打法只影响观察，不能据此认定玩家救过人或装过异种部位。
    static String lessonText(int bit,int path){
        return switch(bit){
            case 1 -> switch(path){
                case 7 -> "九头蛇啃了一嘴泥，我这才敢把脚从泥里拔出来。";
                case 8 -> "九头蛇倒下了，我喉咙里还挤着三道喘息。";
                default -> "火沼里最后一个泥泡破了，底下有人咳了一声。";
            };
            case 2 -> switch(path){
                case 7 -> "钟绳从我掌心滑下去，底下有人接住了。";
                case 8 -> "钟声往下沉，我腕上的束带却往上拽。";
                default -> "塔顶的钟停了，塔底又响了一声。";
            };
            case 4 -> switch(path){
                case 7 -> "女王掠过，脚下的冰裂了，我的靴底还在原处。";
                case 8 -> "冰里那个我，抢在我前头答了声「到」。";
                default -> "冰宫空了，冰底还响着一串脚步。";
            };
            default -> "";
        };
    }
    static void lesson(ServerPlayer p,int bit){
        String line=lessonText(bit,Delve.path(p));
        if(!line.isEmpty())say(p,line,false);
    }
    static String letterText(int stage,int mask,int atlas){
        if(stage==5||stage==6)return "吊笼撑住了。到第二采场的支洞，右击老六，听他应声。";
        if(stage!=7&&stage!=8)return "铁匠留了话。“河西第二采场有条支洞，吊笼里还困着人。”";
        int kills=Integer.bitCount(atlas&255);
        if(kills==8)return "八处地名都打了勾。绯雪指着底下那行空白。\n“这行留给谁？”\n“来迟的人。”";
        if(Rescue.ready(mask))return "绯雪把一张纸塞进你袖口。两只手印，一大一小。\n“她要自己写。墨瓶我都赔了先生两只了。”\n纸背抄着八处地名。八方讨伐 "+kills+"/8，按 O 查线索。";
        String home=stage==7?"绯雪把你的指头一根根掰开。“都到家了，还攥着呢？”掌心那道红印，恰好容得下一截撬棍。"
            :"绯雪在桌上敲了两下。你松开攥着的束带，回了第三下。她这才把饭端出来。";
        return home+"\n纸包里夹着半行字。“下回涨水，替他答一声。接他的人还得去。”\n暮色任选两境 · 九头蛇、暮初恶魂、冰雪女王。";
    }
    static void read(ServerPlayer p){
        say(p,letterText(get(p,STAGE),get(p,MASK),get(p,"fanshen.atlas.v1")),false);
    }
}
