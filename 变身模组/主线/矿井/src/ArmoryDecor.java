package fanshen.mine;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class ArmoryDecor {
    private ArmoryDecor(){}
    private static final String TAG="fanshen.arsenal.v1";

    private static int color(GearRules gear){
        return switch(gear){
            case WIND -> 0x5ce5d4;
            case ANCHOR -> 0xffac60;
            case RIFT -> 0xe4a1ff;
            case LAMP -> 0xffdf67;
            case LEVEE -> 0x83bdff;
            case TIDE -> 0x99ed85;
        };
    }

    static String hint(GearRules gear){
        return switch(gear){
            case WIND -> "四段连招 · 横扫 → 反斩 → 上挑 → 直刺";
            case ANCHOR -> "三段连招 · 右斩 → 左斩 → 重劈";
            case RIFT -> "三段连招 · 直刺 → 左斩 → 重劈";
            case LAMP -> "头部被动 · 追光印";
            case LEVEE -> "腿部被动 · 守堤";
            case TIDE -> "足部被动 · 逐浪";
        };
    }

    @SubscribeEvent public static void technique(ItemTooltipEvent event){
        ItemStack stack=event.getItemStack();
        var tag=stack.m_41783_();
        if(stack.m_41619_() || tag==null)return;
        GearRules gear=GearRules.byCode(tag.m_128451_(TAG));
        if(gear==null || !gear.base.equals(String.valueOf(ForgeRegistries.ITEMS.getKey(stack.m_41720_()))))return;
        String line=hint(gear);
        var lines=event.getToolTip();
        if(lines.stream().noneMatch(c->line.equals(c.getString())))
            lines.add(Component.m_237113_(line).m_130938_(s->s.m_178520_(color(gear))));
    }

    @Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class ArmoryIcons {
        @SubscribeEvent public static void registerArmoryIcons(RegisterItemDecorationsEvent event){
            for(GearRules gear:GearRules.values()){
                var item=ForgeRegistries.ITEMS.getValue(new ResourceLocation(gear.base));
                if(item==null)continue;
                event.register(item,(g,font,stack,x,y)->{
                    var data=stack.m_41783_();
                    if(data==null || data.m_128451_(TAG)!=gear.code)return false;
                    badge(g,x,y,gear);
                    return true;
                });
            }
        }
    }

    // 只用物品格左上角 5×5 像素。武器为斜切角，护甲为盾角，避开数量和耐久条。
    private static void badge(GuiGraphics g,int x,int y,GearRules gear){
        int shade=0xff20232a,ink=0xff000000|color(gear);
        if(gear.code<=3){
            for(int i=0;i<5;i++)g.m_280046_(x,y+i,x+5-i,y+i+1,201,shade);
            g.m_280046_(x,y,x+4,y+1,202,ink);
            g.m_280046_(x,y+1,x+2,y+2,202,ink);
            g.m_280046_(x,y+2,x+1,y+4,202,ink);
        }else{
            g.m_280046_(x,y,x+5,y+3,201,shade);
            g.m_280046_(x+1,y+3,x+4,y+4,201,shade);
            g.m_280046_(x+2,y+4,x+3,y+5,201,shade);
            g.m_280046_(x+1,y+1,x+4,y+3,202,ink);
            g.m_280046_(x+2,y+3,x+3,y+4,202,ink);
        }
    }
}
