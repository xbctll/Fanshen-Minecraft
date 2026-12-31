package fanshen.mine;

import static fanshen.mine.RealmChronicle.*;

/** 两根桅杆、手套选择与河西应声互不代办。只核对文字与已有记录位。 */
public final class ChronicleOrderCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static void boat(int old,int first,int second){
        String a=mastLine(old,first),b=mastLine(old|first,second);
        check(!a.contains("留半尺")&&b.contains("留半尺"),"第二根桅杆才有绳长");
        String tall=first==PAPER_BOAT?a:b,low=first==LIVE_BOAT?a:b;
        check(tall.contains("高桅")&&tall.contains("纸灰"),"高桅纸灰");
        check(low.contains("矮桅")&&low.contains("两下短的，一下长的"),"矮桅回应");
        int one=old|first,both=one|second,port=finish(both,0,false);
        check(finish(one,0,false)==one&&!has(both,PORT),"摸桅不代替灯塔");
        check(port==(both|PORT)&&pays(both,port,0),"首次见闻保留别处进度");
        check(!pays(port,finish(port,0,false),0),"重访灯塔不再答谢");
        check(memory(0,port).contains("把灯压低")&&memory(0,port).contains("举起了手"),"灯下举手");
        check(unpaidLetter(port,old)==0&&unpaidLetter(port,old|PORT)==-1,"回信与见闻分开");
    }
    private static void glove(boolean sew){
        int record=finish(GLOVE|PORT|BOATS,2,sew);
        check(has(record,SEWN)==sew&&finish(record,2,!sew)==record,"重读不改手套");
        for(int stage:new int[]{-1,0,1,2,3,4,5,6,9}){
            String a=memory(2,record,stage),b=homeLine(2,record,stage);
            check(a.equals(memory(2,record))&&b.equals(homeLine(2,record)),"未应声只看物证 "+stage);
            check(!a.contains("老六")&&!b.contains("老六")&&!b.contains("陆师傅"),"未应声不代人说话 "+stage);
            check(a.contains(sew?"虎口":"歪缝")&&b.contains(sew?"虎口":"蓝扣子"),"手套选择 "+stage);
        }
        for(int stage:new int[]{7,8}){
            String a=memory(2,record,stage),b=homeLine(2,record,stage);
            check(a.contains(sew?"补虎口":"先别拆"),"应声后重读 "+stage);
            check(b.contains(sew?"这一针是谁教你的":"缝了一颗蓝扣子"),"应声后回信 "+stage);
            check(unpaidLetter(record,PORT)==2&&unpaidLetter(record,PORT|PINE)==-1,"应声不重发旧信");
        }
    }
    public static void main(String[] args){
        for(int old:new int[]{0,SAND|CLOCK|TIME,PINE|GLOVE|SEWN|FORGE}){
            boat(old,PAPER_BOAT,LIVE_BOAT);
            boat(old,LIVE_BOAT,PAPER_BOAT);
        }
        glove(false);glove(true);
        for(int d:new int[]{0,1,3,4}){
            check(memory(d,ALL,6).equals(memory(d,ALL,7)),"河西不改别处见闻 "+d);
            check(homeLine(d,ALL,6).equals(homeLine(d,ALL,8)),"河西不改别处回信 "+d);
        }
        check(TACTIC[0].contains("满潮进")&&TACTIC[0].contains("反潮出圈"),"潮向提示");
        check(TACTIC[1].contains("南或北")&&TACTIC[2].contains("外圈结冰"),"双柱和霜环");
        check(TACTIC[3].contains("斜")&&TACTIC[4].contains("转向"),"火道和星阵");
        System.out.println("ChronicleOrderCheck OK "+checks+" 项，双桅顺序、河西应声、回信与反转提示");
    }
    private ChronicleOrderCheck(){}
}
