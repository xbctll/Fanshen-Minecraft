package fanshen.mine;

import java.util.*;

/** 驿路是远征的可选支路。每封信以已经完成的真实任务作为入口。 */
final class Dispatch {
    record Page(int gate,String title,String first,String second,String mobList,String loot,String parcel) {
        String[] enemies(){return mobList.split(" ");}
        String[] gifts(){return parcel.split(" ");}
    }
    static final List<Page> PAGES=List.of(
      new Page(0,"走失的脚夫","雪地上只有一串脚印。到第三棵树下，脚印旁多了一道车辙。",
        "“绯雪，别往井口去。替我把车推回村里，车上还有个活人。”",
        "husk spider zombie","铁锭三枚、粗铁五块、煤、面包","iron_ingot:3 raw_iron:5 coal:3 bread:5"),
      new Page(5,"借一盏灯","脚夫醒了。问他井下几人，他掰着指头数了五回，每回都多一个。",
        "“第六个没领过工钱。灯上刻着六，我小时候就见他戴着。”",
        "spider husk stray zombie","铁锭、皮革、纸、南瓜派","iron_ingot:5 leather:3 paper:9 pumpkin_pie:4"),
      new Page(16,"谁在敲钟","两张出井的名册摊开来，老六的手印一左一右，连断指的位置都相反。",
        "绯雪拿炭笔把手印拓下来。背面是一座开满花的水池。",
        "stray cave_spider husk vindicator","钻石、骨粉、暮色探路口粮","diamond:2 bone_meal:12 cooked_beef:6"),
      new Page(22,"塔上的来信","巫塔顶层没有邮差。每当镜里的人抬手，窗台上便落下一封信。",
        "第一封是你写的。你还没去过信里那座燃烧的城。",
        "witch skeleton cave_spider vindicator","黑曜石、金锭、金苹果","obsidian:6 gold_ingot:8 golden_apple:2"),
      new Page(25,"灰烬里的路","押运单的末尾写着一行小字。沿途遇海，往水底送。遇山，往山腹送。",
        "几百枚指印按在八个地名上，轮到你时，纸上只剩一块空白。",
        "husk blaze wither_skeleton blaze","岩浆膏、黑曜石、金胡萝卜","magma_cream:3 obsidian:4 golden_carrot:8"),
      new Page(35,"缺了一颗星","最后一只信筒里装着一把砂。入夜以后，砂粒浮起来，拼成陌生的星空。",
        "正中少了颗星。缺口的轮廓，和你故乡的山脊一模一样。",
        "endermite silverfish witch ravager","末影珍珠、金苹果、箭","ender_pearl:4 golden_apple:3 arrow:32"),
      new Page(47,"给远行者","“若见海里有一条会把夜空咬穿的虫，先试着喂饱它。”",
        "“也可以拔刀。两条路都走得通。我只要你记住回家的路。”  绯雪",
        "stray endermite stray vindicator","紫颂果、哭泣黑曜石、紫水晶","chorus_fruit:12 crying_obsidian:1 amethyst_shard:2"),
      new Page(59,"落款","信封上没写寄信人的名字，只有一枚小手印。",
        "“星星掉下来时，你怕吗？”你说怕。门开了一条缝，一只小手牵住了你。",
        "husk witch wither_skeleton ravager","不死图腾、回响碎片、龙息","totem_of_undying:1 echo_shard:3 dragon_breath:4"));
    static boolean valid(int i){return i>=0&&i<PAGES.size();}
    static int next(int mask,boolean[] done){
        for(int i=0;i<PAGES.size();i++)if((mask&1<<i)==0&&done[PAGES.get(i).gate()])return i;
        return -1;
    }
    // 章印可能晚于普通前置一轮结算。允许保留章末追踪，不替玩家完成任务或选择道路。
    static boolean needsSeal(int n,boolean[] done,boolean[] open){
        return n>=0&&n<done.length&&n<open.length&&!done[n]&&!open[n]&&ChapterRoad.chapter(n)>=0
            &&JourneyData.complete(n,JourneyData.GRAPH.get(n),done);
    }
    static boolean needsSeal(JourneyData.Node node,List<JourneyData.Node> nodes){
        if(node==null||node.done()||node.unlocked()||ChapterRoad.chapter(node.index())<0)return false;
        // 章末只有全选和任选其一两种普通前置。界面只读当前这几项，不复制全图。
        for(int id:node.before())if(nodes.get(id).done()==node.any())return node.any();
        return !node.any();
    }

    // 这些是候选顺序，能否接续仍看本次进度。落龙后两次分支都留给玩家自己选。
    private static final int[][] ORDER={
        {4,5,2,3,0,1},{11},{12,13,14,15,16,17},{23,18,20,22},
        {24,29,25,28},{35},{36,37,39,41},{42,43,45,47}
    };
    private static int inChapter(int c,int tracked,int style,boolean[] done,boolean[] open){
        if(c==0){
            if(done[5])return -1;
            // 两条开局都已起步时，主动追踪遭遇才优先找同伴。锻造台已开放就直接汇合。
            if(tracked==1&&!open[4]&&!done[4]&&open[3]&&!done[3])return 3;
        }
        if(c==1&&!done[11]&&!done[10]&&style>=0&&style<4&&open[6+style]&&!done[6+style])return 6+style;
        if(c==5&&!done[34])for(int j=30;j<=33;j++)if(open[j]&&!done[j])return j;
        for(int i:ORDER[c]){
            if(done[i])continue;
            // 下界三选一已交任一项就不再补派岩浆膏。烈焰棒仍是集结的独立前置。
            if(i==28&&(done[26]||done[27]||done[29]))continue;
            if(i==39){
                if(done[40])continue;
                if(!open[39]&&open[38]&&!done[38])return 38;
            }
            if(open[i]||needsSeal(i,done,open))return i;
        }
        return -1;
    }
    static int follow(int tracked,int style,boolean[] done,boolean[] open){
        if(tracked<0||tracked>=done.length)return -1;
        if(!done[tracked])return tracked;
        if(tracked==59||tracked==65)return -1;
        if(done[47]){
            if(open[59]&&!done[59])return 59;
            return !done[56]&&(open[56]||needsSeal(56,done,open))?56:-1;
        }
        // 路线内的接续先由 Trails.follow 处理。走完当前章节再回头补集结所需的旧目标。
        int here=Trails.chapter(tracked);
        if(here<ORDER.length){
            int same=inChapter(here,tracked,style,done,open);
            if(same>=0)return same;
        }
        for(int c=0;c<ORDER.length;c++)if(c!=here){
            int next=inChapter(c,tracked,style,done,open);
            if(next>=0)return next;
        }
        return -1;
    }
    private Dispatch(){}
}
