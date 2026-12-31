package fanshen.mine;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import javax.imageio.ImageIO;

/**
 * 行卷中的异种解剖图、野外观察图和小动作符。每格 64 点，以缩到 12 点仍能看出剪影为准。
 * 无参仅在内存绘制和检查。离线制图需显式给出尚不存在的 quest_entities.png 路径。
 */
public final class QuestEntitySheet {
    private static final int INK=0x112733,DEEP=0x17394b,WHITE=0xffefc7,GOLD=0xffce6a,
        CLAY=0xe78446,RUST=0xa44836,RED=0xe85c4d,BLUSH=0xffaa83,ICE=0xa3eaff,
        MINT=0x77e2c1,TEAL=0x298f89,BLUE=0x4798bf,VIOLET=0xa688dd,
        PLUM=0x6a4789,SLATE=0x637989,FUR=0xbf8656,SAND=0xe5b980;
    final BufferedImage sheet=new BufferedImage(1024,512,BufferedImage.TYPE_INT_ARGB);
    private Graphics2D g;

    private static Color c(int rgb){return new Color(rgb);}
    private static Path2D path(int...xy){
        Path2D p=new Path2D.Double();
        p.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i],xy[i+1]);
        return p;
    }
    private void fill(Shape s,int color){g.setColor(c(color));g.fill(s);}
    private void edge(Shape shape,int color,float thick){
        g.setStroke(new BasicStroke(thick,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(c(color));g.draw(shape);
    }
    private void flat(int color,int...xy){fill(path(xy),color);}
    private void line(int color,float thick,int...xy){edge(path(xy),color,thick);}
    private void coat(Shape shape,int light,int dark){
        var b=shape.getBounds2D();
        g.setPaint(new GradientPaint(0,(float)b.getMinY(),c(light),0,(float)b.getMaxY(),c(dark)));
        g.fill(shape);edge(shape,INK,2.6f);
    }
    private void gem(int light,int dark,int...xy){
        var s=path(xy);s.closePath();coat(s,light,dark);
    }
    private void oval(int light,int dark,int x,int y,int w,int h){
        coat(new Ellipse2D.Double(x,y,w,h),light,dark);
    }
    private void dot(int color,int x,int y,int r){fill(new Ellipse2D.Double(x-r,y-r,r*2,r*2),color);}
    private void tube(int col,int width,int...xy){
        line(INK,width+5,xy);line(col,width,xy);
    }
    private void pair(Runnable draw){
        draw.run();
        var before=g.getTransform();
        g.translate(64,0);g.scale(-1,1);draw.run();g.setTransform(before);
    }
    private void shine(int x,int y,int r){
        flat(WHITE,x-r,y,x-2,y-2,x,y-r,x+2,y-2,x+r,y,x+2,y+2,x,y+r,x-2,y+2);
    }
    private void eye(int x,int y,int color){
        dot(INK,x,y,5);dot(color,x,y,3);dot(WHITE,x-1,y-1,1);
    }
    private void coil(int col){
        tube(col,10,9,48,22,54,41,51,52,40,54,25,47,13,34,10,23,17,23,29,32,34,40,28,39,23);
    }

    // 按 QuestSymbols.part 的顺序。人体与兽肢都用示意符号，不表现断面或伤口。
    private void organ(int id){
        switch(id){
            case 0 -> { // 眼球
                gem(WHITE,SAND,3,32,16,17,32,12,48,17,61,32,48,46,32,51,16,46);
                oval(MINT,TEAL,18,15,28,33);
                flat(INK,32,17,38,33,32,46,26,33);dot(WHITE,25,24,4);
            }
            case 1 -> { // 小腿
                gem(ICE,BLUE,16,9,44,10,46,20,38,40,40,54,26,58,22,38,13,23);
                gem(GOLD,FUR,13,9,31,4,48,10,45,21,30,26,15,20);
                line(WHITE,4,31,29,33,48);line(DEEP,4,22,26,27,43);
            }
            case 2 -> { // 手掌
                for(int i=0;i<4;i++){
                    int x=14+10*i;
                    tube(SAND,7,x,31,x-2,new int[]{18,11,7,13}[i]);
                }
                tube(SAND,9,45,39,56,27);
                gem(WHITE,CLAY,9,28,47,27,49,40,39,55,20,57,10,42);
                line(RUST,4,19,37,31,35,39,41);
            }
            case 3 -> { // 带指环的单指
                gem(WHITE,BLUSH,19,58,16,47,29,11,36,5,45,8,48,16,35,54,30,59);
                gem(GOLD,CLAY,19,29,43,37,40,47,16,39);
                dot(INK,29,38,7);dot(MINT,29,38,4);
                line(WHITE,5,39,13,36,21);
            }
            case 4 -> { // 甲壳
                gem(MINT,TEAL,9,14,31,4,54,14,60,36,45,55,32,60,18,55,4,36);
                gem(GOLD,CLAY,32,13,45,23,40,40,24,40,19,23);
                pair(()->{line(INK,3,20,23,8,20);line(INK,3,24,39,16,50);});
                line(INK,3,32,42,32,58);
            }
            case 5 -> { // 大腿
                gem(BLUSH,RUST,15,11,27,5,43,10,51,26,44,45,31,52,20,37,12,24);
                line(WHITE,5,22,14,23,25,30,36);
                gem(GOLD,FUR,26,46,44,37,50,48,37,59,26,56);
                line(RUST,3,37,14,43,26,39,35);
            }
            case 6 -> { // 足印
                gem(WHITE,CLAY,19,57,18,46,24,36,17,29,21,21,38,21,45,28,45,37,34,42,32,54,27,59);
                for(int i=0;i<4;i++)dot(i==0?WHITE:GOLD,16+i*11,9+i*2,6-i);
                line(WHITE,4,25,29,32,31,38,29);
            }
            case 7 -> { // 前臂与腕箍
                gem(BLUSH,CLAY,5,44,12,30,32,23,49,10,56,21,41,40,24,53,12,54);
                gem(MINT,TEAL,31,19,43,11,56,28,47,39);
                line(WHITE,4,12,41,29,31);
                line(INK,3,37,18,48,32);
            }
            case 8 -> { // 尾
                coil(CLAY);gem(WHITE,GOLD,20,47,9,39,3,44,8,57,20,58);
                line(WHITE,4,46,17,50,26,48,34);
            }
            case 9 -> { // 羽翼
                gem(WHITE,BLUE,4,39,14,26,29,23,59,4,56,21,44,31,53,30,42,43,30,45,35,49,21,56,7,52);
                line(TEAL,4,14,40,30,34,46,23);line(WHITE,4,14,31,29,27,49,15);
            }
            case 10 -> { // 大臂
                gem(BLUSH,RUST,8,24,14,12,28,8,41,15,45,27,56,40,53,52,40,56,24,42,13,39);
                gem(GOLD,CLAY,9,31,7,20,17,8,30,6,41,19,29,18,17,29);
                line(WHITE,4,27,28,34,38,44,43);
            }
            case 11 -> { // 颈部
                gem(SAND,FUR,22,7,42,7,43,33,57,46,48,56,16,56,7,46,21,33);
                for(int j=0;j<3;j++)line(j==2?GOLD:ICE,5,19,16+9*j,32,19+9*j,45,16+9*j);
                flat(RUST,21,44,43,44,32,54);
            }
            case 12 -> { // 心脏
                gem(BLUSH,RED,5,23,12,11,23,9,32,18,42,9,54,12,59,25,52,39,32,57,12,38);
                line(WHITE,4,10,32,22,32,26,24,33,40,39,29,43,32,55,32);
                dot(WHITE,17,18,3);
            }
            case 13 -> { // 肝
                gem(BLUSH,RUST,5,27,11,14,31,11,53,20,60,28,50,36,34,37,18,51,8,48);
                line(INK,4,31,13,31,31,25,36);
                oval(MINT,TEAL,33,35,11,17);line(WHITE,4,12,24,17,19,24,18);
            }
            case 14 -> { // 胃
                tube(BLUSH,8,33,7,33,21,40,26);
                tube(BLUSH,8,28,41,13,44,10,55);
                gem(WHITE,CLAY,24,42,31,35,28,23,40,15,52,18,58,31,52,46,37,52,25,48,15,42);
                line(RUST,4,34,43,44,39,49,29);
            }
            case 15 -> { // 肺
                pair(()->gem(ICE,BLUE,24,15,14,19,7,35,5,51,11,56,26,51,28,27));
                tube(WHITE,5,32,6,32,24);pair(()->line(WHITE,4,32,23,19,33,15,42));
            }
            case 16 -> { // 肠道
                tube(CLAY,8,12,39,10,17,18,10,47,10,54,17,53,46,45,54,33,53,33,59);
                tube(BLUSH,6,14,45,25,45,41,43,41,34,23,34,23,23,42,23);
            }
            case 17 -> { // 整臂，握拳
                gem(SAND,CLAY,7,13,23,10,32,35,42,24,55,29,53,45,35,56,23,55,13,38);
                gem(ICE,TEAL,35,14,45,6,56,10,60,22,54,31,42,30,35,23);
                line(WHITE,3,44,14,50,22,56,19);line(INK,4,18,33,26,29);
                line(WHITE,4,12,17,16,26);
            }
            case 18 -> { // 头颅
                gem(WHITE,FUR,14,13,31,5,47,10,53,30,45,38,42,52,32,59,21,52,18,39,11,33);
                pair(()->flat(INK,15,24,28,28,26,36,20,36));
                flat(INK,27,45,37,45,32,50);line(GOLD,4,19,15,31,10,44,14);
            }
            case 19 -> { // 颌
                gem(RED,RUST,5,19,21,10,32,15,44,10,59,19,51,43,34,55,18,49);
                flat(INK,10,23,54,23,43,41,23,41);
                pair(()->flat(WHITE,14,21,25,21,23,37));
                flat(BLUSH,18,42,33,36,45,43,33,48);
            }
            case 20 -> { // 躯干
                gem(ICE,TEAL,4,16,22,7,32,15,42,7,60,16,48,30,44,53,32,58,19,53,15,30);
                pair(()->{line(DEEP,4,14,21,28,27);line(WHITE,3,20,35,28,38);});
                line(INK,4,32,23,32,50);dot(GOLD,32,23,4);
            }
            case 21 -> { // 外皮
                gem(SAND,CLAY,6,12,16,5,25,15,39,15,48,5,58,12,48,24,48,40,57,51,47,58,37,50,26,50,15,58,6,51,16,40,16,24);
                flat(WHITE,19,23,31,26,41,20,37,35,26,42,22,34);
                line(RUST,3,17,15,22,20);line(RUST,3,39,45,45,39);
            }
            case 22 -> { // 触腕
                gem(VIOLET,PLUM,10,57,23,38,13,19,18,8,36,5,50,12,54,28,44,35,35,28,43,23,36,15,28,21,40,39,37,56);
                dot(WHITE,21,49,4);dot(BLUSH,27,38,4);dot(WHITE,22,25,3);
            }
            case 23 -> { // 鳃
                gem(MINT,BLUE,3,34,19,15,44,7,60,13,50,32,60,49,44,55,23,51);
                for(int i=0;i<3;i++)line(DEEP,4,23+i*10,22,18+i*10,33,23+i*10,44);
                line(WHITE,3,20,16,42,10);
            }
            default -> throw new IllegalArgumentException("未绘部位 "+id);
        }
    }

    // 正面兽首共用眼线。角、鬃、耳、吻部都按物种独立勾轮廓。
    private void face(int top,int low){
        gem(top,low,8,20,19,13,44,13,56,20,53,43,39,56,26,56,10,43);
        pair(()->{flat(top,12,25,27,18,21,28);eye(21,32,WHITE);});
    }
    private void snout(int color,int dark,int width){
        oval(color,dark,32-width/2,37,width,18);
        pair(()->dot(INK,32-width/5,45,3));
    }
    private void nose(){
        gem(INK,DEEP,23,39,41,39,32,48);line(INK,3,32,47,32,52);
    }
    private void ears(int col,int in){
        pair(()->{
            gem(col,in,7,27,5,7,14,9,26,21);
            flat(BLUSH,10,14,19,21,11,24);
        });
    }
    private void antlers(int color){
        pair(()->{
            line(INK,9,22,23,9,11,10,5);
            line(color,5,22,23,9,11,10,5);
            line(color,4,17,16,21,6);line(color,4,12,14,4,15);
        });
    }
    private void beast(int id){
        switch(id){
            case 32 -> { // 牛
                pair(()->gem(WHITE,SAND,17,25,5,18,4,7,12,12,25,14));
                face(SAND,FUR);
                flat(WHITE,16,16,30,14,33,25,24,23,17,29);
                flat(DEEP,36,14,48,17,52,27,45,23,37,29);
                snout(BLUSH,FUR,33);
            }
            case 33,56 -> { // 兔子与垂耳侏儒兔
                boolean dwarf=id==56;
                pair(()->{
                    if(dwarf){
                        gem(FUR,SAND,23,23,11,13,5,21,5,41,12,39);
                        line(BLUSH,4,12,22,9,32);
                    }else{
                        gem(WHITE,BLUSH,14,30,10,9,16,3,23,7,26,25);
                        line(RED,4,17,11,21,23);
                    }
                });
                oval(dwarf?SAND:WHITE,dwarf?FUR:0xe9cac8,12,21,40,37);
                pair(()->{eye(22,36,WHITE);dot(WHITE,26,48,6);});
                flat(RED,26,42,38,42,32,49);
            }
            case 34 -> { // 村民
                gem(SAND,FUR,13,9,51,9,50,49,36,57,17,50);
                flat(FUR,14,10,35,10,17,24);
                line(INK,6,16,24,48,24);pair(()->dot(MINT,22,31,4));
                gem(BLUSH,RUST,28,28,36,28,40,50,26,50);
            }
            case 35 -> { // 铁傀儡
                gem(WHITE,SLATE,6,13,56,9,58,44,44,55,18,55,6,46);
                flat(TEAL,8,14,22,12,19,22,14,23,12,37);
                pair(()->{line(DEEP,8,13,29,25,29);dot(RED,20,29,3);});
                gem(WHITE,SLATE,27,22,38,21,39,46,26,47);
                line(INK,3,26,51,40,51);
            }
            case 36,46,64,75,76 -> fish(id);
            case 37,55,58 -> { // 猪、野猪、猪灵
                int top=id==37?0xffc8b8:id==55?SAND:CLAY,low=id==37?0xe57b79:id==55?0x6b4536:FUR;
                if(id==55)gem(DEEP,FUR,17,21,13,10,24,12,31,3,38,12,49,9,46,23);
                pair(()->{if(id==58)gem(SAND,RUST,21,16,3,13,6,33,15,30);
                    else gem(top,low,9,25,7,8,23,13,25,23);});
                face(top,low);snout(id==55?FUR:BLUSH,id==55?RUST:RED,26);
                if(id!=37)pair(()->gem(WHITE,GOLD,21,53,11,49,8,34,16,42,22,44));
                if(id==58)oval(GOLD,CLAY,42,48,9,11);
            }
            case 38,54 -> { // 绵羊和大角羊
                for(int i=0;i<8;i++){
                    double a=i*Math.PI/4;
                    dot(id==38?WHITE:SAND,32+(int)(17*Math.cos(a)),31+(int)(16*Math.sin(a)),12);
                }
                gem(id==38?SAND:FUR,RUST,16,24,22,19,32,23,43,19,48,25,43,52,32,58,20,52);
                pair(()->eye(23,34,ICE));nose();
                if(id==54)pair(()->{
                    tube(GOLD,7,22,21,13,13,6,19,6,33,13,37,15,30);
                    line(FUR,3,17,20,20,16);
                });
            }
            case 39,40,81 -> { // 狼、狐狸、寒冬狼
                int col=id==40?CLAY:id==81?ICE:0xb8cbd0;
                ears(col,DEEP);
                gem(col,id==40?RUST:SLATE,6,26,19,16,32,18,46,16,58,28,51,41,32,57,13,42);
                pair(()->{
                    flat(id==81?MINT:WHITE,7,33,24,37,32,47,32,57,16,47);
                    line(INK,6,14,27,25,32);
                    dot(id==40?GOLD:ICE,22,30,2);
                });
                if(id==81)gem(ICE,BLUE,24,14,32,4,40,14,32,29);
                nose();
            }
            case 41,70 -> { // 山羊与瞪羚
                boolean goat=id==41;
                pair(()->{
                    if(goat)gem(SAND,FUR,13,29,6,20,6,9,13,6,21,21);
                    else tube(DEEP,5,25,21,16,12,17,4);
                    gem(WHITE,CLAY,21,24,4,21,17,35);
                });
                gem(goat?WHITE:GOLD,goat?SLATE:FUR,17,19,32,14,47,19,45,33,36,53,28,53,19,33);
                pair(()->eye(24,30,MINT));
                if(goat)flat(WHITE,24,46,40,46,31,61);
                else pair(()->line(INK,3,23,34,28,42));
                line(INK,4,28,44,36,44);
            }
            case 42 -> { // 蜜蜂
                pair(()->{
                    oval(ICE,MINT,3,9,24,21);
                    line(DEEP,4,26,19,22,8);
                    dot(GOLD,21,7,3);
                });
                gem(GOLD,CLAY,8,24,21,16,43,16,56,25,51,45,32,57,13,45);
                pair(()->{eye(19,29,WHITE);line(INK,3,20,52,12,57);});
                line(INK,6,14,39,50,39);flat(INK,21,49,43,49,32,57);
            }
            case 43,68,69 -> { // 骆驼、骡、羊驼
                int top=id==43?GOLD:id==68?SLATE:WHITE;
                pair(()->gem(top,id==68?DEEP:FUR,16,25,11,id==43?11:4,22,8,27,20));
                gem(top,id==68?0x574844:FUR,12,22,22,13,42,13,52,22,46,49,37,57,24,57,17,48);
                if(id==68){flat(WHITE,26,14,38,14,32,37);line(RED,4,15,34,48,34);}
                if(id==69)for(int x=18;x<=46;x+=7)dot(WHITE,x,16,7);
                pair(()->eye(22,28,WHITE));
                snout(id==69?WHITE:SAND,id==68?SLATE:FUR,id==43?38:26);
                if(id==43)line(INK,3,32,45,31,50,25,52);
            }
            case 44,51 -> { // 鱿鱼
                int col=id==44?0x8a77a8:MINT;
                for(int j=0;j<4;j++){
                    int x=13+j*12;
                    tube(col,5,x,32,x+4,46,x-2,55);
                }
                gem(id==44?SLATE:ICE,id==44?PLUM:TEAL,8,13,32,5,56,13,50,38,14,38);
                pair(()->eye(21,26,id==44?GOLD:WHITE));
                if(id==51){shine(31,15,8);shine(51,40,6);}
            }
            case 45 -> { // 蝙蝠
                pair(()->gem(VIOLET,DEEP,29,34,14,18,3,12,6,41,13,37,17,49,22,42,27,54));
                gem(SLATE,PLUM,19,34,17,12,29,23,35,23,47,12,45,34,38,47,32,54,24,46);
                pair(()->dot(GOLD,26,32,3));
                flat(WHITE,27,38,36,38,31,46);
            }
            case 47,53 -> { // 驼鹿与鹿
                if(id==47)pair(()->gem(GOLD,SAND,19,27,6,20,3,8,12,13,16,4,21,16,27,9,26,24));
                else antlers(GOLD);
                gem(SAND,FUR,15,25,31,16,49,25,43,44,32,57,21,45);
                pair(()->eye(24,32,GOLD));
                if(id==47)snout(FUR,0x7d4b33,32);
                else{line(WHITE,3,32,20,32,33);nose();}
            }
            case 48,52,59,60,61,65 -> bird(id);
            case 49 -> { // 浣熊
                ears(SLATE,INK);
                face(0xc1d2cb,SLATE);
                pair(()->{flat(DEEP,8,26,31,31,23,41,9,36);eye(20,32,GOLD);});
                flat(WHITE,19,41,32,33,45,41,32,54);nose();
            }
            case 50 -> { // 臭鼬，白纹蓬尾
                gem(SLATE,DEEP,18,36,4,25,6,11,20,4,42,7,58,22,56,48,42,58,24,53);
                flat(WHITE,8,15,25,8,44,12,54,27,49,40,46,26,31,17,18,19);
                oval(SLATE,INK,6,24,35,31);line(WHITE,6,19,26,29,33);
                dot(GOLD,16,39,3);dot(BLUSH,8,46,4);
            }
            case 57 -> { // 炽足兽
                pair(()->{tube(SLATE,5,20,41,15,58);line(WHITE,3,11,21,4,17,7,32);});
                gem(CLAY,RUST,9,10,55,10,58,42,6,42);
                pair(()->eye(20,23,ICE));
                line(INK,4,22,36,32,32,42,36);
            }
            case 62 -> { // 海龟
                pair(()->{
                    gem(MINT,TEAL,18,18,4,21,6,40,16,30);
                    gem(MINT,TEAL,20,42,11,53,21,56,27,45);
                });
                oval(MINT,TEAL,23,3,18,18);oval(0xa3c977,TEAL,13,15,38,38);
                gem(GOLD,FUR,32,20,45,30,39,44,25,44,19,30);
                line(TEAL,3,21,30,42,30);
            }
            case 63 -> { // 海豚
                gem(ICE,BLUE,4,30,13,28,19,16,35,12,43,4,46,17,56,25,54,41,59,53,46,49,38,56,42,43,43,32,30,26,23,32,9,35);
                flat(WHITE,9,32,22,28,30,23,42,28,50,40,38,33,26,30,16,35);
                flat(TEAL,31,30,24,44,40,37);dot(INK,20,23,3);
            }
            case 66,67,80 -> { // 豹猫、老虎、寒霜潜伏者
                int top=id==80?ICE:id==66?SAND:CLAY;
                ears(top,INK);face(top,id==80?BLUE:id==66?FUR:RUST);
                pair(()->{
                    flat(WHITE,9,39,20,39,32,49,32,56,17,49);
                    if(id==66){dot(DEEP,16,21,3);dot(DEEP,25,18,2);}
                    else{flat(DEEP,15,13,24,15,25,26);flat(DEEP,8,35,17,39,10,43);}
                });
                nose();
                if(id==67)flat(INK,27,14,37,14,32,27);
                if(id==80)pair(()->flat(WHITE,16,41,23,44,23,59));
            }
            case 71 -> { // 野牛
                pair(()->gem(WHITE,FUR,19,23,6,17,2,5,11,12,25,11));
                gem(FUR,DEEP,7,23,17,10,30,6,47,11,57,22,49,47,37,50,31,61,22,51,14,48);
                pair(()->{line(INK,6,15,25,26,29);dot(GOLD,20,32,3);});
                snout(SAND,FUR,25);
            }
            case 72,78 -> { // 灰熊、北极熊
                int top=id==72?FUR:WHITE;
                pair(()->oval(top,id==72?RUST:ICE,6,6,18,18));
                face(top,id==72?0x754531:0x89bcd8);
                oval(id==72?SAND:WHITE,id==72?CLAY:ICE,19,34,26,20);nose();
                if(id==78)shine(46,17,6);
            }
            case 73 -> { // 海豹
                oval(WHITE,SLATE,7,8,50,47);
                pair(()->{eye(20,25,ICE);dot(WHITE,25,39,9);
                    line(DEEP,2,18,38,5,35);line(DEEP,2,19,43,7,46);});
                flat(INK,26,32,38,32,32,39);
            }
            case 74 -> { // 末影缓步兽，四对足
                pair(()->{
                    for(int j=0;j<4;j++)tube(VIOLET,6,21,13+10*j,11,11+11*j,9,16+11*j);
                });
                oval(VIOLET,PLUM,16,5,32,54);
                for(int j=0;j<3;j++)line(DEEP,3,20,27+9*j,44,27+9*j);
                pair(()->dot(WHITE,26,17,3));
            }
            case 77 -> { // 河豚
                for(int i=0;i<8;i++){
                    g.rotate(Math.PI/4,32,32);flat(GOLD,25,14,32,2,39,14);
                }
                oval(GOLD,CLAY,10,10,44,44);
                pair(()->eye(22,26,WHITE));oval(BLUSH,RUST,23,35,18,11);
            }
            case 79 -> { // 犀牛
                gem(SLATE,DEEP,6,39,11,25,25,23,46,9,54,20,57,42,40,52,12,52);
                gem(WHITE,SAND,10,41,7,9,24,33);
                gem(ICE,SLATE,35,18,34,6,46,16);
                eye(32,29,GOLD);dot(INK,16,45,3);
            }
            default -> throw new IllegalArgumentException("未绘物种 "+id);
        }
    }

    private void bird(int id){
        if(id==61){ // 林鸱，眼圈和短喙
            face(SAND,FUR);
            pair(()->{oval(GOLD,CLAY,10,16,21,24);dot(INK,21,27,7);dot(WHITE,19,24,2);});
            flat(INK,25,37,39,37,32,48);line(WHITE,3,14,15,23,19);
        }else if(id==52){ // 山林渡鸦，展开的翼尖
            pair(()->gem(VIOLET,DEEP,31,24,4,8,10,27,17,28,11,34,24,41,32,33));
            gem(SLATE,INK,22,15,32,8,42,15,40,36,48,54,32,50,16,54,25,36);
            pair(()->dot(ICE,27,18,2));flat(GOLD,26,23,38,23,32,33);
            line(MINT,3,8,13,19,22);
        }else if(id==59){ // 海鸥
            pair(()->gem(WHITE,ICE,30,32,11,18,3,10,5,32,27,45,32,47));
            pair(()->flat(SLATE,4,11,14,20,6,27));
            oval(WHITE,ICE,23,23,18,34);
            flat(GOLD,26,32,38,32,32,42);pair(()->dot(INK,28,30,2));
        }else{
            boolean eagle=id==60,parrot=id==65;
            int plumage=eagle?WHITE:parrot?RED:SLATE;
            int shade=eagle?SAND:parrot?RUST:DEEP;
            gem(plumage,shade,10,50,13,30,10,20,22,9,40,8,49,18,47,37,39,55,29,50,24,57);
            if(eagle)flat(WHITE,10,23,3,19,18,16,34,14,28,24,19,37);
            if(parrot){
                flat(GOLD,9,26,17,34,21,46,7,54);
                oval(WHITE,SAND,24,14,22,28);
                flat(BLUE,10,7,18,21,32,10);
            }
            if(parrot||eagle)gem(GOLD,CLAY,39,25,51,24,60,32,58,48,51,40,39,38);
            else{
                gem(ICE,SLATE,38,22,60,33,39,37);
                flat(DEEP,12,29,4,36,18,39,12,45,25,41);
                line(MINT,3,27,13,39,12);
            }
            eye(33,23,eagle?GOLD:parrot?MINT:WHITE);
            if(eagle)line(INK,4,20,14,37,19);
        }
    }
    private void fish(int id){
        if(id==76){ // 宙游鲟，长背鳍和发光口沿
            gem(VIOLET,PLUM,3,25,18,15,30,16,44,6,42,21,61,34,44,39,50,54,32,47,16,48,6,40,26,33);
            line(ICE,4,6,26,31,32,13,41);
            dot(INK,22,22,4);dot(WHITE,22,22,2);shine(40,34,7);
            return;
        }
        int light=id==36?BLUSH:id==46?SLATE:id==64?GOLD:VIOLET;
        int dark=id==36?RUST:id==46?DEEP:id==64?CLAY:PLUM;
        gem(light,dark,40,31,60,14,56,32,60,49);
        gem(light,dark,14,22,31,8,39,23);
        gem(id==36?MINT:light,dark,4,29,14,18,33,16,49,29,42,40,27,48,10,43);
        if(id==36){
            flat(RED,9,35,43,25,35,40,20,46);
            line(WHITE,3,14,42,27,45,38,41);
        }else if(id==64){
            line(WHITE,6,22,20,20,43);line(WHITE,6,35,21,32,43);
            flat(INK,45,32,56,20,54,36);
        }else if(id==46){
            line(ICE,3,13,38,6,48,5,54);
            line(ICE,3,17,38,23,50,36,54);
        }else{
            flat(BLUE,16,39,31,33,27,51);shine(31,29,9);dot(ICE,53,32,3);
        }
        eye(14,29,WHITE);
    }

    // 这些图案显示时通常仅 6–9 像素。只画一层实形和深边，不使用追踪星或完成勾。
    private void verb(int n){
        switch(n){
            case 1 -> { // 斜刃
                gem(WHITE,GOLD,9,45,39,12,60,4,53,26,22,56);
                tube(CLAY,9,6,31,32,56);
            }
            case 2 -> { // 闪电
                gem(WHITE,GOLD,34,3,9,37,30,37,22,61,56,24,36,24,47,3);
            }
            case 3 -> { // 眼
                gem(WHITE,ICE,2,31,18,11,45,11,62,31,45,53,18,53);dot(INK,32,32,13);
            }
            case 4 -> { // 遗蜕
                gem(BLUSH,RED,32,3,53,32,51,48,42,57,22,57,11,47,10,32);
                dot(WHITE,25,40,6);
            }
            case 5 -> { // 化形
                gem(MINT,TEAL,3,5,21,15,43,15,61,5,54,40,32,59,10,40);
                pair(()->line(INK,8,18,26,25,33));
            }
            case 6 -> { // 制作
                tube(WHITE,10,12,54,39,20);
                gem(GOLD,CLAY,16,5,37,6,60,27,46,41,12,16);
            }
            case 7 -> { // 使用
                gem(MINT,TEAL,4,33,12,24,23,33,22,7,34,5,36,24,56,28,50,57,22,57);
            }
            case 8 -> { // 采掘
                tube(SAND,10,10,55,48,8);
                tube(ICE,10,7,9,28,9,53,34,55,55);
            }
            case 9 -> { // 打开容器
                gem(WHITE,GOLD,4,22,9,6,57,6,60,22);
                gem(GOLD,FUR,5,32,60,32,54,57,11,57);
                flat(INK,27,30,37,30,37,43,27,43);
            }
            case 10 -> { // 携带
                tube(SAND,8,18,23,21,9,42,9,46,23);
                gem(WHITE,CLAY,6,20,58,20,53,56,11,56);
                flat(INK,26,23,38,23,38,35,26,35);
            }
            default -> throw new IllegalArgumentException("未绘动作 "+n);
        }
    }

    private void tile(int index){
        g=sheet.createGraphics();
        try{
            g.translate((index%16)*64,(index/16)*64);
            g.setClip(0,0,64,64);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(3,3);g.scale(58./64,58./64);
            if(index<24)organ(index);
            else if(index<82)beast(index);
            else verb(index-96);
        }finally{g.dispose();}
    }
    private void paint(){
        for(int i=0;i<24;i++)tile(i);
        for(int i=32;i<82;i++)tile(i);
        for(int i=97;i<=106;i++)tile(i);
        for(int i=0;i<128;i++){
            boolean drawn=i<24||i>=32&&i<=81||i>=97&&i<=106;
            int solid=0;
            for(int y=0;y<64;y++)for(int x=0;x<64;x++){
                int alpha=sheet.getRGB(i%16*64+x,i/16*64+y)>>>24;
                if(alpha>0&&(x==0||x==63||y==0||y==63))throw new IllegalStateException("图形触及格边 "+i);
                if(alpha>=160)solid++;
            }
            if(drawn?solid<380:solid!=0)throw new IllegalStateException("图形覆盖异常 "+i+" 面积 "+solid);
        }
    }
    public static void main(String[] args)throws IOException{
        var art=new QuestEntitySheet();art.paint();
        if(args.length!=0){
            if(args.length!=1||!Path.of(args[0]).getFileName().toString().equals("quest_entities.png"))
                throw new IllegalArgumentException("只接受新文件 quest_entities.png 的路径");
            ImageIO.setUseCache(false);
            try(var out=Files.newOutputStream(Path.of(args[0]),StandardOpenOption.CREATE_NEW)){
                if(!ImageIO.write(art.sheet,"png",out))throw new IOException("PNG 编码器不可用");
            }
        }
        System.out.println("QuestEntitySheet OK 24 个部位、50 种生物、10 个动作");
    }
}
