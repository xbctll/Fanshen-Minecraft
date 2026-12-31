package fanshen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class GearScreen extends Screen {
    final int page,slot,sub;
    int x,y;
    String title="",footer="";
    private Anatomy visible;
    private int revision;
    private Loadout.Request pending;
    private Loadout.Receipt notice;
    private final java.util.Map<Button,String> details=new java.util.IdentityHashMap<>();
    @Override public boolean m_7043_(){return true;}
    @Override public void m_86600_(){
        var mc=Minecraft.m_91087_();
        var p=mc.f_91074_;
        if(p==null||mc.f_91080_!=this)return;
        if(pending!=null){
            var result=pending.poll();
            if(result==null)return;
            pending=null;
            if(result.ok()){
                var next=new GearScreen(page,-1,0);
                next.notice=result;
                mc.m_91152_(next);
                return;
            }
            notice=result;
            m_232761_();
        }else if(visible!=Loadout.cache.get(p.m_20148_())){
            notice=null;
            m_232761_();
        }
    }
    GearScreen(int page,int slot,int sub){
        super(Component.m_237113_("装备"));
        this.page=page;this.slot=slot;this.sub=sub;
    }
    static void open(int page,int slot,int sub){
        Minecraft.m_91087_().m_91152_(new GearScreen(page,slot,sub));
    }
    private Button btn(int dx,int dy,int width,String label,boolean enabled,Runnable action){
        int version=revision;
        var b=Button.m_253074_(Component.m_237113_(label),unused->{
            if(enabled&&version==revision&&pending==null&&Minecraft.m_91087_().f_91080_==this)action.run();
        }).m_252987_(x+dx,y+dy,width,20).m_253136_();
        b.f_93623_=enabled&&pending==null;m_142416_(b);
        return b;
    }
    private void wear(int v){
        var mc=Minecraft.m_91087_();
        if(pending!=null||mc.f_91080_!=this||mc.f_91074_==null)return;
        if(visible==null||visible!=Loadout.cache.get(mc.f_91074_.m_20148_())){
            notice=new Loadout.Receipt(false,"装备已变动，请重新选择");
        }else{
            var request=new Loadout.Request(slot,visible.slots[slot],v);
            if(LocalAction.submit(this,request)){
                pending=request;
                notice=null;
            }else notice=new Loadout.Receipt(false,"当前无法装卸，请重新打开装备页");
        }
        m_232761_();
    }
    @Override protected void m_7856_(){
        revision++;details.clear();
        x=f_96543_/2-152;y=f_96544_/2-112;
        var p=Minecraft.m_91087_().f_91074_;
        if(p==null)return;
        visible=Loadout.cache.get(p.m_20148_());
        if(visible==null){
            title="装备";
            footer=Minecraft.m_91087_().m_91092_()==null?"请在本机单人世界装卸":"正在读取装备";
            btn(109,172,86,"返回 G",true,FormsScreen::backToForms);
            return;
        }
        Anatomy a=visible;
        var id=p.m_20148_();
        Growth growth=Kin.cache.getOrDefault(id,new Growth());
        Species trial=WildBook.slot(id);
        var plan=FleshRules.account(growth,a,trial);
        if(slot<0){
            title=(page<5?"饰品 50 位":page<7?"血肉 20 位":"左右手指")+"    "+(page+1)+" / 8";
            btn(8,29,94,"饰品",page>=5,()->open(0,-1,0));
            btn(105,29,94,"身体",page<5||page==7,()->open(5,-1,0));
            btn(202,29,94,"手指",page!=7,()->open(7,-1,0));
            for(int i=0;i<10;i++){
                int n=page*10+i;
                btn(8+i%2*145,54+i/2*23,143,Anatomy.label(n)+" "+Anatomy.name(n,a.slots[n])+(n>=50&&a.slots[n]!=0&&!plan.active()[n]?" · 停用":""),true,()->open(page,n,0));
            }
            btn(8,172,87,"上一页",page>0,()->open(page-1,-1,0));
            btn(109,172,86,"返回 G",true,FormsScreen::backToForms);
            btn(208,172,87,"下一页",page<7,()->open(page+1,-1,0));
            footer=page<5?"猎杀进度 "+a.kills+"/31    同名饰品限戴一件":"意识 "+Harvest.free(id,plan.free())+" · 同源至多两主位、两指 · 仅人形生效";
        }else{
            title=Anatomy.label(slot)+"   "+Anatomy.name(slot,a.slots[slot])+"   "+Anatomy.effect(slot,a.slots[slot]);
            int max=slot<50?16:7;
            for(int i=0;i<6;i++){
                int v=sub*6+i+1;
                if(v>max)break;
                String why=Loadout.unavailable(a,slot,v);
                if(why.isEmpty()&&slot>=50)why=Harvest.equipWhy(id,growth,a,trial,slot,v);
                if(slot>=50&&a.slots[slot]==v&&!plan.active()[slot])why=plan.reason()[slot];
                String label=Anatomy.name(slot,v)+"   "+Anatomy.effect(slot,v)+"   "+(slot>=50?"余 "+a.owned(v)+"  ":"");
                boolean longReason=f_96547_.m_92895_(label+why)>276;
                var option=btn(10,28+23*i,284,label+(longReason?"冲突":why),why.isEmpty(),()->wear(v));
                if(longReason)details.put(option,why);
            }
            btn(8,171,64,"上一页",sub>0,()->open(page,slot,sub-1));
            btn(80,171,68,"卸下",a.slots[slot]!=0,()->wear(0));
            btn(156,171,68,"返回",true,()->open(page,-1,0));
            btn(232,171,64,"下一页",(sub+1)*6<max,()->open(page,slot,sub+1));
            footer=slot<50?"咒印每种扣 0.5 护甲，同前缀只算一次":"占用 "+FleshRules.burden(slot)+" 意识 · 卸下返还 · 至少保留 20";
        }
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        m_280273_(g);
        g.m_280509_(x,y,x+304,y+224,0xf4111e27);
        g.m_280509_(x,y,x+304,y+2,0xffd4b271);
        g.m_280137_(f_96547_,title,x+152,y+10,0xffe6bd);
        super.m_88315_(g,mx,my,dt);
        String text=notice==null?"":notice.text();
        int ink=notice!=null&&!notice.ok()?0xffbe9a:0xa6efca;
        if(pending!=null){text="正在装配…";ink=0xffe6bd;}
        else for(var entry:details.entrySet())if(entry.getKey().m_198029_()){
            text=entry.getValue();ink=0xffbe9a;break;
        }
        if(!text.isEmpty())g.m_280137_(f_96547_,text,x+152,y+195,ink);
        g.m_280137_(f_96547_,footer,x+152,y+(text.isEmpty()?204:208),0xc3e8dd);
    }
}
