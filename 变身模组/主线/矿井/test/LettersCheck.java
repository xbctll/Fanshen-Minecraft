package fanshen.mine;

import java.util.HashSet;

/** 检查三境首胜与床边读信的条件，不依赖玩家或存档。 */
public final class LettersCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static void lessons(){
        var lines=new HashSet<String>();
        for(int bit:new int[]{1,2,4}){
            for(int path:new int[]{0,7,8}){
                String s=Letters.lessonText(bit,path);
                check(!s.isBlank()&&lines.add(s),"三境与打法各有观察 "+bit+"/"+path);
                check(s.endsWith("。")&&s.indexOf('。')==s.length()-1&&!s.contains("\n"),"只说一句");
                check(!s.contains("老六")&&!s.contains("移植")&&!s.contains("章印"),"不预设救援、移植或章印");
            }
            for(int stage=1;stage<=6;stage++)
                check(Letters.lessonText(bit,stage).equals(Letters.lessonText(bit,0)),"未选打法 "+stage);
        }
        check(Letters.lessonText(3,7).isEmpty(),"两境累计值不能当成新胜一境");
    }
    private static void letters(){
        // 即使先过三境、八方，床边的信也要等老六本人应声。
        for(int stage=0;stage<=6;stage++){
            String s=Letters.letterText(stage,7,255);
            check(s.equals(Letters.letterText(stage,0,0))&&s.contains("第二采场")&&!s.contains("右拐"),"支洞位置 "+stage);
            check(stage<5?s.contains("困着"):s.contains("右击老六")&&!s.contains("困着"),"脱笼和应声分开 "+stage);
        }
        for(int stage:new int[]{7,8}){
            for(int mask=0;mask<=7;mask++){
                String s=Letters.letterText(stage,mask,0x105);
                boolean ready=mask==3||mask==5||mask==6||mask==7;
                check(ready?s.contains("2/8"):s.contains(stage==7?"撬棍":"束带"),"救法与三境 "+stage+"/"+mask);
                String all=Letters.letterText(stage,mask,255);
                check(all.contains("来迟的人")&&!all.contains("先生点你名")&&!all.contains("半尺"),"八方不提前归家");
            }
        }
    }
    public static void main(String[] args){
        lessons();
        letters();
        System.out.println("LettersCheck OK "+checks);
    }
    private LettersCheck(){}
}
