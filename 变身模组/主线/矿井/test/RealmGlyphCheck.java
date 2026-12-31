package fanshen.mine;

import static fanshen.mine.RealmGlyph.*;
import static fanshen.mine.RealmGlyph.State.*;

/** 不加载客户端或游戏类，按图集位置检查正招、反招、反击和站位提示。 */
public final class RealmGlyphCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static void positions(RealmGlyph glyph){
        check(glyph.state(false,false)==SAFE,"场内避开 "+glyph);
        check(glyph.state(false,true)==OUTSIDE,"离阵不算安全反击 "+glyph);
        check(glyph.state(true,false)==DANGER,"危险站位 "+glyph);
        check(glyph.state(true,true)==DANGER,"超出阵地仍可能在伤区 "+glyph);
    }
    private static void tide(){
        // 同一轮走出伤区不翻转箭头。半血后再次起普通招也应朝内。
        for(boolean reverse:new boolean[]{false,true,false}){
            var glyph=pick(0,reverse,false);
            check(glyph==(reverse?TIDE_OUT:TIDE_IN),"潮汐方向错误");
            check(glyph.stamp==(reverse?120:119),"红心外箭头和绿心内箭头混用");
            positions(glyph);
        }
    }
    public static void main(String[] args){
        tide();
        int[] reverseMarks={120,11,119,23,29};
        for(int mode=0;mode<5;mode++){
            var normal=pick(mode,false,false);
            var flipped=pick(mode,true,false);
            check(normal.stamp==119+mode,"普通招沿用原图 "+mode);
            check(flipped.stamp==reverseMarks[mode],"反招方位错误 "+mode);
            check(flipped.stamp!=normal.stamp,"反招残留普通招 "+mode);
            positions(normal);
            positions(flipped);
        }
        for(boolean reverse:new boolean[]{false,true}){
            var counter=pick(-2,reverse,true);
            check(counter==COUNTER&&counter.stamp==124,"破绽只显示反击兵器");
            check(counter.state(false,true)==OPEN,"破绽快照没有站位时不能提示阵外");
            check(counter.state(true,false)==OPEN,"破绽不可沿用上一刻伤区");
            check(pick(-1,reverse,false)==null&&pick(5,reverse,false)==null,"非预警不能显示图标");
        }
        System.out.println("RealmGlyphCheck OK "+checks);
    }
    private RealmGlyphCheck(){}
}
