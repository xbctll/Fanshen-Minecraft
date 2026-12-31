package fanshen.atlas;
import java.util.*;
public class AtlasChecks {
    private static void pages(){
        String[][] story=AtlasPages.STORY,hunts=AtlasPages.HUNTS;
        assert story.length==9 && hunts.length==Atlas.IDS.length;
        for(String[] page:story){
            assert page.length>=4 && page.length<=6 : page[0];
            assert page[2].length()<=25 : page[2];
            for(int i=3;i<page.length;i++)assert page[i].length()<=30 : page[i];
        }
        String start=String.join("",story[Atlas.chapter("START",0)]);
        assert start.contains("人形") && start.contains("成年村民") && start.contains("主手留空") && start.contains("潜行右击") : start;
        String hunt=String.join("",story[Atlas.chapter("HUNT",0)]);
        assert hunt.contains("人形") && hunt.contains("近战") && hunt.contains("普通僵尸") : hunt;
        assert !hunt.contains("剑") && !start.contains("石剑") : hunt;
        String compass=String.join("",story[Atlas.chapter("RETURN",0)]);
        assert compass.contains("人形") && compass.contains("空位") && compass.contains("成年村民") && compass.contains("罗盘") : compass;
        String home=String.join("",story[Atlas.chapter("DONE",15)]);
        assert home.contains("主世界") && home.contains("指南针") && home.contains("潜行右击任意床") && home.contains("100 点经验") : home;
        String[] clues={"沙漠项链","下界之星","被诅咒的墓碑","深渊祭品","斯库拉","下界合金巨兽","炽燃余烬","末影守卫"};
        for(int i=0;i<hunts.length;i++){
            String[] page=hunts[i];
            assert page.length>=3 && page.length<=4 : page[0];
            for(int j=1;j<page.length;j++)assert page[j].length()<=20 : page[j];
            assert String.join("",page).contains(clues[i]) : Atlas.NAMES[i];
        }
        assert hunts[3][2].contains("深渊祭坛") && hunts[6][2].contains("烈焰祭坛");
        assert !String.join("",hunts[2]).contains("祭坛") && !String.join("",hunts[6]).contains("燃烧灰烬");
    }
    public static void main(String[] args){
        pages();
        String[] trail={"START","HUNT","DISGUISE","RETURN","DONE"};
        for(int i=0;i<5;i++)assert Atlas.chapter(trail[i],0)==i;
        for(int i=0;i<=4;i++)assert Atlas.chapter("DONE",(2<<i)-1)==4+i;
        assert Atlas.chapter("DONE",13)==4;
        assert Atlas.chapter("DONE",11)==5;
        assert Atlas.chapter("DONE",7)==6;
        assert new HashSet<>(Arrays.asList(Atlas.IDS)).size()==8;
        for(String grid:Atlas.GRID)assert grid.split(" ").length==9;
        for(int bits=0;bits<256;bits++)for(int i=0;i<8;i++){
            int n=bits|(1<<i);
            assert (n|(1<<i))==n && (n&bits)==bits;
        }
        System.out.println("Atlas OK");
    }
}
