package fanshen.atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.atlas.Atlas.*;

// 手记和验收共用同一份文字，读取时不初始化客户端界面。
final class AtlasPages {
    private AtlasPages(){}
    static final String[][] STORY={
        {"村口的委托","book","保持人形，找成年村民谈谈","主手留空，潜行右击村民。"},
        {"栅栏外的脚印","stone_sword","保持人形，近战击败一只普通僵尸","最后一击要由你打出。溺尸和尸壳不算。"},
        {"借来的面孔","rotten_flesh","按 G 选择僵尸形态","主手留空，潜行右击成年村民。","不必找到最初那位村民。"},
        {"认得回家的路","compass","向村民领取罗盘","按 G 变回人形，背包留一格空位。","主手留空，潜行右击成年村民。","想重读故事，主手拿指南针，潜行右击方块。"},
        {"池上的花环","diamond","进入暮色森林","往花草围住的 2×2 水池里投一颗钻石就能开门。"},
        {"石墙与蛇影","shield","击败娜迦","在暮色森林寻找娜迦庭院。"},
        {"塔上的抄书人","ender_pearl","在巫妖塔顶击败巫妖本体","击败分身不算。"},
        {"门闩没插","red_bed","回主世界，在床边翻开归家篇","主手拿指南针，潜行右击任意床。","丢了罗盘也能用普通指南针。","首次归家奖励 100 点经验。"},
        {"先生的地图","filled_map","翻开八方图，任选一地出发","先生的旧地图上，有八处地名被墨盖住。","绯雪递来一支笔。“回来一处，补上一处。”","击败八位首领，手记里会多出一行字。"}
    };
    static final String[][] HUNTS={
        {"被诅咒的金字塔","主世界 · 沙漠","用沙漠项链唤醒远古遗魂。"},
        {"古代工厂","主世界 · 地下","用一颗下界之星唤醒先驱者。"},
        {"苦寒监牢","主世界 · 积雪的平原","在监牢底层右击「被诅咒的墓碑」。"},
        {"沉沦之城","主世界 · 深海","在深渊祭坛献上深渊祭品。"},
        {"卫城","主世界 · 暖水海洋","在卫城高台右击斯库拉。"},
        {"灵魂锻造厂","下界 · 下界荒地、灵魂沙峡谷","绯红森林和诡异森林也有锻造厂。","在炉厅击败下界合金巨兽。"},
        {"熔岩竞技场","下界 · 下界荒地","在烈焰祭坛献上炽燃余烬。"},
        {"废弃堡垒","末地 · 外岛高地或内陆","在堡垒内击败末影守卫。"}
    };
}

@Mod.EventBusSubscriber(modid="fanshen_atlas",value=Dist.CLIENT)
public final class FieldBook extends Screen {
    private int tab,index,x,y;
    private Atlas.Progress state=new Atlas.Progress(0,0);
    private FieldBook(){super(Component.m_237113_("八方行记"));}
    @SubscribeEvent public static void open(ScreenEvent.Opening event){
        var next=event.getNewScreen();
        var p=Minecraft.m_91087_().f_91074_;
        if(p!=null && next!=null && next.getClass().getName().equals("fanshen.Journal")){
            queries.add(p.m_20148_());
            event.setNewScreen(new FieldBook());
        }
    }
    @Override public boolean m_7043_(){return false;}
    private void button(String label,int dx,int dy,int width,Runnable action){
        m_142416_(Button.m_253074_(Component.m_237113_(label),b->action.run())
            .m_252987_(x+dx,y+dy,width,20).m_253136_());
    }
    private void go(int n){tab=n;m_169413_();m_7856_();}
    @Override protected void m_7856_(){
        x=(f_96543_-304)/2;y=(f_96544_-218)/2;
        button("主线",9,184,48,()->go(0));
        button("八方图",60,184,55,()->go(1));
        button("标点传送",118,184,66,()->go(2));
        button("便捷",187,184,53,()->go(4));
        button("合卷",243,184,51,this::m_7379_);
        if(tab==1)for(int i=0;i<8;i++){
            final int n=i;
            button(NAMES[i],32+i%2*142,61+i/2*28,113,()->{index=n;go(3);});
        }
        if(tab==3){
            button("上一地",13,153,63,()->index=(index+7)%8);
            button("下一地",228,153,63,()->index=(index+1)%8);
        }
    }
    private void line(GuiGraphics g,String s,int dx,int dy,int color){
        g.m_280056_(f_96547_,s,x+dx,y+dy,color,false);
    }
    private void box(GuiGraphics g,int a,int b,int w,int h,int c){
        g.m_280509_(x+a,y+b,x+a+w,y+b+h,c);
    }
    private ItemStack icon(GuiGraphics g,String id,int dx,int dy){
        var item=ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if(item==null)return ItemStack.f_41583_;
        var stack=new ItemStack(item);
        g.m_280480_(stack,x+dx,y+dy);
        return stack;
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float delta){
        var player=Minecraft.m_91087_().f_91074_;
        if(player==null)return;
        state=pages.getOrDefault(player.m_20148_(),state);
        int c=state.chapter(),k=state.kills();
        int ink=0x302c27,jade=0x19594e,rust=0x903e28,gold=0xffdda5;
        m_280273_(g);
        box(g,3,4,304,218,0x90000000);box(g,0,0,304,218,0xff38271f);
        box(g,2,2,300,214,0xffbc915a);box(g,4,4,296,210,0xffecdbb4);
        box(g,5,5,294,34,0xff163b3c);
        for(int i=0;i<100;i++){
            int h=(int)(5+3*Math.sin(i*.27)+3*Math.cos(i*.52));
            box(g,90+i,39-h,1,h,0xff285152);
        }
        line(g,"凡躯登神",15,13,gold);line(g,"八 方 行 记",15,25,0x9dc5b4);
        line(g,"暮色 "+c+"/8    灾变 "+Integer.bitCount(k)+"/8",193,18,gold);
        for(int i=0;i<8;i++)box(g,12+i*35,44,32,3,(tab==1||tab==3?(k&(1<<i))!=0:i<c)?0xff207366:0xffbca581);
        if(tab==0){
            String[] s=AtlasPages.STORY[c];
            box(g,15,58,24,24,0xffcab681);icon(g,s[1],19,62);
            line(g,s[0],48,60,rust);line(g,s[2],48,73,jade);
            box(g,15,90,274,1,0xffb69968);
            for(int i=0;i+3<s.length;i++)line(g,s[3+i],17,101+i*17,ink);
            line(g,k==255?"八方已平 · 今日，两人无事，去河边钓鱼。":"C 潜行   G 变身   J 天赋   K 饰品   O 手记",17,162,jade);
        }else if(tab==1){
            for(int i=0;i<8;i++){
                int a=12+i%2*142,b=63+i/2*28;
                icon(g,"cataclysm:"+EYES[i]+"_eye",a,b);
                if((k&(1<<i))!=0)box(g,a,b+17,16,3,0xff207366);
            }
            line(g,"点击查看寻路之眼配方   ·   绿线表示已讨伐",16,170,jade);
        }else if(tab==4){
            String[] tips={"B 物品栏，V 行囊，E 无线仓库。终端请随身带。","R 配方，U 用途，A 收藏，Ctrl+F 搜索。","鼠标中键整理背包。滚轮逐个转移物品。","按住右键拖过格子分发，Shift 加左键快移。","右击成熟作物收获。按住数字 1 左侧键连锁挖掘。","迷路时查探险家指南针和自然罗盘的配方。","准星看方块信息，控制设置里可搜索冲突。"};
            for(int i=0;i<tips.length;i++)line(g,tips[i],15,58+17*i,i==0?rust:ink);
        }else if(tab==2){
            String[] help={"出发前先给家和传送门各留一个标点。","P   新建标点，填写名字后保存。","M   打开世界地图，右击地点查看菜单。","U   选中标点，可编辑、隐藏或传送。","Z   放大小地图。死亡位置会自动标记。","直接传送需要允许作弊。普通生存可用石碑。","先右击激活两座传送石碑，再从碑上选目的地。"};
            for(int i=0;i<help.length;i++)line(g,help[i],15,58+17*i,i==0?rust:ink);
        }else{
            String[] h=AtlasPages.HUNTS[index];
            line(g,NAMES[index]+"  /  "+h[0],14,56,rust);
            line(g,(k&(1<<index))!=0?"已讨伐":"未讨伐",248,56,jade);
            for(int i=1;i<h.length;i++)line(g,h[i],102,63+17*i,i==1?jade:ink);
            line(g,"在对应维度使用寻路之眼。",102,132,ink);
            line(g,"悬停看材料",125,159,rust);
            String[] grid=GRID[index].split(" ");
            ItemStack hover=null;
            for(int i=0;i<9;i++){
                int a=14+20*(i%3),b=78+20*(i/3);
                box(g,a,b,19,19,0xffbaa77f);
                var stack=icon(g,grid[i],a+1,b+1);
                if(mx>=x+a&&mx<x+a+19&&my>=y+b&&my<y+b+19)hover=stack;
            }
            var eye=icon(g,"cataclysm:"+EYES[index]+"_eye",79,98);
            if(mx>=x+79&&mx<x+95&&my>=y+98&&my<y+114)hover=eye;
            super.m_88315_(g,mx,my,delta);
            if(hover!=null)g.m_280153_(f_96547_,hover,mx,my);
            return;
        }
        super.m_88315_(g,mx,my,delta);
    }
}
