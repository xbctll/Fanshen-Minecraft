package fanshen.mine;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

final class Shaft {
    static final ResourceKey<Level> KEY=ResourceKey.m_135785_(Registries.f_256858_,new ResourceLocation("fanshen_mine:hexi"));
    static final BlockPos DESK=at(0,32,4), FORGE=at(4,32,1), CACHE=at(-13,30,17),
        TOOL=at(12,28,34), GEAR=at(16,28,34), CAGE=at(19,28,34), LAMP=at(18,29,31);
    static final BlockPos[] REWARD={at(0,30,21),at(0,28,38),at(0,26,59)};
    static final String WORKER="hexi.worker";
    static BlockPos at(int x,int y,int z){return new BlockPos(x,y,z);}
    static boolean inside(Level l){return l.m_46472_()==KEY;}
    static String block(Level l,BlockPos p){return String.valueOf(ForgeRegistries.BLOCKS.getKey(l.m_8055_(p).m_60734_()));}
    private static final Map<String,BlockState> blocks=new HashMap<>();
    static void put(ServerLevel l,BlockPos p,String name){
        if(!inside(l))throw new IllegalStateException("仅允许改动河西矿井");
        BlockState state=blocks.computeIfAbsent(name,n->Objects.requireNonNull(
                ForgeRegistries.BLOCKS.getValue(new ResourceLocation("minecraft",n)),n).m_49966_());
        l.m_7731_(p,state,2|16);
    }
    static int floor(int z){
        if(z<8)return 32;
        if(z<10)return 31;
        if(z<25)return 30;
        if(z<27)return 29;
        if(z<42)return 28;
        if(z<44)return 27;
        return 26;
    }
    static void gate(ServerLevel l,int i,boolean open){
        int z=new int[]{7,24,41}[i],y=floor(z);
        for(int x=-2;x<=2;x++)for(int h=0;h<4;h++)
            put(l,at(x,y+h,z),open?"air":"iron_bars");
    }
    private static void light(ServerLevel l,int x,int y,int z){
        put(l,at(x,y,z),"chiseled_stone_bricks");
        put(l,at(x,y+1,z),"lantern");
    }
    // 只在新维度里开凿。中心巷道连接三个采场，两处横巷分别通往矿脉和救援点。
    static void build(ServerLevel l){
        if(!inside(l))throw new IllegalArgumentException();
        if(block(l,at(0,31,0)).equals("minecraft:lodestone"))return;
        Random rng=new Random(60421);
        for(int z=-4;z<=61;z++){
            int y=floor(z);
            int r=z<=5?5:z>=11&&z<=22?7:z>=28&&z<=39?7:z>=45?9:2;
            int height=r==2?4:r==9?8:6;
            int lo=z>=15&&z<=19?-15:-r,hi=z>=31&&z<=37?21:r;
            for(int x=lo;x<=hi;x++){
                String surface=Math.abs(x)<=1?"spruce_planks":rng.nextInt(3)==0?"cobbled_deepslate":"andesite";
                put(l,at(x,y-1,z),surface);
                for(int h=0;h<height;h++)put(l,at(x,y+h,z),"air");
                if(rng.nextInt(5)==0)put(l,at(x,y+height,z),"tuff");
            }
            for(int x:new int[]{lo-1,hi+1})for(int h=0;h<height;h++){
                int k=rng.nextInt(16);
                put(l,at(x,y+h,z),k==0?"copper_ore":k==1?"iron_ore":k<6?"tuff":"stone");
            }
            if(Set.of(-3,5,10,12,21,27,29,38,44,46,53,60).contains(z)){
                for(int x=-r;x<=r;x++)put(l,at(x,y+height-1,z),"stripped_spruce_log");
                for(int x:new int[]{-r,r}){
                    for(int h=0;h<height-1;h++)put(l,at(x,y+h,z),"spruce_log");
                    if(r>2)light(l,x-Integer.signum(x),y,z);
                }
                if(r==2)light(l,-1,y,z);
            }
        }
        for(int z:new int[]{13,19,30,37,48,57})for(int x:new int[]{-4,4}){
            int y=floor(z);
            for(int h=0;h<4;h++)put(l,at(x,y+h,z),h==0?"polished_basalt":"spruce_log");
            put(l,at(x,y+4,z),"shroomlight");
        }
        for(int x=-14;x<=-7;x++){
            put(l,at(x,29,17),"dark_oak_planks");
            put(l,at(x,30,16),"rail");
            if(x%2==0)put(l,at(x,30,19),"raw_copper_block");
        }
        for(int x=9;x<=20;x+=4)light(l,x,28,37);
        for(int x:new int[]{17,20})for(int z:new int[]{33,35})
            for(int y=28;y<33;y++)put(l,at(x,y,z),"iron_bars");
        for(int x=17;x<=20;x++)for(int z=33;z<=35;z++)put(l,at(x,32,z),"dark_oak_planks");
        for(int y=29;y<=33;y++)put(l,at(16,y,34),"chain");
        for(int x=12;x<=20;x++)put(l,at(x,33,34),"stripped_dark_oak_log");
        put(l,at(18,28,31),"copper_block");
        put(l,LAMP,"soul_lantern");
        put(l,TOOL,"smithing_table");put(l,GEAR,"grindstone");
        put(l,CACHE,"raw_iron_block");put(l,DESK,"cartography_table");put(l,FORGE,"anvil");
        for(int i=0;i<3;i++){
            put(l,REWARD[i],"gilded_blackstone");
            gate(l,i,false);
        }
        for(int x:new int[]{-7,7})for(int z=47;z<=59;z+=3)light(l,x,26,z);
        for(int x:new int[]{-2,2})for(int y=27;y<=32;y++)put(l,at(x,y,60),"chiseled_deepslate");
        put(l,at(0,29,60),"sea_lantern");
        // 用轨道、吊索和炉渣区分三段矿道，保留中间的走位空间。
        for(int z=12;z<=21;z++)put(l,at(-3,30,z),"rail");
        for(int z=13;z<20;z+=3){
            put(l,at(-6,30,z),"raw_iron_block");
            put(l,at(-6,31,z),"coal_ore");
            put(l,at(6,30,z+1),"copper_ore");
        }
        for(int x:new int[]{-6,6})for(int z:new int[]{30,35,38}){
            for(int y=31;y<34;y++)put(l,at(x,y,z),"chain");
            put(l,at(x,30,z),"shroomlight");
        }
        for(int z=46;z<=59;z++)for(int x=-7;x<=7;x++){
            int r=x*x+(z-52)*(z-52);
            if(r>=20&&r<=30){
                put(l,at(x,24,z),"magma_block");put(l,at(x,25,z),"orange_stained_glass");
            }else if(r<20)put(l,at(x,25,z),"polished_blackstone_bricks");
        }
        put(l,at(16,28,35),"stripped_spruce_log");
        for(int x:new int[]{-4,4})for(int y=33;y<=36;y++)put(l,at(x,y,-2),"spruce_log");
        for(int x=-4;x<=4;x++)put(l,at(x,36,-2),"stripped_spruce_log");
        put(l,at(0,35,-2),"shroomlight");
        put(l,at(0,31,0),"lodestone");
    }
    static void miners(ServerLevel l,boolean open){
        for(int y=28;y<31;y++)put(l,at(17,y,34),open?"air":"iron_bars");
        put(l,LAMP,open?"lantern":"soul_lantern");
        for(int i=0;i<2;i++){
            String tag=i==0?WORKER:"hexi.smith";
            Villager v=null;
            for(Entity e:l.m_8583_())if(e instanceof Villager found && e.m_19880_().contains(tag)){v=found;break;}
            boolean fresh=v==null;
            if(fresh)v=EntityType.f_20492_.m_20615_(l);
            if(v==null)continue;
            v.m_20049_(tag);v.m_21557_(true);v.m_20331_(true);v.m_21530_();
            v.m_6593_(Component.m_237113_(i==0?"老六 · 河西矿工":"铁匠 · 先打木楔"));v.m_20340_(true);
            v.m_6034_(i==0?(open?15.5:19.5):12.5,28,i==0?34.5:32.5);
            if(fresh)l.m_7967_(v);
        }
    }
}
