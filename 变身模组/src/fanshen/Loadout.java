package fanshen;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.commands.CommandSourceStack;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.*;

final class Loadout {
    private static final String KEY="fanshen.equipment.v1";
    static final Map<UUID,Anatomy> cache=new ConcurrentHashMap<>();
    private static final UUID FLAT=UUID.fromString("3cb150a7-65ee-488d-a569-56d0108a3408");
    private static final UUID CURSE=UUID.fromString("3a6cda47-14a0-4104-b8b2-42d17fd699a3");
    static Anatomy read(ServerPlayer p){
        return Anatomy.read(p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG).m_128461_(KEY));
    }
    static void save(ServerPlayer p,Anatomy a){
        var root=p.getPersistentData();
        var tag=root.m_128469_(Player.PERSISTED_NBT_TAG);
        tag.m_128359_(KEY,a.encode());
        root.m_128365_(Player.PERSISTED_NBT_TAG,tag);
        cache.put(p.m_20148_(),a);
    }
    static void harvest(ServerPlayer p,Form prey){
        Anatomy a=read(p);
        boolean sample=Morph.VIEW.lookup(p.m_20148_())==prey && a.stock[prey.ordinal()]<30;
        if(!sample && a.kills>=31)return;
        if(sample){
            a.stock[prey.ordinal()]++;
            Morph.tell(p,"获得 "+prey.title+" 组织，可在装备页装配");
        }
        if(a.kills<31 && ++a.kills%2==1)Morph.tell(p,"新饰品已收录 · 按 G 查看装备");
        save(p,a);
    }
    private static void mod(ServerPlayer p,Attribute att,double value,UUID id,AttributeModifier.Operation op){
        var stat=p.m_21051_(att);
        if(stat==null)return;
        if(stat.m_22111_(id)!=null)stat.m_22120_(id);
        if(value!=0)stat.m_22118_(new AttributeModifier(id,"fanshen_loadout",value,op));
    }
    static void apply(ServerPlayer p,boolean human){
        Anatomy a=read(p);
        cache.put(p.m_20148_(),a);
        double[] v=human?FleshRules.account(Kin.read(p),a,WildBook.slot(p)).stats():a.totals(false);
        var add=AttributeModifier.Operation.ADDITION;
        mod(p,Attributes.f_22281_,v[0],FLAT,add);
        mod(p,Attributes.f_22284_,v[1],FLAT,add);
        mod(p,Attributes.f_22279_,v[2]/100,FLAT,AttributeModifier.Operation.MULTIPLY_BASE);
        mod(p,Attributes.f_22283_,v[3],FLAT,add);
        mod(p,Attributes.f_22285_,v[4],FLAT,add);
        mod(p,Attributes.f_22281_,v[5],CURSE,AttributeModifier.Operation.MULTIPLY_TOTAL);
        Harvest.sync(p,"");
    }
    record Receipt(boolean ok,String text){}
    // 每次选择独立交给集成服。只发布本次结果，不把装备缓存被替换当作成功。
    static final class Request implements java.util.function.Consumer<ServerPlayer> {
        private static final Receipt EXPIRED=new Receipt(false,"装配请求已过期，请重新选择");
        private final int slot,before,choice;
        private final LongSupplier clock;
        private final long deadline;
        private final AtomicBoolean claimed=new AtomicBoolean();
        private volatile Receipt reply;
        Request(int slot,int before,int choice){this(slot,before,choice,System::nanoTime);}
        Request(int slot,int before,int choice,LongSupplier clock){
            this.slot=slot;this.before=before;this.choice=choice;
            this.clock=clock;
            deadline=clock.getAsLong()+3_000_000_000L;
        }
        private boolean expired(){return clock.getAsLong()-deadline>=0;}
        // 页面只收回已到期且尚未开始的请求。按 Esc 不取消已提交的选择。
        Receipt poll(){
            if(!claimed.get()&&expired()&&claimed.compareAndSet(false,true))reply=EXPIRED;
            return reply;
        }
        boolean begin(){
            if(!claimed.compareAndSet(false,true))return false;
            if(!expired())return true;
            reply=EXPIRED;
            return false;
        }
        @Override public void accept(ServerPlayer p){
            // 页面可能早已关闭，服务端实际领取时仍要独立核对同一时限。
            if(!begin())return;
            try{
                reply=wear(p,slot,before,choice);
            }finally{
                if(reply==null)reply=new Receipt(false,"未能确认装配结果，请核对当前槽位");
            }
        }
    }
    static String unavailable(Anatomy a,int slot,int choice){
        if(slot<0||slot>=a.slots.length||choice<0||choice>(slot<50?16:7))return "无效的部位或选项";
        if(a.available(slot,choice))return "";
        if(a.slots[slot]==choice)return choice==0?"该位置已空":"已在此处";
        if(slot>=50)return "库存不足";
        return a.kills<choice*2-1?"需 "+(choice*2-1)+" 杀":"同名饰品已装";
    }
    // 只更改本次从角色读取的副本。手输命令没有旧页面，界面操作须匹配当时的槽值。
    static Receipt change(Anatomy a,Growth growth,Species trial,Harvest.Rack rack,int slot,Integer before,int choice){
        if(slot<0||slot>=a.slots.length)return new Receipt(false,"无效的部位");
        int old=a.slots[slot];
        if(before!=null&&old!=before)return new Receipt(false,"该位置已变动，请重新选择");
        String why=unavailable(a,slot,choice);
        if(!why.isEmpty())return new Receipt(false,why);
        if(slot>=50){
            why=FleshRules.equip(growth,a,trial,slot,choice);
            if(!why.isEmpty())return new Receipt(false,why);
            // 与移植预览共用占位和意识规则，最终以服务端实有的遗蜕为准。
            Anatomy next=Anatomy.read(a.encode());
            next.equip(slot,choice);
            // 旧档里第三件同源组织可能正在停用。卸下前两件之一会令它恢复，仍须保护其他装备。
            if(choice==0){
                var was=FleshRules.account(growth,a,trial);
                var after=FleshRules.account(growth,next,trial);
                if(was.preview()&&!after.preview())return new Receipt(false,"会停用万灵谱试接，请先处理停用的组织");
                for(int i=50;i<a.slots.length;i++)if(i!=slot&&was.active()[i]&&!after.active()[i])
                    return new Receipt(false,"会停用"+Anatomy.label(i)+"的组织");
            }
            why=Harvest.checkChange(rack,Harvest.context(growth,a,trial),Harvest.context(growth,next,trial));
            if(!why.isEmpty())return new Receipt(false,why);
        }
        if(!a.equip(slot,choice))return new Receipt(false,"装备状态已变动，请重新选择");
        String action=choice==0?"卸下"+Anatomy.name(slot,old):"装上"+Anatomy.name(slot,choice);
        return new Receipt(true,Anatomy.label(slot)+" · "+action);
    }
    private static Receipt wear(ServerPlayer p,int slot,Integer before,int choice){
        if(!p.m_6084_()||p.m_5833_())return new Receipt(false,"当前无法装卸");
        Anatomy a=read(p);
        var rack=slot>=50?Harvest.read(p):Harvest.EMPTY;
        var result=change(a,Kin.read(p),WildBook.slot(p),rack,slot,before,choice);
        if(result.ok()){
            save(p,a);
            apply(p,Morph.human(p));
            BeastArts.refresh(p);
        }
        return result;
    }
    static void commands(LiteralArgumentBuilder<CommandSourceStack> root){
        root.then(LiteralArgumentBuilder.<CommandSourceStack>literal("wear").then(
          RequiredArgumentBuilder.<CommandSourceStack,Integer>argument("slot",IntegerArgumentType.integer(0,79)).then(
          RequiredArgumentBuilder.<CommandSourceStack,Integer>argument("choice",IntegerArgumentType.integer(0,16)).executes(ctx->{
            var p=ctx.getSource().m_81375_();
            int slot=ctx.getArgument("slot",Integer.class),v=ctx.getArgument("choice",Integer.class);
            var result=wear(p,slot,null,v);
            Morph.tell(p,result.ok()?Anatomy.label(slot)+" · "+Anatomy.name(slot,v):result.text());
            return result.ok()?1:0;
          }))));
    }
}
