package fanshen.kit;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import com.refinedmods.refinedstorage.blockentity.WirelessTransmitterBlockEntity;

@Mod("fanshen_kit")
@Mod.EventBusSubscriber(modid="fanshen_kit")
public final class Kit {
    static final String KEY="fanshen.kit.v1";
    static final UUID MODIFIER=UUID.fromString("c0420893-f87c-4cea-9904-685b25a3f487");
    static final Map<UUID,Integer> requests=new ConcurrentHashMap<>();
    static final Map<UUID,int[]> views=new ConcurrentHashMap<>();
    static CompoundTag data(ServerPlayer p){
        return p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG);
    }
    static void save(ServerPlayer p,CompoundTag t){
        p.getPersistentData().m_128365_(Player.PERSISTED_NBT_TAG,t);
    }
    static void tell(ServerPlayer p,String msg){p.m_5661_(Component.m_237113_("§6归家 · §r"+msg),false);}
    static ItemStack stack(String name){
        var key=new ResourceLocation(name);
        if(!ForgeRegistries.ITEMS.containsKey(key))throw new IllegalStateException(name);
        return new ItemStack(ForgeRegistries.ITEMS.getValue(key));
    }
    static Block block(String name){
        var key=new ResourceLocation("refinedstorage",name);
        if(!ForgeRegistries.BLOCKS.containsKey(key))throw new IllegalStateException(name);
        return ForgeRegistries.BLOCKS.getValue(key);
    }
    static void place(ServerLevel w,BlockPos at,Block b,ServerPlayer p){
        if(w.m_8055_(at).m_60734_()==b)return;
        if(!w.m_46859_(at) || !w.m_46597_(at,b.m_49966_()))throw new IllegalStateException("位置不可用 "+at);
        b.m_6402_(w,at,w.m_8055_(at),p,new ItemStack(b));
    }
    static void station(ServerPlayer p,CompoundTag t){
        var w=p.m_20194_().m_129783_();
        var controller=block("creative_controller");
        var storage=block("creative_storage_block");
        var radio=block("wireless_transmitter");
        var card=stack("rsinfinitybooster:dimension_card");
        var terminal=stack("refinedstorageaddons:creative_wireless_crafting_grid");
        // 只用出生区块上空连续的空气方块，避开地表建筑。重登沿用记录的坐标。
        if(!t.m_128441_(KEY+".x")){
            var spawn=w.m_220360_();
            int x=(spawn.m_123341_()&~15)+4,z=(spawn.m_123343_()&~15)+4;
            int y=w.m_151558_()-5;
            for(;(x&15)<14;x++){
                var a=new BlockPos(x,y,z);
                if(w.m_46859_(a)&&w.m_46859_(a.m_7494_())&&w.m_46859_(a.m_7495_()))break;
            }
            if((x&15)>=14)throw new IllegalStateException("上空没有空位");
            t.m_128405_(KEY+".x",x);t.m_128405_(KEY+".y",y);t.m_128405_(KEY+".z",z);
            save(p,t);
        }
        int x=t.m_128451_(KEY+".x"),y=t.m_128451_(KEY+".y"),z=t.m_128451_(KEY+".z");
        var a=new BlockPos(x,y,z);
        ForgeChunkManager.forceChunk(w,"fanshen_kit",a,x>>4,z>>4,true,true);
        if(t.m_128471_(KEY+".network"))return;
        place(w,a,controller,p);
        place(w,a.m_7495_(),storage,p);
        place(w,a.m_7494_(),radio,p);
        if(!(w.m_7702_(a.m_7494_()) instanceof WirelessTransmitterBlockEntity tx))
            throw new IllegalStateException("无线发射器未加载");
        var slots=tx.getNode().getUpgrades();
        var expected=card.m_41720_();
        if(slots.getStackInSlot(0).m_41619_())slots.insertItem(0,card,false);
        if(slots.getStackInSlot(0).m_41720_()!=expected)throw new IllegalStateException("维度卡未装入");
        var n=terminal.m_41784_();
        n.m_128359_("FanshenOwner",p.m_20148_().toString());
        n.m_128405_("NodeX",x);n.m_128405_("NodeY",y);n.m_128405_("NodeZ",z);
        n.m_128359_("Dimension",w.m_46472_().m_135782_().toString());
        if(!p.m_150109_().m_36054_(terminal))throw new IllegalStateException("背包已满");
        t.m_128379_(KEY+".network",true);save(p,t);
        tell(p,"E 开无线仓库，终端留在人物物品栏。主世界基站 "+x+" "+y+" "+z+"，请勿拆除。");
    }
    static void gifts(ServerPlayer p,CompoundTag t){
        if(t.m_128471_(KEY+".gifts"))return;
        String[] ids={"helmet","chestplate","leggings","boots"};
        String[] names={"兜帽","护衣","护腿","行靴"};
        var bag=p.m_150109_();
        int free=0;
        for(int i=0;i<36;i++)if(bag.m_8020_(i).m_41619_())free++;
        if(free<6)throw new IllegalStateException("腾出六格后重进世界");
        var pack=stack("sophisticatedbackpacks:netherite_backpack");
        for(int i=0;i<4;i++){
            var s=stack("minecraft:leather_"+ids[i]);
            s.m_41714_(Component.m_237113_("归家 · "+names[i]));
            s.m_41784_().m_128379_("FanshenHome",true);
            s.m_41784_().m_128379_("Unbreakable",true);
            bag.m_36054_(s);
        }
        bag.m_36054_(pack);
        t.m_128379_(KEY+".gifts",true);save(p,t);
        tell(p,"B 打开物品栏，请穿上归家四件套。V 打开下界合金背包，O 任务，J 天赋，C 潜行，P 标点。");
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        talents(p,-1);
        try{
            var t=data(p);
            gifts(p,t);
            station(p,t);
        }catch(RuntimeException ex){
            System.getLogger("fanshen_kit").log(System.Logger.Level.ERROR,"行囊初始化失败",ex);
            tell(p,"行囊初始化异常，请保留日志。"+ex.getClass().getSimpleName());
        }
    }
    static void talents(ServerPlayer p,int choice){
        var t=data(p);
        int budget=Plan.budget(t.m_128461_("fanshen.growth.v1"));
        int code=Plan.spend(t.m_128451_(KEY+".points"),budget,choice);
        t.m_128405_(KEY+".points",code);save(p,t);
        int[] v={code%11,code/11%11,code/121,budget};
        Attribute[] attrs={Attributes.f_22281_,Attributes.f_22284_,Attributes.f_22279_};
        for(int i=0;i<3;i++){
            var stat=p.m_21051_(attrs[i]);
            if(stat==null)continue;
            if(stat.m_22111_(MODIFIER)!=null)stat.m_22120_(MODIFIER);
            if(v[i]>0)stat.m_22118_(new AttributeModifier(MODIFIER,"fanshen.talent",v[i]*(i==2?.01:.25),
                i==2?AttributeModifier.Operation.MULTIPLY_BASE:AttributeModifier.Operation.ADDITION));
        }
        views.put(p.m_20148_(),v);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){
        if(e.getEntity() instanceof ServerPlayer p)talents(p,-1);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p))return;
        Integer i=requests.remove(p.m_20148_());
        if(i!=null)talents(p,i);
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        requests.remove(e.getEntity().m_20148_());views.remove(e.getEntity().m_20148_());
    }
}
