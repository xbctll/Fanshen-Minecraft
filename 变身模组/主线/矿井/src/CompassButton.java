package fanshen.mine;

import net.minecraft.client.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class CompassButton {
    static KeyMapping jump;
    @Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void registerCompass(RegisterKeyMappingsEvent e){
            e.register(jump=new KeyMapping("凡躯登神 · 传送至指南针建筑",260,"key.categories.gameplay"));
        }
    }
    static boolean holding(Minecraft mc){
        return mc.f_91074_!=null&&mc.m_91092_()!=null&&CompassTravel.matches(mc.f_91074_.m_21205_());
    }
    @SubscribeEvent public static void show(ScreenEvent.Init.Post e){
        var screen=e.getScreen();var mc=Minecraft.m_91087_();
        if(!screen.getClass().getName().equals("com.chaosthedude.explorerscompass.gui.ExplorersCompassScreen")||!holding(mc))return;
        e.addListener(Button.m_253074_(Component.m_237113_("地点簿 · 我的传送点"),b->{
            if(mc.f_91080_==screen&&holding(mc))mc.m_91152_(new WaymarkScreen(screen));
        }).m_252987_(10,screen.f_96544_-55,110,20).m_253136_());
        var target=CompassTravel.target(mc.f_91074_.m_21205_());
        if(target==null||mc.f_91074_.m_7500_()||mc.f_91074_.m_20310_(2))return;
        e.addListener(Button.m_253074_(Component.m_237113_("传送至已找到的建筑"),b->{
            if(mc.f_91080_==screen&&holding(mc)&&target.equals(CompassTravel.target(mc.f_91074_.m_21205_()))){
                CompassTravel.pending.add(mc.f_91074_.m_20148_());mc.m_91152_(null);
            }
        }).m_252987_(10,143,110,20).m_253136_());
    }
    @SubscribeEvent public static void input(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END||jump==null||!jump.m_90859_())return;
        var mc=Minecraft.m_91087_();
        if(mc.f_91080_!=null||mc.f_91074_==null||mc.m_91092_()==null)return;
        if(holding(mc))CompassTravel.pending.add(mc.f_91074_.m_20148_());
        else if(mc.f_91074_.m_21205_().m_41619_())mc.m_91152_(new ReturnPrompt());
    }
    @SubscribeEvent public static void hint(RenderGuiOverlayEvent.Post e){
        var mc=Minecraft.m_91087_();
        if(jump==null||!e.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())||mc.f_91080_!=null||!holding(mc)||mc.f_91066_.f_92062_)return;
        var target=CompassTravel.target(mc.f_91074_.m_21205_());if(target==null)return;
        var g=e.getGuiGraphics();
        g.m_280137_(mc.f_91062_,"§6["+jump.m_90863_().getString()+"] §f传送至已定位建筑   "+target.x()+"  "+target.z(),g.m_280182_()/2,28,0xffeeee);
    }
}
