package fanshen.mine;

import java.util.ArrayList;
import fanshen.mine.JourneyData.Node;

/** 检验绘图与按钮共用的布局和文字。字形清晰度、纹理接缝和悬停反馈仍需游戏截图。 */
public final class ChapterFolioCheck {
    private static int count;
    private static void require(boolean ok,String name){
        if(!ok)throw new AssertionError(name);
        count++;
    }
    private static void inspect(int width,int height){
        var p=FolioLayout.fit(width,height);
        String size=width+"×"+height;
        require(p.x()>=4&&p.left(1)+p.paper()<=width-4,size+" 书脊");
        require(p.y()>=21&&p.y()+p.height()+17<=height,size+" 页外按钮与脚注");
        require(p.edge()*14>=p.paper()&&p.inside()>=130,size+" 角饰");
        require(p.title()>=p.y()+12&&p.proof()>=p.title()+14,size+" 标题");
        require(p.title()+12<p.proof()&&p.sealX()+p.sealWidth()<=p.paper()-p.edge()-p.paper()/7,
            size+" 章印不盖蜡印或页首目标");
        require(p.nameWidth()>=6*9&&p.tagWidth()>=4*9,size+" 六字路线与旧奖状态");
        require(p.nameStart()+p.nameWidth()+2<=p.ticksStart()&&
            p.ticksStart()+5*p.pitch()+7+4<=p.inside()-p.tagWidth(),size+" 刻度、末项和补给分栏");
        require(p.proof()>=p.y()+p.paper()/9+2,size+" 蜡印");
        require(p.heading(0)>=p.proof()+15,size+" 页首目标");
        require(p.row(0)>=p.heading(0)+12&&p.row(4)>=p.heading(1)+12,size+" 分组");
        for(int i=0;i<8;i++){
            require(p.size(i)>=11,size+" 路线 "+i);
            int icon=Math.min(p.nameStart()-1,p.size(i)-1);
            require(icon>=10&&icon+2+pixels("可领")<=p.tagWidth(),size+" 礼盒与待领字间距");
            int next=i==7?p.rule()-3:i==3?p.heading(1)-p.gap():p.row(i+1);
            require(p.row(i)+p.size(i)==next,size+" 点击区 "+i);
        }
        require(p.gift()>=p.rule()+5&&p.gift()+9<=p.y()+p.height()-14,size+" 页尾能力栏");
    }
    // 做满四项与做完末项是两件事。六个进度位要逐项保留，不能被可领或已领覆盖。
    private static void lines(){
        for(int mask=0;mask<64;mask++)for(boolean paid:new boolean[]{true,false}){
            boolean end=(mask&32)!=0;
            if(paid&&!end)continue;
            var nodes=new ArrayList<Node>();
            for(int i=0;i<6;i++){
                boolean done=(mask&(1<<i))!=0;
                String reward=i!=5?"":paid?"经验 +12 · 已领":"经验 +12 · 钻石 ×1";
                nodes.add(new Node(i,0,0,0,"目标","minecraft:paper","",reward,done?1:0,1,new int[0],false,true,done));
            }
            var row=FolioRoute.read(nodes,0,false);
            var line=FolioLine.read(new FolioEntry(row,null),nodes,0);
            require(line.paid()==paid&&line.bits()==mask,"保留六项进度 "+mask);
            for(int j=0;j<6;j++)require(line.done(j)==nodes.get(j).done(),"逐项刻度 "+mask+" / "+j);
            boolean met=Integer.bitCount(mask)>=(end?3:4);
            require(line.detail().contains("已计入本组")==met,"领取状态不改变分组 "+mask);
            if(end){
                require(line.label().equals(paid?"已领":"可领"),"补给状态 "+mask);
                if(!met)require(line.detail().contains("再做 "+(3-Integer.bitCount(mask))+" 项"),"差项未被领取覆盖");
            }else{
                require(line.label().equals(met?"已计入":Integer.bitCount(mask)+"/6"),"四项计入不冒充已领奖");
                require(line.detail().contains("末项补给"),"未领取时只预览补给");
            }
        }
    }
    private static void seals(){
        for(int c=0;c<ChapterRoad.BOOK.length;c++){
            var fork=ChapterRoad.BOOK[c];
            if(c>=3&&c<=7){
                String world=Realms.TITLE[c-3];
                require(fork.hunt().contains(world)&&fork.guard().contains(world),"两途都写界名 "+world);
                require(fork.hunt().contains(Realms.BOSS[c-3])&&fork.guard().contains("心灯"),"两种解法分别保留 "+world);
            }
            for(int a=0;a<8;a++)for(int b=0;b<8;b++){
                long bits=((a&3L)|((b&3L)<<2))<<(4*c);
                var state=new ChapterRoad.Progress(bits,a>=4?1<<c:0,b>=4?1<<c:0,a==7?1<<c:0,b==7?1<<c:0);
                String note=FolioLayout.summary(state,c,false,120,ChapterFolioCheck::pixels);
                require(pixels(note)<=120,"最窄页眉 "+note);
                if(a==7||b==7)require(!note.contains("差")&&note.contains("印"),"得印不催做另一途");
                for(boolean flesh:new boolean[]{true,false}){
                    int flags=flesh?a:b;
                    String seal=FolioLayout.seal(state,c,flesh);
                    require(seal.equals(flags==7?"已得章印":"章印 "+Integer.bitCount(flags)+"/3"),"页首与两组共同计印");
                    require(pixels(seal)+8<=FolioLayout.fit(320,240).sealWidth(),"印框文字 "+seal);
                    if(Integer.bitCount(flags)==2&&(flesh?b:a)==0){
                        int start=flesh?0:2;
                        String missing=flags==3?"页首目标":fork.title(start+((flags&1)==1?1:0));
                        require(note.contains(missing),"只差一项时点明 "+missing);
                    }
                }
            }
        }
        for(int w=320;w<=560;w++){
            int width=FolioLayout.fit(w,240).nameWidth();
            for(var route:Trails.ROUTES){
                String name=FolioLayout.shortName(route.name(),width,ChapterFolioCheck::pixels);
                require(pixels(name)<=width&&route.name().startsWith(name),"保留路线主名 "+route.name()+" "+w);
            }
        }
    }
    // 固定测试字宽，不依赖客户端字体或窗口缩放。
    private static int pixels(String text){
        int width=0;
        for(int i=0;i<text.length();i++){
            char c=text.charAt(i);
            width+=c==' '?4:c=='·'?3:c<128?6:9;
        }
        return width;
    }
    private static void support(){
        var old=new ChapterRoad.Progress(0,0,1<<9,0,0);
        require(FolioLayout.supportHint(9,old).isEmpty(),"旧构造没有分项实绩，不能猜测数值");
        var t=new net.minecraft.nbt.CompoundTag();
        t.m_128405_("fanshen.relay.read",4);
        t.m_128359_("fanshen.growth.v1","80,rwolf,rcow,rwolf");
        for(int d:new int[]{1,2,3,4})FaunaRules.resolve(t,d,false,400);
        var state=ChapterRoad.scan(t,n->false);
        String hint=FolioLayout.supportHint(9,state);
        require(hint.contains("驿信 1/3")&&hint.contains("族群认可 2/3")&&hint.contains("三界救助 3/3")
            &&hint.contains("和平互动"),"页脚分别解释真实进度 "+hint);
        for(int c=0;c<11;c++)if(c!=9)require(FolioLayout.supportHint(c,state).isEmpty(),"不覆盖其他章 "+c);
        for(int w:new int[]{320,400,560}){
            var p=FolioLayout.fit(w,240);
            int x=p.left(1)+p.edge();
            require(pixels(hint)<=p.width()-12,"凭证提示不压缩 "+w);
            require(p.overGuard(x,p.title())&&p.overGuard(x+p.inside()-1,p.proof()+18),"页首两行可悬停 "+w);
            require(!p.overGuard(p.left(0)+p.edge(),p.proof())&&!p.overGuard(x,p.heading(0))
                &&!p.overGuard(x,p.row(0))&&!p.overGuard(x+p.inside(),p.proof()),"不遮掠夺与路线提示 "+w);
        }
    }
    private static void headings(int width,int height,int inside){
        var p=FolioLayout.fit(width,height);
        require(p.inside()==inside,width+" 双栏净宽");
        var guard=p.objective(ChapterRoad.BOOK[9].guard(),ChapterFolioCheck::pixels);
        require(guard.length==2&&guard[0].contains("裂界资格")&&guard[0].contains("三选一")
            &&guard[1].contains("三封驿信")&&guard[1].contains("三族认可")&&guard[1].contains("三界救助"),
            width+" 裂界前置和三种凭证分行完整显示");
        for(var fork:ChapterRoad.BOOK){
            for(String objective:new String[]{fork.hunt(),fork.guard()}){
                String[] lines=p.objective(objective,ChapterFolioCheck::pixels);
                require(String.join("",lines).equals(objective),width+" 页首条件完整 "+objective);
                for(String line:lines)require(pixels(line)<=inside-12,width+" 页首条件宽度 "+line);
                require(p.proof()+10*(lines.length-1)+9<p.heading(0),width+" 页首不压组名");
            }
        }
        var last=FolioLayout.headingText("山海里的动物","先过实战磨炼 11/12",inside,ChapterFolioCheck::pixels);
        require(last.status().contains("实战磨炼")&&last.status().endsWith("11/12")&&
                last.statusWidth()>=pixels(last.status())&&last.titleWidth()>=pixels(last.title()),"保留两位数前置进度");
        String[][] cases={
            {"先过第一场遭遇 0/3","需第一场遭遇0/3"},
            {"任选一条 · 已开 1/4","已开 1/4"},
            {"点路线看前置","看前置"},{"星门后开启","星门后"},{"4 选 1","4选1"},{"已达成","已达成"}
        };
        for(String[] pair:cases){
            String full=pair[0],shorter=pair[1];
            require(FolioLayout.compactGroup(full).equals(shorter),"分组简写 "+full);
            for(String title:new String[]{"初猎","旧猎场","月下追兵","野外第一夜","驿站的第一炉"}){
                var label=FolioLayout.headingText(title,full,inside,ChapterFolioCheck::pixels);
                String note=width+" "+title+" "+full;
                require(label.title().equals(title)&&label.titleWidth()>=pixels(title),note+" 组名");
                String expected=pixels(title)+4+pixels(full)<=inside?full:shorter;
                require(label.status().equals(expected),note+" 原文能放下时不缩写");
                require(label.statusWidth()>=pixels(label.status()),note+" 无需压缩字号");
                require(label.titleWidth()+4+label.statusWidth()<=inside,note+" 间隔和右边界");
            }
        }
    }
    private static void legacy(){
        var gate=new Node(1,0,0,0,"第一场遭遇","minecraft:paper","","",0,3,new int[0],false,true,false);
        for(boolean paid:new boolean[]{false,true}){
            var nodes=new ArrayList<Node>();
            for(int i=0;i<6;i++){
                String reward=i==5?"旧功保留 · "+(paid?"已领":"旧奖待领"):"";
                nodes.add(new Node(i,0,0,0,"目标","minecraft:paper","",reward,0,1,new int[0],false,false,false));
            }
            var row=FolioRoute.read(nodes,0,false);
            var entry=new FolioEntry(row,gate);
            var strip=FolioLine.read(entry,nodes,0);
            require(strip.label().equals(paid?"旧奖已领":"旧奖可领")&&strip.bits()==0,"旧奖不能涂亮新进度");
            require(strip.detail().contains("第一场遭遇"),"旧奖保留新前置说明");
            var entries=new FolioEntry[]{entry,entry,entry,entry};
            require(FolioEntry.group(entries,0,false).equals("先过第一场遭遇 0/3"),"旧功不跳过共同前置");
            require(row.legacy()&&!row.met()&&row.gift()!=paid,"旧奖和新章印分开");
            require(row.status().equals(paid?"未开":"未开 · 可领"),"旧奖领取状态");
            require(row.displayStatus().equals(paid?"未开":"未开 · 旧奖可领"),"未开路线须标明旧奖");
            var later=FolioRoute.read(nodes,0,true);
            require(later.displayStatus().equals(paid?"门后":"门后 · 旧奖可领"),"星门后保留旧奖提示");
            require(entry.target(82)==(paid?1:82),"可领时留在路线，已领后回前置");
        }
    }
    private static void ledger(int width,int height,int cards){
        var page=LedgerLayout.fit(width,height,cards);
        String note=width+"×"+height+" "+cards+" 张卡片";
        require(page.x()>=0&&page.y()>=0&&page.x()+page.w()<=width&&page.y()+page.h()<=height,note+" 页面边界");
        require(page.cardW()>=94&&page.cardH()>=146&&page.textW()>=76&&page.textW()<=page.cardW(),note+" 正文净空");
        require(page.cardY()>=page.y()&&page.cardY()+page.cardH()+5<=page.footY(),note+" 页脚间距");
        require(page.footY()+9<=page.y()+page.h(),note+" 页脚完整");
        int left=page.cardX(0)-page.x(),right=page.x()+page.w()-page.cardX(cards-1)-page.cardW();
        require(Math.abs(left-right)<=1,note+" 整组居中");
        for(int i=0;i<cards;i++){
            int x=page.cardX(i);
            require(x>=page.x()&&x+page.cardW()<=page.x()+page.w(),note+" 卡片边界 "+i);
            if(i>0)require(x>=page.cardX(i-1)+page.cardW()+6,note+" 卡片间隔 "+i);
        }
    }
    // 对照河西各站的原始菜单文字，独立给出价格、余额和按钮预期。
    private static void ledgerAccess(int width,int height){
        var small=LedgerLayout.fit(width,height,3);
        int actionW=small.cardW()-12-14;
        for(boolean full:new boolean[]{false,true}){
            for(var kind:Delve.Page.values()){
                int cards=kind==Delve.Page.CONTINUE||kind==Delve.Page.RESCUE?2:3;
                var page=LedgerLayout.fit(width,height,cards);
                String foot=LedgerLayout.footer(kind,full);
                String note=width+" "+kind+" 满包="+full;
                require(foot.contains("Esc")&&pixels(foot)<=page.footW(),note+" 页脚净宽 "+foot);
                if(kind==Delve.Page.SMITH||kind==Delve.Page.TROPHY){
                    String retry=kind==Delve.Page.SMITH?"再锻造":"再领";
                    require(full?foot.contains("背包已满，腾出一格后"+retry):!foot.contains("背包已满"),note+" 满包提示与操作一致");
                    continue;
                }
                String raw=switch(kind){
                    case START -> "肉身 · 盾挡近身攻击，回击同一敌人获抗性";
                    case CONTINUE -> "继续 · 沿主巷向前";
                    case BOON -> "开刃 · 本轮近战伤害 +2";
                    case RESCUE -> "拿起撬棍 · 听到“缺齿”就起身靠近笼门";
                    default -> throw new AssertionError(kind);
                };
                String verb=switch(kind){
                    case START -> "开闸";case CONTINUE -> "继续深掘";
                    case BOON -> "取回响";case RESCUE -> "取用";
                    default -> throw new AssertionError(kind);
                };
                var choice=LedgerLayout.access(kind,full,"",raw);
                require(choice.enabled()&&!choice.full()&&choice.action(verb).equals(verb),note+" 非入包操作保持可用");
                require(!foot.contains("背包已满"),note+" 不应提示背包");
            }
            for(String mark:new String[]{"新","重复"}){
                String sub="护符先入背包，按 K 装备。已有的另得 2 矿心。";
                var prize=LedgerLayout.access(Delve.Page.TROPHY,full,sub,mark+" · 守门人残铃 · 盾挡反制");
                String action=prize.action(mark+" · 领取");
                require(prize.full()==full&&prize.enabled()!=full,mark+" 护符满包不得领取");
                require(action.equals(mark+(full?" · 待领":" · 领取"))&&pixels(action)<=actionW,mark+" 护符状态与按钮宽度");
            }
            String[] gear={"4  缺齿 · 锋利 II 铁剑，追击 +2","6  护井 · 保护 III 铁胸甲，格挡加速",
                "16  断索 · 锋利 III 钻石斧，斩杀 +4"};
            int[] costs={4,6,16};
            for(int ore:new int[]{0,3,4,5,6,15,16,18})for(int i=0;i<gear.length;i++){
                int cost=costs[i],missing=Math.max(0,cost-ore);
                String sub="可用矿心 "+ore+"    武器与胸甲均带耐久 II";
                String note=width+" 矿心 "+ore+"/"+cost+" 满包="+full;
                var offer=LedgerLayout.access(Delve.Page.SMITH,full,sub,gear[i]);
                require(offer.cost()==cost&&offer.missing()==missing,note+" 价格与差额");
                require(offer.full()==full&&offer.enabled()==(!full&&ore>=cost),note+" 锻造开关");
                String normal="锻造 "+cost+" 矿心",action=offer.action(normal);
                String expected=missing>0?"差 "+missing+" 矿心":full?"背包已满":normal;
                require(action.equals(expected)&&pixels(action)<=actionW,note+" 锻造按钮 "+action);
            }
        }
    }
    public static void main(String[] args){
        ledgerAccess(320,240);ledgerAccess(400,253);
        inspect(320,240);inspect(400,253);inspect(560,350);inspect(1920,1080);
        headings(320,240,131);headings(400,253,167);headings(560,350,217);legacy();lines();seals();support();
        for(int cards=2;cards<=3;cards++){
            ledger(320,240,cards);ledger(400,253,cards);
        }
        for(int w=320;w<=560;w+=3)for(int h=240;h<=350;h++)inspect(w,h);
        for(boolean hunt:new boolean[]{true,false}){
            String locked=FolioLayout.giftName(hunt,0);
            require(locked.contains("未解锁")&&!locked.contains("0"),"未获得的能力不能写成零点");
        }
        require(FolioLayout.giftName(true,1).endsWith("+1"),"逐猎第一阶");
        require(FolioLayout.giftName(false,3).endsWith("4 点"),"众守上限");
        System.out.println("ChapterFolioCheck OK "+count);
    }
    private ChapterFolioCheck(){}
}
