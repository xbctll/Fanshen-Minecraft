package fanshen;

import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="fanshen",value=Dist.CLIENT)
public final class Visual {
    private static LivingEntity body;
    private static final FormMotion.Frame motion=new FormMotion.Frame();
    private static FormMotion.Swing swing=new FormMotion.Swing();
    private static int lastTick=-1;
    // 以同一挥击时钟驱动原版铁臂和兔腿关节，避免调用真实实体的 AI 或受击事件。
    static final class IronBody extends net.minecraft.world.entity.animal.IronGolem {
        int lift;
        IronBody(net.minecraft.world.level.Level l){super(EntityType.f_20460_,l);}
        @Override public int m_28874_(){return lift;}
    }
    static final class HareBody extends net.minecraft.world.entity.animal.Rabbit {
        float progress;
        HareBody(net.minecraft.world.level.Level l){super(EntityType.f_20517_,l);}
        @Override public float m_29735_(float partial){return progress;}
    }
    private static Species lastForm;
    private static final Set<String> broken=new HashSet<>();
    static void clear(){body=null;lastForm=null;lastTick=-1;}
    @SubscribeEvent public static void leave(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e){
        clear();broken.clear();swing=new FormMotion.Swing();
    }
    private static void observe(Player p,Species form){
        var tag=p.getPersistentData();
        boolean marked=tag.m_128441_("fanshen.swing");
        if(swing.observe(p,p.m_9236_(),form,p.f_19797_,marked,marked?tag.m_128451_("fanshen.swing"):0,
                p.f_20911_,p.f_20913_,p.f_20920_!=0||p.f_20921_!=0))clear();
    }
    // 人形、第一人称和菜单中都可能没有替身绘制。刻首、刻末分别观察输入前后的起手。
    @SubscribeEvent public static void watchSwing(TickEvent.ClientTickEvent e){
        var p=Minecraft.m_91087_().f_91074_;
        if(p!=null)observe(p,WildBook.current(p.m_20148_()));
    }
    @SubscribeEvent public static void draw(RenderPlayerEvent.Pre e){
        var p=e.getEntity();
        if(p!=Minecraft.m_91087_().f_91074_||p.m_20145_())return;
        Species form=WildBook.current(p.m_20148_());
        observe(p,form);
        if(form==null){clear();return;}
        if(broken.contains(form.id()))return;
        var matrix=e.getPoseStack();
        matrix.m_85836_();
        try{
            if(body==null||lastForm!=form||body.m_9236_()!=p.m_9236_()){
                EntityType<?> type=form.type();
                if(type==EntityType.f_20460_)body=new IronBody(p.m_9236_());
                else if(type==EntityType.f_20517_)body=new HareBody(p.m_9236_());
                else if(type!=null&&type.m_20615_(p.m_9236_()) instanceof LivingEntity model)body=model;
                else return;
                lastForm=form;lastTick=-1;
            }
            // 只更新显示用替身，绝不加入世界，不运行它的 AI。
            body.f_19797_=p.f_19797_;
            body.m_146884_(p.m_20182_());
            body.m_146922_(p.m_146908_());body.m_146926_(p.m_146909_());
            body.f_20883_=p.f_20883_;body.f_20884_=p.f_20884_;
            body.f_20885_=p.f_20885_;body.f_20886_=p.f_20886_;body.f_19860_=p.f_19860_;
            boolean arm=swing.arm();
            body.f_20911_=arm&&p.f_20911_;body.f_20912_=p.f_20912_;body.f_20913_=arm?p.f_20913_:0;
            body.f_20920_=arm?p.f_20920_:0;body.f_20921_=arm?p.f_20921_:0;
            float delta=e.getPartialTick();
            var tag=p.getPersistentData();
            int age=swing.age();
            boolean marked=age>=0;
            int length=marked?Math.max(6,tag.m_128451_("fanshen.length")):0;
            WildBook.flashes.sample(motion,p.m_20148_(),form.id(),p.m_9236_().m_46467_(),delta,
                    age,length,arm&&p.f_20911_,arm?p.m_21324_(delta):0);
            float slash=motion.progress;
            boolean casting=motion.casting;
            if(body instanceof IronBody golem)golem.lift=slash>0?(int)Math.ceil((1-slash)*10):0;
            if(body instanceof HareBody hare)hare.progress=slash>0?slash:!p.m_20096_()?.5f:0;
            if(body instanceof net.minecraft.world.entity.animal.Chicken bird){
                bird.f_28229_=p.f_19797_*.84f;bird.f_28226_=bird.f_28229_+.84f;
                bird.f_28227_=bird.f_28228_=slash>0||!p.m_20096_()?1f:0f;
            }
            if(lastTick!=p.f_19797_){
                body.f_267362_.m_267566_(p.f_267362_.m_267731_(),1f);lastTick=p.f_19797_;
                if(body instanceof Zombie||body instanceof AbstractSkeleton||body instanceof AbstractIllager||body instanceof AbstractPiglin){
                    if(!net.minecraft.world.item.ItemStack.m_41728_(body.m_21205_(),p.m_21205_()))body.m_21008_(InteractionHand.MAIN_HAND,p.m_21205_().m_41777_());
                    if(!net.minecraft.world.item.ItemStack.m_41728_(body.m_21206_(),p.m_21206_()))body.m_21008_(InteractionHand.OFF_HAND,p.m_21206_().m_41777_());
                    ((Mob)body).m_21561_(slash>0);
                }
            }
            float scale=Math.min(1.45f,Math.min(2.85F/Math.max(.1f,body.m_20206_()),3.4F/Math.max(.1f,body.m_20205_())));
            if(body.m_20206_()>1.1F&&scale>1)scale=1;
            if(form.id().equals("fanshen_mine:dragon_emperor")){
                scale=.069F;
                matrix.m_252781_(Axis.f_252436_.m_252977_(180-p.f_20883_));
            }
            if(slash>0&&slash<1){
                float a=(float)Math.sin(Math.PI*slash),wind=(float)Math.sin(2*Math.PI*slash);
                float force=casting?1.32f:1;
                float lean,turn,lift,reach;
                switch(form.move()){
                    case '跃','羽','潮' -> {lean=wind*20;turn=a*6;lift=a*.32f;reach=a*.27f;}
                    case '震','爆','佑' -> {lean=-wind*14;turn=wind*8;lift=Math.max(0,wind)*.13f;reach=a*.10f;}
                    case '猎','噬','冲' -> {lean=wind*10;turn=wind*10;lift=a*.09f;reach=a*.36f;}
                    case '缚','毒','隐' -> {lean=a*7;turn=wind*18;lift=-a*.04f;reach=a*.21f;}
                    default -> {lean=-wind*9;turn=wind*14;lift=a*.05f;reach=a*.15f;}
                }
                float direction=marked&&tag.m_128451_("fanshen.side")<0?-1:1;
                float yaw=p.f_20883_;
                matrix.m_252781_(Axis.f_252436_.m_252977_(-yaw));
                matrix.m_252880_(0,lift*force,reach*force);
                matrix.m_252781_(Axis.f_252436_.m_252977_(turn*direction*force));
                matrix.m_252781_(Axis.f_252529_.m_252977_(lean*force));
                matrix.m_252781_(Axis.f_252436_.m_252977_(yaw));
                body.f_20921_=body.f_20920_=slash;
            }
            matrix.m_85841_(scale,scale,scale);
            var renderer=Minecraft.m_91087_().m_91290_().m_114382_(body);
            if(renderer==null)return;
            renderer.m_7392_(body,p.m_146908_(),delta,matrix,e.getMultiBufferSource(),e.getPackedLight());
            e.setCanceled(true);
        }catch(RuntimeException ex){
            broken.add(form.id());clear();
            System.err.println("[变身] "+form.id()+" 暂时恢复人形显示 "+ex.getClass().getSimpleName());
        }finally{matrix.m_85849_();}
    }
}
