package fanshen.mine;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 首次看见地标才起笔，战斗优先于落款。客户端只读当前角色的服务端快照。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class RealmInk {
    private static final ResourceLocation SCENES=new ResourceLocation("fanshen_mine","textures/gui/realm_ink.png");
    private static final int[] DYE={0xff97f2ce,0xffffd390,0xffb7e9ff,0xffff9652,0xffd7bfff};
    private static AbstractTexture linear;
    private static long observed,firstFrame,fightFrame;
    private static int last=-1;
    private static boolean sideTitle;
    private static boolean applicable(Minecraft mc,Realms.Cue q){
        if(q==null||q.realm()<0||q.realm()>=5||q.site()<0||q.site()>5||mc.f_91073_==null)return false;
        return Realms.world(q.realm()).equals(mc.f_91073_.m_46472_().m_135782_().toString());
    }
    // 行卷在快捷栏绘制时只取一次当前世界的题签状态，不能借用上个维度的预警。
    static JourneyUi.Scene scene(Minecraft mc){
        if(mc.f_91074_==null)return JourneyUi.Scene.CLEAR;
        var q=Realms.cues.get(mc.f_91074_.m_20148_());
        if(!applicable(mc,q))return JourneyUi.Scene.CLEAR;
        return JourneyUi.scene(q.phase(),q.hazard(),observed!=q.timestamp()||last!=q.phase(),
            System.nanoTime()-firstFrame);
    }
    static boolean reserve(Minecraft mc){return scene(mc)==JourneyUi.Scene.TITLE;}
    private static void draw(GuiGraphics g,int left,int top,int w,int h,int u,int v,int du,int dv){
        g.m_280411_(SCENES,left,top,w,h,(float)u,(float)v,du,dv,2048,2048);
    }
    private static void prepare(){
        var atlas=Minecraft.m_91087_().m_91097_().m_118506_(SCENES);
        if(linear!=atlas){atlas.m_117960_(true,false);linear=atlas;}
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
    }
    /** 与卷首共用印记。预览只显示与当前选中路线对应的界主。 */
    static void imprint(GuiGraphics g,int realm,int x,int y,int size){
        if(realm<0||realm>=5||size<19)return;
        prepare();draw(g,x,y,size,size,realm*400,1560,400,384);
    }
    private static float ramp(double u){u=Math.max(0,Math.min(1,u));return (float)(u*u*(3-2*u));}
    private static void title(Minecraft mc,GuiGraphics g,Realms.Cue q,long now,boolean boss){
        double t=(now-(boss?fightFrame:firstFrame))/1e9;
        float in=ramp(t/(boss?.16:.32)),out=ramp(((boss?1.4:4.65)-t)/(boss?.18:.56)),opacity=in*out;
        if(opacity<.045f)return;
        int w=g.m_280182_(),h=g.m_280206_(),d=q.realm();
        int width=Math.min(w-98,h<275?214:268),height=Math.min(62,width*312/1320);
        int cx=Math.max(w/2,94+width/2),top=Math.min(h/2-height-10,Math.max(46,h/8));
        if(boss||sideTitle){
            // Jade 的实体信息会占满上沿。开战短题签放在地图下、准星左侧。
            width=Math.min(226,w/2-18);height=width*312/1320;
            int gap=Math.min(44,w/2-width-8);
            cx=w/2-gap-(width+1)/2;top=Math.max(111,h/2-height/2);
        }
        int left=cx-width/2,y=top-(int)((boss?2:7)*(1-in));
        RenderSystem.setShaderColor(1,1,1,opacity);
        draw(g,left,y,width,height,0,d*312,1320,312);
        int letters=boss&&Realms.BOSS[d].length()==5?5:4;
        int tw=letters==5?height*19/10:height*7/4;
        draw(g,cx-tw/2,y+height/6,tw,height*2/5,1320,d*312+(boss?150:0),728,150);
        if(boss||q.site()==5){
            int size=height+(boss?3:0),cut=(int)((1-in)*8);
            draw(g,left+width*83/100-size/2+cut,y-2,size,size,d*400,1560,400,384);
        }
        String name=boss?Realms.SITES[d][q.site()]:q.title();
        int stamp=Math.max(10,height/4),size=mc.f_91062_.m_92895_(name);
        int x=cx-(size+stamp+3)/2,base=y+height*2/3;
        JourneyMarks.draw(g,d*6+q.site(),x+stamp/2,base+3,stamp);
        RenderSystem.setShaderColor(1,1,1,1);
        g.m_280056_(mc.f_91062_,name,x+stamp+3,base-1,DYE[d]&0xffffff|(int)(opacity*255)<<24,false);
    }
    // 沿用原来的 19 格图位。五条实色带拼出外圈，中心叠用现有图记。
    private static void seal(GuiGraphics g,RealmGlyph glyph,int x,int y){
        boolean tide=glyph==RealmGlyph.TIDE_OUT,counter=glyph==RealmGlyph.COUNTER;
        if(tide||counter){
            int jade=0xff65e8b9;
            g.m_280509_(x-3,y-9,x+4,y+10,jade);
            g.m_280509_(x-5,y-8,x+6,y+9,jade);
            g.m_280509_(x-7,y-7,x+8,y+8,jade);
            g.m_280509_(x-8,y-5,x+9,y+6,jade);
            g.m_280509_(x-9,y-3,x+10,y+4,jade);
            if(counter){
                // 金色兵器置于深色印心，区别于四向撤离箭头。
                int dark=0xff103936;
                g.m_280509_(x-3,y-8,x+4,y+9,dark);
                g.m_280509_(x-6,y-6,x+7,y+7,dark);
                g.m_280509_(x-8,y-3,x+9,y+4,dark);
            }
        }
        // 反潮借用红心和向外的四个白箭头，留出碧色外缘。
        JourneyMarks.draw(g,glyph.stamp,x,y,tide?17:counter?15:19);
    }
    // 在计时条起点留出一个小记号，不靠音量或红绿色差判断站位。
    private static void status(GuiGraphics g,RealmGlyph.State state,int x,int y,int ink){
        switch(state){
            case DANGER->{
                g.m_280509_(x+2,y,x+4,y+3,ink);
                g.m_280509_(x+2,y+4,x+4,y+5,ink);
            }
            case SAFE->{
                g.m_280509_(x,y+2,x+2,y+4,ink);
                g.m_280509_(x+1,y+3,x+3,y+5,ink);
                for(int i=0;i<3;i++)g.m_280509_(x+2+i,y+2-i,x+4+i,y+4-i,ink);
            }
            case OUTSIDE->g.m_280509_(x,y+2,x+6,y+3,ink);
            case OPEN->{
                g.m_280509_(x+2,y,x+4,y+5,ink);
                g.m_280509_(x,y+2,x+6,y+3,ink);
            }
        }
    }
    private static void warning(Minecraft mc,GuiGraphics g,Realms.Cue q){
        int mode=q.hazard(),w=g.m_280182_(),h=g.m_280206_(),cx=w/2;
        // 错开目标信息与战技栏，避开默认聊天框展开时的上沿。
        int top=Math.max(CompassButton.holding(mc)?118:109,h/2-27);
        int width=Math.min(w/2-15,158);
        int gap=Math.min(60,9+Math.max(0,w-320)/5);
        cx=w/2-gap-(width+1)/2;
        boolean counter=mode==Realms.COUNTER;
        var glyph=RealmGlyph.pick(mode,q.reverse(),counter);
        if(glyph==null)return;
        int left=cx-width/2, base=top+12;
        draw(g,left,top,width,27,0,1944,1024,104);
        int ticks=q.ticks(),tenths=(ticks+1)/2;
        String prompt=q.warningText(),remaining=tenths/10+"."+tenths%10;
        int length=mc.f_91062_.m_92895_(prompt);
        int x=cx-(length+44)/2;
        var state=glyph.state(q.threatened(),q.site()==5&&!q.inCourt());
        boolean danger=state==RealmGlyph.State.DANGER&&ticks<=10;
        int ink=switch(state){
            case DANGER->danger?0xffff8068:0xffffd69d;
            case SAFE->0xff94e6dc;
            case OUTSIDE->0xffc9c2b4;
            case OPEN->0xff9af6cc;
        };
        seal(g,glyph,x+9,base+1);
        g.m_280056_(mc.f_91062_,prompt,x+23,base-5,ink,false);
        g.m_280056_(mc.f_91062_,remaining,x+length+29,base-5,danger?0xffff8068:0xffefc17e,false);
        status(g,state,x+23,base+5,ink);
        int bar=x+31,right=x+length+46;
        int duration=counter?Realms.COUNTER_TICKS:q.site()==5?32:38;
        int span=Math.min(right-bar,(right-bar)*ticks/duration);
        g.m_280509_(bar,base+6,right,base+8,0xff453334);
        g.m_280509_(bar,base+6,bar+span,base+8,danger?0xffef553b:ink);
    }
    // 与指南针一起显示。只用当前据点的坐标，不将尚未探索的建筑混入罗盘。
    private static void bearing(GuiGraphics g,int x,int y,int dx,int dy,int color){
        g.m_280509_(x-1,y-1,x+2,y+2,0xff5a756f);
        for(int i=-3;i<=4;i++){
            int a=x+dx*i,b=y+dy*i;
            g.m_280509_(a,b,a+1,b+1,color);
        }
        for(int sign:new int[]{-1,1})for(int i=0;i<=2;i++){
            int a=x+dx*(4-i)+sign*dy*i,b=y+dy*(4-i)-sign*dx*i;
            g.m_280509_(a,b,a+1,b+1,color);
        }
    }
    private static final int[] ARROW_X={0,1,1,1,0,-1,-1,-1},ARROW_Y={-1,-1,0,1,1,1,0,-1};
    private static void guide(Minecraft mc,GuiGraphics g,Realms.Cue q){
        var p=mc.f_91074_;
        int d=q.realm(),s=q.site(),a=Realms.x(d,s),b=q.altarY(),c=Realms.z(d,s);
        double x=a+.5-p.m_20185_(),z=c+.5-p.m_20189_(),dy=b-p.m_20186_();
        double sq=x*x+z*z+dy*dy;
        if(sq>54*54)return;
        boolean aim=mc.f_91077_ instanceof net.minecraft.world.phys.BlockHitResult hit&&
            hit.m_6662_()==net.minecraft.world.phys.HitResult.Type.BLOCK&&hit.m_82425_().m_123341_()==a&&
            hit.m_82425_().m_123342_()==b&&hit.m_82425_().m_123343_()==c;
        if(!aim&&!CompassButton.holding(mc))return;
        int distance=(int)Math.round(Math.sqrt(sq));
        boolean near=aim||sq<=15&&Math.abs(dy)<2;
        boolean blocked=s==5&&q.won()<3;
        String detail;
        if(near){
            var block=mc.f_91073_.m_8055_(new net.minecraft.core.BlockPos(a,b,c)).m_60734_();
            if(!"minecraft:lodestone".equals(String.valueOf(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(block))))return;
            detail=blocked?"还差"+(3-q.won())+"座据点":"潜行右击磁石";
        }else if(Math.abs(dy)>3&&x*x+z*z<18)detail=(dy>0?"向上":"向下")+Math.round(Math.abs(dy))+"格";
        else detail="磁石 "+distance+"格";
        String name=Realms.SITES[d][s],won=Realms.progress(q.won());
        int l=6,y=Math.max(118,g.m_280206_()/2-33),bound=g.m_280182_()/2-14;
        int t=mc.f_91062_.m_92895_(name),count=mc.f_91062_.m_92895_(won),label=mc.f_91062_.m_92895_(detail);
        int pitch=t+count+label+(near?12:25),icon=bound>=pitch+20?18:1;
        int w=Math.min(bound,icon+pitch+2);
        int col=DYE[d];
        g.m_280024_(l,y,l+w,y+21,0xde081822,0xc6102025);
        g.m_280509_(l,y,l+1,y+21,col);
        g.m_280509_(l+1,y+20,l+w-2,y+21,0x7c876838);
        if(icon>1){JourneyMarks.draw(g,d*6+s,l+10,y+10,14);RenderSystem.disableBlend();}
        int tx=l+icon+3;
        g.m_280056_(mc.f_91062_,name,tx,y+6,col,false);
        g.m_280056_(mc.f_91062_,won,tx+t+4,y+6,q.won()>=3?0xff9ce7c7:0xfff5c381,false);
        if(!near){
            int octant=Math.floorMod((int)Math.round((Math.atan2(x,z)+Math.toRadians(p.m_146908_()))/Math.PI*4),8);
            boolean vertical=Math.abs(dy)>3&&x*x+z*z<18;
            bearing(g,tx+t+count+11,y+10,vertical?0:-ARROW_X[octant],vertical?(dy>0?-1:1):ARROW_Y[octant],0xffedd29b);
        }
        g.m_280056_(mc.f_91062_,detail,l+w-label-4,y+6,near&&blocked?0xffffb285:0xfff5ebcb,false);
    }
    @SubscribeEvent public static void paint(RenderGuiOverlayEvent.Post e){
        if(!e.getOverlay().id().equals(VanillaGuiOverlay.CHAT_PANEL.id()))return;
        var mc=Minecraft.m_91087_();
        if(mc.f_91074_==null||mc.f_91066_.f_92062_||mc.f_91080_!=null||mc.m_91092_()==null)return;
        var q=Realms.cues.get(mc.f_91074_.m_20148_());
        if(!applicable(mc,q)){last=-1;return;}
        long now=System.nanoTime();
        if(observed!=q.timestamp()){
            observed=q.timestamp();firstFrame=now;fightFrame=0;last=-1;sideTitle=false;
        }
        if(last<=0&&q.phase()>0)fightFrame=now;
        if(q.phase()==0&&mc.f_91077_ instanceof net.minecraft.world.phys.EntityHitResult)sideTitle=true;
        last=q.phase();
        boolean warn=(q.hazard()>=0||q.hazard()==Realms.COUNTER)&&q.ticks()>0;
        boolean boss=q.phase()>0;
        if(!warn&&boss&&(q.site()!=5||now-fightFrame>1_400_000_000L))return;
        if(!warn&&!boss&&now-firstFrame>=JourneyUi.TITLE_NS){
            guide(mc,e.getGuiGraphics(),q);
            return;
        }
        prepare();
        try{
            if(warn){
                var pose=e.getGuiGraphics().m_280168_();
                pose.m_85836_();
                try{
                    pose.m_252880_(0,0,420);
                    warning(mc,e.getGuiGraphics(),q);
                }finally{pose.m_85849_();}
            }else title(mc,e.getGuiGraphics(),q,now,boss);
        }finally{
            RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();
        }
    }
    private RealmInk(){}
}
