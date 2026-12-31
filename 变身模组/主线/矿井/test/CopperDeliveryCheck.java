package fanshen.mine;

import java.lang.invoke.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.MethodRemapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/** 复用成品的铜匣交付和领取分支。仅在测试进程内隔离游戏对象，不启动 Forge 或读写存档。 */
public final class CopperDeliveryCheck {
    private static final String BERRY="minecraft:glow_berries",SHARD="minecraft:amethyst_shard",
        SCOPE="minecraft:spyglass",STONE="minecraft:stone";
    private static final String PENDING="hexi.echo.pending",OPENED="hexi.echo.opened";
    private static int checks;
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
        checks++;
    }

    // 只提供生产方法实际用到的栈操作。数量可变，以便发现预检失败前误改了原栈。
    static final class Stack {
        final String id;
        int count;
        CompoundTag tag;
        Stack(String id,int count){this.id=id;this.count=count;}
        static boolean m_150942_(Stack a,Stack b){return a.id.equals(b.id)&&Objects.equals(a.tag,b.tag);}
        int m_41741_(){return id.equals(SCOPE)?1:64;}
        int m_41613_(){return count;}
        boolean m_41619_(){return count==0;}
        void m_41769_(int n){count+=n;check(count<=m_41741_(),"超过堆叠上限 "+id);}
        void m_41774_(int n){count-=n;check(count>=0,"扣减过量 "+id);}
        Stack m_41777_(){
            var copy=new Stack(id,count);
            if(tag!=null)copy.tag=tag.m_6426_();
            return copy;
        }
        String value(){return id+" ×"+count+" "+tag;}
    }
    static Stack item(String id,int count){return new Stack(id,count);}
    static Stack empty(){return item("minecraft:air",0);}
    static final class Bag {
        final Stack[] slots=new Stack[41]; // 0 到 35 为主背包，36 到 39 为盔甲，40 为副手。
        int writes,dirty;
        Bag(){
            Arrays.setAll(slots,i->i<36?item(STONE,64):empty());
            slots[0]=item(BERRY,63);slots[1]=item(SHARD,62);slots[35]=item(SHARD,62);
            slots[8]=empty();
        }
        Stack m_8020_(int i){return slots[i];}
        void m_6836_(int i,Stack stack){
            check(i>=0&&i<36,"越界写入 "+i);
            writes++;slots[i]=stack;
        }
        void m_6596_(){dirty++;}
        void expect(int i,String id,int n){
            var s=slots[i];
            check(s.id.equals(id)&&s.count==n&&s.tag==null,"第 "+i+" 格实际为 "+s.value());
        }
    }
    record Before(Stack[] refs,String[] values,int writes,int dirty){
        Before(Bag b){this(b.slots.clone(),Arrays.stream(b.slots).map(Stack::value).toArray(String[]::new),b.writes,b.dirty);}
        void verify(Bag b,Integer... changed){
            Set<Integer> touched=Set.of(changed);
            for(int i=0;i<refs.length;i++){
                check(values[i].equals(refs[i].value()),"原栈被原地改写 "+i);
                check((b.slots[i]!=refs[i])==touched.contains(i),"替换了错误的格子 "+i);
            }
            check(b.writes-writes==touched.size(),"多写或漏写背包格");
            check(b.dirty-dirty==(touched.isEmpty()?0:1),"背包变更通知次数错误");
        }
    }

    // 真实方块坐标和角色标签，世界、人物与声画仅提供右击入口所需的边界。
    static final class Actor {
        final Bag bag;
        final CompoundTag tag;
        long now;
        TrackEcho echo;
        Actor(Bag bag,CompoundTag tag){this.bag=bag;this.tag=tag;}
        UUID m_20148_(){return new UUID(19,7);}
        Actor m_9236_(){return this;}
        long m_46467_(){return now;}
        boolean m_6084_(){return true;}
        boolean m_5833_(){return false;}
        boolean m_7500_(){return false;}
        double m_20275_(double x,double y,double z){return 9;}
        Bag m_150109_(){return bag;}
    }
    static boolean inside(Actor p){return true;}
    static String block(Actor p,BlockPos at){return "minecraft:raw_copper_block";}
    static int get(Actor p,String k){return p.tag.m_128451_(k);}
    static void put(Actor p,String k,int value){p.tag.m_128405_(k,value);}
    static void say(Actor p,String text,boolean bar){}
    static void ring(Actor p,int key,boolean echo){}
    static void spark(Actor p,int key,boolean bright){}
    static void display(Actor p,TrackEcho echo,long now){p.echo=echo;}

    // 与 CourtPayoutCheck 相同，只读本次构建的字节码。复用原 fits、TrackEcho、领取标记和分配循环。
    private static MethodHandles.Lookup flow() throws Exception {
        String self=Type.getInternalName(CopperDeliveryCheck.class),target=self+"$Flow";
        String actor=Type.getInternalName(Actor.class),gallery=Type.getInternalName(CopperGallery.class);
        String parcel=Type.getInternalName(CopperParcel.class);
        var types=new SimpleRemapper(Map.of(
            "net/minecraft/world/item/ItemStack",Type.getInternalName(Stack.class),
            "net/minecraft/world/entity/player/Inventory",Type.getInternalName(Bag.class),
            "net/minecraft/server/level/ServerPlayer",actor,"net/minecraft/world/level/Level",actor,
            "fanshen/mine/Delve",self,"fanshen/mine/Mine",self,"fanshen/mine/Shaft",self));
        var out=new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        out.visit(V17,ACC_FINAL|ACC_SUPER,target,null,"java/lang/Object",null);
        var methods=Map.of(parcel,Set.of("room","deliver"),gallery,Set.of("touch","collect","clear"));
        for(var part:methods.entrySet()){
            var source=new ClassNode();
            try(var in=CopperDeliveryCheck.class.getResourceAsStream("/"+part.getKey()+".class")){
                new ClassReader(Objects.requireNonNull(in)).accept(source,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
            }
            var needed=new HashSet<>(part.getValue());
            for(var m:source.methods){
                if(!part.getValue().contains(m.name))continue;
                check(needed.remove(m.name),"交付方法新增重载，需核实签名 "+part.getKey()+"."+m.name+m.desc);
                for(var ins:m.instructions)if(ins instanceof MethodInsnNode call){
                    if(methods.getOrDefault(call.owner,Set.of()).contains(call.name))call.owner=target;
                    else if(call.owner.equals(gallery)&&Set.of("display","ring","spark").contains(call.name))call.owner=self;
                }
                var body=out.visitMethod(ACC_STATIC,m.name,types.mapMethodDesc(m.desc),null,null);
                m.accept(new MethodRemapper(body,types));
            }
            check(needed.isEmpty(),"交付入口缺失 "+needed);
        }
        out.visitEnd();
        return MethodHandles.privateLookupIn(CopperGallery.class,MethodHandles.lookup())
            .defineHiddenClass(out.toByteArray(),true,MethodHandles.Lookup.ClassOption.NESTMATE);
    }

    private static void stacks(MethodHandle deliver) throws Throwable {
        var bag=new Bag();
        var before=new Before(bag);
        check((boolean)deliver.invokeExact(bag),"仅一空格时应合并两堆碎片");
        before.verify(bag,0,1,8,35);
        bag.expect(0,BERRY,64);bag.expect(1,SHARD,64);bag.expect(35,SHARD,64);bag.expect(8,SCOPE,1);

        bag=new Bag();bag.slots[35].count=63;
        before=new Before(bag);
        check(!(boolean)deliver.invokeExact(bag),"碎片只余三件容量，不能挤占望远镜的位置");
        before.verify(bag);

        bag=new Bag();
        var name=new CompoundTag();name.m_128359_("Name","\"留给铁匠\"");
        bag.slots[35].tag=new CompoundTag();bag.slots[35].tag.m_128365_("display",name);
        before=new Before(bag);
        check(!(boolean)deliver.invokeExact(bag),"挂牌碎片不能与普通碎片合并");
        before.verify(bag);
        bag.slots[9]=empty();
        before=new Before(bag);
        check((boolean)deliver.invokeExact(bag),"另腾一格后应能保留挂牌堆");
        before.verify(bag,0,1,8,9);
        bag.expect(0,BERRY,64);bag.expect(1,SHARD,64);bag.expect(8,SHARD,2);bag.expect(9,SCOPE,1);

        // 三种都要开新格，不能把同一空位分给两件不同物品。
        bag=new Bag();
        bag.slots[0]=empty();bag.slots[1]=item(STONE,64);bag.slots[35]=item(STONE,64);
        before=new Before(bag);
        check(!(boolean)deliver.invokeExact(bag),"两格不能收下三种新物品");
        before.verify(bag);
        bag.slots[35]=empty();before=new Before(bag);
        check((boolean)deliver.invokeExact(bag),"三格齐备却无法整领");
        before.verify(bag,0,8,35);
        bag.expect(0,BERRY,1);bag.expect(8,SHARD,4);bag.expect(35,SCOPE,1);
    }

    private static void tap(MethodHandle touch,Actor p,int key) throws Throwable {
        touch.invokeExact(p,new BlockPos(-14+2*key,30,19));
    }
    private static void retry(MethodHandle touch) throws Throwable {
        var bag=new Bag();
        bag.slots[8]=item(STONE,64);
        bag.slots[40]=bag.slots[35];bag.slots[35]=empty();
        var p=new Actor(bag,new CompoundTag());
        put(p,"hexi.phase",2);put(p,"hexi.run",1);put(p,"hexi.seed",31);
        var before=new Before(bag);
        tap(touch,p,0);
        for(int round=1;round<=2;round++){
            check(p.echo!=null&&p.echo.round()==round,"未进入第 "+round+" 段");
            p.now=p.echo.ready();
            for(int key:p.echo.pattern()){tap(touch,p,key);p.now+=8;}
        }
        check(get(p,PENDING)==1&&get(p,OPENED)==0,"副手的两件余量不能计入，答完应保留待领");
        tap(touch,p,1);before.verify(bag);
        check(get(p,PENDING)==1&&get(p,OPENED)==0,"空间不足时重复请求吞奖");

        CopperGallery.stop();
        p=new Actor(bag,p.tag.m_6426_());put(p,"hexi.phase",7);
        bag.slots[8]=empty();before=new Before(bag);
        tap(touch,p,2);
        check(get(p,OPENED)==1&&get(p,PENDING)==0,"重读后清场状态未能补领");
        before.verify(bag,0,1,8,35);
        bag.expect(0,BERRY,64);bag.expect(1,SHARD,64);bag.expect(8,SHARD,2);
        bag.expect(35,SCOPE,1);bag.expect(40,SHARD,62);
        // 去掉旧档没有的待领键，进入允许开匣的新趟并留足空间，排除阶段和背包门槛。
        bag.slots[2]=empty();bag.slots[3]=empty();bag.slots[4]=empty();
        p=new Actor(bag,p.tag.m_6426_());p.tag.m_128473_(PENDING);
        put(p,"hexi.phase",2);put(p,"hexi.run",2);
        before=new Before(bag);
        tap(touch,p,2);tap(touch,p,3);
        check(p.echo==null&&get(p,OPENED)==1&&get(p,PENDING)==0,"旧档已领取，换趟重开了铜匣");
        before.verify(bag);
        p=new Actor(bag,p.tag.m_6426_());put(p,PENDING,1);
        tap(touch,p,0);before.verify(bag);
        check(get(p,OPENED)==1,"新旧标记同时存在时必须保留已领");
    }
    public static void main(String[] args) throws Throwable {
        var f=flow();
        try{
            stacks(f.findStatic(f.lookupClass(),"deliver",MethodType.methodType(boolean.class,Bag.class)));
            retry(f.findStatic(f.lookupClass(),"touch",MethodType.methodType(void.class,Actor.class,BlockPos.class)));
        }finally{CopperGallery.stop();}
        System.out.println("CopperDeliveryCheck OK "+checks+" 项，单格、挂牌、副手、待领与重复请求");
    }
    private CopperDeliveryCheck(){}
}
