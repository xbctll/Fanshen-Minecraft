package fanshen.mine;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** 读取真实信件和任务表，验证显示内容及界面接线。无需创建客户端或操作存档。 */
public final class RelayScreenCheck {
    private static final int[] GATES={0,5,16,22,25,35,47,59};
    private static final String HALF="信纸只剩半张。另一半还在拦路人手里。";
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static JourneyData.View snapshot(int open,int size){
        var nodes=new ArrayList<JourneyData.Node>();
        for(int n=0;n<size;n++){
            boolean done=false;
            for(int i=0;i<GATES.length;i++)if(GATES[i]==n)done=(open&(1<<i))!=0;
            nodes.add(new JourneyData.Node(n,n/6,0,0,JourneyUi.title(n),"","","",
                done?1:0,1,new int[0],false,true,done));
        }
        return new JourneyData.View(JourneyData.CHAPTERS,List.copyOf(nodes),0,-1,
            JourneyData.STYLES,JourneyData.PERKS,"",null);
    }
    private static void verify(int page,int gates,int read){
        var story=Dispatch.PAGES.get(page);
        String[] lines=RelayBody.lines(page,gates,read);
        boolean known=(read&(1<<page))!=0;
        boolean open=gates>=0&&(gates&(1<<page))!=0;
        String first=known||open?story.first():gates<0?"正在核对来信。":"信还在路上。";
        String second=known?story.second():open?HALF:"";
        if(lines.length!=2||!first.equals(lines[0])||!second.equals(lines[1]))
            throw new AssertionError("驿信正文不符，页 "+page+"，开放 "+gates+"，已读 "+read);
        checks++;
    }
    private static void refresh(){
        int last=7;
        var empty=snapshot(0,66);
        var ready=snapshot(128,66);
        var partial=snapshot(128,59);
        var unread=new Relay.News(0,-1,0,false);
        var replay=new Relay.News(128,7,0,true);
        check(Dispatch.PAGES.get(last).title().equals("落款")&&
            !JourneyUi.title(Dispatch.PAGES.get(last).gate()).isBlank(),"第八封标题和前置");
        // 同一选中页，消息没变时也要跟着任务快照从封存变为半封，再等首胜补齐。
        var updates=new JourneyData.View[]{empty,null,partial,ready,partial,ready};
        int[] expected={0,-1,-1,128,-1,128};
        for(int i=0;i<updates.length;i++){
            int current=JourneyUi.gates(updates[i]);
            check(current==expected[i],"第八封快照更新 "+i);
            verify(last,current,unread.mask());
        }
        verify(last,JourneyUi.gates(ready),replay.mask());
        verify(last,JourneyUi.gates(null),replay.mask());
        verify(last,JourneyUi.gates(empty),replay.mask());
        // 旧档已读第八封，但任务前置缺失。只限制重战，补回前置后不必重新收信。
        var old=new Relay.News(128,-1,0,true);
        check(RelayBody.actionName(last,JourneyUi.gates(empty),old).equals("重战缺前置"),"旧信不应标为未送达");
        check(RelayBody.actionName(2,JourneyUi.gates(empty),old).equals("尚未送达"),"不能借用另一封信的已读状态");
        check(RelayBody.actionName(last,JourneyUi.gates(partial),old).equals("核对中"),"暂缺快照不判定缺少前置");
        check(RelayBody.actionName(last,JourneyUi.gates(ready),old).equals("吹哨迎战"),"恢复前置后可重战");
        check(RelayBody.actionName(last,128,replay).equals("战斗中"),"正在重战");
        check(RelayBody.actionName(last,128,unread).equals("缺折枝哨"),"已送达仍需折枝哨");
        check(RelayBody.actionName(last,128,new Relay.News(128,-1,3,true)).equals("稍候 3 秒"),"保留重战冷却");
        // 先破巫塔再去河西，不能因第四封开放而顺带揭开第三封。
        int gates=JourneyUi.gates(snapshot(0b1011,66));
        check(JourneyUi.firstLetter(gates,3)==3,"跳过第三封接第四封");
        verify(2,gates,3);
        verify(3,gates,3);
        verify(3,gates,11);
        verify(2,JourneyUi.gates(snapshot(15,66)),11);
    }
    private static boolean calls(ClassNode screen,String method,String owner,String name){
        for(var m:screen.methods)if(m.name.equals(method))
            for(var ins:m.instructions)if(ins instanceof MethodInsnNode c&&
                c.owner.equals("fanshen/mine/"+owner)&&c.name.equals(name))return true;
        return false;
    }
    private static void wiring() throws IOException {
        var screen=new ClassNode();
        try(var input=RelayScreenCheck.class.getResourceAsStream("/fanshen/mine/RelayScreen.class")){
            new ClassReader(Objects.requireNonNull(input)).accept(screen,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        String render="m_88315_",update="m_86600_";
        check(calls(screen,render,"RelayBody","lines")&&!calls(screen,render,"Dispatch$Page","first")
            &&!calls(screen,render,"Dispatch$Page","second"),"绘制不得绕过信件可见性");
        check(calls(screen,render,"Dispatch$Page","title")&&calls(screen,render,"Dispatch$Page","gate")
            &&calls(screen,render,"JourneyUi","title"),"未送达也要保留标题与前置入口");
        check(calls(screen,"m_7856_","RelayBody","actionName"),"迎战按钮须按当前信件和前置显示");
        check(calls(screen,update,"JourneyUi","gates")&&calls(screen,update,"Relay","news")
            &&calls(screen,update,"RelayScreen","refreshGates"),"界面须同时刷新前置与已读记录");
    }
    public static void main(String[] args) throws IOException {
        check(Dispatch.PAGES.size()==GATES.length,"信件数变化");
        for(int i=0;i<GATES.length;i++)check(Dispatch.PAGES.get(i).gate()==GATES[i],"信件前置变化 "+i);
        refresh();
        for(int gates=-1;gates<256;gates++)for(int read=0;read<256;read++)
            for(int page=0;page<8;page++)verify(page,gates,read);
        wiring();
        System.out.println("RelayScreenCheck OK "+checks+" 项，未送达、半封、旧信重读、跳读和快照刷新");
    }
    private RelayScreenCheck(){}
}
