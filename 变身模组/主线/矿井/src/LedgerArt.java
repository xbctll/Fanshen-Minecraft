package fanshen.mine;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** 河西菜单只画图心。圆框、文字和整页的混合状态由 Ledger 管理。 */
final class LedgerArt {
    private static final ResourceLocation FOLIO=new ResourceLocation("fanshen_mine","textures/gui/journey_folio.png");
    private static final int BLADE=1, BREAK=4, SHIELD=6, CHEST=13, HOME=15, HELM=27, HAND=32;
    private static final Mark RETURN=new Mark(HOME), UNKNOWN=new Mark(CHEST);
    private static final Mark[] START={new Mark(SHIELD),new Mark(HAND),RETURN};
    private static final Mark[] CONTINUE={new Mark("minecraft:lantern"),RETURN};
    private static final Mark[] SMITH={new Mark("minecraft:iron_sword"),new Mark("minecraft:iron_chestplate"),
        new Mark("minecraft:diamond_axe")};
    private static final Mark[] RESCUE={new Mark("minecraft:tripwire_hook"),new Mark("minecraft:lead")};
    // 与 Delve.GIFTS 的效果顺序对应。菜单里的三个位置每趟会变。
    private static final Mark[] BOONS={new Mark(BLADE),new Mark("minecraft:golden_apple"),new Mark(HELM),
        new Mark("minecraft:bone"),new Mark("minecraft:golden_boots"),new Mark(BREAK)};
    private static final Mark[] CHARMS=new Mark[Delve.CHARMS.length];
    static {
        for(int i=0;i<CHARMS.length;i++)CHARMS[i]=new Mark((i<4?"fanshen_worn:":"fanshen_chain:")+Delve.CHARMS[i]);
    }

    private static Mark choice(Delve.Menu menu,int index){
        String label=menu.labels().get(index);
        return switch(menu.kind()){
            case START -> START[index];
            case CONTINUE -> CONTINUE[index];
            case SMITH -> SMITH[index];
            case RESCUE -> RESCUE[index];
            case BOON -> {
                for(int i=0;i<Delve.GIFTS.length;i++)if(label.equals(Delve.GIFTS[i]))yield BOONS[i];
                yield UNKNOWN;
            }
            case TROPHY -> {
                // 「新」和「重复」只影响结算，图标与实际入包的护符一致。
                for(int i=0;i<Delve.NAMES.length;i++)if(label.endsWith(Delve.NAMES[i]))yield CHARMS[i];
                yield UNKNOWN;
            }
        };
    }

    static void icon(GuiGraphics g,Delve.Menu menu,int index,int cx,int cy,int size){
        if(size<1||index<0||index>=menu.labels().size())return;
        var mark=choice(menu,index);
        int x=cx-size/2,y=cy-size/2;
        if(!mark.stack().m_41619_()){
            var pose=g.m_280168_();
            pose.m_85836_();
            try{
                pose.m_252880_(x,y,0);
                pose.m_85841_(size/16f,size/16f,1);
                g.m_280203_(mark.stack(),0,0);
            }finally{
                pose.m_85849_();
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
            }
            return;
        }
        int n=mark.glyph();
        if(n<18)g.m_280411_(FOLIO,x,y,size,size,n*112f,464f,112,112,2048,2048);
        else g.m_280411_(FOLIO,x,y,size,size,1160f+(n-18)%8*112,576f+(n-18)/8*96,96,96,2048,2048);
    }

    private record Mark(int glyph,ItemStack stack){
        Mark(int glyph){this(glyph,ItemStack.f_41583_);}
        Mark(String id){this(CHEST,item(id));}
        private static ItemStack item(String id){
            var kind=ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
            return kind==null?ItemStack.f_41583_:new ItemStack(kind);
        }
    }
    private LedgerArt(){}
}
