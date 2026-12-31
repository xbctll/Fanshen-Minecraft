package fanshen.mine;

import java.lang.invoke.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.MethodRemapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.ClassNode;
import static org.objectweb.asm.Opcodes.*;
import static fanshen.mine.CopperDeliveryCheck.*;

/** 从本次成品读取路线补给的真实容量判断。库存与物品栈只使用测试进程的替身。 */
public final class ParcelRoomCheck {
    private static MethodHandle read() throws Exception {
        var source=new ClassNode();
        try(var stream=Trails.class.getResourceAsStream("Trails.class")){
            new ClassReader(Objects.requireNonNull(stream)).accept(source,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        var fits=source.methods.stream().filter(m->m.name.equals("fits")&&
            m.desc.equals("(Lnet/minecraft/world/entity/player/Player;I)Z")).findFirst().orElseThrow();
        var remap=new SimpleRemapper(Map.of(
            "net/minecraft/world/item/ItemStack",Type.getInternalName(CopperDeliveryCheck.Stack.class),
            "net/minecraft/world/entity/player/Inventory",Type.getInternalName(Bag.class),
            "net/minecraft/world/entity/player/Player",Type.getInternalName(Actor.class),
            Type.getInternalName(Delve.class),Type.getInternalName(CopperDeliveryCheck.class)));
        var out=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);
        out.visit(V17,ACC_FINAL,Type.getInternalName(ParcelRoomCheck.class)+"$Sim",null,"java/lang/Object",null);
        fits.accept(new MethodRemapper(out.visitMethod(ACC_STATIC,"fits",remap.mapMethodDesc(fits.desc),null,null),remap));
        out.visitEnd();
        var lookup=MethodHandles.lookup().defineHiddenClass(out.toByteArray(),true);
        return lookup.findStatic(lookup.lookupClass(),"fits",MethodType.methodType(boolean.class,Actor.class,int.class));
    }
    private static void verify(MethodHandle fits,Actor a,boolean expected,String msg)throws Throwable{
        var before=new Before(a.bag);
        boolean actual=(boolean)fits.invokeExact(a,95);
        if(actual!=expected)throw new AssertionError(msg);
        before.verify(a.bag);
    }
    public static void main(String[] args)throws Throwable{
        MethodHandle fits=read();
        String ice="minecraft:packed_ice";
        if(!RouteStory.supply(95).equals(ice+"*8"))throw new AssertionError("冰冠圣堂补给已变更");
        Trails.supplies.put(95,new Trails.Prize(ice,8,"浮冰"));
        var bag=new Bag();
        var a=new Actor(bag,new CompoundTag());
        Arrays.setAll(bag.slots,i->item("minecraft:stone",64));
        verify(fits,a,false,"没有空位");
        for(int i=36;i<=40;i++)bag.slots[i]=empty();
        verify(fits,a,false,"副手与护甲空格不能当作背包");
        bag.slots[40]=item(ice,56);
        verify(fits,a,false,"副手同类也不能充抵容量");
        int cases=0;
        for(int i=0;i<=8;i++)for(int j=0;j<=8;j++){
            bag.slots[0]=item(ice,64-i);
            bag.slots[35]=item(ice,64-j);
            verify(fits,a,i+j>=8,"分堆合并 "+i+"+"+j);
            bag.slots[35].tag=new CompoundTag();
            bag.slots[35].tag.m_128359_("纪念","第一次进冰宫");
            verify(fits,a,i>=8,"挂牌物不能合并");
            bag.slots[12]=empty();
            verify(fits,a,true,"中间留一格");
            bag.slots[12]=item("minecraft:stone",64);
            cases+=3;
        }
        System.out.println("ParcelRoomCheck OK "+(cases+3)+" 项，成品容量判定、合并、挂牌与副手");
    }
}
