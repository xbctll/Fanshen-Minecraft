package fanshen;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.random.RandomGenerator;

/** 稳定名称用作存档键。前 30 位复用原血肉槽，整肢只声明占位，不向旧存档写入槽值。 */
final class OrganRules {
    enum Part {
        ARM("整臂",10,0,1.6,"攻击 +1.6，攻速 −0.10",6,9),
        UPPER("大臂",5,0,.75,"攻击 +0.75",6,9),
        FORE("小臂",4,3,.14,"攻速 +0.14",7,10),
        PALM("手掌",4,0,.45,"攻击 +0.45",8,11),
        DIGIT("手指",2,3,.045,"攻速 +0.045",20,21,22,23,24,25,26,27,28,29),
        HEAD("头颅",10,1,2.5,"护甲 +2.5，夜视，移速 −3%",30),
        NECK("颈部",4,4,.55,"韧性 +0.55",31),
        EYE("眼球",5,-1,0,"暗处获得夜视",0,1),
        MOUTH("嘴巴",6,-1,0,"近战斩杀回复 1 点饥饿，间隔 6 秒",19),
        TORSO("躯干",15,1,3.5,"护甲 +3.5，生命 +3，移速 −6%",32),
        SPINE("脊柱",6,4,1.3,"韧性 +1.3",4),
        SKIN("外皮",5,1,1.4,"护甲 +1.4",5),
        HEART("心脏",9,5,2,"生命 +2，击杀敌怪回血 2 点，间隔 8 秒",2),
        LUNG("肺",5,-1,0,"水下呼吸",3),
        LIVER("肝脏",6,-1,0,"自动解毒，间隔 12 秒",33),
        STOMACH("胃",5,-1,0,"进食再回 1 点饥饿，间隔 8 秒",34),
        GUT("肠道",4,-1,0,"清除饥饿效果，间隔 12 秒",35),
        THIGH("大腿",5,2,.045,"移速 +4.5%",12,15),
        SHIN("小腿",4,2,.035,"移速 +3.5%",13,16),
        FOOT("脚",4,-1,0,"落地伤害减少 25%",14,17),
        HIP("臀部",4,6,.12,"抗击退 +12%",36),
        TAIL("尾巴",7,-1,0,"受近战攻击时扫退袭击者，间隔 5 秒",37),
        WING("翅膀",7,-1,0,"下落时缓降，潜行暂停",38),
        SHELL("甲壳",7,1,2.2,"护甲 +2.2，移速 −3%",5),
        GILL("鳃",4,-1,0,"水下呼吸",3),
        TENTACLE("触腕",5,3,.16,"攻速 +0.16，占小臂",7,10),
        CORE("内核",8,5,3,"生命 +3，占心脏",2);
        final String title,benefit;
        final int price,stat;
        final double amount;
        final int[] bits;
        Part(String title,int price,int stat,double amount,String benefit,int...bits){
            this.title=title;this.price=price;this.stat=stat;this.amount=amount;this.benefit=benefit;this.bits=bits;
        }
        long mask(int side){
            if(side<0||side>=bits.length)return 0;
            long m=1L<<bits[side];
            if(this==ARM)m=(7L<<bits[side])|(31L<<(20+5*side));
            if(this==HEAD)m|=3L|(3L<<18);
            if(this==TORSO)m|=(15L<<2)|(7L<<33);
            return m;
        }
        String where(int side){
            if(this==DIGIT)return Anatomy.body(bits[side]);
            return (bits.length==1?"":side==0?"左":"右")+title;
        }
        boolean unique(){return this==EYE||this==FOOT;}
    }
    record Pool(String shape,List<Part> pool){}
    static final Map<String,Pool> POOLS=load();
    static Map<String,Pool> load(){
        Map<String,Pool> result=new LinkedHashMap<>();
        try(var file=new BufferedReader(new InputStreamReader(Objects.requireNonNull(OrganRules.class.getResourceAsStream("/organs.tsv")),StandardCharsets.UTF_8))){
            for(String line;(line=file.readLine())!=null;){
                if(line.isBlank())continue;
                String[] p=line.split("\\t");
                var choices=Arrays.stream(p[2].split(" ")).map(Part::valueOf).toList();
                if(choices.isEmpty()||new HashSet<>(choices).size()!=choices.size()||result.put(p[0],new Pool(p[1],choices))!=null)
                    throw new IOException("部位表格式错误 "+line);
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        return Collections.unmodifiableMap(result);
    }
    record Piece(String donor,Part part){
        String key(){return donor+"/"+part.name();}
        boolean valid(){Pool p=POOLS.get(donor);return p!=null&&p.pool.contains(part);}
        static Piece read(String key){
            int n=key.lastIndexOf('/');
            if(n<1)return null;
            try{var p=new Piece(key.substring(0,n),Part.valueOf(key.substring(n+1)));return p.valid()?p:null;}
            catch(IllegalArgumentException ex){return null;}
        }
    }
    record Mount(Piece piece,int side){
        long mask(){return piece.part.mask(side);}
        String key(){return piece.key()+"@"+side;}
        static Mount read(String key){
            int n=key.lastIndexOf('@');
            if(n<1)return null;
            try{
                Piece p=Piece.read(key.substring(0,n));
                int side=Integer.parseInt(key.substring(n+1));
                return p!=null&&p.part.mask(side)!=0?new Mount(p,side):null;
            }catch(NumberFormatException e){return null;}
        }
    }
    static List<Piece> roll(String id,boolean boss,boolean hunter,RandomGenerator rng){
        Pool pool=POOLS.get(id);if(pool==null)return List.of();
        var bag=new ArrayList<>(pool.pool);
        int n=(boss?2:1)+(rng.nextInt(100)<(hunter?65:30)?1:0);
        List<Piece> drops=new ArrayList<>();
        while(!bag.isEmpty()&&drops.size()<n)drops.add(new Piece(id,bag.remove(rng.nextInt(bag.size()))));
        return drops;
    }
    // 只保底第一对，沿用原掷骰的件数。收齐后恢复原来的随机池，包括左右同件。
    static boolean together(Part a,Part b){
        if(a==b)return false;
        for(int i=0;i<a.bits.length;i++)for(int j=0;j<b.bits.length;j++)
            if((a.mask(i)&b.mask(j))==0)return true;
        return false;
    }
    static boolean pairIn(Collection<Part> owned){
        for(Part a:owned)for(Part b:owned)if(together(a,b))return true;
        return false;
    }
    static List<Piece> firstPair(List<Piece> drops,Collection<Part> owned,RandomGenerator rng){
        if(drops.isEmpty()||owned.isEmpty()&&drops.size()<2||pairIn(owned))return drops;
        String id=drops.get(0).donor;
        var parts=EnumSet.noneOf(Part.class);
        parts.addAll(owned);
        for(Piece p:drops)parts.add(p.part);
        if(pairIn(parts))return drops;
        // 已经有一件时补它的搭档，否则留住这次掷出的第一件。
        Collection<Part> anchors=owned.isEmpty()?List.of(drops.get(0).part):owned;
        var options=new ArrayList<Part>();
        for(Part part:POOLS.get(id).pool){
            if(parts.contains(part))continue;
            for(Part prior:anchors)
                if(together(prior,part)){options.add(part);break;}
        }
        if(options.isEmpty())return drops;
        var batch=new ArrayList<>(drops);
        batch.set(batch.size()-1,new Piece(id,options.get(rng.nextInt(options.size()))));
        return batch;
    }
    static final int STOCK=8;
    static final double[] CAPS={3,5,.12,.45,2,6,.30};
    record Context(int free,long used,Set<String> sources){}
    record State(int free,long used,Map<Mount,String> suspended,Set<Mount> active,double[] gains,Set<Part> abilities){
        boolean has(Part part){return abilities.contains(part);}
    }
    static String conflict(Context context,Set<Mount> active,Mount next,int free){
        Piece piece=next.piece;Part part=piece.part;
        if(next.mask()==0||!piece.valid())return "位置或来源无效";
        if(context.sources.contains(piece.donor))return "与原移植、试接或组织同源";
        if((context.used&next.mask())!=0)return "原有移植或组织占位";
        int related=0;
        for(Mount old:active){
            if((old.mask()&next.mask())!=0)return "先卸下"+old.piece.part.where(old.side);
            if(old.piece.donor.equals(piece.donor))related++;
            if(part.unique()&&old.piece.part==part)return "这种能力只生效一次";
        }
        if(related>=2)return "同一物种限装两件";
        if(free-part.price<FleshRules.RESERVE)return "须保留 20 意识";
        return "";
    }
    static State resolve(Context context,Collection<Mount> fitted){
        var disabled=new LinkedHashMap<Mount,String>();var active=new LinkedHashSet<Mount>();
        var skills=EnumSet.noneOf(Part.class);
        long used=context.used;int free=context.free;double[] gains=new double[CAPS.length];
        for(Mount m:fitted){
            String why=conflict(context,active,m,free);
            if(!why.isEmpty()){disabled.put(m,why);continue;}
            Part s=m.piece.part;
            active.add(m);skills.add(s);used|=m.mask();free-=s.price;
            if(s.stat>=0)gains[s.stat]+=s.amount;
            if(s==Part.TORSO)gains[5]+=3;
        }
        for(int i=0;i<gains.length;i++)gains[i]=Math.min(gains[i],CAPS[i]);
        if(skills.contains(Part.ARM))gains[3]-=.10*active.stream().filter(m->m.piece.part==Part.ARM).count();
        if(skills.contains(Part.TORSO))gains[2]-=.06;
        if(skills.contains(Part.HEAD))gains[2]-=.03;
        if(skills.contains(Part.SHELL))gains[2]-=.03;
        return new State(free,used,Map.copyOf(disabled),Set.copyOf(active),gains,Set.copyOf(skills));
    }
    // 左右两枚相同器官只能拿部位加成，不足以取得战技。
    static String learned(List<Mount> order,Set<Mount> active){
        Map<String,Part> first=new HashMap<>();String result="";
        for(Mount m:order)if(active.contains(m)){
            String id=m.piece.donor;
            Part old=first.putIfAbsent(id,m.piece.part);
            if(old!=null&&old!=m.piece.part)result=id;
        }
        return result;
    }
    // 预览只在换行、刷新库存时计算。沿用服务端占位、同源限制及意识保留规则。
    record Preview(Mount slot,Mount partner,boolean completes){}
    static Preview previewSlot(Piece piece,int side,Context c,State plan,java.util.function.Predicate<Piece> spare){
        if(!spare.test(piece))return null;
        var first=plan.active;
        Mount fallback=null;
        for(int i=0;i<piece.part.bits.length;i++){
            if(side>=0&&i!=side)continue;
            var slot=new Mount(piece,i);
            if(!conflict(c,first,slot,plan.free).isEmpty())continue;
            if(fallback==null)fallback=slot;
            boolean same=false;
            for(Mount old:first)if(old.piece.donor.equals(piece.donor)){
                if(old.piece.part!=piece.part)return new Preview(slot,old,true);
                same=true;
            }
            if(same)continue;
            var next=new LinkedHashSet<>(first);
            next.add(slot);
            for(Part kind:POOLS.get(piece.donor).pool){
                if(kind==piece.part)continue;
                var other=new Piece(piece.donor,kind);
                if(!spare.test(other))continue;
                for(int j=0;j<kind.bits.length;j++){
                    var partner=new Mount(other,j);
                    if(conflict(c,next,partner,plan.free-piece.part.price).isEmpty())
                        return new Preview(slot,partner,false);
                }
            }
        }
        return fallback==null?null:new Preview(fallback,null,false);
    }
    private OrganRules(){}
}
