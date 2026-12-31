package fanshen.mine;

import com.mojang.math.Axis;
import java.lang.ref.WeakReference;
import net.bettercombat.api.client.BetterCombatClientEvents;
import net.bettercombat.logic.WeaponRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/** 近战换装的表现层。选中物品与出招由原游戏和 Better Combat 处理。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class DrawChain {
    private static WeakReference<LocalPlayer> owner=new WeakReference<>(null);
    private static int slot=-1, start=-99;
    private static ItemStack previous=ItemStack.f_41583_,incoming=ItemStack.f_41583_;
    private static boolean hooked;

    @SubscribeEvent public static void watch(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        if(!hooked){
            hooked=true;
            BetterCombatClientEvents.ATTACK_START.register((p,hand)->{
                if(p!=Minecraft.m_91087_().f_91074_)return;
                // 真实起手打断拔刀，第三人称替身共用本次出招时钟。
                start=-99;
                var t=p.getPersistentData();
                t.m_128405_("fanshen.swing",p.f_19797_);
                t.m_128405_("fanshen.side",hand.combo().current()%2==0?-1:1);
                double rate=Math.max(.6,p.m_21133_(net.minecraft.world.entity.ai.attributes.Attributes.f_22283_));
                t.m_128405_("fanshen.length",(int)Math.max(6,Math.min(16,Math.round(18/rate))));
            });
        }
        var mc=Minecraft.m_91087_();var p=mc.f_91074_;
        if(owner.get()!=p){
            owner=new WeakReference<>(p);start=-99;slot=-1;
            incoming=previous=ItemStack.f_41583_;
        }
        if(p==null)return;
        int selected=p.m_150109_().f_35977_;
        ItemStack current=p.m_21205_();
        if(mc.f_91080_!=null||p.m_6117_()||p.m_5833_()||!p.m_6084_()){
            start=-99;slot=-1;return;
        }
        if(selected!=slot){
            boolean can=slot!=-1&&weapon(current)&&!mc.f_91066_.f_92096_.m_90857_();
            previous=weapon(incoming)?incoming.m_41777_():ItemStack.f_41583_;
            incoming=current.m_41777_();slot=selected;
            start=can?p.f_19797_:-99;
            if(can)p.m_6330_(SoundEvents.f_11678_,SoundSource.PLAYERS,.26f,heavy(current)?.8f:1.24f);
        }else if(current.m_41720_()!=incoming.m_41720_()){
            start=-99;incoming=current.m_41777_();
        }
    }
    static boolean weapon(ItemStack stack){
        if(stack.m_41619_())return false;
        Item item=stack.m_41720_();
        return item instanceof SwordItem||item instanceof AxeItem||item instanceof TridentItem||
            (stack.m_41782_()&&stack.m_41783_().m_128441_("weapon_attributes")&&WeaponRegistry.getAttributes(stack)!=null);
    }
    static boolean heavy(ItemStack stack){
        return stack.m_41720_() instanceof AxeItem||stack.m_41720_() instanceof PickaxeItem;
    }
    static float ease(float u){u=Math.max(0,Math.min(1,u));return u*u*(3-2*u);}
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void draw(RenderHandEvent e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||start<0)return;
        var mc=Minecraft.m_91087_();var p=mc.f_91074_;
        if(p==null||p!=owner.get()||p.m_6117_()||mc.f_91080_!=null||p.m_5833_())return;
        if(mc.f_91066_.f_92096_.m_90857_()||mc.f_91066_.f_92095_.m_90857_()){start=-99;return;}
        float age=p.f_19797_-start+e.getPartialTick();
        float len=heavy(incoming)?7:6;
        if(age>=len||age<0)return;
        boolean sheathe=age<1.8f&&!previous.m_41619_();
        ItemStack shown=sheathe?previous:incoming;
        boolean right=p.m_5737_()==HumanoidArm.RIGHT;
        int d=right?1:-1;
        float u=sheathe?ease(age/1.8F):1-ease((age-1.8f)/(len-1.8f));
        float wave=sheathe?0:(float)Math.sin(u*Math.PI);
        var pose=e.getPoseStack();
        pose.m_85836_();
        try{
            pose.m_252880_(d*(.56f+(sheathe?.13f:-.31f)*u-.09f*wave),-.52f-.61f*u+.085f*wave,-.72f+.08f*u);
            pose.m_252781_(Axis.f_252403_.m_252977_(d*((sheathe?-1:1)*u*(heavy(shown)?43:70)-wave*13)));
            pose.m_252781_(Axis.f_252436_.m_252977_(d*28*u));
            pose.m_252781_(Axis.f_252529_.m_252977_(u*24-wave*9));
            mc.m_91290_().m_234586_().m_269530_(p,shown,
                right?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                !right,pose,e.getMultiBufferSource(),e.getPackedLight());
            e.setCanceled(true);
        }finally{pose.m_85849_();}
    }
}
