package fanshen.mine;

import java.util.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.JourneyData.*;

/** 单人客户端读取服务端快照。任务依赖、奖励结算与流派切换都由服务端裁定。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class JourneyScreen extends Screen {
    private static final int INK=0xff0c191f, PANEL=0xff1c3035, RULE=0xff3a5051, RIM=0xff966e3c,
        GOLD=0xffffcf83, TEXT=0xfff6ebce, MUTED=0xffbac2bc, GREEN=0xff94dec1, CYAN=0xff98d4ed;
    private static final String[] STYLE_ITEMS={"iron_sword","cooked_beef","blaze_rod","amethyst_shard"};
    private static KeyMapping open;
    @Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class JourneyBindings {
        @SubscribeEvent public static void registerJourneyLedger(RegisterKeyMappingsEvent e){
            e.register(open=new KeyMapping("凡躯登神 · 远征图",92,"key.categories.gameplay"));
        }
    }
    @SubscribeEvent public static void client(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END||open==null||!open.m_90859_())return;
        Minecraft mc=Minecraft.m_91087_();
        if(mc.f_91074_==null||mc.m_91092_()==null||mc.f_91080_!=null)return;
        UUID owner=mc.f_91074_.m_20148_();
        View data=JourneyData.view(owner);
        if(data!=null&&data.chapters().length>0)mc.m_91152_(new JourneyScreen(owner,data));
    }

    private static Node find(View data,int id){return JourneyUi.node(data,id);}
    private static final ResourceLocation ART=new ResourceLocation("fanshen_mine","textures/gui/journey_folio.png");
    private static final String[] TITLE={"雪里起炊烟","一身四艺","河西旧矿","暮色三境","炎海寻火","八方灾变","重整行装","群岛落龙","百炼归来","虚空星庭","万界留名","流派"};
    private static final int[] SYMBOLS={0,1,8,11,8,12,6,-1,30,32,23,31,12,2,27,8,13,30,
        18,11,19,6,21,20,4,4,2,27,17,8,28,25,4,27,31,5,10,1,13,11,17,6,7,18,5,9,21,10,
        4,5,13,23,31,10,19,28,12,32,6,9,5,11,2,31,7,10};
    private static final int[] ATLAS={29,24,23,26,27,22,11,23,19,21,2,6,20,13,18,25};
    private static final int PAPER=0xff402918, VERMILION=0xff922d20;
    private static String count(Node n){return n.have()+"/"+n.need();}
    private static String state(Node n){return n.done()?"完成":n.unlocked()?"可做":"未开";}
    private static int tone(Node n){return n.done()?GREEN:n.unlocked()?GOLD:MUTED;}
    private static String keyName(){return open==null?"\\":open.m_90863_().getString();}
    private static void tex(GuiGraphics g,int x,int y,int w,int h,int u,int v,int du,int dv){
        if(w<=0||h<=0)return;
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        g.m_280411_(ART,x,y,w,h,(float)u,(float)v,du,dv,2048,2048);
    }
    private static void glyph(GuiGraphics g,int i,int x,int y,int s){
        if(i<0)return;
        if(i>=1000){if(!QuestIcons.draw(g,i,x,y,s))JourneySeals.stamp(g,7,x,y,s);return;}
        if(i>=100){JourneyMarks.draw(g,i-100,x,y,s);return;}
        if(i==2&&QuestIcons.draw(g,QuestIcons.ORE,x,y,s))return;
        if(i<18)tex(g,x-s/2,y-s/2,s,s,112*i,464,112,112);
        else tex(g,x-s/2,y-s/2,s,s,1160+(i-18)%8*112,576+(i-18)/8*96,96,96);
    }
    private static void badge(GuiGraphics g,int i,int x,int y,int s){JourneySeals.stamp(g,i,x,y,s);}
    private static void tag(GuiGraphics g,int i,int x,int y,int w,int h){tex(g,x,y,w,h,384*i,1120,384,72);}
    private static void banner(GuiGraphics g,int i,int x,int y,int w,int h){tex(g,x,y,w,h,384*i,1024,384,96);}
    private static void mark(GuiGraphics g,int x,int y,int k){
        g.m_280509_(x-1,y,x+2,y+1,k);g.m_280509_(x,y-1,x+1,y+2,k);
    }
    // 保持像素文本正常字号；极窄窗口只省略次要文字，悬停可读完整名。
    private static void fit(GuiGraphics g,net.minecraft.client.gui.Font font,String s,int x,int y,int width,int color){
        if(s==null||s.isEmpty()||width<6)return;
        if(font.m_92895_(s)>width)s=font.m_92834_(s,Math.max(0,width-font.m_92895_("…")))+"…";
        g.m_280056_(font,s,x,y,color,false);
    }
    @SubscribeEvent public static void hud(RenderGuiOverlayEvent.Post e){
        if(!e.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id()))return;
        Minecraft mc=Minecraft.m_91087_();
        if(mc.f_91074_==null||mc.f_91073_==null||mc.m_91092_()==null)return;
        var id=mc.f_91074_.m_20148_();
        View data=JourneyData.view(id);
        GuiGraphics g=e.getGuiGraphics();
        boolean shown=data!=null&&!mc.f_91066_.f_92062_&&mc.f_91080_==null&&mc.f_91074_.m_6084_();
        var scene=shown?RealmInk.scene(mc):JourneyUi.Scene.CLEAR;
        boolean copper=shown&&CopperGallery.cue(id)!=null;
        boolean allowed=shown&&JourneyUi.noticeAllowed(scene,copper,VoidArena.here(mc.f_91074_.m_9236_()));
        // 让位期间也逐帧通知计时器。恢复后使用它返回的起点，避免首帧就过期。
        long now=mc.f_91073_.m_46467_();
        var receipt=JourneyNotice.visible(id,now,allowed);
        if(!shown||!JourneyUi.trackVisible(scene,g.m_280206_()))return;
        if(allowed&&JourneyUi.current(data,receipt)){
            drawNotice(mc,g,receipt,now);
            return;
        }
        Node n=find(data,data.tracked());
        if(n!=null)drawTracked(mc,g,n,data,copper);
    }
    private static void drawNotice(Minecraft mc,GuiGraphics g,JourneyNotice.Event e,long now){
        int w=Math.min(176,g.m_280182_()/2-10),h=Math.max(33,w*112/512);
        int t=(int)(now-e.tick()),left=e.duration()-t;
        int drift=Math.max(0,6-t)+Math.max(0,6-left);
        int x=g.m_280182_()-w-5+drift*drift/2;
        int y=JourneyUi.hudY(g.m_280206_(),h,false);
        boolean parcel=e.kind()==JourneyNotice.Kind.PARCEL;
        int icon=e.chapter()?5:parcel?3:2,cx=x+w*56/512,cy=y+h/2;
        int size=h-9+Math.max(0,6-t);
        try{
            JourneySeals.card(g,x,y,w,h,e.chapter());
            if(t<12)JourneySeals.ring(g,2,cx,cy,h/2-3+t/3);
            badge(g,icon,cx,cy,size);
            int l=x+w*116/512,span=w*348/512;
            fit(g,mc.f_91062_,e.title(),l,cy-10,span,e.chapter()?0xffffdfa0:TEXT);
            fit(g,mc.f_91062_,e.note(),l,cy+2,span,parcel?GOLD:GREEN);
        }finally{RenderSystem.disableBlend();}
    }
    private static void prepareFolio(){
        var atlas=Minecraft.m_91087_().m_91097_().m_118506_(ART);
        if(filtering!=atlas){atlas.m_117960_(true,false);filtering=atlas;}
    }
    private static int lastTracked=-1,lastSymbol=-1;
    private static ItemStack trackedItem=ItemStack.f_41583_;
    private static void drawTracked(Minecraft mc,GuiGraphics g,Node n,View data,boolean copper){
        int w=Math.min(151,g.m_280182_()/2-16),x=g.m_280182_()-w-5;
        int y=JourneyUi.hudY(g.m_280206_(),31,copper);
        prepareFolio();
        if(n.index()!=lastTracked){
            lastTracked=n.index();lastSymbol=symbol(n);
            trackedItem=lastSymbol<0?lookup(n.icon()):ItemStack.f_41583_;
        }
        int icon=lastSymbol;
        try{
            tex(g,x,y,w,31,256,960,360,64);
            if(icon<0&&!trackedItem.m_41619_())drawItem(g,n.icon(),trackedItem,x+w/10,y+15,15);
            else glyph(g,icon<0?0:icon,x+w/10,y+15,15);
            int l=x+33,end=x+w-10;
            fit(g,mc.f_91062_,n.name(),l,y+6,end-l,TEXT);
            boolean seal=Dispatch.needsSeal(n,data.nodes());
            String step=seal?"缺"+data.chapters()[ChapterRoad.chapter(n.index())]+"章印":count(n)+"  "+state(n);
            fit(g,mc.f_91062_,step,l,y+17,end-l-43,seal?GOLD:tone(n));
            fit(g,mc.f_91062_,"["+keyName()+"] 远征",end-43,y+17,46,0xffded2b1);
            int mark=l+(end-l)*Math.min(n.have(),n.need())/Math.max(1,n.need());
            g.m_280509_(l,y+28,end,y+29,0x99665943);
            if(mark>l)g.m_280509_(l,y+28,mark,y+29,tone(n));
            mark(g,mark,y+28,n.done()?GREEN:GOLD);
        }finally{RenderSystem.disableBlend();}
    }

    private final UUID owner;
    private View view;
    private final Map<String,ItemStack> icons=new HashMap<>();
    private final ChartCamera camera=new ChartCamera();
    private JourneyUi.ChartFrame frame;
    private final JourneyUi.Hover pointer=new JourneyUi.Hover();
    private ChapterChart chart;
    private ChapterChart.Point hot,pressed;
    private int labelEnd;
    private double downX,downY;
    private boolean grabbed,moved,recenter=true;
    // 夺取裂界、星海结盟属于终焉主图，打开的却是百炼两途。两个来源分别记录。
    record ReturnTo(int node,int folioChapter){
        boolean folio(){return folioChapter>=0;}
        boolean needed(int target){return node>=0&&(folio()||node!=target);}
        void reopen(java.util.function.IntConsumer show){if(folio())show.accept(folioChapter);}
    }
    private final ArrayDeque<ReturnTo> breadcrumbs=new ArrayDeque<>();
    private final int[] tallies=new int[11],routeIcons=new int[Trails.PER];
    private int chapter,selected=-1,w,h,detail,page,left,top,revision,scrollLeft,scrollRight,folioStart,folioWidth;
    private final int[] portraits=new int[Trails.PER];
    private boolean styles,browse;
    private String brief="";
    private long until,requestUntil;
    private int pendingClaim=-1,pendingTrack=-2,pendingStyle=-1;
    private static net.minecraft.client.renderer.texture.AbstractTexture filtering;
    private JourneyScreen(UUID owner,View data){
        super(Component.m_237113_("远征图"));this.owner=owner;this.view=data;
        Node n=find(data,data.tracked());
        if(n==null){
            for(int i=0;i<Trails.BASE;i+=6){
                if(find(data,i+5).done())continue;
                chapter=i/6;
                Node suggested=active();
                if(!suggested.done()&&(suggested.unlocked()||Dispatch.needsSeal(suggested,view.nodes()))){n=suggested;break;}
            }
            if(n==null)for(Node item:data.nodes())if(item.unlocked()&&!item.done()){n=item;break;}
            if(n==null)chapter=0;
        }
        if(n!=null){chapter=n.chapter();selected=n.index();page=Trails.page(selected);}
        recount();
    }
    // 路线目录每帧绘制 16 行和一条预览，同一张只读快照只计算一次。
    private final FolioRoute[] summary=new FolioRoute[Trails.ROUTES.size()];
    private FolioRoute routeRow(int r){
        if(summary[r]==null)summary[r]=FolioRoute.read(view,r);
        return summary[r];
    }
    private void recount(){
        Arrays.fill(summary,null);
        Arrays.fill(tallies,0);for(Node q:view.nodes())if(q.done())tallies[q.chapter()]++;
    }
    private void text(GuiGraphics g,String s,int l,int y,int width,int color){fit(g,f_96547_,s,l,y,width,color);}
    private int len(String s){return f_96547_.m_92895_(s);}
    private void center(GuiGraphics g,String s,int l,int y,int width,int color){text(g,s,l+Math.max(0,(width-len(s))/2),y,width,color);}
    private static final String DANGLE="。？！、，：；！？」】』）.,:;";
    private String lineEnd(String s,int w){
        String part=f_96547_.m_92834_(s,w);
        int k=part.length();
        // 不让后引号或标点孤悬在下一行。
        if(k>2&&k<s.length()){
            if(DANGLE.indexOf(s.charAt(k))>=0||"「『（【".indexOf(s.charAt(k-1))>=0)k--;
            while(k>2&&DANGLE.indexOf(s.charAt(k))>=0)k--;
        }
        return part.substring(0,k);
    }
    private String balanced(String s,int width){
        if(len(s)<=width)return s;
        String cut=lineEnd(s,width);int center=s.length()/2,best=Integer.MIN_VALUE;
        int limit=Math.min(cut.length(),s.length()-3);
        for(int k=Math.max(3,s.length()-limit-3);k<=limit;k++){
            if(DANGLE.indexOf(s.charAt(k))>=0||"「『（【".indexOf(s.charAt(k-1))>=0)continue;
            if(len(s.substring(k))>width)continue;
            int score=(DANGLE.indexOf(s.charAt(k-1))>=0?12:0)-Math.abs(k-center);
            if(score>best){best=score;cut=s.substring(0,k);}
        }
        return cut;
    }
    private void paragraph(GuiGraphics g,String raw,int x,int y,int width,int rows,int gap,int col){
        String s=raw.replace('\n',' ').trim();
        for(int i=0;i<rows&&!s.isEmpty();i++){
            String line=i==rows-1?s:rows==2?balanced(s,width):lineEnd(s,width);
            if(line.isEmpty())break;
            text(g,line,x,y+gap*i,width,col);s=s.substring(line.length()).stripLeading();
        }
    }
    private void item(GuiGraphics g,String key,int x,int y,int size){
        if(key==null||key.isBlank())return;
        drawItem(g,key,icons.computeIfAbsent(key,JourneyScreen::lookup),x,y,size);
    }
    private static ItemStack lookup(String key){
        if(key==null||key.isBlank())return ItemStack.f_41583_;
        var loc=ResourceLocation.m_135820_(key);
        var item=loc==null?null:ForgeRegistries.ITEMS.getValue(loc);
        return item==null?ItemStack.f_41583_:new ItemStack(item);
    }
    private static final ResourceLocation HELMET_TEXTURE=new ResourceLocation(HelmetIcon.TEXTURE);
    private static BakedModel checkedHelmet;
    private static boolean missingHelmet;
    // 部分资源包把角盔误指向 items/。粒子丢失时仍核对面片，保留能正常绘制的替换模型。
    private static boolean brokenHelmet(BakedModel model){
        if(model.m_7521_()||!HelmetIcon.missing(model.m_6160_().m_245424_().m_246162_().toString()))return false;
        var random=RandomSource.m_216335_(42L);
        var faces=Direction.values();
        for(int i=0;i<=faces.length;i++){
            random.m_188584_(42L);
            for(var quad:model.m_213637_(null,i==faces.length?null:faces[i],random))
                if(!HelmetIcon.missing(quad.m_173410_().m_245424_().m_246162_().toString()))return false;
        }
        return true;
    }
    private static boolean helmetTexture(ItemStack stack){
        var mc=Minecraft.m_91087_();
        var model=mc.m_91291_().m_174264_(stack,mc.f_91073_,mc.f_91074_,0);
        if(model!=checkedHelmet){
            missingHelmet=brokenHelmet(model);
            checkedHelmet=model;
        }
        if(!missingHelmet)return false;
        var textures=mc.m_91097_();
        var texture=textures.m_174786_(HELMET_TEXTURE,null);
        if(texture==null){
            if(mc.m_91098_().m_213713_(HELMET_TEXTURE).isEmpty())return false;
            texture=textures.m_118506_(HELMET_TEXTURE);
        }
        return texture!=null&&texture!=MissingTextureAtlasSprite.m_118080_();
    }
    private static void drawItem(GuiGraphics g,String key,ItemStack stack,int x,int y,int size){
        var pose=g.m_280168_();pose.m_85836_();
        try{
            pose.m_252880_(x-size/2,y-size/2,0);
            pose.m_85841_(size/16f,size/16f,1);
            if(HelmetIcon.target(key)&&!stack.m_41619_()&&helmetTexture(stack)){
                RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
                g.m_280411_(HELMET_TEXTURE,0,0,16,16,0f,0f,16,16,16,16);
            }else g.m_280203_(stack,0,0);
        }finally{
            pose.m_85849_();
            RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        }
    }

    // 单人翻页暂停。只为这次操作临时放行，服务端可能在两刻之间移除并重建快照。
    private boolean pending(){return pendingClaim>=0||pendingTrack>=-1||pendingStyle>=0;}
    private void waitForServer(){requestUntil=System.nanoTime()+1_800_000_000L;}
    private void say(String s){brief=s;until=System.nanoTime()+2_800_000_000L;}
    private void ack(){pendingClaim=-1;pendingStyle=-1;pendingTrack=-2;}
    @Override public boolean m_7043_(){return !pending()||System.nanoTime()>requestUntil;}
    @Override public void m_86600_(){
        Minecraft mc=Minecraft.m_91087_();
        if(mc.f_91074_==null||!owner.equals(mc.f_91074_.m_20148_())){super.m_7379_();return;}
        View next=JourneyData.view(owner);
        boolean changed=false;
        // 在驿路或委托停留可能超过请求期限。返回时先核对回执，再判断是否真的超时。
        if(next!=null&&next!=view){
            changed=next.tracked()!=view.tracked()||next.style()!=view.style();
            if(find(view,selected)!=find(next,selected)||find(view,root()+5)!=find(next,root()+5))changed=true;
            if(!Objects.equals(next.message(),view.message())&&next.message()!=null&&!next.message().isBlank())say(next.message());
            if(pending()){
                boolean got=JourneyUi.paid(next,pendingClaim);
                boolean tracked=pendingTrack>=-1&&!JourneyData.targets.containsKey(owner)&&next.tracked()==pendingTrack;
                boolean chosen=pendingStyle>=0&&!JourneyData.change.containsKey(owner)&&(next.style()==pendingStyle||!next.message().isBlank());
                if(got)say(w<418?"补给已收":"补给已收 · "+Trails.prize(pendingClaim));
                if(got||tracked||chosen){ack();changed=true;}
            }
            view=next;recount();
        }
        if(pending()&&System.nanoTime()>requestUntil){
            say(w<418?"未收到回应":"暂未收到回应，请稍后查看");ack();changed=true;
        }
        if(changed)m_232761_();
    }
    private void jump(int ch,int id){
        if(ch<0||ch>=view.chapters().length)return;
        if(id<0)breadcrumbs.clear();
        chapter=ch;selected=id;page=Trails.page(id);recenter=true;browse=false;styles=false;m_232761_();
    }
    private void goBack(){
        if(breadcrumbs.isEmpty())return;
        var source=breadcrumbs.pop();
        jump(Trails.chapter(source.node()),source.node());
        source.reopen(this::fork);
    }
    private void previous(Node node,int fromFolio){
        var source=new ReturnTo(selected,fromFolio);
        if(source.needed(node.index()))breadcrumbs.push(source);
        jump(node.chapter(),node.index());
    }
    private void switchPage(){browse=false;styles=!styles;m_232761_();}
    private void routes(){browse=!browse;styles=false;m_232761_();}
    @Override public void m_7379_(){super.m_7379_();}
    @Override public boolean m_7933_(int key,int scan,int mask){
        if(open!=null&&open.m_90832_(key,scan)){m_7379_();return true;}
        if(!styles&&!browse&&key==268){home();return true;}
        if(!styles&&!browse&&(key==61||key==45)){
            zoom((w+left)/2.0,(top+detail)/2.0,key==61?1:-1);return true;
        }
        if(key==259&&!styles&&!breadcrumbs.isEmpty()){goBack();return true;}
        if(!styles&&(key==263||key==262||key==266||key==267)){jump(chapter+(key==262||key==267?1:-1),-1);return true;}
        return super.m_7933_(key,scan,mask);
    }
    private void focusPoint(ChapterChart.Point p){
        if(p.portal()){
            var here=chart.task(p.id());
            if(here==null)previous(find(view,p.id()),-1);
            else {camera.focus(here);pick(here);}
        }else pick(p);
    }
    private void pick(ChapterChart.Point p){
        pointer.reset();selected=p.id();page=Trails.page(selected);
        // 只改当前目标和所属路线。领取、重绘和在同章连续选点时不重置镜头。
        m_232761_();
    }
    private void home(){
        if(chart==null||styles||browse)return;
        var target=chart.task(selected);
        if(target!=null){pointer.reset();camera.center(target);m_232761_();}
    }
    private void zoom(double x,double y,double delta){
        if(grabbed)moved=true;
        pointer.reset();camera.zoom(x,y,delta);m_232761_();
    }
    private ChapterChart.Point nearest(double x,double y){
        return onMap(x,y)?camera.nearest(chart,x,y):null;
    }
    private boolean onMap(double x,double y){return !browse&&!styles&&chart!=null&&frame.inside(x,y);}
    @Override public boolean m_6375_(double mx,double my,int key){
        pointer.reset();grabbed=false;
        if(onMap(mx,my)){
            if(key==1){home();return true;}
            if(key==0){
                grabbed=true;moved=false;downX=mx;downY=my;pressed=nearest(mx,my);return true;
            }
        }
        return super.m_6375_(mx,my,key);
    }
    @Override public boolean m_7979_(double mx,double my,int key,double dx,double dy){
        if(!grabbed||key!=0)return super.m_7979_(mx,my,key,dx,dy);
        if(!moved&&Math.hypot(mx-downX,my-downY)<3)return true;
        moved=true;
        camera.move(mx-downX,my-downY);downX=mx;downY=my;m_232761_();return true;
    }
    @Override public boolean m_6348_(double mx,double my,int key){
        if(!grabbed||key!=0)return super.m_6348_(mx,my,key);
        grabbed=false;
        var target=pressed;pressed=null;pointer.reset();
        if(!moved&&target!=null&&target==nearest(mx,my)){
            // 按下时还不能区分点击与拖图。松开时只触发命中的当前控件，沿用原版按钮音和版本校验。
            for(var child:m_6702_())if(child instanceof Tile b&&b.point==target&&b.f_93623_){
                b.m_7435_(Minecraft.m_91087_().m_91106_());
                b.m_5691_();
                break;
            }
        }
        return true;
    }
    @Override public boolean m_6050_(double mx,double my,double delta){
        if(styles||delta==0)return false;
        if(onMap(mx,my))zoom(mx,my,delta);
        else jump(chapter+(delta<0?1:-1),-1);
        return true;
    }
    private int root(){return Trails.start(chapter,page);}
    private Node unmet(Node n){
        if(n.index()>=66&&n.index()%6==5&&ChapterRoad.voyage(Trails.route(n.index()))){
            Node clue=find(view,n.index()-3);return clue.done()?null:clue;
        }
        return FolioRoute.prerequisite(n,view.nodes());
    }
    private Node active(){
        if(page==0){
            Node gate=find(view,root()+5);
            if(Dispatch.needsSeal(gate,view.nodes()))return gate;
            if(chapter==0){
                for(int i:new int[]{4,2,3,0,1}){
                    Node candidate=find(view,i);
                    if(candidate.unlocked()&&!candidate.done())return candidate;
                }
            }
        }
        for(int i=root();i<root()+6;i++){Node n=find(view,i);if(n.unlocked()&&!n.done())return n;}
        return find(view,root());
    }
    private int nextStep(int r){
        int b=Trails.first(r);
        if(find(view,b+5).done())return b+5;
        // 在新界留一条可选的和平分支。自动聚焦先选门碑或心灯，不替玩家决断。
        if(ChapterRoad.voyage(r)){
            for(int i:new int[]{0,1,2,5})if(find(view,b+i).unlocked()&&!find(view,b+i).done())return b+i;
            return b+5;
        }
        for(int i=0;i<6;i++){Node n=find(view,b+i);if(n.unlocked()&&!n.done())return b+i;}
        return find(view,b+5).done()?b+5:b;
    }
    private boolean claimable(int r){
        return FolioRoute.claimable(find(view,Trails.first(r)+5));
    }
    private String nextRealm(){
        int mask=CourtState.realmMask(view.nodes());
        // 旧档可能只保留了主线计数。两边不一致时保留行首进度，不猜是哪一境。
        Node goal=find(view,23);
        if(Math.min(goal.need(),Integer.bitCount(mask))!=goal.have())mask=0;
        return CourtState.realms(mask);
    }

    private enum Kind {INDEX,TASK,ROUTE,STYLE,ACTION,TAB,PRIZE,TRACK,CLOSE}
    private static int routeGlyph(int r){
        if(Trails.stronghold(r))return 105+(r-63)/16*6;
        if(r>=48&&r<64)return ATLAS[r-48];
        for(var s:Trails.ROUTES.get(r).steps()){
            if(s.kind()=='k'&&JourneyMarks.beast(s.key())>=0)return 100+JourneyMarks.beast(s.key());
            if(s.kind()=='x'&&JourneyMarks.map(s.key())>=0)return 100+JourneyMarks.map(s.key());
        }
        String name=Trails.ROUTES.get(r).name();
        if(name.matches(".*[投剑射斩战虎猎].*"))return 1;
        if(name.matches(".*[雪寒冰].*"))return 20;
        if(name.matches(".*[火炉炎熔焰].*"))return 4;
        if(name.matches(".*[塔城宫陵村寺堡].*"))return 21;
        if(name.matches(".*[影暗幽龙].*"))return 9;
        if(name.matches(".*[腕臂血翼爪甲胸骨].*"))return 32;
        return new int[]{0,11,16,13,6,7,30,31}[(r%16+r/16)%8];
    }
    private void routeName(GuiGraphics g,Tile el,int l,int t,int a,int b,boolean hover){
        int r=el.id;
        var row=routeRow(r);
        var state=RoutePreview.of(row);
        boolean ready=state!=RoutePreview.LOCKED,here=r==Trails.route(view.tracked());
        int progress=row.count();
        boolean cleared=state==RoutePreview.COMPLETE;
        int color=row.gift()?GOLD:cleared?GREEN:ready?TEXT:MUTED;
        if(hover||here)tag(g,hover?0:2,l-1,t-1,a+2,b+2);
        int cy=t+b/2;
        int size=a>=109?Math.min(18,b-2):0;
        if(size>0)glyph(g,routeIcons[r%Trails.PER],l+10,cy,size);
        int x=l+(size>0?21:3);
        String label=Trails.ROUTES.get(r).name();
        if(a<79&&label.length()>5)label=switch(label){
            case "驿站的第一炉"->"驿站首炉";case "出发前的铁匣"->"行前铁匣";
            case "祭坛上的一击"->"祭坛一击";case "没有龙的夜晚"->"无龙之夜";
            case "冰与火的账本"->"冰火账本";case "两条回家的路"->"两条归途";default->label;
        };
        boolean numerals=a-(x-l)>=len(label)+20;
        text(g,label,x,cy-4,l+a-x-(numerals?20:row.gift()||here||!ready?13:3),color);
        if(row.gift())badge(g,3,l+a-12,cy,13);
        else if(!ready)badge(g,0,l+a-12,cy,11);
        else if(here)badge(g,1,l+a-11,cy,12);
        else if(numerals)center(g,state.text(progress),l+a-19,cy-4,19,cleared?GREEN:0xffc6b393);
        else for(int j=0;j<6;j++){
            int pos=l+6+j*(a-12)/6;
            g.m_280509_(pos,cy+6,pos+Math.max(2,(a-24)/6),cy+7,j<progress?GREEN:0xff63706b);
        }
    }
    private static int symbol(Node n){
        int match=QuestIcons.symbol(n,Integer.MIN_VALUE);
        return match!=Integer.MIN_VALUE?match:legacySymbol(n);
    }
    private static int legacySymbol(Node n){
        if(n.index()<66)return SYMBOLS[n.index()];
        var s=Trails.step(n.index());
        if(s.kind()=='k'||s.kind()=='a'){
            int figurine=JourneyMarks.beast(s.key());
            if(figurine>=0)return figurine+100;
            return switch(s.key()){
                case "twilightforest:alpha_yeti"->29;
                case "twilightforest:snow_queen"->24;
                case "twilightforest:hydra"->26;
                case "twilightforest:minoshroom"->23;
                case "twilightforest:ur_ghast"->22;
                case "twilightforest:knight_phantom"->27;
                case "twilightforest:lich"->33;
                case "twilightforest:naga"->19;
                default->s.kind()=='a'?-1:5;
            };
        }
        if(s.kind()=='x'){int value=JourneyMarks.map(s.key());if(value>=0)return 100+value;}
        return switch(s.kind()){case 'n'->11;case 'g','p'->32;case 'x'->routeGlyph(Trails.route(n.index()));case 'f'->7;default->-1;};
    }
    private String mapName(Node q,int space){
        String label=q.name();
        if(len(label)<=space)return label;
        int count=label.indexOf(" ×");
        if(count>0)label=label.substring(0,count);
        if(len(label)>space)for(String verb:new String[]{"带上","制作","击败","试用","使用","开采","观察","攻下","抵达","探索","进入","化作","收录"}){
            if(label.startsWith(verb)){label=label.substring(verb.length());break;}
        }
        if(len(label)>space)label=label.replace("不可合成的","").replace("雪怪首领","雪怪王").replace("雪原封锁","雪原")
                .replace("取蜕·","").replace("薄暮之锋，","").replace("近战斩","斩").replace("取得","").replace("带回","")
                .replace("哥布林骑士（下身）","下层骑士").replace("哥布林骑士（上身）","上层骑士")
                .replace("荧光物品展示框","荧光展示框").replace("深层青金石矿石","深层青金石")
                .replace("牛头人沙拉酱肉","牛头人酱肉").replace("寒霜潜伏者之角","寒霜潜伏者角")
                .replace("甜心鸡尾酒之刃","鸡尾酒之刃").replace("维度撕裂者碎片","撕裂者碎片")
                .replace("末影噬菌体火箭","噬菌体火箭").replace("再胜赤炉掌火人","再胜掌火人").replace("再胜吞星守夜人","再胜守夜人")
                .replace("任意可饮用药水","饮用药水").replace("借力或松腕追击","借力或松腕").replace("隐去身形再出剑","隐身出剑")
                .replace("打通黑松骑士要塞","黑松骑士要塞").replace("下层哥布林骑士","下层骑士").replace("上层哥布林骑士","上层骑士")
                .replace("下界合金升级模板","合金升级模板").replace("唱片 otherside","异界唱片").replace("碎裂的维度撕裂者","碎裂撕裂者");
        if(len(label)<=space)return label;
        return switch(label){
            case "铁链下挂一盏灯"->"铁链挂灯";case "带两种强化闯矿监"->"双强化战矿监";case "把金锭递给猪灵"->"金锭换物";
            case "戴矿井护符出战"->"戴护符出战";case "骑上末影缓步兽"->"骑末影缓步兽";case "持龙息离开末地"->"携龙息离开";
            case "给双手都换件部位"->"双手移植";case "在下界留补给箱"->"下界补给箱";case "吞天时近战出手"->"吞天近战";
            case "斩龙后重返末地"->"斩龙返末地";case "握住维度撕裂者"->"持维度撕裂者";case "两种终途都获胜"->"双途取胜";default->label;
        };
    }
    private final class Tile extends Button {
        final Kind kind; final int id;
        ChapterChart.Point point;
        Tile(String name,int l,int t,int width,int height,Kind kind,int id,Runnable action){
            super(l,t,width,height,Component.m_237113_(name),b->action.run(),f_252438_);
            this.kind=kind;this.id=id;
        }
        @Override protected void m_87963_(GuiGraphics g,int mx,int my,float dt){
            int l=m_252754_(),t=m_252907_(),a=m_5711_(),b=m_93694_(),cx=l+a/2,cy=t+b/2;
            boolean hover=m_198029_()&&f_93623_;
            String label=m_6035_().getString();
            if(kind==Kind.ROUTE){routeName(g,this,l,t,a,b,hover);return;}
            if(kind==Kind.INDEX){
                boolean on=id==chapter&&!styles;
                if(on)banner(g,0,l,t,a,b);else if(hover)tag(g,2,l,t,a,b);
                center(g,label,l+2,cy-4,a-4,on||hover?TEXT:0xffe2d5b6);
                return;
            }
            if(kind==Kind.TASK){
                Node q=find(view,id);
                boolean focus=!point.portal()&&id==selected,done=q.done(),ready=q.unlocked(),tracked=view.tracked()==id;
                hover=point==hot;
                int radius=camera.radius(point),size=radius+(focus?1:0);
                if(point.portal()){
                    // 实心为已达成，空心为未达成。共用入口的小接点仍然收在细线上。
                    int ink=done?GREEN:0xffdfaf92;
                    if(!hover&&Math.abs(point.y())==31&&radius<5){
                        if(done)g.m_280509_(cx-1,cy-1,cx+1,cy+1,ink);
                        else {diamond(g,cx,cy,1,ink);diamond(g,cx,cy,0,INK);}
                        return;
                    }
                    if(hover)diamond(g,cx,cy,size+1,0xffdaf0f4);
                    diamond(g,cx,cy,size,ink);
                    if(!done)diamond(g,cx,cy,size-1,INK);
                    if(size>=7)center(g,ChapterChart.NUM[Trails.chapter(id)],cx-9,cy-4,18,done?INK:ink);
                    return;
                }
                int style=(focus?3:0)+(done?2:ready?1:0);
                tex(g,cx-size,cy-size,2*size,2*size,192*style,576,192,192);
                boolean prize=id>=Trails.BASE&&id%6==5&&FolioRoute.claimable(q);
                boolean seal=Dispatch.needsSeal(q,view.nodes());
                if(!focus&&done&&(radius>=7||prize))JourneySeals.ring(g,prize?3:0,cx,cy,size);
                int sym=symbol(q),scale=Math.max(6,(int)Math.round(size*(radius<=5?1.7:1.45)));
                if(sym>=0)glyph(g,sym,cx,cy,scale);
                else item(g,q.icon(),cx,cy,scale);
                if(focus)JourneySeals.ring(g,1,cx,cy,JourneyUi.ChartFrame.selectedRadius(radius));
                else if(hover)hoverRing(g,cx,cy,JourneyUi.ChartFrame.hoverRadius(radius));
                int over=Math.max(4,Math.min(11,radius)),offset=Math.max(3,size*3/4);
                if(JourneyUi.showAction(radius,camera.percent(),focus||hover)){
                    int extra=QuestSymbols.chapterBadge(id);
                    if(extra==0)QuestIcons.action(g,q,cx-offset,cy+offset,over);
                    else QuestIcons.draw(g,extra,cx-offset,cy+offset,over);
                }
                if(prize||done&&(radius>=6||focus||hover)||tracked||seal||!ready&&(focus||hover))
                    badge(g,JourneyUi.statusBadge(prize,tracked,done,seal),cx+offset,cy-offset,over);
                // 章印只挡主线节点，左下没有支线动作。追踪星让出右上角，不扩大节点。
                if(seal&&tracked)badge(g,1,cx-offset,cy+offset,Math.max(3,over*2/3));
                if(focus){
                    g.m_280509_(cx-2,cy+size+1,cx+3,cy+size+2,GOLD);
                }
                return;
            }
            if(kind==Kind.STYLE){
                boolean on=id==view.style();
                if(on||hover){g.m_280509_(l+7,t+4,l+a-9,t+b-4,on?0x8c16453f:0x863f2120);tag(g,on?2:0,l+1,t+3,Math.min(90,a/3),b-8);}
                else g.m_280509_(l+20,t+b-1,l+a-12,t+b,0x66437572);
                int sz=Math.min(38,b-4);
                tex(g,l+6,cy-sz/2,sz,sz,(on?4:1)*192,576,192,192);
                item(g,"minecraft:"+STYLE_ITEMS[id],l+6+sz/2,cy,sz/2);
                text(g,view.styles()[id],l+sz+10,cy-5,34,on?GREEN:GOLD);
                int room=a-sz-97;
                int rows=1+(len(view.perks()[id])-1)/room;
                paragraph(g,view.perks()[id],l+sz+48,cy-Math.min(3,rows)*5,room,3,10,TEXT);
                center(g,on?"已选":"选择",l+a-45,cy-5,38,on?GREEN:MUTED);
                return;
            }
            if(kind==Kind.CLOSE){glyph(g,14,cx,cy,hover?21:18);return;}
            boolean off=!f_93623_;
            if(kind==Kind.PRIZE||kind==Kind.TRACK||kind==Kind.TAB){
                banner(g,off?3:hover?4:kind==Kind.TAB?1:kind==Kind.PRIZE?2:0,l,t,a,b);
                center(g,label,l+6,cy-4,a-12,off?MUTED:TEXT);return;
            }
            if(hover)tag(g,2,l,t,a,b);
            if(id>=0&&a>=42&&len(label)<=a-22){glyph(g,id,l+10,cy,15);center(g,label,l+18,cy-4,a-21,hover?GOLD:TEXT);}
            else center(g,label,l+2,cy-4,a-4,hover?GOLD:TEXT);
        }
    }
    private Tile button(String label,int x,int y,int width,int height,Kind kind,int id,Runnable action){
        int stamp=revision;
        Tile b=new Tile(label,x,y,width,height,kind,id,()->{
            if(stamp==revision&&Minecraft.m_91087_().f_91080_==this)action.run();
        });
        m_142416_(b);return b;
    }
    private void selectStyle(int i){
        if(pending()||i==view.style())return;
        pendingStyle=i;waitForServer();JourneyData.choose(owner,i);
    }
    private void claim(int r){
        if(pending()||!claimable(r))return;
        var p=Minecraft.m_91087_().f_91074_;
        if(p==null||!Trails.fits(p,r)){say(JourneyUi.fullBag(w));return;}
        pendingClaim=r;waitForServer();Trails.claim(owner,r);m_232761_();
    }
    private void track(int target){
        if(pending())return;
        pendingTrack=target;waitForServer();JourneyData.track(owner,target);
    }
    private int imageFor(int r){
        int d=-1;
        for(var step:Trails.ROUTES.get(r).steps()){
            String k=step.key();
            if(step.kind()!='x'||k.length()<3||k.charAt(0)!='d')continue;
            int next=k.charAt(1)-'0';if(next<0||next>=5)continue;
            if(d>=0&&d!=next)return -1;
            d=next;
        }
        return d;
    }
    private void fork(int c){
        Minecraft.m_91087_().m_91152_(new ChapterFolio(this,view,c,r->{
            Minecraft.m_91087_().m_91152_(this);
            int target=FolioEntry.read(view,r).target(nextStep(r));
            previous(find(view,target),c);
        }));
    }
    private void openIndex(){
        int height=h-top-13,avail=w-left-18;
        folioWidth=Math.min(216,avail*41/100);
        folioStart=left+9;scrollLeft=folioStart+folioWidth+3;scrollRight=w-10;
        int dx=(scrollRight-scrollLeft-6)/2;
        int dy=(height-20)/8;
        for(int i=0;i<Trails.PER;i++){
            int r=chapter*Trails.PER+i;
            int hint=routeGlyph(r);
            routeIcons[i]=hint==2?QuestIcons.ORE:hint;portraits[i]=imageFor(r);
            button(Trails.ROUTES.get(r).name(),scrollLeft+3+i/8*dx,top+9+i%8*dy,dx-1,dy,Kind.ROUTE,r,()->jump(chapter,nextStep(r)));
        }
    }
    @Override protected void m_7856_(){
        if(recenter||styles||browse||w!=f_96543_||h!=f_96544_)pointer.reset();
        ++revision;hot=null;w=f_96543_;h=f_96544_;
        boolean wide=w>=418;
        left=Math.max(52,Math.min(62,len("第十一章")+12));
        int row=Math.min(29,(h-12)/11),start=(h-row*11)/2;
        for(int i=0;i<11;i++){
            int k=i;button(ChapterChart.label(i),1,start+i*row,left-2,row,Kind.INDEX,i,()->jump(k,-1));
        }
        frame=JourneyUi.ChartFrame.fit(w,h,left);
        top=frame.top();
        int styleW=wide?80:64,navW=wide?46:29,nav=w-28-styleW-2*navW;
        button(styles?"返回":"流派 · "+view.styles()[view.style()],w-28-styleW,5,styleW,20,Kind.ACTION,styles?15:1,this::switchPage);
        button("×",w-24,4,21,21,Kind.CLOSE,-1,this::m_7379_);
        if(styles){
            int sh=Math.min(74,(h-top-10)/4);
            for(int i=0;i<4;i++){
                int id=i;
                button(view.styles()[i],left+8,top+i*sh,w-left-16,sh-2,Kind.STYLE,i,()->selectStyle(id));
            }
            return;
        }
        button("委托",nav,5,navW,20,Kind.ACTION,11,()->Minecraft.m_91087_().m_91152_(new OrderScreen(this,owner,chapter)));
        button("驿路",nav+navW,5,navW,20,Kind.ACTION,12,()->Minecraft.m_91087_().m_91152_(new RelayScreen(this,owner)));
        int line=top-22;
        button(browse?"主图":"路线",left+4,line,wide?51:39,19,Kind.TAB,-1,this::routes);
        if(browse){openIndex();return;}
        boolean back=!breadcrumbs.isEmpty();
        int right=w-6;
        // 主轴始终可回；支路的补给跟随实际选中的任务，不跟随视口。
        if(page>0&&claimable(chapter*16+page-1)){
            int r=chapter*16+page-1;
            button(pendingClaim==r?"领取中":"领 "+Trails.prize(r),right-98,line,98,20,Kind.PRIZE,r,()->claim(r)).f_93623_=!pending();
            right-=100;
        }else if(page>0||back){
            button("主线",right-40,line,40,20,Kind.TAB,-1,()->jump(chapter,-1));
            right-=42;
        }
        if(back)button(breadcrumbs.peek().folio()?"回两途":"回看",right-42,line,42,20,Kind.TAB,-1,this::goBack);
        else button("两途",right-42,line,42,20,Kind.TAB,-1,()->fork(chapter));
        labelEnd=right-44;
        detail=frame.detail();
        Node sel=find(view,selected);
        if(sel==null||sel.chapter()!=chapter||Trails.page(sel.index())!=page)sel=active();
        selected=sel.index();
        chart=ChapterChart.of(chapter);
        frame.layout(camera,chart);
        if(recenter){camera.center(chart.task(selected));recenter=false;}
        for(var p:chart.points){
            if(!camera.visible(p))continue;
            Node q=find(view,p.id());int r=camera.hit(p);
            int cx=camera.x(p.x()),cy=camera.y(p.y());
            String caption=p.portal()?"前往"+ChapterChart.label(q.chapter())+" · "+q.name():q.name();
            Tile tile=button(caption,cx-r,cy-r,2*r,2*r,Kind.TASK,p.id(),()->focusPoint(p));
            tile.point=p;
        }
        int forkChapter=ChapterRoad.chapter(sel.index());
        Node first=unmet(sel);
        boolean forkBlocked=forkChapter>=0&&!sel.done()&&first==null&&!view.roads().open(forkChapter);
        boolean following=view.tracked()==selected;
        boolean choice=page>0&&ChapterRoad.voyage(Trails.route(root()))&&selected==root()+5&&!sel.unlocked()&&first==null;
        String label=following?"取消追踪":choice?"两路任选":forkBlocked?"查看两途":sel.done()?"已完成":sel.unlocked()?"追踪目标":"查看前置";
        boolean enabled=choice||forkBlocked||following||!sel.done()&&(sel.unlocked()||first!=null);
        button(label,w-85,detail+3,77,20,Kind.TRACK,0,()->{
            if(following){track(-1);return;}
            if(choice){say(w<360?"狩猎或和平":"任选狩猎或和平互动。");return;}
            if(forkBlocked){fork(forkChapter);return;}
            if(first!=null&&!find(view,selected).unlocked())previous(first,-1);
            else if(enabled)track(selected);
        }).f_93623_=enabled;
    }
    private int guideX(){return left+(w>=418?60:47);}
    private void header(GuiGraphics g){
        boolean wide=w>=418,normal=h>=282;
        int x=left+9,idx=styles?11:chapter,s=normal?26:21;
        tex(g,x,5,s,s,idx*128,336,128,128);
        int titleW=Math.min(TITLE[idx].length()*(normal?23:19),w-left-(wide?263:194));
        tex(g,x+s+4,4,titleW,s+1,idx%4*512,idx/4*112,TITLE[idx].length()*101+5,112);
        int edge=x+s+titleW+11,limit=w-(wide?204:151);
        boolean besideTitle=false;
        boolean message=!brief.isBlank()&&System.nanoTime()<until;
        if(!styles){
            String summary=tallies[chapter]+" / "+(6+Trails.CHAPTER);
            if(limit-edge>=len(summary)){
                besideTitle=true;
                text(g,summary,edge,normal?15:12,limit-edge,0xffedcd91);
                int len=Math.min(len(summary),limit-edge);
                int y=normal?27:23;
                g.m_280509_(edge,y,edge+len,y+1,0xff5d5446);
                g.m_280509_(edge,y,edge+len*tallies[chapter]/(6+Trails.CHAPTER),y+1,GOLD);
            }
        }
        int line=top-17;
        if(styles){
            text(g,message?brief:"脱战八秒后可换流派，已完成的修行会保留。",x,line,w-x-8,TEXT);
        }else if(message){
            int l=guideX(),tx=Math.min(browse?w-8-l:labelEnd-l,len(brief)+20);
            tag(g,2,l,top-21,tx,17);center(g,brief,l+4,line,tx-8,TEXT);
        }else if(browse){
            text(g,"十六条路线",guideX(),line,70,GOLD);
            int claims=0;
            for(int i=0;i<16;i++)if(claimable(chapter*16+i))claims++;
            if(claims>0){badge(g,3,w-87,line+4,13);text(g,"待领补给  "+claims,w-77,line,72,GOLD);}
        }else{
            String sub=page==0?"主线":Trails.ROUTES.get(Trails.route(root())).name();
            int l=guideX(),a=labelEnd-l;
            text(g,sub,l,line,a,GOLD);
            String hint=camera.percent()!=100?camera.percent()+"% · 右键复位":"滚轮缩放 · 拖动移图";
            if(a>=len(sub)+len(hint)+14)text(g,hint,l+len(sub)+12,line,a-len(sub)-12,MUTED);
        }
    }
    private int wrapped(String s,int width,int max){
        int count=0;while(!s.isBlank()&&count<max){
            String part=lineEnd(s,width);
            if(part.isEmpty())break;
            s=s.substring(part.length()).stripLeading();count++;
        }
        return count;
    }
    private void preview(GuiGraphics g,int r){
        int py=top+1,ph=h-py-12;
        tex(g,folioStart,py,folioWidth,ph,0,1512,840,536);
        tex(g,scrollLeft-4,py+2,scrollRight-scrollLeft+5,ph-5,840,1512,1208,536);
        var plan=Trails.ROUTES.get(r);var next=find(view,nextStep(r));
        var row=routeRow(r);
        String line=RoutePreview.of(row)==RoutePreview.LOCKED?"":row.end()&&!row.gift()?RouteStory.after(r):RouteStory.line(r);
        String state=RoutePreview.of(row).text(row.count());
        int x=folioStart+Math.max(9,folioWidth/12),y=py+Math.max(13,ph/13),a=folioWidth-2*(x-folioStart);
        int gap=ph>=214?13:11;
        text(g,plan.name(),x,y,a-24,PAPER);
        text(g,state,x+a-21,y,24,VERMILION);
        g.m_280509_(x,y+13,x+a,y+14,0x77965431);
        y+=19;
        if(!line.isBlank()){
            int rows=wrapped(line,a,4);
            paragraph(g,line,x,y,a,rows,gap,0xff7f3020);y+=rows*gap+3;
        }
        int band=ChapterRoad.band(r);
        Node end=find(view,Trails.first(r)+5);
        String story=JourneyUi.lit(end)?JourneyUi.lampGuide(end,view.nodes()):plan.story();
        String guide=(band<2?"掠夺":"成圣")+" · "+ChapterRoad.BOOK[r/16].title(band)+"  "+story;
        int reserve=py+ph*4/5-y-18;
        int rows=Math.max(2,Math.min(5,Math.max(reserve/gap,Math.min(4,wrapped(guide,a,4)))));
        paragraph(g,guide,x,y,a,rows,gap,PAPER);
        y+=rows*gap+3;
        Node gate=next.unlocked()?null:unmet(next);
        String act=gate==null?"":"前置 · "+gate.name();
        if(!act.isBlank()&&y+12<py+ph*4/5){text(g,act,x,y,a,VERMILION);y+=gap+1;}
        int stampY=Math.min(py+ph-31,y+2);
        String prize=Trails.prize(r);
        int span=Math.min(a,len(prize)+16);
        boolean narrow=portraits[r%Trails.PER]>=0&&folioWidth<141;
        if(portraits[r%Trails.PER]>=0){
            int sx=folioStart+folioWidth,sy=py+ph;
            int size=Math.min(folioWidth/2-5,sy-stampY-6);
            if(!narrow&&sx-x-span-10<size)size=Math.min(sx-x-span-11,size);
            RealmInk.imprint(g,portraits[r%Trails.PER],sx-size-8,sy-size-8,size);
        }
        if(narrow){
            var gift=Trails.supply(r);
            tag(g,1,x-3,stampY,45,17);
            item(g,gift.id(),x+8,stampY+8,13);
            text(g,"×"+gift.count(),x+16,stampY+4,25,TEXT);
        }else{
            tag(g,1,x-3,stampY,span,16);
            center(g,prize,x+1,stampY+4,span-8,TEXT);
        }
    }
    private static void hoverRing(GuiGraphics g,int x,int y,int r){
        // 只给悬停点画一像素浅圈，不覆盖任务图或借用选中金框。
        g.m_286007_(() -> {
            int ink=0xcce0f4fa;
            for(int d=-r;d<=r;d++){
                int edge=(int)Math.round(Math.sqrt(r*r-d*d));
                int inner=Math.abs(d)==r?-1:(int)Math.round(Math.sqrt((r-1)*(r-1)-d*d));
                if(inner<0)g.m_280509_(x-edge,y+d,x+edge+1,y+d+1,ink);
                else {
                    g.m_280509_(x-edge,y+d,x-inner,y+d+1,ink);
                    g.m_280509_(x+inner+1,y+d,x+edge+1,y+d+1,ink);
                }
            }
        });
    }
    private static void diamond(GuiGraphics g,int x,int y,int r,int ink){
        for(int dy=-r;dy<=r;dy++){
            int half=r-Math.abs(dy);g.m_280509_(x-half,y+dy,x+half+1,y+dy+1,ink);
        }
    }
    private final org.joml.Quaternionf rotation=new org.joml.Quaternionf();
    private void stroke(GuiGraphics g,int x,int y,int u,int v,int ink,float width){
        int dx=u-x,dy=v-y;
        if(dx==0&&dy==0)return;
        int length=(int)Math.ceil(Math.hypot(dx,dy));
        var pose=g.m_280168_();pose.m_85836_();
        pose.m_252880_(x,y,0);pose.m_252781_(rotation.rotationZ((float)Math.atan2(dy,dx)));
        pose.m_85841_(1,width,1);
        g.m_280509_(0,0,length,1,ink);
        pose.m_85849_();
    }
    private void wire(GuiGraphics g,ChapterChart.Link e,ChapterChart.Point target,boolean lit,float pixel){
        boolean active=JourneyUi.highlights(e,target);
        if(lit!=active)return;
        boolean met=find(view,e.from().id()).done();
        boolean main=e.from().id()!=e.to().id()&&e.to().id()<Trails.BASE;
        int ink=active?0xfff6cf82:met?0xc57db8a8:0xbe849397;
        float width=pixel*(active?2.1f:main?1.6f:1.24f);
        var xy=e.xy();
        for(int i=2;i<xy.length;i+=2){
            int x=camera.x(xy[i-2]),y=camera.y(xy[i-1]);
            int u=camera.x(xy[i]),v=camera.y(xy[i+1]);
            if(Math.max(y,v)<top||Math.min(y,v)>detail||Math.max(x,u)<left||Math.min(x,u)>w)continue;
            stroke(g,x,y,u,v,ink,width);
        }
    }
    private void network(GuiGraphics g){
        var target=chart.task(selected);
        float pixel=1f/(float)Math.max(1,Minecraft.m_91087_().m_91268_().m_85449_());
        g.m_280509_(left,top,w,frame.bottom(),0xbd0b1922);
        g.m_280588_(left+1,top,w,frame.bottom());
        try{
            g.m_286007_(() -> {
                for(int pass=0;pass<2;pass++){
                    for(var e:chart.stems)wire(g,e,target,pass==1,pixel);
                    for(var e:chart.links)wire(g,e,target,pass==1,pixel);
                }
            });
            if(frame.scrollable(camera)){
                g.m_280509_(w-3,frame.innerTop(),w-1,frame.innerBottom(),0x85142224);
                g.m_280509_(w-3,camera.thumbStart(),w-1,camera.thumbEnd(),0xffcbaf73);
            }
        }finally{g.m_280618_();}
    }
    private void chartTip(GuiGraphics g){
        if(hot==null||!pointer.show(System.nanoTime()))return;
        Node q=find(view,hot.id());
        String rule=JourneyUi.lit(q)&&!q.done()?JourneyUi.voyageNeed(q,view.nodes()):JourneyUi.rule(q);
        String prefix=hot.portal()?ChapterChart.label(q.chapter())+" · ":q.index()<Trails.BASE?"主线 · ":Trails.ROUTES.get(Trails.route(q.index())).name()+" · ";
        String title=prefix+q.name();
        var progress=JourneyUi.progressState(q,Dispatch.needsSeal(q,view.nodes()));
        String note=hot.portal()?(q.done()?"已达成":"未达成")+"  ·  查看来源":
            progress.line(q)+(rule.isEmpty()?"":"  ·  "+rule);
        if(!hot.portal()&&q.index()>=Trails.BASE){
            String group=JourneyUi.group(routeRow(Trails.route(q.index())));
            if(!group.isEmpty())note+="  ·  "+group;
        }
        int a=Math.min(w-left-7,Math.max(len(note),len(title))+16),cx=camera.x(hot.x()),cy=camera.y(hot.y());
        int x=Math.max(left+3,Math.min(w-a-4,cx-a/2)),dy=camera.radius(hot)+5;
        int y=cy-34-dy<top?cy+dy:cy-34-dy;
        var pose=g.m_280168_();pose.m_85836_();pose.m_252880_(0,0,390);
        g.m_280509_(x-1,y-1,x+a+1,y+33,0xff967243);g.m_280509_(x,y,x+a,y+32,0xfa0b1920);
        text(g,title,x+7,y+5,a-12,GOLD);text(g,note,x+7,y+18,a-12,TEXT);
        pose.m_85849_();
    }
    private String requirement(Node q,int width){
        if(q.done())return JourneyUi.finished(q,page==0?null:routeRow(Trails.route(q.index())));
        int need=ChapterRoad.chapter(q.index());
        if(need>=0&&unmet(q)==null&&!view.roads().open(need))
            return "还差"+view.chapters()[need]+"章印 · 两途任选其一";
        if(page>0&&q.index()==root()+5&&!q.unlocked()){
            int r=Trails.route(root());
            if(ChapterRoad.voyage(r))return JourneyUi.voyageNeed(q,view.nodes());
            if(ChapterRoad.stars(r))return "四角任选三处";
        }
        if(page>0&&q.index()==root()+5&&Trails.stronghold(Trails.route(root()))){
            int n=0;for(int i=root();i<root()+5;i++)if(find(view,i).done())n++;
            return CourtState.status(Trails.route(root()),n,q.done(),FolioRoute.claimable(q));
        }
        if(q.unlocked()){
            if(q.index()>=Trails.BASE&&Trails.step(q.index()).kind()=='a')return "试接、移植、化形出招或借技，任选一项";
            if(q.any())return "已走通其中一条路";
            return q.before().length==0?"本线起点":"前置已达成";
        }
        return JourneyUi.parents(q,view.nodes(),width,this::len);
    }
    private void detail(GuiGraphics g,Node q){
        tex(g,left,detail-3,w-left,h-detail+3,0,1192,2048,320);
        int l=left+10,t=detail+8,a=w-l-10;
        boolean seal=Dispatch.needsSeal(q,view.nodes());
        var status=JourneyUi.progressState(q,seal);
        boolean early=status==JourneyUi.Progress.EARLY;
        String caption=status.line(q),reward=JourneyUi.detailReward(q);
        int nameW=JourneyUi.detailNameWidth(a,len(q.name()),len(caption));
        text(g,q.name(),l,t,nameW,GOLD);
        int cx=l+nameW+7;
        text(g,caption,cx,t,w-87-cx,seal?GOLD:early?CYAN:tone(q));
        int rx=cx+Math.max(65,len(caption)+4);boolean fit=w-91-rx>=len(reward);
        if(fit)text(g,reward,rx,t,w-91-rx,GREEN);
        String guide=q.index()==23?nextRealm():q.text();
        // 已领结语用正文两行，底行单独说明路线还差几项计组。旧奖不能揭示新目标的结语。
        String ending=JourneyUi.ending(q);
        if(!ending.isBlank())guide=ending;
        else if(JourneyUi.lit(q))guide=JourneyUi.lampGuide(q,view.nodes());
        else if(page>0&&Trails.stronghold(Trails.route(root()))&&q.index()==root()+5&&RouteStory.step(Trails.route(root()),5).isBlank())
            guide="攻下任意三处据点，潜行右击王庭磁石。";
        String info=requirement(q,a);
        if(!fit&&len(info)+len(reward)+8>a){
            int cut=reward.indexOf(" · ");
            if(cut>0&&len(reward.substring(0,cut))<=w-89-rx){
                text(g,reward.substring(0,cut),rx,t,w-89-rx,GREEN);reward=reward.substring(cut+3);
            }
        }
        int bottom=h-13,rw=fit?0:Math.min(len(reward)+7,a/2+8);
        if(rw>0&&len(info)>a-rw)info=requirement(q,a-rw);
        // 先保留实际前置。还差数量、章印或涉及旧功时，不承诺自动结算。
        if(JourneyUi.waitsForParents(q,status,view.roads())){
            String hint=info+" · 完成前置后结算";
            if(len(hint)<=a-rw)info=hint;
        }
        paragraph(g,guide,l,detail+21,a,2,10,TEXT);
        boolean test=q.index()>=Trails.BASE&&Trails.step(q.index()).kind()=='a';
        if(test&&!q.done()&&q.unlocked()&&len(info)>a-rw)info="试接、移植、化形出招或借技任选";
        if(!q.done()&&!q.unlocked()&&q.any()&&q.before().length==2&&q.before()[0]!=q.before()[1]){
            String choices=mapName(find(view,q.before()[0]),76)+"、"+mapName(find(view,q.before()[1]),76)+"任选一项";
            if(len(choices)<=a-rw&&!seal&&!early)info=choices;
        }
        int tint=q.unlocked()?(!q.done()&&test?CYAN:MUTED):GOLD;
        text(g,info,l,bottom,a-rw,tint);
        if(!fit)text(g,reward,l+a-rw+4,bottom,rw-4,GREEN);
    }
    private void background(GuiGraphics g){
        JourneySeals.landscape(g,styles?11:chapter,w,h,styles||browse);
        g.m_280024_(left,0,w,top+19,0xef07151c,0x00061519);
        g.m_280509_(0,0,left,h,0xe609171e);
        g.m_280509_(left-2,0,left-1,h,0xff5d553b);g.m_280509_(left-1,0,left,h,0x88456867);
        g.m_280509_(left+4,top-1,w-4,top,0x805b5542);
        mark(g,left+6,top-1,0xffc59e6d);mark(g,w-6,top-1,0xffc59e6d);
        // 仅平滑自己的绘制图集，原版物品仍使用原有像素采样。
        prepareFolio();
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        background(g);
        if(browse){
            int r=chapter*Trails.PER;
            if(page>0)r+=page-1;
            else if(view.tracked()>=Trails.BASE&&Trails.chapter(view.tracked())==chapter)r=Trails.route(view.tracked());
            for(var child:m_6702_())if(child instanceof Tile b&&b.kind==Kind.ROUTE&&b.m_93696_()){r=b.id;break;}
            for(var child:m_6702_())if(child instanceof Tile b&&b.kind==Kind.ROUTE&&b.m_252754_()<=mx&&mx<b.m_252754_()+b.m_5711_()&&b.m_252907_()<=my&&my<b.m_252907_()+b.m_93694_()){r=b.id;break;}
            preview(g,r);
        }else if(!styles){
            hot=grabbed?null:pointer.update(mx,my,nearest(mx,my),System.nanoTime());
            network(g);detail(g,find(view,selected));
        }
        header(g);
        super.m_88315_(g,mx,my,dt);
        if(!styles&&!browse)chartTip(g);
        RenderSystem.disableBlend();
    }
}

/** 仅识别雪怪角盔。望远镜等特殊物品也可能使用缺失粒子。 */
final class HelmetIcon {
    static final String TEXTURE="twilightforest:textures/item/yeti_helmet.png";
    static boolean target(String key){return "twilightforest:yeti_helmet".equals(key);}
    static boolean missing(String sprite){return "minecraft:missingno".equals(sprite);}
    private HelmetIcon(){}
}

/** 路线列表和预览共用整条路线的状态。遗迹的默认焦点会跳过两条任选分支。 */
enum RoutePreview {
    CLAIM("可领"),COMPLETE("已通"),PROGRESS(""),LOCKED("未开");
    private final String label;
    RoutePreview(String label){this.label=label;}
    String text(int count){return this==PROGRESS?count+"/6":label;}
    static RoutePreview of(FolioRoute row){
        if(row.gift())return CLAIM;
        // 探灯两项即可领火把，王庭四座据点也能计组。两者都不代表整条路线已通。
        if(row.end()&&row.met())return COMPLETE;
        return row.count()>0||row.missing()>=0?PROGRESS:LOCKED;
    }
}

/** 只读远征图快照。王印、据点进度和本次末项完成记录分别判断。 */
final class CourtState {
    static String status(int route,int sites,boolean done,boolean claimable){
        if(!done)return "任选三座据点 "+Math.min(3,sites)+"/3";
        return claimable?"路线补给待领":RouteStory.after(route);
    }
    static int realmMask(List<Node> nodes){
        // 与 Combat.region 的火沼、暗塔、冰宫位序一致。未开路线也能保存已击败的首领。
        return (nodes.get(Trails.first(51)+3).have()>0?1:0)
              |(nodes.get(Trails.first(53)+3).have()>0?2:0)
              |(nodes.get(Trails.first(49)+4).have()>0?4:0);
    }
    static String realms(int mask){
        String goal=JourneyData.GRAPH.get(23).tip();
        var won=new StringJoiner("、");
        if((mask&4)!=0)won.add("冰宫");
        if((mask&1)!=0)won.add("火沼");
        if((mask&2)!=0)won.add("暗塔");
        return won.length()==0?goal:goal+"已通过"+won+"。";
    }
    private CourtState(){}
}
