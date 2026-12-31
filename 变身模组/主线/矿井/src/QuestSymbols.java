package fanshen.mine;

/** 画面身份只由任务类型、对象和目标量决定。图号不写入角色存档。 */
final class QuestSymbols {
    static final int ORE=1066;
    private static final int UNMAPPED=-2;
    private QuestSymbols(){}

    static int symbol(int nodeId,int fallback){
        if(nodeId<0)return fallback;
        if(nodeId<Trails.BASE)return 1000+nodeId;
        int i=nodeId-Trails.BASE;
        if(i>=Table.ICON.length)return fallback;
        int code=Table.ICON[i];
        return code==UNMAPPED?fallback:code;
    }

    /** 右上角的追踪星、锁和完成勾独立绘制。这里仅给出左下角的动作。 */
    static int action(int nodeId){
        int i=nodeId-Trails.BASE;
        return i<0||i>=Table.ACTION.length?0:Table.ACTION[i];
    }

    // 旧路线图只比对同一路线。整章同屏后，另一条路线也可能用同一物品表达不同动作。
    static int chapterBadge(int nodeId){
        int i=nodeId-Trails.BASE;
        return i<0||i>=Table.EXTRA.length?0:actionSymbol(Table.EXTRA[i]);
    }
    private static int itemVerb(char kind){
        return switch(kind){
            case 'c' -> 6; // 制作
            case 'u' -> 7; // 使用
            case 'm' -> 8; // 开采
            case 's' -> 9; // 操作
            case 'i' -> 10; // 携带
            default -> 0;
        };
    }

    // 信封保留原蜡印。信物取自驿路的八段对白，尤其要区分同页的后四封信。
    static int actionSymbol(int action){
        if(action>=1&&action<=10)return 3096+action;
        return switch(action){
            case 11 -> 3006; // 走失的脚夫，雪地足迹
            case 12 -> 1005; // 借一盏灯
            case 13 -> 2032; // 谁在敲钟
            case 14 -> 1022; // 塔上的来信
            case 15 -> 2068; // 灰烬里的路，余火
            case 16 -> 2020; // 缺了一颗星，星轨
            case 17 -> 2079; // 给远行者，归家的屋檐
            case 18 -> 3002; // 落款，小手印
            default -> 0;
        };
    }

    // 延迟到首次查询路线时建立索引，不在逐帧绘制中扫描路线或解析资源名。
    private static final class Table {
        static final int[] ICON=new int[Trails.ROUTES.size()*Trails.SIZE];
        static final byte[] ACTION=new byte[ICON.length],EXTRA=new byte[ICON.length];
        static {
            int i=0;
            for(var route:Trails.ROUTES)for(var step:route.steps()){
                ICON[i]=resolve(step);
                int verb=switch(step.kind()){
                    case 'k' -> 1; // 击败
                    case 'a' -> 2; // 试用
                    case 'n' -> 3; // 观察
                    case 'p' -> 4; // 拾取遗蜕
                    case 'f' -> 5; // 化形
                    case 'x' -> switch(step.key()){
                        case "letter0" -> 11; case "letter1" -> 12;
                        case "letter2" -> 13; case "letter3" -> 14;
                        case "letter4" -> 15; case "letter5" -> 16;
                        case "letter6" -> 17; case "letter7" -> 18;
                        default -> QuestActions.itemAction(step.key());
                    };
                    default -> 0;
                };
                // 同一件物品既可能要合成，也可能要使用。不同物品不重复挂小标记。
                if(verb==0&&"cimus".indexOf(step.kind())>=0){
                    for(var other:route.steps()){
                        if(other==step||!other.icon().equals(step.icon())||resolve(other)!=-1)continue;
                        verb=itemVerb(step.kind());
                        break;
                    }
                }
                ACTION[i++]=(byte)verb;
            }
            var verbs=new java.util.HashMap<String,Integer>();
            for(int base=0;base<ICON.length;base+=Trails.CHAPTER){
                verbs.clear();
                for(int j=base;j<base+Trails.CHAPTER;j++){
                    if(ICON[j]!=-1)continue;
                    var step=Trails.step(Trails.BASE+j);
                    int verb=ACTION[j]!=0?ACTION[j]:itemVerb(step.kind());
                    if(verb>0)verbs.merge(step.icon(),1<<verb,(a,b)->a|b);
                }
                for(int j=base;j<base+Trails.CHAPTER;j++){
                    if(ICON[j]!=-1||ACTION[j]!=0)continue;
                    var step=Trails.step(Trails.BASE+j);
                    if(Integer.bitCount(verbs.getOrDefault(step.icon(),0))>1)EXTRA[j]=(byte)itemVerb(step.kind());
                }
            }
        }
    }

    private static int resolve(Trails.Step s){
        String key=s.key();
        return switch(s.kind()){
            case 'x' -> {
                int existing=JourneyIndex.map(key);
                if(existing>=0)yield 100+existing;
                // 两次投喂共用计数键，用目标数量区分。
                yield QuestActions.symbol(key.equals("feed")&&s.need()>1?"feed2":key);
            }
            case 'g' -> part(key);
            case 'n','p','f','k','a' -> creature(key);
            case 'c','i','m','u','s' -> -1; // 用实际物品模型
            default -> UNMAPPED;
        };
    }
    private static int part(String key){
        return switch(key){
            case "EYE" -> 3000;
            case "SHIN" -> 3001;
            case "PALM" -> 3002;
            case "DIGIT" -> 3003;
            case "SHELL" -> 3004;
            case "THIGH" -> 3005;
            case "FOOT" -> 3006;
            case "FORE" -> 3007;
            case "TAIL" -> 3008;
            case "WING" -> 3009;
            case "UPPER" -> 3010;
            case "NECK" -> 3011;
            case "HEART" -> 3012;
            case "LIVER" -> 3013;
            case "STOMACH" -> 3014;
            case "LUNG" -> 3015;
            case "GUT" -> 3016;
            case "ARM" -> 3017;
            case "HEAD" -> 3018;
            case "MOUTH" -> 3019;
            case "TORSO" -> 3020;
            case "SKIN" -> 3021;
            case "TENTACLE" -> 3022;
            case "GILL" -> 3023;
            default -> UNMAPPED;
        };
    }
    private static int creature(String key){
        int existing=JourneyIndex.beast(key);
        if(existing>=0)return 100+existing;
        return switch(key){
            case "twilightforest:alpha_yeti" -> 29;
            case "twilightforest:snow_queen" -> 24;
            case "twilightforest:hydra" -> 26;
            case "twilightforest:minoshroom" -> 23;
            case "twilightforest:ur_ghast" -> 22;
            case "twilightforest:knight_phantom" -> 27;
            case "twilightforest:lich" -> 33;
            case "twilightforest:naga" -> 19;
            case "minecraft:cow" -> 3032; // 牛
            case "minecraft:rabbit" -> 3033; // 兔子
            case "minecraft:villager" -> 3034; // 村民
            case "minecraft:iron_golem" -> 3035; // 铁傀儡
            case "minecraft:salmon" -> 3036; // 鲑鱼
            case "minecraft:pig" -> 3037; // 猪
            case "minecraft:sheep" -> 3038; // 绵羊
            case "minecraft:wolf" -> 3039; // 狼
            case "minecraft:fox" -> 3040; // 狐狸
            case "minecraft:goat" -> 3041; // 山羊
            case "minecraft:bee" -> 3042; // 蜜蜂
            case "minecraft:camel" -> 3043; // 骆驼
            case "minecraft:squid" -> 3044; // 鱿鱼
            case "minecraft:bat" -> 3045; // 蝙蝠
            case "alexsmobs:catfish" -> 3046; // 鲶鱼
            case "alexsmobs:moose" -> 3047; // 驼鹿
            case "alexsmobs:crow" -> 3048; // 乌鸦
            case "alexsmobs:raccoon" -> 3049; // 浣熊
            case "alexsmobs:skunk" -> 3050; // 臭鼬
            case "minecraft:glow_squid" -> 3051; // 发光鱿鱼
            case "twilightforest:raven" -> 3052; // 渡鸦
            case "twilightforest:deer" -> 3053; // 鹿
            case "twilightforest:bighorn_sheep" -> 3054; // 大角羊
            case "twilightforest:boar" -> 3055; // 野猪
            case "twilightforest:dwarf_rabbit" -> 3056; // 侏儒兔
            case "minecraft:strider" -> 3057; // 炽足兽
            case "minecraft:piglin" -> 3058; // 猪灵
            case "alexsmobs:seagull" -> 3059; // 海鸥
            case "alexsmobs:bald_eagle" -> 3060; // 白头海雕
            case "alexsmobs:potoo" -> 3061; // 林鸱
            case "minecraft:turtle" -> 3062; // 海龟
            case "minecraft:dolphin" -> 3063; // 海豚
            case "minecraft:tropical_fish" -> 3064; // 热带鱼
            case "minecraft:parrot" -> 3065; // 鹦鹉
            case "minecraft:ocelot" -> 3066; // 豹猫
            case "alexsmobs:tiger" -> 3067; // 老虎
            case "minecraft:mule" -> 3068; // 骡
            case "minecraft:llama" -> 3069; // 羊驼
            case "alexsmobs:gazelle" -> 3070; // 瞪羚
            case "alexsmobs:bison" -> 3071; // 野牛
            case "alexsmobs:grizzly_bear" -> 3072; // 灰熊
            case "alexsmobs:seal" -> 3073; // 海豹
            case "alexsmobs:endergrade" -> 3074; // 末影缓步兽
            case "alexsmobs:cosmic_cod" -> 3075; // 宇宙鳕鱼
            case "alexsmobs:cosmaw" -> 3076; // 宙游鲟
            case "minecraft:pufferfish" -> 3077; // 河豚
            case "minecraft:polar_bear" -> 3078; // 北极熊
            case "alexsmobs:rhinoceros" -> 3079; // 犀牛
            case "alexsmobs:froststalker" -> 3080; // 寒霜潜伏者
            case "twilightforest:winter_wolf" -> 3081; // 寒冬狼
            default -> UNMAPPED;
        };
    }
}
