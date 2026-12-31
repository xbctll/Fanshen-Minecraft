package fanshen.mine;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

/** 直接核对成品任务表和图集。只读像素与节点状态，不启动客户端。 */
public final class QuestIconsCheck {
    private static final Set<Integer> RELICS=Set.of(62,65,94,106,121);
    private static final Set<Integer> REPEATED=Set.of(38,46,62,65,94,97,106,121,136,137,142,
        148,149,150,152,155,159,171,173,174,175);
    private static final Map<String,Integer> BOSSES=Map.of("twilightforest:naga",19,"twilightforest:ur_ghast",22,
        "twilightforest:minoshroom",23,"twilightforest:snow_queen",24,"twilightforest:hydra",26,
        "twilightforest:knight_phantom",27,"twilightforest:alpha_yeti",29,"twilightforest:lich",33);
    // 图集第 97 至 106 号分别为击败、试用、观察、取蜕、化形、制作、使用、开采、操作、携带。
    private static final String VERBS="kanpfcumsi";
    // 顺着驿路读信，分别核对足迹、灯、钟、塔、余火、星轨、屋檐和手印。
    private static final Map<String,Integer> LETTERS=Map.of("走失的脚夫",3006,"借一盏灯",1005,
        "谁在敲钟",2032,"塔上的来信",1022,"灰烬里的路",2068,"缺了一颗星",2020,"给远行者",2079,"落款",3002);
    private static final Set<Integer> used=new TreeSet<>();

    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
    }
    private static InputStream resource(String path){
        var stream=QuestIconsCheck.class.getResourceAsStream(path);
        if(stream==null)throw new AssertionError("成品缺少 "+path);
        return stream;
    }
    private static List<String> rows(String file)throws IOException{
        try(var in=new BufferedReader(new InputStreamReader(resource(file),StandardCharsets.UTF_8))){
            return in.lines().filter(row->!row.isBlank()).toList();
        }
    }
    private static void mainIcons()throws IOException{
        check(rows("/expedition.tsv").size()==66,"主线数量变化");
        for(int n=0;n<66;n++){
            int icon=QuestSymbols.symbol(n,0);
            check(icon==1000+n&&QuestSymbols.action(n)==0,"主线图错位 "+n);
            used.add(icon);
        }
        check(QuestSymbols.symbol(2,8)!=QuestSymbols.symbol(4,8),"铁与火和锻造台仍共图");
        check(QuestSymbols.symbol(24,4)!=QuestSymbols.symbol(25,4),"踏入下界和堡垒寻火仍共图");
        check(QuestSymbols.ORE==1066&&used.add(QuestSymbols.ORE),"矿块应有独立图格");
        for(int id:new int[]{-1,1122}){
            check(QuestSymbols.symbol(id,7)==7&&QuestSymbols.action(id)==0,"无效节点未回退 "+id);
        }
    }
    private static void checkTarget(int n,char kind,String key,int icon){
        String where="节点 "+n+" "+kind+" "+key+" 图号 "+icon;
        if("imcus".indexOf(kind)>=0){
            check(icon==-1,where+" 应显示实物");
        }else if(kind=='x'){
            int old=JourneyIndex.map(key);
            check(old>=0?icon==100+old:icon==-1||icon>=2000&&icon<=2127,where+" 行动或原界纹错位");
        }else if(kind=='g'){
            check(icon>=3000&&icon<=3023,where+" 移植图越界");
        }else{
            check("knpaf".indexOf(kind)>=0,where+" 未识别的任务类型");
            int old=JourneyIndex.beast(key);
            if(old>=0)check(icon==100+old,where+" 原有生物图错位");
            else if(BOSSES.containsKey(key))check(icon==BOSSES.get(key),where+" 暮色首领旧图错位");
            else check(icon>=3032&&icon<=3081,where+" 缺少生物图");
        }
        if(icon>=1000)used.add(icon);
    }

    private record Picture(int node,char kind,String image,int action){}
    private static void itemActions(List<Picture> page){
        // 按最终底图比较。制作和打开木桶共图，指南针与两项救援只共用表中的占位物品。
        for(var p:page)if("imcus".indexOf(p.kind)>=0){
            boolean shared=page.stream().anyMatch(q->q!=p&&q.image.equals(p.image));
            int expected=shared?VERBS.indexOf(p.kind)+1:0;
            check(p.action==expected,"节点 "+p.node+" "+p.image+" 动作应为 "+expected+"，实际 "+p.action);
        }
    }
    private static void routes()throws IOException{
        var table=rows("/routes.tsv");
        check(table.size()==176,"路线数量变化");
        check(Dispatch.PAGES.size()==8,"驿路信件数量变化");
        Set<Integer> letters=new HashSet<>();
        Map<Integer,String> targets=new HashMap<>();
        for(int r=0;r<table.size();r++){
            String[] fields=table.get(r).split("[|]",-1);
            check(fields.length==10,"路线 "+r+" 应有六个目标");
            String where="路线 "+r+" "+fields[2];
            Set<String> images=new HashSet<>(),marks=new HashSet<>();
            var page=new ArrayList<Picture>();
            for(int i=0;i<6;i++){
                int n=66+6*r+i;
                String[] step=fields[4+i].split("~",-1);
                check(step.length==5&&step[0].length()==1,"节点格式 "+n);
                char kind=step[0].charAt(0);
                String key=step[1],item=step[4];
                int icon=QuestSymbols.symbol(n,"imcus".indexOf(kind)>=0?-1:0);
                int action=QuestSymbols.action(n);
                checkTarget(n,kind,key,icon);
                int badge=QuestSymbols.actionSymbol(action);
                if(kind=='x'&&key.startsWith("letter")){
                    int index=Integer.parseInt(key.substring(6));
                    check(index>=0&&index<8&&action==11+index,where+" 信件动作错位 "+key);
                    String title=Dispatch.PAGES.get(index).title();
                    check(icon==154+index%2,where+" 信封底图错位 "+title);
                    check(badge==LETTERS.getOrDefault(title,-1),where+" 信物与来信不符 "+title);
                    check(letters.add(badge),where+" 八封信不应共用信物 "+title);
                }else{
                    check(action>=0&&action<=10,where+" 非信件动作越界 "+n);
                    check(badge==(action==0?0:3096+action),where+" 动作图错位 "+n);
                }
                if(badge>0)used.add(badge);
                if("knpaf".indexOf(kind)>=0){
                    check(action==VERBS.indexOf(kind)+1,where+" 生物动作不符 "+n);
                }
                if("knpafg".indexOf(kind)>=0){
                    String prior=targets.putIfAbsent(icon,key);
                    check(prior==null||prior.equals(key),where+" 图号 "+icon+" 混用 "+prior+" 和 "+key);
                }
                String image=icon==-1?item:"#"+icon;
                page.add(new Picture(n,kind,image,action));
                images.add(image);
                // 不同动作号也可能指向同一图格，比较实际绘制的中心图与角标。
                check(marks.add(image+"/"+badge),where+" 节点 "+n+" 与同页目标共用图案 "+image+"/"+badge);
                if(r==38||r==46||RELICS.contains(r))check(icon>=2000&&icon<=2127,where+" 缺少行动专图 "+n);
                if(r>=63&&r<=127&&r%16==15)check(icon==100+6*((r-63)/16)+i,where+" 王庭图错位 "+n);
            }
            itemActions(page);
            check(images.size()>1,where+(REPEATED.contains(r)?" 再次六格同图":" 六格同图"));
            check(marks.size()==6,where+" 应有六种图案");
        }
        check(letters.size()==8,"驿路八种信物未全部覆盖");
        check(QuestSymbols.action(349)==6&&QuestSymbols.action(350)==9,"制作和打开木桶须分开");
        check(QuestSymbols.action(351)==0&&QuestSymbols.action(115)==0,"专图不应给指南针或书误挂角标");
        check(QuestSymbols.symbol(352,0)==2006&&QuestSymbols.symbol(353,0)==2007,"救援工具与老六应声错位");
        check(QuestSymbols.symbol(944,0)!=QuestSymbols.symbol(945,0),"两次投喂共键，目标量不同");
    }

    // 路线编号 62 做完前四项已计组，领旧奖前后都不应显示为整线完成。
    private static void legacy(){
        for(boolean paid:new boolean[]{false,true}){
            var nodes=new ArrayList<JourneyData.Node>();
            for(int i=0;i<6;i++){
                String reward=i==5?"旧功保留 · "+(paid?"已领":"旧奖待领"):"";
                nodes.add(new JourneyData.Node(438+i,3,0,0,"目标","minecraft:paper","",reward,
                    i<4?1:0,1,new int[0],false,true,i<4));
            }
            var row=FolioRoute.read(nodes,0,false);
            check(row.legacy()&&row.met()&&!row.end()&&row.gift()!=paid,"旧奖覆盖了末项状态");
            check(RoutePreview.of(row)==(paid?RoutePreview.PROGRESS:RoutePreview.CLAIM),"旧奖冒充整线完成");
        }
    }
    private static boolean visible(BufferedImage sheet,int cell){
        int x=cell%16*64,y=cell/16*64;
        for(int j=y;j<y+64;j++)for(int i=x;i<x+64;i++)if((sheet.getRGB(i,j)>>>24)!=0)return true;
        return false;
    }
    private static void atlas(String name,int base,int height)throws IOException{
        String path="/assets/fanshen_mine/textures/gui/quest_"+name+".png";
        try(var stream=resource(path);var input=new MemoryCacheImageInputStream(stream)){
            var reader=ImageIO.getImageReadersByFormatName("png").next();
            try{
                reader.setInput(input);
                var image=reader.read(0);
                check(image.getWidth()==1024&&image.getHeight()==height,path+" 尺寸不符");
                for(int id:used)if(id>=base&&id<base+1000){
                    check(visible(image,id-base),path+" 透明空格 "+(id-base));
                }
            }finally{reader.dispose();}
        }
    }
    public static void main(String[] args)throws IOException{
        mainIcons();
        routes();
        legacy();
        atlas("main",1000,320);
        atlas("actions",2000,512);
        atlas("entities",3000,512);
        System.out.println("QuestIconsCheck OK 1122 个任务，三张图集共核对 "+used.size()+" 个引用图格");
    }
    private QuestIconsCheck(){}
}
