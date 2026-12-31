package fanshen.mine;

import java.util.UUID;
import java.io.InputStream;
import javax.imageio.ImageIO;

public class JourneyAwardCheck {
    private static int n;
    private static void ok(boolean test,String msg){
        ++n;
        if(!test)throw new AssertionError(msg);
    }
    private static void timing(){
        UUID player=new UUID(1,1);
        var chapter=JourneyNotice.make(23,-1,23,1,65,100);
        JourneyNotice.post(player,chapter);
        ok(JourneyNotice.visible(player,99,false)==null,"客户端尚未追上结算时刻");
        ok(JourneyNotice.visible(player,100,false)==null,"王庭题签让位");
        ok(JourneyNotice.visible(player,193,false)==null,"题签遮挡九十三刻");
        ok(JourneyNotice.post(player,JourneyNotice.make(-1,71,71,1,12,194)).isEmpty(),"让位时补给不抢章末");
        var shown=JourneyNotice.visible(player,195,true);
        ok(shown!=null&&shown.chapter()&&shown.id()==23&&shown.tick()==195,"题签结束后从头显示章末");
        ok(JourneyNotice.visible(player,195)==shown&&JourneyNotice.visible(player,209)==shown,"正常绘制复用同一事件");
        ok(JourneyNotice.visible(player,210,false)==null&&JourneyNotice.visible(player,212,false)==null,"菜单再次让位");
        var resumed=JourneyNotice.visible(player,230,true);
        ok(resumed!=null&&resumed.tick()==215&&resumed.xp()==65,"恢复后保留已显示的十五刻");
        ok(JourneyNotice.visible(player,220,false)==null&&JourneyNotice.visible(player,231)==resumed,"旧帧不能倒推让位");
        ok(JourneyNotice.visible(player,294)==resumed&&JourneyNotice.visible(player,295)==null,"只计八十刻有效显示");
        ok(JourneyNotice.visible(player,294)==null,"已退场的章末不能重现");

        JourneyNotice.post(player,JourneyNotice.make(1,-1,1,1,8,400));
        JourneyNotice.visible(player,400,false);
        ok(JourneyNotice.post(player,JourneyNotice.make(5,-1,5,1,20,490)).equals("chapter"),"让位时允许章末取代普通目标");
        ok(JourneyNotice.visible(player,500).tick()==500,"替换时保持让位");
        JourneyNotice.visible(player,501,false);
        ok(JourneyNotice.visible(player,730,true)==null,"多次让位也不超过首次发出后二百四十刻");
        ok(JourneyNotice.visible(player,502)==null,"超过总时限不得回放");
        JourneyNotice.post(player,JourneyNotice.make(0,-1,0,1,10,800));
        ok(JourneyNotice.visible(player,843,false)==null&&JourneyNotice.visible(player,844)==null,"退场时才开菜单不能续命");
        JourneyNotice.post(player,JourneyNotice.make(5,-1,5,1,20,900));
        JourneyNotice.visible(player,900,false);
        ok(JourneyNotice.post(player,JourneyNotice.make(11,-1,11,1,40,1139)).equals("chapter"),"很久后新结的章末要单独计时");
        var next=JourneyNotice.visible(player,1141,true);
        ok(next!=null&&next.id()==11&&next.tick()==1141&&next.count()==1,"新章末不能随旧章末过期");
        JourneyNotice.remove(player);
    }

    private static void claims(){
        UUID player=new UUID(2,1),other=new UUID(2,2);
        var parcel=JourneyNotice.make(-1,449,449,1,18,20);
        JourneyNotice.post(player,parcel);
        JourneyNotice.post(other,parcel);
        JourneyNotice.claimed(player,79);
        ok(JourneyNotice.visible(player,20)==parcel,"不可撤掉其他路线的补给");
        JourneyNotice.visible(player,21,false);
        JourneyNotice.claimed(player,63);
        ok(JourneyNotice.visible(player,90)==null&&JourneyNotice.visible(other,21)==parcel,"只撤掉本人对应的待领回执");
        var chapter=JourneyNotice.make(23,449,449,2,83,100);
        JourneyNotice.post(player,chapter);
        JourneyNotice.claimed(player,63);
        ok(JourneyNotice.visible(player,101)==chapter,"领奖不能撤掉章末");
        JourneyNotice.remove(player);
        var task=JourneyNotice.make(-1,-1,448,1,2,110);
        JourneyNotice.post(player,task);
        JourneyNotice.claimed(player,63);
        ok(JourneyNotice.visible(player,110)==task,"同一路线的普通目标保留");
        JourneyNotice.remove(player);JourneyNotice.remove(other);
    }
    public static void main(String[] args)throws Exception{
        timing();claims();
        UUID a=new UUID(0,1),b=new UUID(0,2);
        var simple=JourneyNotice.make(1,-1,1,1,8,7);
        var quest=JourneyNotice.make(-1,71,73,3,24,8);
        var last=JourneyNotice.make(11,209,209,4,91,9);
        ok(!simple.chapter()&&simple.kind()==JourneyNotice.Kind.TASK,"单项");
        ok(quest.kind()==JourneyNotice.Kind.PARCEL&&quest.id()==71,"末项有补给时优先");
        ok(last.chapter()&&last.title().startsWith("四艺")&&last.note().contains("91"),"本章大印");
        ok(JourneyNotice.post(a,simple).equals("stamp"),"首达");
        ok(JourneyNotice.visible(b,7)==null,"其他玩家不见此回执");
        ok(JourneyNotice.post(a,quest).equals("stamp"),"补给");
        ok(JourneyNotice.post(a,last).equals("chapter"),"章末优先");
        ok(JourneyNotice.post(a,JourneyNotice.make(36,-1,36,1,35,11)).isEmpty(),"库存更新不盖住章末");
        ok(JourneyNotice.visible(a,85)==last,"尚未退场");
        ok(JourneyNotice.visible(a,89)==null,"准时退场");
        ok(JourneyNotice.visible(a,12)==null,"过期已清");
        ok(JourneyNotice.post(b,simple).equals("stamp"),"独立音效");
        ok(JourneyNotice.post(b,JourneyNotice.make(2,-1,2,1,10,12)).isEmpty(),"短时间同级不重复响");
        ok(JourneyNotice.visible(b,12).count()==2&&JourneyNotice.visible(b,12).xp()==18,"同级合计");
        JourneyNotice.remove(b);
        ok(JourneyNotice.visible(b,12)==null,"退出");
        ok(JourneyNotice.make(22,209,209,5,90,9).note().contains("苔潮列岛"),"巫妖后双界开放");
        for(int id=0;id<66;id++){
            var e=JourneyNotice.make(id,-1,id,2,15,17);
            ok(e.chapter()==(id%6==5),"章末依照主线六项，不以拿印关卡代替 "+id);
            ok(!e.title().isBlank()&&!e.note().isBlank(),"标题和回执明细");
        }
        for(int id=0;id<3;id++){
            try(InputStream file=JourneyAwardCheck.class.getResourceAsStream("/assets/fanshen_mine/textures/gui/journey_land"+id+".png")){
                ok(file!=null,"成品缺画卷");
                var img=ImageIO.read(file);
                ok(img.getWidth()==1536&&img.getHeight()==1024,"四个画幅必须匹配贴图坐标");
                for(int i=0;i<4;i++){
                    int x=i%2*768,y=i/2*512;
                    ok((img.getRGB(x+200,y+150)>>>24)==255,"透明洞");
                    ok(img.getRGB(x+100,y+100)!=img.getRGB(x+620,y+390),"空白画幅");
                }
            }
        }
        System.out.println("JourneyAwardCheck OK "+n+" 项：十一章收尾、旧目标不抢报、十二幅场景与退场");
    }
}
