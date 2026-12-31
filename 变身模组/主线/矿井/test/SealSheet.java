package fanshen.mine;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.HashSet;
import javax.imageio.ImageIO;

/**
 * 远征角标、四种外环和两条报喜卷。无参运行只检查，不写文件。
 * 用 JDK 17 单源运行可额外给一个新建的 quest_seals.png 路径，第二个可选参数是缩放审校图。
 */
public final class SealSheet {
    private static final int INK=0x0a1921, STEEL=0x344957, PEARL=0xfff6cf, GOLD=0xf9bc55,
            OCHRE=0xb56028, COFFEE=0x662c1c, JADE=0x32cea2, MINT=0x9ff4ce, PINE=0x115558,
            LACQUER=0x991d20, RED=0xef4832;
    private final Graphics2D g;
    private SealSheet(Graphics2D graphics){g=graphics;}

    private static Color c(int v){return new Color(v);}
    private static Color tint(int v,int alpha){return new Color(v&0xffffff|alpha<<24,true);}
    private static LinearGradientPaint wash(double x,double y,double dx,double dy,int... colors){
        float[] stops=new float[colors.length];Color[] tones=new Color[colors.length];
        for(int j=0;j<colors.length;j++){
            stops[j]=(float)j/(colors.length-1);tones[j]=c(colors[j]);
        }
        return new LinearGradientPaint((float)x,(float)y,(float)dx,(float)dy,stops,tones);
    }
    private static LinearGradientPaint brass(int height){
        return wash(0,3,0,height-4,0xd6792d,0xffffb5,0xffce66,0xaf5023,0xffce5f);
    }
    private static Shape disk(double x,double y,double r){return new Ellipse2D.Double(x-r,y-r,2*r,2*r);}
    private static Shape rect(double x,double y,double w,double h){return new Rectangle2D.Double(x,y,w,h);}
    private static Path2D path(boolean close,double... xy){
        var p=new Path2D.Double();p.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i],xy[i+1]);
        if(close)p.closePath();
        return p;
    }
    private static Shape poly(double... xy){return path(true,xy);}
    private static Shape diamond(double x,double y,double w,double h){
        return poly(x,y-h,x+w,y,x,y+h,x-w,y);
    }
    private void fill(Shape s,Paint paint){g.setPaint(paint);g.fill(s);}
    private void fill(Shape s,int color){fill(s,c(color));}
    private void stroke(Shape s,Paint paint,double width){
        g.setPaint(paint);g.setStroke(new BasicStroke((float)width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(s);
    }
    private void stroke(Shape s,int color,double width){stroke(s,c(color),width);}
    private void line(int col,double w,double... pts){stroke(path(false,pts),col,w);}
    private void edged(Shape s,Paint p,int rim,double weight){
        stroke(s,rim,weight*2);fill(s,p);
    }
    private void sided(Runnable art){
        var old=g.getTransform();art.run();g.translate(128,0);g.scale(-1,1);art.run();g.setTransform(old);
    }
    private void repeat(double center,int n,Runnable art){
        var old=g.getTransform();
        for(int i=0;i<n;i++){art.run();g.rotate(Math.PI*2/n,center,center);}
        g.setTransform(old);
    }
    private void spark(double x,double y,double a,double b,int color){
        fill(poly(x,y-b,x+a*.21,y-b*.20,x+a,y,x+a*.21,y+b*.20,
                  x,y+b,x-a*.21,y+b*.20,x-a,y,x-a*.21,y-b*.20),color);
    }

    // 角标按 10 像素的采样中心定轮廓。外边框只用于压住明暗差异大的地图背景。
    private void lock(){
        Shape plate=poly(64,6,102,21,121,57,111,96,81,120,47,120,17,96,7,57,26,21);
        edged(plate,wash(0,9,0,120,0x547180,0x2c4553,0x122736),INK,4);
        stroke(plate,0x93a6aa,2.6);
        var arch=new Path2D.Double();arch.moveTo(41,62);arch.lineTo(41,47);
        arch.curveTo(41,12,87,12,87,47);arch.lineTo(87,62);
        stroke(arch,INK,23);stroke(arch,wash(39,26,83,55,0xf0ffff,0xabbdc3,0x879ca5),14);
        Shape body=poly(28,53,100,53,100,94,91,103,37,103,28,94);
        edged(body,wash(0,52,0,105,0xdceeed,0xb9cacf,0x8ca5af),INK,5);
        line(0xe3fcf6,3,32,56,96,56);
        fill(disk(64,72,11),INK);fill(poly(58,73,70,73,74,93,54,93),INK);
    }
    private void tracker(){
        edged(disk(64,64,50),wash(0,14,0,114,0x953d22,0x521d16),INK,5);
        stroke(disk(64,64,47),GOLD,4);
        var rose=poly(64,5,78,49,119,64,78,78,64,123,50,78,9,64,50,49);
        edged(rose,wash(0,6,0,120,PEARL,0xffea83,0xffb22d),COFFEE,3.7);
        fill(poly(64,6,64,64,50,49),0xfffbd7);fill(poly(64,64,119,64,78,78),0xf68b24);
        fill(poly(9,64,64,64,50,78),GOLD);fill(poly(64,64,78,78,64,122),0xe87824);
        spark(64,64,34,39,0xffffd6);
    }
    private void done(){
        edged(disk(64,64,56),brass(128),INK,5);
        fill(disk(64,64,49),wash(31,17,94,100,0x28bb8e,0x078066,0x00554d));
        stroke(disk(64,64,47),PINE,2.8);
        var check=path(false,31,63,54,86,96,39);
        stroke(check,0x034d42,26);
        stroke(check,0xfffbd9,17.8);
    }
    private void present(){
        sided(()->{
            var bow=new Path2D.Double();bow.moveTo(64,45);bow.curveTo(1,53,22,-20,64,39);
            stroke(bow,COFFEE,22);stroke(bow,0xffd460,12);
        });
        var body=poly(20,52,108,52,108,103,98,112,30,112,20,103);
        edged(body,wash(0,57,0,111,0x73132c,0xcc2226,0xf24630),INK,6);
        fill(rect(54,63,20,49),brass(119));
        var lid=poly(13,40,115,40,115,64,13,64);
        edged(lid,wash(0,40,0,65,0xff7940,0xc52a28),INK,5);
        fill(rect(56,39,16,26),PEARL);
        line(0xffba4b,5,18,43,110,43);
        edged(diamond(64,65,14,15),brass(120),COFFEE,2.2);
        fill(diamond(64,64,6.5,7),LACQUER);
    }
    private void opened(){
        // 折开的两扇盒盖和空暗面，与系着缎带的朱红礼盒相反。
        var crate=poly(21,45,64,28,107,45,107,97,64,116,21,97);
        edged(crate,wash(0,41,0,113,0x51c1ad,0x25857b,0x1b5d63),INK,6);
        fill(poly(64,67,107,47,107,96,64,115),0x164b54);
        fill(poly(21,45,64,27,107,45,64,68),0x091f29);
        sided(()->{
            var back=poly(20,46,8,27,49,10,64,28);
            edged(back,wash(13,15,56,34,0xbce3cb,0x6ba59f),INK,4.5);
            var flap=poly(20,46,64,66,47,89,6,68);
            edged(flap,wash(12,51,40,85,0xdaf7ce,0x6bcdb2),INK,4);
            line(0xffe6a5,3.5,21,48,60,66);
        });
        line(0x72c6ad,3.5,64,71,64,111);
    }
    private void imprint(boolean earned){
        var turn=g.getTransform();g.rotate(earned?-.065:-.025,64,64);
        Shape plaque=poly(20,12,108,12,116,20,116,108,108,116,20,116,12,108,12,20);
        if(earned){
            edged(plaque,wash(10,9,111,115,0xf45128,0xbf211d,0x7c141f),INK,5);
            stroke(plaque,brass(124),5);
            stroke(rect(20,21,88,86),0xfcd68b,2);
            sided(()->{
                fill(poly(30,36,49,52,55,64,39,57,40,66,58,80,63,94,31,72),0xffdf92);
                fill(poly(26,26,42,26,35,30,30,42),PEARL);
                fill(poly(26,100,42,100,35,95,30,86),PEARL);
            });
            spark(64,48,20,26,0xfff0bc);
            fill(diamond(64,92,8,10),GOLD);
        }else{
            // 10 像素下第一、第二列采样落在原格的 6.4 和 19.2，边框偏内或过窄会整边消失。
            var open=poly(24,15,104,15,113,24,113,104,104,113,24,113,15,104,15,24);
            stroke(open,INK,21);stroke(open,wash(0,5,0,124,0xe8c478,0xb48852,0xd8a460),13);
            repeat(64,4,()->line(0xb57c49,5,29,44,29,29,44,29));
        }
        g.setTransform(turn);
    }
    private void rope(Shape s){
        stroke(s,0x3c1e1a,17);stroke(s,0xc46c20,12.5);stroke(s,0xffcb58,8);stroke(s,0xffeda5,2.3);
    }
    private void knot(){
        var cord=new Path2D.Double();
        cord.moveTo(43,91);cord.curveTo(30,109,55,119,64,103);
        cord.curveTo(73,119,98,109,85,91);
        rope(cord);
        repeat(64,4,()->{
            var petal=new Path2D.Double();
            petal.moveTo(39,49);petal.lineTo(55,18);petal.curveTo(59,9,70,9,74,18);petal.lineTo(90,50);
            rope(petal);
        });
        rope(path(true,64,26,102,64,64,102,26,64));
        rope(new RoundRectangle2D.Double(38,38,52,52,21,21));
        repeat(64,4,()->{
            line(0xe29331,12,38,63,38,46);
            line(0xffdd73,7,38,63,38,46);
            line(PEARL,2,37,61,37,45);
        });
        edged(diamond(64,64,20,20),wash(42,51,85,82,MINT,0x18ac9f,0x125769),COFFEE,3.5);
        spark(64,64,10,12,PEARL);
    }

    private void radial(int glow,int alpha,double at){
        g.setPaint(new RadialGradientPaint(96,96,94,new float[]{0f,.68f,(float)at,1},
            new Color[]{tint(glow,0),tint(glow,0),tint(glow,alpha),tint(glow,0)}));
        g.fill(disk(96,96,94));
    }
    private void burst(){
        radial(0xffb024,149,.785);
        repeat(96,4,()->{
            spark(96,17,12,15,0xffcf6f);
            fill(diamond(96,17,4.3,12),PEARL);
            for(int i=1;i<10;i++){
                g.rotate(Math.PI/20,96,96);
                int r=i==5?24:i%2==0?17:9;
                double half=i==5?4.9:i%2==0?3:2.3;
                fill(poly(96,29-r,96+half,30,96-half,30),tint(i%2==0?0xfff9be:GOLD,i==5?255:216));
            }
            g.rotate(-Math.PI*9/20,96,96);
            stroke(new Arc2D.Double(25,25,142,142,8,74,Arc2D.OPEN),tint(0xffeb9c,211),3.4);
        });
    }
    private void hoop(int id){
        int light=id==0?MINT:id==1?PEARL:0xffb259;
        int fill=id==0?0x1fc6a0:id==1?0xffb834:0xda3122;
        int dark=id==0?0x126254:id==1?0x733417:0x86211a;
        radial(fill,id==1?180:119,.815);
        Shape rim=disk(96,96,74);
        stroke(rim,INK,17);
        stroke(rim,brass(192),13);
        stroke(rim,dark,9);
        stroke(rim,wash(0,16,0,172,light,fill,dark,fill),6.3);
        stroke(disk(96,96,68),id==0?MINT:0xffdb7a,2);
        repeat(96,4,()->{
            stroke(new Arc2D.Double(20,20,152,152,16,58,Arc2D.OPEN),tint(light,203),1.85);
            if(id==1){
                Shape point=poly(77,20,89,14,96,3,103,14,115,20,101,22,96,30,91,22);
                edged(point,brass(56),COFFEE,2);
                fill(diamond(96,17,4.6,10),PEARL);
                fill(diamond(96,17,2.5,5.5),0xdb5e1b);
            }else if(id==3){
                var clasp=diamond(96,19,12,11);
                edged(clasp,c(RED),COFFEE,3.6);
                stroke(clasp,GOLD,2.5);
                fill(diamond(96,19,5,5),PEARL);
                g.rotate(Math.PI/4,96,96);
                fill(diamond(96,20,5,6),PEARL);
                g.rotate(-Math.PI/4,96,96);
            }else{
                var leaf=poly(80,19,91,14,96,10,101,14,112,19,96,27);
                edged(leaf,c(PINE),0x0c443c,2);
                stroke(leaf,GOLD,1.6);
                fill(diamond(96,18,6,5),MINT);
                g.rotate(Math.PI/4,96,96);
                line(0xc3ffe6,3,89,22,94,26,103,18);
                g.rotate(-Math.PI/4,96,96);
            }
        });
    }

    private void cloud(int x,int y,double k,Color hue){
        var old=g.getTransform();g.translate(x,y);g.scale(k,k);
        var path=new Path2D.Double();
        path.moveTo(0,14);path.lineTo(19,14);
        path.curveTo(11,7,21,-2,30,6);path.curveTo(34,-5,55,-3,53,9);
        path.curveTo(51,16,39,15,40,8);path.curveTo(46,11,48,4,43,4);
        path.curveTo(35,4,33,16,47,17);path.lineTo(77,17);
        stroke(path,hue,1.7);
        g.setTransform(old);
    }
    private void finial(int x){
        var save=g.getTransform();g.translate(x,0);
        var roller=new RoundRectangle2D.Double(-8,11,16,90,6,6);
        edged(roller,wash(-8,0,8,0,COFFEE,GOLD,PEARL,0xb56b30,0x65331c),INK,2.4);
        for(int h:new int[]{9,95}){
            var head=new RoundRectangle2D.Double(-10,h,20,9,4,4);
            edged(head,wash(-10,0,10,0,0x9f5127,GOLD,PEARL,GOLD,COFFEE),COFFEE,2);
            fill(diamond(0,h+4.5,4.4,4.4),PINE);
        }
        g.setTransform(save);
    }
    private void scroll(boolean crown){
        int accent=crown?0xce4025:0x25877c;
        Shape paper=poly(6,56,15,35,15,15,32,8,480,8,497,15,497,36,506,56,497,78,497,97,480,104,
                         32,104,15,97,15,76);
        edged(paper,brass(112),INK,3.7);
        g.setClip(paper);
        Shape field=poly(10,56,19,34,19,18,34,12,478,12,493,18,493,35,502,56,493,77,493,94,478,100,
                         34,100,19,94,19,78);
        fill(field,crown?wash(0,6,6,106,0x143947,0x122539,0x182433,0x1b4050):
                         wash(0,6,6,106,0x144441,0x0a2b32,0x102d33,0x113b3b));
        stroke(field,0x513419,1.5);
        // 两行文字留白。卷边以水纹、织线和远山收束，仅在边缘增加对比。
        var seed=new java.util.Random(7024);
        for(int i=0;i<314;i++){
            int x=seed.nextInt(461)+24,y=seed.nextInt(83)+15;
            fill(rect(x,y,seed.nextInt(17)+1,.69),tint(i%3==0?INK:0x98c2c4,11));
        }
        fill(poly(257,99,312,92,344,93,381,76,395,80,423,72,429,65,449,74,462,64,491,78,491,99),tint(0x96bba9,22));
        fill(poly(337,100,380,88,390,90,414,81,421,84,452,72,485,88,485,100),tint(INK,128));
        cloud(116,65,1.31,tint(0xd2b981,22));
        cloud(362,23,1.05,tint(0xd2b981,25));
        if(crown){
            Shape trim=poly(11,57,20,16,116,12,96,33,96,79,116,100,20,97);
            fill(trim,wash(0,11,0,101,0x7c1c21,0xe54b2b,0x6a121c));
            fill(poly(472,11,492,15,504,55,491,100,472,100,486,55),wash(0,10,0,99,RED,0x91212b,RED));
        }
        var seam=path(false,23,67,23,84,38,84,38,93,89,93,103,84,103,29,89,19,
                               38,19,38,28,23,28,23,45);
        stroke(seam,crown?GOLD:0xae7d4c,1.7);
        line(crown?0xe3aa56:0x799678,1.2,103,29,114,18,455,18,469,23,479,23,479,34,488,34,488,78,479,78,479,89,469,89,455,94,114,94,103,84);
        for(int y:new int[]{18,94}){
            line(0xdbad65,1.2,133,y,237,y);
            fill(diamond(128,y,5,2.6),GOLD);
            fill(diamond(452,y,5,2.6),GOLD);
        }
        g.setClip(null);
        if(crown){finial(16);finial(496);}
        // 左侧只画图标座，安全半径三十六。四隅采用折线回纹，与任务页共用铜金色。
        var seat=disk(56,56,42);
        edged(seat,wash(0,12,0,102,0x253b41,0x101c29,0x0d2530),INK,3);
        stroke(seat,brass(112),3);
        stroke(disk(56,56,37),crown?0xc76c3d:0x3c8a7e,1.6);
        repeat(56,4,()->{
            fill(diamond(56,14,6,4.8),crown?GOLD:0xf3d783);
            fill(diamond(56,14,2.8,2.9),accent);
        });
        for(int sign:new int[]{-1,1}){
            int y=56-28*sign;
            line(crown?GOLD:0xb5894e,1.8,465,y,475,y,475,y+8*sign,470,y+8*sign,470,y+4*sign);
        }
        fill(diamond(474,56,6,13),brass(112));
        fill(diamond(474,56,3.5,8),accent);
        if(crown){
            for(int y:new int[]{11,101}){
                edged(diamond(281,y,42,7),brass(112),COFFEE,1);
                fill(diamond(281,y,30,4.6),LACQUER);
                fill(diamond(281,y,7,6),PEARL);
                for(int s:new int[]{-1,1})fill(diamond(281+53*s,y,6,3.8),GOLD);
            }
        }
    }

    private static BufferedImage resample(BufferedImage source,int w,int h){
        var out=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        var pen=out.createGraphics();
        try{
            pen.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            pen.setComposite(AlphaComposite.Src);
            pen.drawImage(source,0,0,w,h,null);
        }finally{pen.dispose();}
        return out;
    }
    private static void tile(BufferedImage canvas,int x,int y,int w,int h,int kind){
        Graphics2D pen=canvas.createGraphics();
        try{
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
            pen.scale(4,4);pen.translate(x,y);pen.clipRect(0,0,w,h);
            var s=new SealSheet(pen);
            switch(kind){
                case 0 -> s.lock();
                case 1 -> s.tracker();
                case 2 -> s.done();
                case 3 -> s.present();
                case 4 -> s.opened();
                case 5 -> s.imprint(true);
                case 6 -> s.imprint(false);
                case 7 -> s.knot();
                case 8,9,10,11 -> {
                    if(kind==10)s.burst();else s.hoop(kind-8);
                    // 面板和按钮上的圆心都要透出原任务画面，包括光晕的抗锯齿过渡带。
                    pen.setComposite(AlphaComposite.Clear);pen.fill(disk(96,96,65));
                }
                case 12,13 -> s.scroll(kind==13);
                default -> throw new IllegalArgumentException();
            }
        }finally{pen.dispose();}
    }
    static BufferedImage paint(){
        var big=new BufferedImage(4096,2048,BufferedImage.TYPE_INT_ARGB_PRE);
        for(int i=0;i<8;i++)tile(big,128*i,0,128,128,i);
        for(int i=0;i<4;i++)tile(big,192*i,128,192,192,8+i);
        for(int i=0;i<2;i++)tile(big,512*i,320,512,112,12+i);
        return resample(resample(big,2048,1024),1024,512);
    }
    private static void verify(boolean ok,String where){
        if(!ok)throw new IllegalStateException(where);
    }
    private static void bounds(BufferedImage b,String part){
        int w=b.getWidth(),h=b.getHeight(),edge=0;
        for(int i=0;i<w;i++)edge|=b.getRGB(i,0)|b.getRGB(i,h-1);
        for(int j=0;j<h;j++)edge|=b.getRGB(0,j)|b.getRGB(w-1,j);
        verify(edge>>>24==0,"越过单元边界 "+part);
    }
    private static void inspect(BufferedImage b){
        verify(b.getWidth()==1024&&b.getHeight()==512&&b.getColorModel().hasAlpha(),"需要 1024×512 透明图集");
        for(int k:new int[]{10,11,12,13,14,24,32}){
            var seen=new HashSet<Integer>();
            for(int i=0;i<8;i++){
                var icon=b.getSubimage(128*i,0,128,128);
                bounds(icon,"角标 "+i);
                var raw=resample(icon,k,k).getRGB(0,0,k,k,null,0,k);
                int pixels=0;
                for(int p:raw)if((p>>>24)>127)pixels++;
                verify(pixels>k*k/6&&seen.add(Arrays.hashCode(raw)),"缩小后不可辨 "+i+" / "+k);
            }
        }
        for(int i=0;i<4;i++){
            var rim=b.getSubimage(i*192,128,192,192);
            bounds(rim,"环 "+i);
            int ink=0;
            for(int x=0;x<192;x++)for(int y=0;y<192;y++){
                int alpha=rim.getRGB(x,y)>>>24;
                if(alpha==0)continue;
                double a=x-95.5,c=y-95.5;
                if(a*a+c*c<64*64)throw new IllegalStateException("外环遮盖任务图案 "+i);
                ink++;
            }
            verify(ink>2000,"环内笔画不足 "+i);
        }
        for(int i=0;i<2;i++){
            var banner=b.getSubimage(i*512,320,512,112);
            bounds(banner,"提醒 "+i);
            for(int y=22;y<90;y++)for(int x=116;x<463;x++){
                int argb=banner.getRGB(x,y);
                int brightness=((argb>>16&255)*3+(argb>>8&255)*6+(argb&255))/10;
                if((argb>>>24)<245||brightness>115)throw new IllegalStateException("文字区底色异常 "+i+" "+x+","+y);
            }
        }
        for(int y=128;y<512;y++){
            int from=y<320?768:y<432?1024:0;
            for(int x=from;x<1024;x++)if((b.getRGB(x,y)>>>24)>0)throw new IllegalStateException("空白区残留");
        }
    }
    // 审校图上半部分先按游戏界面的真实像素缩放，再做整数倍展示，便于发现细线丢失。
    private static BufferedImage preview(BufferedImage sheet){
        var page=new BufferedImage(336,255,BufferedImage.TYPE_INT_RGB);
        var p=page.createGraphics();
        try{
            p.setColor(c(0xf8e7b9));p.fillRect(0,0,336,255);
            p.setColor(c(0x132735));p.fillRect(0,0,168,168);
            int y=4;
            for(int size:new int[]{10,11,12,13,14}){
                for(int i=0;i<8;i++){
                    var icon=resample(sheet.getSubimage(128*i,0,128,128),size,size);
                    for(int x:new int[]{0,168})p.drawImage(icon,x+i*21+(21-size)/2,y,null);
                }
                y+=size+4;
            }
            for(int i=0;i<4;i++){
                for(int x:new int[]{0,168}){
                    p.drawImage(resample(sheet.getSubimage((4+i)*128,0,128,128),28,28),x+i*42+7,89,null);
                    p.drawImage(resample(sheet.getSubimage(i*192,128,192,192),40,40),x+i*42+1,122,null);
                }
            }
            p.setColor(c(INK));p.fillRect(0,168,336,87);
            for(int i=0;i<2;i++){
                int x=4+i*167;
                p.drawImage(resample(sheet.getSubimage(512*i,320,512,112),160,35),x,174,null);
                p.drawImage(resample(sheet.getSubimage(128*(i==0?2:5),0,128,128),20,20),x+8,181,null);
                p.setColor(c(GOLD));p.fillRect(x+38,183,59,4);
                p.setColor(c(PEARL));p.fillRect(x+38,194,104,4);
                p.drawImage(resample(sheet.getSubimage(512*i,320,512,112),144,32),x+8,215,null);
            }
        }finally{p.dispose();}
        var bigger=new BufferedImage(1344,1020,BufferedImage.TYPE_INT_RGB);
        p=bigger.createGraphics();
        try{
            p.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            p.drawImage(page,0,0,bigger.getWidth(),bigger.getHeight(),null);
        }finally{p.dispose();}
        return bigger;
    }
    private static void save(BufferedImage b,Path path)throws IOException{
        var buffer=new ByteArrayOutputStream();
        if(!ImageIO.write(b,"png",buffer))throw new IOException("PNG");
        Files.write(path,buffer.toByteArray(),StandardOpenOption.CREATE_NEW);
    }
    public static void main(String[] args)throws IOException{
        if(args.length>2)throw new IllegalArgumentException("SealSheet [quest_seals.png [preview.png]]");
        ImageIO.setUseCache(false);
        var image=paint();
        inspect(image);
        if(args.length==0){
            try(var in=SealSheet.class.getResourceAsStream("/assets/fanshen_mine/textures/gui/quest_seals.png")){
                if(in!=null)inspect(ImageIO.read(in));
            }
        }else{
            var target=Path.of(args[0]);
            if(!target.getFileName().toString().equals("quest_seals.png"))throw new IllegalArgumentException(target.toString());
            save(image,target);
            if(args.length==2)save(preview(image),Path.of(args[1]));
        }
        System.out.println("SealSheet OK 8 个角标、4 个透明中心外环、2 条无字卷、7 档缩放");
    }
}
