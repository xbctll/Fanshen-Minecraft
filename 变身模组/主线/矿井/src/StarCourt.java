package fanshen.mine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;

/** 终焉星庭。地板顶面 Y=96，盘外没有碰撞墙，装饰不额外占用水平区块。 */
final class StarCourt {
    private StarCourt() {}
    private static final int R=26, FLOOR=95;
    private static final String TILE="deepslate_tiles", STONE="polished_blackstone",
            DARK="polished_blackstone_bricks", GLYPH="chiseled_polished_blackstone",
            BRONZE="waxed_exposed_cut_copper", GOLD="raw_gold_block",
            LAMP="ochre_froglight", RUBBLE="cobbled_deepslate";
    private record Point(int x,int y,int z){}
    private record Cell(Point pos,String block){}
    private static final class Built extends SavedData {
        @Override public CompoundTag m_7176_(CompoundTag tag){
            tag.m_128405_("layout",1);
            return tag;
        }
    }

    static void build(ServerLevel level){
        if(!"fanshen_mine:terminus".equals(level.m_46472_().m_135782_().toString()))return;
        var saves=level.m_8895_();
        String key="fanshen_star_court";
        if(saves.m_164858_(tag->new Built(),key)!=null)return;
        // 按区块连续写入，预先核对全部方块。只有最后一块放置完毕才记入该维度存档。
        List<Cell> plan=layout();
        Map<String,BlockState> palette=new HashMap<>();
        for(Cell c:plan)palette.computeIfAbsent(c.block,name->{
            var id=new ResourceLocation("minecraft",name);
            Block block=ForgeRegistries.BLOCKS.getValue(id);
            if(block==null||!id.equals(ForgeRegistries.BLOCKS.getKey(block)))throw new IllegalStateException("缺少星庭方块 "+id);
            return block.m_49966_();
        });
        for(Cell c:plan){
            Point p=c.pos;
            BlockPos b=new BlockPos(p.x,p.y,p.z);
            BlockState state=palette.get(c.block);
            if(!level.m_7731_(b,state,2|16)&&level.m_8055_(b)!=state)
                throw new IllegalStateException("星庭建造中断 "+b);
        }
        Built marker=new Built();
        marker.m_77762_();
        saves.m_164855_(key,marker);
    }

    private static List<Cell> layout(){
        Map<Point,String> map=new HashMap<>();
        for(int z=-R;z<=R;z++)for(int x=-R;x<=R;x++){
            int r2=x*x+z*z;
            if(r2>R*R)continue;
            map.put(new Point(x,FLOOR,z),surface(x,z,r2));
            if(r2>=24*24)map.put(new Point(x,94,z),r2>625?DARK:STONE);
            if(r2>=576&&r2<625&&(Math.abs(x)<=2||Math.abs(z)<=2))
                map.put(new Point(x,93,z),BRONZE);
        }
        for(int side:new int[]{-1,1}){
            // 远阙靠后，近阙断脊。中轴及入场视线不立柱。
            tower(map,side*26,26,true);
            tower(map,side*23,-23,false);
            rock(map,side*29,87,10,2);
            rock(map,side*27,97,-11,1);
            rock(map,side*13,88,29,2);
            rock(map,side*9,87,-29,1);
            rock(map,side*29,117,-13,1);
            rock(map,side*19,115,-26,1);
            for(int i=0;i<12;i++){
                int y=87+(i*13)%23;
                int z=(i*17)%37-18;
                map.put(new Point(side*(29+i%3),y,z),i%4==0?GLYPH:RUBBLE);
            }
        }
        ring(map);
        ArrayList<Cell> cells=new ArrayList<>(map.size());
        map.forEach((point,block)->{
            if(Math.abs(point.x)>31||Math.abs(point.z)>31||
                (point.y>FLOOR&&point.x*point.x+point.z*point.z<=R*R))
                throw new IllegalStateException("星庭装饰越界 "+point);
            cells.add(new Cell(point,block));
        });
        cells.sort(java.util.Comparator.comparingInt(c->((c.pos.x>>4)+2)*4+(c.pos.z>>4)+2));
        return cells;
    }

    private static String surface(int x,int z,int r2){
        int a=Math.abs(x),b=Math.abs(z);
        int hi=Math.max(a,b),lo=Math.min(a,b);
        int u=Math.abs(a-9),v=Math.abs(b-9);
        if(r2==0)return "crying_obsidian";
        // 四个小菱形的亮芯和白色石瓣构成锚点。
        if(u+v==0)return "pearlescent_froglight";
        if(u+v==1)return "smooth_quartz";
        if(u+v==2)return u==v?BRONZE:LAMP;
        if(u+v==3)return STONE;
        if(r2<9)return r2==5?GOLD:STONE;
        if(r2>=9&&r2<=13)return BRONZE;
        if(r2>=625)return lo==0||hi-lo==1?GOLD:GLYPH;
        if(r2>=529&&r2<576)return lo%3==0?BRONZE:STONE;
        if(r2>=576)return DARK;
        if(hi-lo==0&&hi!=16)return hi==14?LAMP:BRONZE;
        // 主轴为四根细长指针，侧边镶亮点，防止地面纹样淹没技能圈。
        if(lo==0)return hi==20?LAMP:hi%5==0?GOLD:BRONZE;
        if(hi>=4&&hi<=17&&Math.abs(hi+lo*4-20)<=1)return STONE;
        if(hi==17&&lo==3||hi==5&&lo==4)return GOLD;
        if(r2>=359&&r2<=393)return hi-lo<=2?DARK:BRONZE;
        if(r2>=85&&r2<=101)return STONE;
        return ((x<0)^(z<0)^(a<b))?DARK:TILE;
    }

    private static void rock(Map<Point,String> m,int x,int y,int z,int radius){
        for(int h=0;h<=radius+1;h++){
            int span=Math.max(0,radius-h);
            for(int i=-span;i<=span;i++)for(int j=-span;j<=span;j++)
                if(i*i+j*j<=span*span+1)
                    m.put(new Point(x+i,y-h,z+j),h==0?STONE:h==radius+1?GLYPH:RUBBLE);
        }
        m.put(new Point(x+1,y-radius-3,z),RUBBLE);
    }

    private static void tower(Map<Point,String> m,int x,int z,boolean tall){
        int h=tall?10:5;
        rock(m,x,93,z,3);
        for(int dy=0;dy<=h;dy++){
            int width=dy==0||dy==1||dy==h?2:1;
            for(int i=-width;i<=width;i++)for(int j=-width;j<=width;j++){
                if(dy>1&&dy<h&&i==0&&j==0)continue;
                if(!tall&&dy>2&&i+j+dy>5)continue;
                String brick=dy==1||dy==h-1?BRONZE:i*j==0?GLYPH:DARK;
                if(tall&&dy>=5&&dy<=7&&i==0&&Math.abs(j)==1)brick=LAMP;
                m.put(new Point(x+i,94+dy,z+j),brick);
            }
        }
        int roof=95+h;
        for(int i=-4;i<=4;i++)for(int j=-2;j<=2;j++){
            if(!tall&&i+j>0)continue;
            int y=roof+Math.abs(i)/4+(j==0?1:0);
            m.put(new Point(x+i,y,z+j),Math.abs(i)==4?BRONZE:STONE);
        }
        for(int i=-4;i<=4;i++)if(tall||i<0){
            m.put(new Point(x+i,roof+2, z),Math.abs(i)==4?GOLD:BRONZE);
            if(Math.abs(i)>=3)m.put(new Point(x+i,roof+3,z),GLYPH);
        }
        if(!tall){
            m.put(new Point(x+2,roof+4,z),GLYPH);
            m.put(new Point(x+3,roof+5,z+1),BRONZE);
        }
    }

    private static void ring(Map<Point,String> m){
        // 远处半轮沿 Z=30 展开；留断口，避免和地面的战斗预警混淆。
        for(int degree=0;degree<360;degree++){
            if(degree%45>35||degree<12||degree>169)continue;
            double angle=Math.toRadians(degree);
            for(int radius=29;radius<=30;radius++){
                int x=(int)Math.round(radius*Math.cos(angle));
                int y=(int)Math.round(radius*Math.sin(angle));
                String stone=radius==30?STONE:BRONZE;
                if(degree%45<3)stone=radius==30?GOLD:LAMP;
                m.put(new Point(x,99+y,30),stone);
            }
        }
    }
}
