package fanshen.mine;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

/** 行卷主图与追踪条共用。旧图号、物品图和右上角业务状态仍由调用方负责。 */
final class QuestIcons {
    static final int ORE=QuestSymbols.ORE;
    private static final Sheet MAIN=new Sheet("quest_main",5);
    private static final Sheet ACTIONS=new Sheet("quest_actions",8);
    private static final Sheet ENTITIES=new Sheet("quest_entities",8);
    private QuestIcons(){}

    static int symbol(JourneyData.Node n,int fallback){
        return n==null?fallback:QuestSymbols.symbol(n.index(),fallback);
    }

    static boolean draw(GuiGraphics g,int symbol,int cx,int cy,int size){
        if(size<=0||symbol<1000)return false;
        if(symbol<=ORE)return MAIN.draw(g,symbol-1000,cx,cy,size);
        if(symbol>=2000&&symbol<2128)return ACTIONS.draw(g,symbol-2000,cx,cy,size);
        if(symbol>=3000&&symbol<3128)return ENTITIES.draw(g,symbol-3000,cx,cy,size);
        return false;
    }

    static void action(GuiGraphics g,JourneyData.Node n,int cx,int cy,int size){
        if(n==null||size<=0)return;
        int code=QuestSymbols.actionSymbol(QuestSymbols.action(n.index()));
        if(code!=0)draw(g,code,cx,cy,size);
    }

    private static final class Sheet {
        private final ResourceLocation path;
        private final int height;
        private AbstractTexture filtered;
        Sheet(String name,int rows){
            path=new ResourceLocation("fanshen_mine","textures/gui/"+name+".png");
            height=rows*64;
        }
        boolean draw(GuiGraphics g,int index,int cx,int cy,int size){
            // 资源重载会替换材质实例。只给本图集开启线性过滤，原版物品和缺图不动。
            var tex=Minecraft.m_91087_().m_91097_().m_118506_(path);
            if(tex==null)return false;
            if(filtered!=tex){
                if(tex==MissingTextureAtlasSprite.m_118080_())return false;
                tex.m_117960_(true,false);filtered=tex;
            }
            RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
            g.m_280411_(path,cx-size/2,cy-size/2,size,size,(index%16)*64f,(index/16)*64f,64,64,1024,height);
            return true;
        }
    }
}
