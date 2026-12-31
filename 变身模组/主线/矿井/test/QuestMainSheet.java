package fanshen.mine;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import javax.imageio.ImageIO;

/**
 * 远征主线图记。请在矿井目录用 JDK 17 单源模式执行，参数为尚不存在的 PNG 路径。
 * 先核对主线顺序，再按 64 格手绘。格内只表现任务本身，状态由界面另画。
 */
public final class QuestMainSheet {
    static final String[] ORDER={
        "伐木扎营","第一场遭遇","铁与火","寻找同伴","锻造台","猎人出发",
        "正面交锋","五味之旅","元素入门","借形修行","择一立身","实战磨炼",
        "河西入口","三枚矿心","初胜矿监","锻第一件","两次深掘","护符入匣",
        "花环之门","荒野异闻","庭院伏蛇","远征行装","攻破巫塔","三境任选二",
        "踏入下界","堡垒寻火","深层采掘","集齐头颅","无星之路","炉火通明",
        "地宫残响","深海风暴","熔炉试剑","工厂与监牢","开辟战场","三方战绩",
        "战印储备","重访故地","收集成套","百兽之友","各有所得","战前集结",
        "十二之眼","末地远征","异域狩猎","落龙","外岛旧堡","裂界前路",
        "重燃龙息","八方尽平","藏宝满架","万灵初成","四艺贯通","远征宗师",
        "夺取裂界","星海结盟","破开星门","肢体掠夺","肉身成圣","龙皇陨落",
        "斩五王","万相炼影","五入河西","万影归刃","双途破天","万界之巅"
    };
    static final int INK=0x102431, NIGHT=0x243645, SHADOW=0x553139, WOOD=0x9d5438,
        PARCH=0xfff0bc, GOLD=0xffce69, COPPER=0xd67b35, RUST=0x9a3c2e,
        FIRE=0xff7343, RED=0xd64533, WINE=0x832439, PEARL=0xeefffa,
        MINT=0x99f7d1, JADE=0x38c7ae, SEA=0x146778, DEEP=0x104657,
        ICE=0xa6edff, SKY=0x4eaadd, BLUE=0x285494, STEEL=0x54728a,
        LILAC=0xd7b5ff, PLUM=0x9160d0, DUSK=0x513880;
    static Graphics2D g;

    static Color color(int rgb){return new Color(rgb);}
    static Path2D path(int... v){
        Path2D p=new Path2D.Double();p.moveTo(v[0],v[1]);
        for(int i=2;i<v.length;i+=2)p.lineTo(v[i],v[i+1]);
        return p;
    }
    static void line(int ink,float w,int... xy){
        g.setColor(color(ink));
        g.setStroke(new BasicStroke(w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(path(xy));
    }
    static void flat(int ink,int... xy){g.setColor(color(ink));g.fill(path(xy));}
    static void paint(Shape s,int hi,int lo,int edge){
        var a=s.getBounds2D();
        g.setPaint(new GradientPaint(0,(float)a.getMinY(),color(hi),0,(float)a.getMaxY(),color(lo)));
        g.fill(s);g.setColor(color(edge));
        g.setStroke(new BasicStroke(2.4f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(s);
    }
    static void face(int hi,int lo,int edge,int... xy){
        var p=path(xy);p.closePath();paint(p,hi,lo,edge);
    }
    static void gold(int... xy){face(GOLD,COPPER,PARCH,xy);}
    static void jade(int... xy){face(MINT,SEA,MINT,xy);}
    static void silver(int... xy){face(PEARL,STEEL,ICE,xy);}
    static void hot(int... xy){face(FIRE,WINE,GOLD,xy);}
    static void violet(int... xy){face(LILAC,DUSK,LILAC,xy);}
    static Ellipse2D disk(int x,int y,int r){return new Ellipse2D.Double(x-r,y-r,2*r,2*r);}
    static void dot(int ink,int x,int y,int r){g.setColor(color(ink));g.fill(disk(x,y,r));}
    static void orb(int x,int y,int r,int hi,int lo){
        paint(disk(x,y,r),hi,lo,hi);
        dot(PEARL,x-r/3,y-r/3,Math.max(2,r/4));
    }
    static void pair(Runnable draw){
        var saved=g.getTransform();draw.run();g.translate(64,0);g.scale(-1,1);draw.run();g.setTransform(saved);
    }
    static void cut(int x,int y,int w,int h,int hi,int lo){
        int middle=y-h/4;
        face(hi,lo,hi,x-w,middle,x,y-h,x+w,middle,x,y+h);
        flat(lo,x,middle,x+w-1,middle,x,y+h-2);
        flat(PEARL,x-w+1,middle,x,y-h+2,x-1,middle);
    }
    static void coal(int x,int y,int r){
        face(GOLD,RED,GOLD,x-r,y-r/4,x-r/2,y-r,x,y-r/2,x+r/2,y-r,x+r,y-r/4,x+r-2,y+r/3,x,y+r,x-r+2,y+r/3);
        flat(PARCH,x-r+3,y,x-r/2,y-r+2,x-2,y-r/2,x-r/2,y+1);
    }
    static void blaze(int x,int y,int r){
        face(FIRE,RED,GOLD,x-r,y-r,x-r*2/3,y-r*7/4,x-r/3,y-r*6/5,x+r/6,y-r*5/2,
            x+r/2,y-r*7/5,x+r*4/5,y-r*9/5,x+r,y-r,x+r*2/3,y-r/4,x,y,x-r*2/3,y-r/4);
        flat(PARCH,x-r/2,y-r/2,x,y-r*3/2,x+r/2,y-r/2,x,y);
    }
    static void book(int y,int hi,int lo){
        pair(()->{
            face(hi,lo,PARCH,5,y-14,18,y-13,32,y-6,32,y+16,17,y+10,5,y+9);
            line(INK,3,10,y-4,18,y-3,26,y+1);
        });
        line(GOLD,3,32,y-7,32,y+16);
    }
    static void paw(int x,int y,int r){
        face(GOLD,COPPER,PARCH,x-r,y+r/2,x-r/2,y-r/3,x,y-r/2,x+r/2,y-r/3,
            x+r,y+r/2,x+r*2/3,y+r,x,y+r*3/4,x-r*2/3,y+r);
        int toe=Math.max(3,r/3);
        dot(GOLD,x-r,y-r*3/4,toe);dot(PARCH,x,y-r,toe);dot(GOLD,x+r,y-r*3/4,toe);
    }
    static void blade(int hi,int lo){
        line(WOOD,7,10,54,25,39);
        line(GOLD,3,8,53,16,55);
        face(hi,lo,PEARL,17,37,45,9,58,6,55,19,27,47);
        flat(lo,22,42,56,8,53,19,27,45);
        line(INK,9,13,30,34,51);
        line(GOLD,5,13,30,34,51);
        dot(PARCH,10,54,4);
    }
    static void pick(){
        line(WOOD,8,9,55,42,22);line(GOLD,3,9,54,41,22);
        silver(17,6,32,9,47,17,55,32,58,47,50,36,42,25,29,14);
        line(GOLD,5,36,19,44,27);
    }
    static void hand(boolean goldHand){
        pair(()->{
            face(goldHand?GOLD:MINT,goldHand?COPPER:SEA,goldHand?PARCH:MINT,
                5,26,11,31,16,42,24,45,16,35,20,33,31,44,29,58,18,55,7,44);
        });
    }
    static void cube(int hi,int left,int right,int edge){
        face(left,right,edge,7,19,32,6,57,19,57,45,32,58,7,45);
        flat(right,32,32,56,20,56,44,32,57);
        flat(hi,8,19,32,7,56,19,32,32);
        line(edge,2.6f,8,19,32,32,56,19);line(edge,2.6f,32,32,32,57);
    }
    static void skull(int x,int y,int r){
        face(STEEL,INK,ICE,x-r,y-r/2,x-r/2,y-r,x+r/2,y-r,x+r,y-r/2,x+r,y+r/3,
            x+r*2/3,y+r/2,x+r*2/3,y+r,x-r*2/3,y+r,x-r*2/3,y+r/2,x-r,y+r/3);
        dot(GOLD,x-r/2,y,r/4);dot(GOLD,x+r/2,y,r/4);
        line(ICE,2,x,y+r*2/3,x,y+r);
    }
    static void feather(int x,int y){
        jade(x,y,x+1,y-16,x+8,y-24,x+23,y-29,x+21,y-16,x+11,y-11,x+16,y-10,x+8,y-3);
        line(PEARL,3,x-4,y+5,x+15,y-18);
    }
    static void banner(int x,int y,int hi,int lo){
        line(GOLD,4,x,y-3,x,56);
        face(hi,lo,PARCH,x,y,x+14,y+3,x+11,y+13,x+14,y+23,x,y+19);
    }

    static void draw(int n){
        switch(n){
            // 开荒。木头、锭、书、台和提灯在小图下也能看出不同的轮廓。
            case 0->{
                face(COPPER,WOOD,GOLD,9,30,30,10,44,13,54,24,54,35,32,54);
                line(PARCH,3,23,27,36,16);line(GOLD,3,33,43,49,27);
                paint(disk(21,42,15),PARCH,COPPER,GOLD);
                line(WOOD,3,16,47,14,39,20,34,28,39,26,47,21,48,19,42);
                jade(34,21,40,8,56,5,51,16);
            }
            case 1->{
                hot(6,10,23,17,32,12,41,17,58,10,53,38,42,53,32,58,22,53,11,38);
                flat(INK,10,23,29,31,27,40,15,36);flat(INK,54,23,35,31,37,40,49,36);
                pair(()->flat(PARCH,15,29,25,33,20,35));
                pair(()->flat(PARCH,18,41,27,46,25,53));
                line(PARCH,4,16,56,48,7);
            }
            case 2->{
                blaze(34,39,14);
                silver(6,40,20,29,53,29,59,43,46,54,12,54);
                flat(PEARL,9,40,21,31,52,31,42,40);
                flat(STEEL,43,41,53,32,57,42,46,52);
                line(ICE,3,9,41,43,41,46,52);
            }
            case 3->{book(40,MINT,SEA);paw(32,17,10);}
            case 4->{
                face(STEEL,INK,ICE,5,26,58,26,53,36,42,39,40,46,49,55,16,55,24,46,22,39,12,36);
                line(PARCH,4,7,27,56,27);line(GOLD,4,18,54,47,54);
                line(COPPER,6,24,22,36,11);gold(27,8,34,4,49,15,43,22);
            }
            case 5->{
                line(GOLD,5,24,17,24,8,32,5,40,8,40,17);
                gold(17,17,47,17,55,24,48,27,46,49,50,55,14,55,18,49,16,27,9,24);
                flat(WINE,19,26,45,26,42,49,22,49);
                flat(PARCH,23,43,31,28,37,33,41,44,32,49);
                line(INK,3,14,25,50,25);
            }
            // 四艺。以工具和姿态区分正面交锋、施法、借形和实战。
            case 6->{
                jade(8,15,32,5,56,15,53,38,45,48,32,59,19,48,11,38);
                flat(DEEP,32,11,49,18,47,36,41,45,32,52);
                cut(32,31,10,16,GOLD,COPPER);
                line(PARCH,3,15,20,18,34);
            }
            case 7->{
                line(GOLD,5,42,35,55,10);
                silver(13,18,33,18,35,36,11,36);
                hot(5,24,8,15,16,9,27,9,37,15,41,24);
                dot(PARCH,17,17,4);dot(PARCH,30,18,3);
                jade(5,32,59,32,53,45,42,53,22,53,11,45);
                line(GOLD,4,6,32,58,32);line(PARCH,4,21,55,43,55);
            }
            case 8->{
                violet(11,42,14,18,34,5,51,11,51,35,26,57);
                flat(PLUM,15,19,26,26,26,54,12,41);
                flat(PEARL,15,18,34,6,48,12,26,24);
                flat(GOLD,51,7,22,35,34,35,23,59,55,26,40,26);
            }
            case 9->{
                gold(6,7,25,19,32,15,39,19,58,7,54,29,58,38,46,43,32,58,18,43,6,38,10,29);
                pair(()->{
                    flat(RED,10,13,20,21,13,25);
                    flat(PARCH,8,35,27,34,32,54,19,42);
                    line(INK,5,16,29,24,33);
                });
                flat(INK,25,40,39,40,32,49);
            }
            case 10->{
                line(PARCH,6,32,9,32,55);line(COPPER,4,21,56,44,56);
                jade(10,12,48,12,58,19,48,26,10,26);
                hot(6,38,16,31,53,31,53,45,16,45);
                dot(INK,32,19,3);dot(INK,32,38,3);
            }
            case 11->{
                line(FIRE,4,9,21,26,14);line(GOLD,4,43,55,52,39);
                blade(PEARL,SKY);dot(RED,24,40,4);
            }
            // 河西。入口轨道、矿心、矿监头盔、淬火、矿车、护符匣。
            case 12->{
                face(WOOD,SHADOW,GOLD,7,56,7,22,19,10,45,10,57,22,57,56,48,56,48,26,40,20,24,20,16,26,16,56);
                line(GOLD,5,6,23,58,23);line(ICE,4,27,35,20,57);line(ICE,4,37,35,44,57);
                line(COPPER,3,24,42,40,42);line(COPPER,3,22,50,42,50);
                dot(PARCH,32,28,4);
            }
            case 13->{coal(17,20,12);coal(47,20,12);coal(32,42,16);}
            case 14->{
                face(STEEL,INK,ICE,10,26,15,14,32,9,49,14,54,26,52,47,42,53,32,58,22,53,12,47);
                gold(6,25,26,22,29,6,35,6,38,22,58,25,58,30,6,30);
                pair(()->{
                    flat(FIRE,15,33,29,36,26,41,17,39);
                    line(GOLD,3,23,45,23,50);
                });
                line(PARCH,4,32,42,32,55);
            }
            case 15->{
                line(PARCH,5,14,12,40,34);gold(25,25,42,7,54,17,37,34);
                hot(6,40,43,40,58,47,43,51,6,51);
                line(PARCH,3,8,41,44,41);
                line(GOLD,4,24,36,15,31);line(GOLD,4,49,35,56,31);line(GOLD,4,34,51,39,57);
            }
            case 16->{
                dot(GOLD,19,50,8);dot(INK,19,50,4);dot(GOLD,45,50,8);dot(INK,45,50,4);
                jade(8,27,13,13,24,16,33,7,44,16,52,15,57,27);
                gold(5,25,59,25,51,43,13,43);
                line(INK,5,5,26,59,26);line(PARCH,3,6,24,58,24);
                line(WOOD,4,20,35,44,35);
            }
            case 17->{
                face(COPPER,WOOD,GOLD,9,27,7,15,15,9,49,9,57,15,55,27);
                face(SEA,INK,MINT,6,28,58,28,54,54,10,54);
                line(GOLD,4,14,32,16,51);line(GOLD,4,50,32,48,51);
                cut(32,30,13,17,PARCH,COPPER);dot(INK,32,29,4);
            }
            // 暮色。花环和水面嵌合，庭院伏蛇用盘曲的身段保留负形。
            case 18->{
                jade(5,39,32,25,59,39,32,56);
                flat(SKY,14,39,32,31,50,39,32,48);
                pair(()->{
                    flat(MINT,21,38,10,30,7,15,17,19);
                    dot(FIRE,11,32,6);dot(PARCH,11,32,3);
                    dot(GOLD,20,48,5);
                });
                cut(32,21,12,16,ICE,BLUE);
            }
            case 19->{
                face(COPPER,WOOD,PARCH,7,42,34,14,51,31,22,56);
                line(INK,7,20,31,33,44);line(GOLD,4,20,31,33,44);
                line(GOLD,6,7,43,21,57);
                dot(GOLD,43,21,17);dot(INK,43,21,13);
                orb(43,21,10,ICE,SEA);line(MINT,4,43,47,52,41);
            }
            case 20->{
                line(MINT,12,11,47,23,53,48,53,53,46,46,39,29,38,23,31,30,21);
                line(SEA,5,10,47,23,53,48,53,53,46,46,39,29,38);
                jade(12,23,21,9,37,6,53,16,54,25,37,29,26,26);
                flat(PARCH,34,27,41,26,38,34);flat(PARCH,47,25,53,24,50,31);
                line(INK,6,27,14,35,19);dot(GOLD,33,18,2);
                line(FIRE,3,9,28,7,36);
            }
            case 21->{
                cut(32,16,12,11,ICE,SKY);cut(16,31,11,12,MINT,SEA);
                cut(48,31,11,12,ICE,SEA);cut(32,47,12,12,PEARL,JADE);
            }
            case 22->{
                face(PLUM,DEEP,LILAC,14,26,50,26,46,35,46,48,54,56,10,56,18,48,18,35);
                violet(7,25,23,14,40,5,39,14,56,25);
                line(GOLD,3,11,26,53,26);line(PARCH,4,25,34,25,40);line(PARCH,4,39,34,39,40);
                flat(INK,27,55,27,47,32,43,37,47,37,55);
                dot(MINT,49,11,5);
            }
            case 23->{
                cut(16,35,11,18,ICE,BLUE);blaze(48,53,11);
                face(PLUM,INK,LILAC,22,55,27,20,22,14,32,5,42,14,37,20,42,55);
                flat(PARCH,29,26,32,22,35,26,35,36,29,36);
                line(GOLD,4,18,55,46,55);
            }
            // 下界。与星门区分，门框取沉重的方形，明火只见于熔岩环境。
            case 24->{
                face(DUSK,INK,LILAC,10,57,10,7,54,7,54,57);
                face(PLUM,WINE,LILAC,19,53,19,16,45,16,45,53);
                flat(LILAC,29,49,24,35,35,19,32,32,40,29);
                line(FIRE,5,6,56,58,56);
                line(ICE,3,10,22,16,22);line(ICE,3,48,43,54,43);
            }
            case 25->{
                blaze(43,37,12);
                for(int i=0;i<3;i++){
                    int x=7+10*i,y=36+9*i;
                    line(RUST,9,x,y,x+24,y-24);
                    line(GOLD,6,x,y,x+24,y-24);
                    line(PARCH,2,x-1,y-2,x+22,y-25);
                }
            }
            case 26->{
                cube(COPPER,WOOD,SHADOW,GOLD);
                line(SHADOW,4,15,18,31,11,46,18,34,25,26,20,32,18);
                line(PARCH,3,9,29,25,37,16,40,27,49);
                line(COPPER,4,38,37,49,32,49,42,40,46);
            }
            case 27->{skull(17,22,12);skull(47,22,12);skull(32,42,16);}
            case 28->{
                hot(7,32,15,15,31,8,48,13,56,24,55,39,46,45,46,55,39,57,36,44,22,42,17,51,11,47);
                flat(GOLD,9,31,16,16,30,10,46,14,53,24,41,19,33,26,25,20,19,30);
                flat(PARCH,13,31,21,16,31,13,25,20,20,29);
                flat(WINE,22,28,33,32,49,25,41,38,29,36);dot(GOLD,53,50,4);
            }
            case 29->{
                face(STEEL,INK,GOLD,7,55,7,26,16,16,16,7,48,7,48,16,57,26,57,55);
                line(PARCH,4,12,17,52,17);line(COPPER,5,6,54,58,54);
                flat(INK,14,51,14,34,24,25,40,25,50,34,50,51);
                blaze(32,52,11);
            }
            // 灾变。以各地地标、战场和战旗区分几种首领组合。
            case 30->{
                dot(FIRE,41,19,14);
                gold(5,51,29,10,58,51);
                flat(WOOD,29,13,56,50,38,50);
                line(PARCH,3,13,40,34,40);line(PARCH,3,20,29,32,29);
                flat(INK,23,51,23,44,30,37,37,44,37,51);
                line(GOLD,4,6,55,57,55);
            }
            case 31->{
                jade(5,54,11,40,18,34,17,22,26,13,42,9,54,17,58,31,51,37,45,26,34,24,27,34,36,45,54,50,57,55);
                flat(PEARL,10,42,15,30,27,16,42,10,53,18,41,16,29,22,27,31,22,25);
                flat(ICE,6,55,23,40,37,48,51,52,56,55);
                line(GOLD,5,41,26,35,38,43,37,38,50);
            }
            case 32->{
                blaze(20,52,14);
                blade(GOLD,RED);
                line(PARCH,3,42,39,52,30);line(FIRE,4,50,46,57,38);
            }
            case 33->{
                for(int i=0;i<4;i++){
                    int x=10+14*i;
                    line(i==0||i==3?ICE:STEEL,6,x,9,x,55);
                }
                line(PEARL,4,6,14,57,14);line(PEARL,4,6,50,57,50);
                gold(17,28,23,26,25,19,32,22,39,19,41,26,48,28,45,36,47,42,39,43,32,47,25,43,17,42,19,35);
                dot(INK,32,33,8);dot(FIRE,32,33,4);
            }
            case 34->{
                gold(7,20,22,14,40,22,55,16,59,48,42,55,23,47,5,54);
                flat(PARCH,8,21,22,15,22,46,6,52);
                flat(WOOD,22,15,40,23,42,54,22,46);
                line(SEA,4,13,42,18,36,26,37,35,33,41,33);
                line(INK,4,41,34,41,8);hot(41,6,58,11,41,20);
            }
            case 35->{
                banner(7,20,MINT,SEA);banner(43,20,ICE,BLUE);banner(25,9,GOLD,RED);
                line(PARCH,3,6,55,57,55);
            }
            // 集结。印牌、罗盘、护符、百兽、行囊和号角。
            case 36->{
                face(JADE,SEA,ICE,5,15,29,7,44,23,43,47,27,55,12,43);
                gold(18,16,44,8,58,21,54,48,35,57,20,44);
                flat(RUST,25,22,41,16,51,25,48,43,35,50,26,41);
                gold(29,33,38,22,45,32,36,44);
            }
            case 37->{
                line(GOLD,6,10,25,17,15,31,10,47,16,54,29,53,43,43,52,28,55);
                flat(PARCH,5,37,6,12,24,28);
                face(RED,PARCH,PARCH,44,19,37,38,17,48,26,27);
                flat(MINT,18,47,26,28,36,37);dot(INK,31,33,4);
            }
            case 38->{
                line(GOLD,4,6,12,58,12);
                for(int i=0;i<4;i++){
                    int x=11+i*14,y=i==0||i==3?28:41;
                    line(PARCH,3,x,12,x,y);
                    cut(x,y,6,11,i%2==0?MINT:GOLD,i%2==0?SEA:RED);
                }
                line(GOLD,4,8,7,8,17);line(GOLD,4,56,7,56,17);
            }
            case 39->{
                pair(()->{
                    line(GOLD,5,24,29,17,17,18,7);line(PARCH,4,17,19,9,16,6,9);
                    jade(25,28,5,23,12,37,26,40);
                });
                gold(18,33,25,25,39,25,46,33,38,53,32,58,26,53);
                pair(()->line(INK,4,22,35,27,39));
                dot(INK,32,50,4);
            }
            case 40->{
                line(GOLD,5,15,26,15,14,32,8,43,15,43,27);
                face(WOOD,SHADOW,GOLD,8,21,50,21,55,51,49,56,13,56,7,51);
                flat(COPPER,10,24,48,24,45,33,31,39,14,34);
                line(PARCH,3,11,33,30,40,48,32);
                cut(28,40,7,10,MINT,SEA);feather(35,34);
            }
            case 41->{
                hot(29,30,48,29,49,50,42,44,39,58,30,48);
                gold(6,35,17,37,29,30,39,15,53,30,50,40,35,45,18,45,6,39);
                flat(WOOD,12,40,25,39,41,30,44,36,34,42,21,43);
                jade(28,19,37,8,57,29,48,38);
                line(PARCH,4,33,12,53,33);line(MINT,4,48,11,54,6);
            }
            // 末地。眼、门、异域钟、龙首、浮堡、裂卵。
            case 42->{
                face(MINT,SEA,MINT,5,32,19,17,32,11,45,17,59,32,45,47,32,53,19,47);
                dot(DEEP,32,32,18);dot(GOLD,32,32,13);
                flat(INK,32,18,39,32,32,46,25,32);dot(PEARL,24,24,4);
            }
            case 43->{
                face(MINT,SEA,MINT,5,28,32,11,59,28,59,39,32,54,5,39);
                flat(DEEP,32,44,58,29,58,38,32,53);
                flat(INK,10,28,32,15,54,28,32,41);
                dot(LILAC,32,28,5);dot(PEARL,43,28,2);dot(PEARL,22,29,2);
                for(int i=0;i<4;i++){
                    int x=i%2==0?18:46,y=i<2?20:36;
                    cut(x,y,6,7,GOLD,JADE);
                }
            }
            case 44->{
                line(GOLD,5,32,7,32,16);dot(FIRE,32,52,6);
                gold(18,25,22,17,32,12,42,17,46,25,48,37,55,47,9,47,16,37);
                pair(()->violet(21,30,7,18,10,34,20,39));
                line(RUST,4,15,42,49,42);line(PARCH,4,24,25,22,35);
            }
            case 45->{
                violet(10,7,30,17,44,13,57,21,55,33,37,35,30,45,42,44,52,51,17,55,8,40,19,27);
                flat(DUSK,15,51,9,40,25,29,33,33,22,44);
                flat(PARCH,10,5,28,12,38,25,22,19);
                flat(PEARL,45,34,51,34,48,42);
                line(INK,6,32,23,43,27);dot(MINT,40,26,3);
                line(LILAC,3,13,31,6,23);
            }
            case 46->{
                violet(6,13,16,6,26,13,22,21,22,47,10,47,10,21);
                violet(38,13,48,6,58,13,54,21,54,47,42,47,42,21);
                line(MINT,4,16,19,16,25);line(MINT,4,48,19,48,25);
                face(PLUM,INK,LILAC,7,36,15,30,24,34,32,26,40,34,49,30,57,36,52,49,42,49,32,58,22,49,12,49);
                flat(MINT,26,48,26,40,32,34,38,40,38,48);
            }
            case 47->{
                face(DUSK,INK,LILAC,13,35,21,14,32,6,43,14,51,35,49,47,40,56,24,56,15,47);
                flat(LILAC,18,31,24,15,32,11,28,23);
                flat(GOLD,37,11,26,34,34,34,26,54,45,26,35,29);
                line(MINT,3,13,39,6,33);line(MINT,3,51,39,58,33);
            }
            // 百炼。水晶的四角、八方向、成列的藏品、灵书、四艺和信标。
            case 48->{
                line(ICE,4,9,15,32,5,55,15,55,49,32,59,9,49,9,15);
                line(LILAC,3,9,15,32,30,55,15);line(LILAC,3,9,49,32,33,55,49);
                cut(32,32,15,21,LILAC,PLUM);
                flat(PARCH,25,27,32,18,39,27,32,41);
            }
            case 49->{
                var saved=g.getTransform();
                for(int i=0;i<8;i++){
                    if(i%2==0)jade(25,21,32,4,39,21,32,31);
                    else gold(27,19,32,10,37,19,32,30);
                    g.rotate(Math.PI/4,32,32);
                }
                g.setTransform(saved);dot(INK,32,32,13);orb(32,32,9,PARCH,RED);
            }
            case 50->{
                face(WOOD,SHADOW,GOLD,7,12,57,12,57,56,7,56);
                line(PARCH,5,6,12,58,12);line(PARCH,4,6,54,58,54);
                line(COPPER,4,8,33,56,33);line(GOLD,3,21,6,43,6);
                for(int i=0;i<8;i++){
                    boolean warm=i%3==0;
                    cut(14+12*(i%4),23+20*(i/4),5,7,warm?GOLD:MINT,warm?RED:JADE);
                }
            }
            case 51->{
                book(41,LILAC,PLUM);
                pair(()->{
                    jade(32,26,22,13,6,7,11,18,18,22,13,22,17,27,27,28);
                });
                cut(32,18,7,13,PARCH,GOLD);
            }
            case 52->{
                line(COPPER,7,13,53,48,16);
                line(MINT,6,51,52,17,16);
                silver(6,9,14,7,28,21,22,27,8,17);
                cut(48,16,10,11,LILAC,DUSK);
                orb(14,50,8,PARCH,COPPER);
                jade(38,47,43,40,55,40,59,48,52,58,44,57);
                dot(INK,32,32,11);paw(32,32,6);
            }
            case 53->{
                flat(SEA,25,7,39,7,40,42,24,42);
                line(ICE,5,32,6,32,35);
                pair(()->line(GOLD,4,9,17,17,25));
                jade(6,54,13,43,20,43,20,36,45,36,45,43,52,43,58,54);
                cut(32,31,12,15,PEARL,JADE);
                line(PARCH,3,13,46,51,46);line(GOLD,4,6,55,58,55);
            }
            // 终焉。裂界的齿环、结盟的紫颂果、星门、珍珠与紫晶、龙皇。
            case 54->{
                line(PLUM,12,40,24,51,33,50,45,39,53,19,53,9,45);
                line(LILAC,3,45,18,56,33,54,46,41,57,18,57);
                line(INK,4,43,45,49,52);line(INK,4,28,46,26,57);
                violet(6,19,17,7,33,6,45,16,45,32,34,43,17,43,6,33);
                dot(INK,25,24,15);
                flat(PARCH,14,15,25,13,20,23);flat(PARCH,31,12,38,21,29,21);
                flat(PARCH,13,29,24,28,21,37);flat(PARCH,31,25,39,29,29,36);
            }
            case 55->{
                line(MINT,5,26,28,33,13,43,7);
                flat(JADE,33,17,19,14,14,5,26,6);
                orb(22,24,10,LILAC,DUSK);orb(40,19,10,LILAC,PLUM);orb(34,33,10,LILAC,DUSK);
                gold(6,35,17,36,25,42,43,42,54,34,59,37,47,51,32,56,19,53,6,49);
                line(PARCH,3,20,43,34,46,42,45);
            }
            case 56->{
                pair(()->{
                    violet(6,55,9,23,24,7,24,19,18,30,18,55);
                    line(ICE,4,6,55,23,55);
                });
                flat(MINT,32,6,36,24,51,31,36,36,32,56,28,36,13,31,28,25);
                flat(PEARL,32,21,39,31,32,40,25,31);
            }
            case 57->{
                orb(33,25,18,MINT,DEEP);dot(SEA,36,27,9);dot(PEARL,27,19,5);
                hot(6,31,14,44,21,23,26,42,34,50,43,42,50,21,57,15,54,44,42,57,20,56);
                flat(GOLD,23,37,31,46,41,35,38,48,32,54,25,48);
            }
            case 58->{
                hand(true);
                violet(20,25,23,13,39,5,45,17,36,34,31,40);
                flat(PEARL,24,15,38,7,32,20,22,24);
                flat(PLUM,32,21,42,16,31,37);
                line(MINT,3,14,10,18,16);line(MINT,3,51,9,48,16);
            }
            case 59->{
                pair(()->{
                    gold(24,21,14,16,5,7,7,24,20,34);
                    hot(12,27,22,15,32,22,32,57,22,50,17,38,6,40);
                    flat(INK,13,26,29,31,27,39,19,35);
                    flat(PARCH,17,30,27,33,23,35);
                    flat(PARCH,18,41,24,44,24,53);
                });
                cut(32,16,8,12,GOLD,COPPER);flat(WINE,26,45,38,45,32,57);
            }
            // 万界。五王冠、叠影、双镐、归刃、双途与峰顶。
            case 60->{
                gold(5,19,17,27,19,12,27,23,32,6,37,23,45,12,47,27,59,19,52,50,12,50);
                flat(RUST,11,34,22,39,32,30,42,39,53,34,50,46,14,46);
                cut(32,39,7,10,MINT,SEA);
                line(PARCH,5,14,54,50,54);
            }
            case 61->{
                violet(6,9,21,15,41,8,38,33,23,49,9,34);
                flat(INK,10,20,22,25,17,31,12,29);
                jade(22,20,42,26,58,18,55,43,41,57,25,45);
                flat(INK,26,31,39,35,34,41,29,39);
                flat(INK,42,35,54,30,51,39,46,41);
                line(PARCH,3,36,47,45,47);
            }
            case 62->{
                pair(()->pick());
                coal(32,36,12);
            }
            case 63->{
                flat(PLUM,6,31,9,16,36,6,20,16);
                flat(JADE,30,58,49,44,59,27,55,47);
                blade(MINT,SEA);
                line(PEARL,3,29,43,52,20);
                cut(23,41,5,7,LILAC,PLUM);
            }
            case 64->{
                hot(6,40,9,19,21,5,20,24,31,38,24,56,14,53,20,43,13,31);
                jade(58,40,55,19,43,5,44,24,33,38,40,56,50,53,44,43,51,31);
                flat(PARCH,32,5,38,29,32,39,26,29);
                dot(PEARL,32,51,5);
            }
            case 65->{
                dot(GOLD,32,22,17);dot(FIRE,32,23,13);
                pair(()->line(PARCH,3,7,22,11,22));
                jade(4,55,15,31,21,37,32,14,43,37,50,29,60,55);
                flat(PEARL,21,38,32,15,43,38,34,31,30,36,28,31);
                flat(SEA,12,54,21,42,26,48,33,40,39,46,46,39,55,54);
                line(GOLD,4,6,56,58,56);
            }
            // 旧图记第 2 号的无状态替代，切面上只有青金与金脉。
            case 66->{
                cube(0x71d3ff,0x376dc0,0x203b80,ICE);
                flat(0x347bc9,16,19,32,11,49,19,33,27);
                flat(GOLD,22,19,31,14,40,17,33,19,28,23);
                flat(GOLD,12,27,20,31,20,37,25,40,25,46,17,41,17,36,12,34);
                flat(ICE,36,37,43,33,43,43,38,46);flat(GOLD,46,29,52,26,52,32,47,35);
            }
            default->throw new IllegalArgumentException("没有图记 "+n);
        }
    }

    static BufferedImage sheet(){
        var atlas=new BufferedImage(1024,320,BufferedImage.TYPE_INT_ARGB);
        for(int n=0;n<=66;n++){
            var tile=atlas.getSubimage(n%16*64,n/16*64,64,64);
            g=tile.createGraphics();
            try{
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
                draw(n);
            }finally{g.dispose();}
            // 防止图记碰到分格线。透明边可避免游戏线性采样串色。
            int covered=0;
            for(int y=0;y<64;y++)for(int x=0;x<64;x++){
                int alpha=tile.getRGB(x,y)>>>24;
                if(alpha!=0&&(x<2||y<2||x>=62||y>=62))throw new AssertionError("图记触碰边缘 "+n);
                if(alpha>=128)covered++;
            }
            if(covered<640)throw new AssertionError("图记面积过小 "+n);
        }
        return atlas;
    }
    public static void main(String[] args)throws IOException{
        if(args.length>1)throw new IllegalArgumentException("无参只校验，或指定一个新 PNG 文件名");
        BufferedImage atlas=sheet();
        if(args.length==1){
            Path target=Path.of(args[0]);
            if(!target.getFileName().toString().endsWith(".png"))throw new IllegalArgumentException("输出须为 PNG");
            var rows=Files.readAllLines(Path.of("resources","expedition.tsv"),StandardCharsets.UTF_8);
            if(rows.size()!=ORDER.length)throw new IOException("主线节点数不符");
            for(int i=0;i<ORDER.length;i++){
                if(!ORDER[i].equals(rows.get(i).split("[|]",3)[1]))throw new IOException("主线顺序变化 "+i+" "+ORDER[i]);
            }
            ImageIO.setUseCache(false);
            var buffer=new ByteArrayOutputStream();
            if(!ImageIO.write(atlas,"png",buffer))throw new IOException("没有 PNG 编码器");
            Files.write(target,buffer.toByteArray(),StandardOpenOption.CREATE_NEW);
        }
        System.out.println("QuestMainSheet OK 66 个主线节点和 1 个青金块");
    }
    private QuestMainSheet(){}
}
