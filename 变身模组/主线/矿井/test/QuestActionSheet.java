package fanshen.mine;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import javax.imageio.ImageIO;

public final class QuestActionSheet {
    private static final int K=0x102434, B=0x316189, I=0x93dafa, H=0xfff7db, P=0xffe09a,
        G=0xffb345, A=0xc3692e, R=0xee5745, F=0xff9984, T=0x209e96, J=0x73edd1, V=0xbcadff;
    private final Graphics2D g;

    private QuestActionSheet(Graphics2D g){
        this.g=g;
        g.translate(2,2);
        g.scale(60.0/64.0,60.0/64.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
    }
    private static Path2D path(int... a){
        Path2D p=new Path2D.Float();
        p.moveTo(a[0],a[1]);
        for(int i=2;i<a.length;i+=2)p.lineTo(a[i],a[i+1]);
        return p;
    }
    private void fill(int c,Shape s){g.setColor(new Color(c));g.fill(s);}
    private void p(int c,int... xy){fill(c,path(xy));}
    private void stroke(int c,int w,Shape shape){
        g.setColor(new Color(c));g.setStroke(new BasicStroke(w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }
    private void l(int c,int w,int... xy){stroke(c,w,path(xy));}
    private void dot(int c,int x,int y,int r){fill(c,new Ellipse2D.Float(x-r,y-r,2*r,2*r));}
    private void ring(int c,int w,int x,int y,int r){arc(c,w,x,y,r,0,360);}
    private void arc(int c,int w,int x,int y,int r,int a,int b){
        stroke(c,w,new Arc2D.Float(x-r,y-r,2*r,2*r,a,b,Arc2D.OPEN));
    }
    private void gem(int c,int x,int y,int r){
        int w=r*3/4;
        p(c,x,y-r,x+w,y,x,y+r,x-w,y);
        p(P,x,y-r,x,y,x-w,y);
        p(H,x,y-r,x+w,y,x+w/2,y);
    }
    private void star(int c,int x,int y,int r){
        int a=r/3;
        p(c,x,y-r,x+a,y-a,x+r,y,x+a,y+a,x,y+r,x-a,y+a,x-r,y,x-a,y-a);
    }
    private void wave(int c,int y){
        l(c,5,6,y,16,y-4,26,y,37,y-4,47,y,57,y-4);
    }
    private void mirror(){g.translate(64,0);g.scale(-1,1);}
    private void pair(int c,int w,int... xy){l(c,w,xy);mirror();l(c,w,xy);mirror();}
    private void wings(int c,int... xy){p(c,xy);mirror();p(c,xy);mirror();}
    private void blade(int c){
        p(K,16,40,42,9,61,3,55,22,24,48);
        p(c,18,39,43,11,58,6,53,21,25,46);
        p(H,18,39,43,11,58,6,22,42);
        l(A,8,9,55,22,42);l(P,6,12,34,30,52);dot(G,8,56,5);
    }
    private void arrow(int c){
        p(c,7,47,18,36,29,35,28,46,17,57,15,49);
        l(c,6,18,46,45,19);
        p(P,30,13,60,4,51,34,41,23);
        p(H,30,13,60,4,41,23);
    }
    private void flame(int x,int y,int z){
        p(R,x-z,y,x-z,y-z,x-z/2,y-z/2,x,y-2*z,x+z/2,y-z,x+z,y-z*3/2,x+z,y,x,y+z/2);
        p(G,x-z*2/3,y,x,y-z*5/4,x+z*2/3,y,x,y+z/2);
        p(P,x-z/3,y,x,y-z/2,x+z/3,y,x,y+z/2);
    }
    private void helmet(int light,int shadow){
        p(shadow,8,28,14,14,32,7,50,14,56,28,51,48,32,61,13,48);
        p(light,8,28,14,14,32,7,50,14,56,28,32,19);
        p(K,12,28,28,35,28,43,16,37);
        p(K,52,28,36,35,36,43,48,37);
        p(H,27,13,32,5,37,13,32,56);
        l(P,4,12,44,23,52);l(P,4,52,44,41,52);
    }
    private void charm(int c){
        ring(P,5,32,11,6);
        p(c,32,13,51,23,48,44,32,53,16,44,13,23);
        p(K,32,19,45,27,42,40,32,46,22,40,19,27);
        star(P,32,32,11);
        l(G,4,28,52,26,59);l(G,4,36,52,38,59);
    }
    private void shield(int c){
        p(P,5,14,32,4,59,14,53,41,32,60,11,41);
        p(c,12,18,32,11,52,18,47,38,32,52,17,38);
        p(K,32,13,49,20,44,36,32,48);
    }
    private void heart(int c){
        p(c,4,24,7,14,20,8,32,16,44,8,57,14,60,24,55,36,32,58,9,36);
        p(H,9,21,19,13,25,17,12,27);
    }
    private void shatter(){
        l(K,7,37,4,24,24,38,29,25,44,31,48,21,60);
        l(H,3,36,6,23,24,36,30,24,43);
    }
    private void mine(int i){
        switch(i){
            case 0 -> {
                l(G,9,32,56,32,33,14,15);l(J,9,32,33,50,15);
                p(P,5,26,5,6,26,6);p(H,38,6,59,6,59,26);
                dot(K,32,35,7);dot(P,32,35,4);
            }
            case 1 -> {
                l(G,7,10,55,10,15,54,15,54,55);l(P,6,5,9,59,9);
                pair(I,5,21,16,21,25);l(I,5,32,16,32,31);
                p(J,17,55,32,35,47,55,32,48);
            }
            case 2 -> {
                p(G,15,6,49,6,40,20,54,34,57,47,47,57,17,57,7,47,10,34,24,20);
                p(A,39,22,54,34,57,47,47,57,18,57,40,47);
                l(J,6,17,20,47,20);p(K,12,5,52,5,42,13,22,13);gem(P,32,39,12);
            }
            case 3 -> {helmet(G,A);star(K,46,17,16);star(H,46,17,13);}
            case 4 -> {helmet(I,B);shatter();p(R,5,12,16,20,5,22);p(R,47,47,60,40,58,55);}
            case 5 -> charm(J);
            case 6 -> {
                l(G,8,9,53,48,14);l(H,6,34,9,44,7,57,20,55,30);
                l(I,7,13,14,48,49);l(J,7,7,19,18,8);
                ring(P,5,50,51,8);dot(K,50,51,4);
            }
            case 7 -> {
                l(G,5,32,5,32,12,8,20,8,49,16,54);
                l(P,6,6,20,56,20);l(G,5,56,20,56,35);
                dot(H,32,32,7);p(J,16,57,20,45,32,41,44,45,48,57);
                l(J,5,39,46,51,36);star(P,51,10,9);
            }
            case 8 -> {gem(G,32,31,29);p(R,32,20,43,32,32,48,21,32);star(H,32,32,10);}
            case 9 -> {pair(J,5,11,15,5,31,11,49);pair(I,5,18,21,14,31,18,43);gem(G,32,31,17);}
            case 10 -> arrow(J);
            case 11 -> {
                arc(J,6,29,31,21,64,166);p(J,8,24,15,5,30,21);
                blade(G);l(K,3,17,32,32,47);
            }
            case 12 -> {gem(J,19,39,21);gem(G,45,25,21);star(H,14,10,8);star(H,51,51,8);}
            case 13 -> {
                pair(F,5,23,26,10,21,6,9);pair(G,5,21,33,9,34,5,47);pair(F,5,24,40,15,48,15,57);
                dot(R,32,21,15);dot(K,32,37,15);
                pair(H,5,22,32,27,36);pair(P,4,27,43,29,53);
            }
            case 14 -> {
                p(A,3,57,9,27,23,7,41,7,55,27,61,57);
                p(K,12,57,16,28,25,17,39,17,48,28,52,57);
                l(P,5,10,23,23,7,41,7,54,23);flame(32,45,10);
            }
            case 15 -> {
                l(G,7,10,11,53,54);l(I,7,7,29,12,13,27,6);
                blade(F);star(P,14,47,10);
            }
        }
    }
    private void realms(int i){
        switch(i){
            case 16 -> {
                p(T,5,38,60,38,49,50,14,50);
                p(J,7,33,29,9,29,33);p(P,36,5,54,32,36,32);
                l(G,4,32,5,32,40);wave(I,57);
            }
            case 17 -> {
                p(A,5,43,11,25,20,11,44,11,53,25,59,43,54,55,10,55);
                l(P,5,10,26,21,10,43,10,54,26);p(K,17,56,21,35,32,25,43,35,47,56);
                flame(32,48,9);
            }
            case 18 -> {
                pair(I,7,9,15,9,49);l(P,5,6,36,58,36);
                l(J,5,8,18,22,26,42,26,56,18);
                pair(I,4,21,28,21,47);star(H,32,11,9);
                l(B,5,15,56,49,56);
            }
            case 19 -> {
                p(A,5,24,59,24,51,45,13,45);p(R,14,27,50,27,44,40,20,40);
                flame(32,21,10);l(P,6,6,25,58,25);
                dot(G,19,52,7);dot(G,45,52,7);dot(K,19,52,3);dot(K,45,52,3);
            }
            case 20 -> {
                ring(V,5,32,32,23);l(P,5,9,53,55,11);
                dot(K,32,32,14);star(H,32,32,16);dot(J,13,17,6);dot(G,53,44,5);
            }
            case 21 -> {
                p(J,3,14,24,20,32,10,40,20,61,14,48,33,35,42,27,48,39,59,23,54,23,40,14,35);
                p(T,4,15,25,23,32,41,14,34);p(H,32,15,41,25,32,37,23,25);
                pair(K,4,19,26,24,28);
            }
            case 22 -> {
                p(G,4,18,19,7,36,13,43,22,32,33,25,43,38,48,50,40,55,28,60,43,47,56,27,57,13,45,17,31);
                p(P,5,18,19,7,37,14,18,15);
                l(R,6,33,29,45,31,55,19);l(R,5,20,37,8,41,6,48);
                dot(K,20,19,5);dot(H,19,17,2);
            }
            case 23 -> {
                pair(P,5,6,14,16,23,20,8);pair(P,5,16,23,26,30);
                wings(I,7,27,23,29,27,42,12,37);
                p(J,19,29,32,22,45,29,42,48,32,59,22,48);
                pair(K,4,23,36,27,39);dot(K,32,50,4);star(H,32,16,8);
            }
            case 24 -> {
                p(R,6,31,13,13,32,6,51,13,58,31,50,50,40,56,24,56,14,50);
                p(A,8,30,31,9,56,28,47,34,32,21,16,34);
                pair(P,5,9,32,21,23,32,29);p(K,19,32,32,27,45,32,42,47,32,53,22,47);
                pair(H,4,23,35,28,39);pair(G,5,7,25,7,43,18,54);
            }
            case 25 -> {
                wings(V,29,23,13,9,4,10,8,31,20,34,10,37,9,53,22,48,31,37);
                pair(P,4,32,22,25,9);l(J,7,32,22,32,49);
                star(H,17,24,8);star(H,47,24,8);gem(G,32,34,7);
            }
            case 26 -> {
                p(I,14,51,14,14,23,5,41,5,50,14,50,51);
                p(B,40,6,50,14,50,52,40,52);l(P,7,8,54,56,54);
                l(K,5,22,19,40,19);l(K,5,22,30,34,30);l(K,5,22,41,39,41);
            }
            case 27 -> {
                arc(R,5,29,35,19,87,279);
                l(P,6,8,56,44,20);
                p(F,29,19,59,5,45,35,43,21);p(H,29,19,59,5,43,21);
                l(R,6,19,35,29,45);
            }
            case 28 -> {
                p(P,4,36,13,34,24,41,39,41,49,33,60,33,55,43,36,56,19,56,8,45);
                p(J,31,36,31,19,42,9,56,6,50,21);
                p(T,27,35,11,25,7,12,20,15,27,22);
                l(H,4,12,38,25,45,40,45);
            }
            case 29 -> {
                p(T,3,29,18,33,32,47,46,33,61,29,50,47,32,58,14,47);
                flame(32,32,14);l(H,5,14,48,32,54,50,48);
                pair(P,4,7,14,13,19);
            }
            case 30 -> {
                ring(G,4,32,9,6);p(P,11,23,23,15,41,15,53,23,49,45,32,54,15,45);
                p(R,16,26,48,26,43,42,32,48,21,42);
                star(H,32,35,11);l(G,5,32,52,32,59);
            }
            case 31 -> {
                p(G,12,6,35,6,35,27,54,35,56,45,10,45,10,32);
                l(P,6,11,10,36,10);l(I,6,10,49,53,49);star(H,49,15,10);wave(J,59);
            }
        }
    }
    private void relics(int i){
        switch(i){
            case 32 -> {
                ring(P,4,32,10,6);
                p(G,6,47,13,36,15,21,24,13,40,13,49,21,51,36,58,47);
                p(A,31,14,41,17,48,31,48,42,35,42);
                l(P,6,8,46,56,46);dot(G,32,55,5);l(H,4,21,33,22,24,27,21);
            }
            case 33 -> {
                p(J,8,47,10,26,26,11,56,4,52,24,40,29,46,32,27,45);
                p(T,12,46,48,14,40,29,46,32,27,45);
                l(H,4,7,55,42,20);ring(G,4,16,47,9);
                l(P,4,17,55,25,59);
            }
            case 34 -> {
                p(I,3,49,22,27,36,22,61,49);
                p(H,3,49,22,27,36,22,24,47);
                p(B,36,22,61,49,43,46);l(P,5,7,53,57,53);
                star(H,14,16,9);star(P,44,10,7);
            }
            case 35 -> {
                p(I,21,56,14,48,20,26,32,9,46,19,51,35,40,54);
                p(B,32,10,46,19,51,35,40,54,27,54);
                flame(32,33,10);wave(J,56);
            }
            case 36 -> {charm(G);l(R,6,7,50,49,8);star(P,49,9,9);}
            case 37 -> {mirror();blade(R);mirror();blade(J);star(H,32,31,9);}
            case 38 -> {shield(A);flame(32,36,13);}
            case 39 -> {
                p(J,5,11,26,11,45,31,25,53,5,53,25,31);
                l(P,5,40,10,58,31,40,53);l(I,5,6,30,14,30);
            }
            case 40 -> {heart(R);l(H,6,22,32,42,32);l(H,6,32,22,32,42);}
            case 41 -> {
                arc(I,5,32,31,23,-30,240);p(T,13,43,26,51,38,51,51,43,40,60,24,60);
                p(J,19,31,32,9,45,31,39,42,25,42);star(H,32,31,11);
            }
            case 42 -> {
                l(G,6,20,44,20,15,50,9,50,37);l(P,4,23,24,48,19);
                dot(J,13,45,10);dot(I,43,38,10);
            }
            case 43 -> {
                for(int x:new int[]{5,21,37})p(x==21?H:F,x,55,x+5,26,x+22,8,x+12,42);
            }
            case 44 -> {
                l(A,11,17,55,35,29);l(P,4,16,53,31,30);
                flame(39,29,13);l(G,7,24,26,44,39);star(H,15,13,8);
            }
            case 45 -> {shield(B);star(J,32,30,16);}
            case 46 -> {
                p(I,5,29,59,29,52,39,42,41,39,48,51,57,13,57,25,48,22,39,11,37);
                l(H,4,7,30,57,30);l(G,7,9,20,37,12);p(P,27,8,45,3,51,20,33,25);
                star(G,56,21,6);
            }
            case 47 -> {
                wings(I,31,19,21,8,11,11,4,27,15,34,17,55,32,59,32,19);
                p(B,18,32,18,19,32,27,46,19,46,32,41,52,23,52);
                l(P,5,19,17,32,25,45,17);star(G,32,39,11);
            }
        }
    }
    private void eye(int c,int y){
        p(c,3,y,20,y-14,43,y-14,61,y,43,y+14,20,y+14);
        dot(K,32,y,13);gem(P,32,y,10);
    }
    private void bolt(int c,int x,int y,int r){
        p(c,x+1,y-r,x+r*2/3,y-r,x+r/8,y-r/7,x+r*2/3,y-r/7,x-r/2,y+r,
            x-r/8,y+r/6,x-r*2/3,y+r/6);
    }
    private void palm(){
        p(J,6,23,11,19,17,28,16,8,22,7,25,28,28,5,34,5,34,27,39,8,45,10,42,30,
            51,17,57,20,51,42,37,57,24,58,12,45);
        p(T,25,57,49,31,51,42,37,57);
    }
    private void grafts(int i){
        switch(i){
            case 48 -> {
                ring(I,7,21,36,14);ring(G,7,43,27,14);
                l(P,5,23,39,41,24);star(H,16,12,8);
            }
            case 49 -> {palm();bolt(K,31,37,15);bolt(H,32,35,13);}
            case 50 -> {bolt(F,18,35,22);bolt(J,43,27,23);star(H,50,50,9);}
            case 51 -> {
                for(int y:new int[]{18,45}){
                    ring(y==18?F:I,6,20,y,11);ring(y==18?P:J,6,44,y,11);
                    l(H,4,25,y,39,y);
                }
            }
            case 52 -> {
                blade(P);bolt(J,15,19,15);l(F,5,32,56,45,45,55,29);
            }
            case 53 -> {
                p(F,5,11,26,23,32,17,38,23,59,11,54,38,32,56,10,38);
                p(J,32,17,38,23,59,11,54,38,32,56);
                pair(K,5,16,28,24,34);l(H,4,32,23,32,53);
            }
            case 54 -> {
                l(J,7,8,21,53,21);p(J,38,6,59,21,38,35);
                l(G,7,11,43,55,43);p(G,26,29,5,43,26,58);
            }
            case 55 -> {blade(J);p(G,5,4,26,13,20,27,9,29);l(K,4,10,15,17,19);}
            case 56 -> {heart(F);l(K,6,6,32,21,32,27,21,35,43,42,32,58,32);}
            case 57 -> {
                p(G,7,17,15,12,16,8,39,5,54,10,58,32,43,47,44,57,17,57,16,47,7,38);
                l(A,5,17,13,19,25,45,25,49,12);l(A,4,29,10,29,23);l(A,4,39,10,39,23);
                p(P,5,24,22,22,33,30,26,37,17,32,18,45,8,38);l(R,6,17,53,43,53);
            }
            case 58 -> {
                wings(J,4,14,10,12,12,27,15,7,20,7,21,30,26,20,30,23,25,45,11,47,6,36);
                pair(G,6,12,53,23,51);
            }
            case 59 -> {
                p(I,5,9,24,17,34,30,18,36,7,32,23,28,10,25,5,19,18,19);
                arrow(G);l(J,5,36,43,55,43);l(I,4,33,52,46,52);
            }
            case 60 -> {
                p(I,4,28,18,14,42,16,58,8,54,25,60,39,41,34,23,40,12,37);
                dot(K,15,27,4);l(K,5,24,19,28,27,24,35);
                l(K,4,33,21,36,27,33,33);wave(J,53);
            }
            case 61 -> {
                l(J,10,10,9,23,10,38,22,47,40,41,53,27,55,14,47,14,36,24,31);
                p(H,18,24,32,30,26,41);
                dot(P,46,16,5);dot(P,55,28,4);dot(P,54,49,4);
            }
            case 62 -> {
                p(G,5,7,22,15,42,15,59,7,57,27,51,44,32,59,13,44,7,27);
                p(H,15,39,25,42,32,36,39,42,49,39,44,50,32,57,20,50);
                pair(K,5,13,28,23,33);p(K,26,42,38,42,32,49);p(A,25,14,39,14,32,29);
                pair(A,4,17,18,21,21);
            }
            case 63 -> {
                l(P,7,11,54,36,29);gem(V,40,20,17);p(K,36,19,40,13,45,19,40,27);
                star(J,15,15,11);star(H,50,44,9);
            }
        }
    }
    private void horned(int c){
        wings(c,32,21,5,5,10,28,21,35,14,38,32,59);
        wings(K,12,19,27,27,26,33,17,29);
        wings(P,5,5,24,17,18,19);
        p(H,26,21,32,12,38,21,32,49);
    }
    private void bowl(int c){
        p(c,4,32,60,32,48,51,40,52,40,58,24,58,24,52,16,51);
        p(A,26,49,55,36,48,51,40,52,40,58,24,58);
        l(H,5,6,32,58,32);
    }
    private void journeys(int i){
        switch(i){
            case 64 -> {horned(V);pair(J,5,15,29,23,32);l(P,4,27,48,37,48);}
            case 65 -> {
                gem(V,31,29,24);shatter();l(I,5,13,56,49,56);star(H,51,13,8);
                p(J,4,23,14,24,10,34);
            }
            case 66 -> {gem(V,40,24,19);l(K,7,12,52,48,16);arrow(J);}
            case 67 -> {
                p(T,4,38,32,21,60,38,45,54,18,54);
                p(K,12,38,32,27,52,38,32,48);
                star(V,32,33,15);dot(P,15,12,5);dot(I,50,16,4);
            }
            case 68 -> {
                p(R,4,7,24,23,27,7,40,26,60,11,54,42,43,55,20,55,8,40);
                flame(32,48,15);
            }
            case 69 -> {
                l(V,8,12,54,12,10,52,10,52,54);
                l(P,5,7,56,57,56);star(F,32,33,15);dot(H,42,19,3);
            }
            case 70 -> {
                p(V,6,13,39,6,60,21,38,23,29,17,18,20,22,29,44,29,56,39,47,55,6,55,
                    16,45,39,44,41,39,14,38,5,29);
                l(H,5,11,13,38,8,52,17);dot(K,36,15,4);p(F,44,22,54,21,47,31);
            }
            case 71 -> {bowl(G);dot(V,32,19,12);star(H,30,17,7);p(J,33,11,43,4,52,6,43,14);}
            case 72 -> {
                bowl(J);dot(V,19,18,11);dot(V,45,18,11);
                dot(H,16,15,4);dot(H,42,15,4);
            }
            case 73 -> {
                dot(P,17,15,10);p(G,4,45,7,30,18,27,30,33,26,46);
                dot(I,46,15,10);p(J,36,46,33,32,47,27,57,32,60,45);
                l(H,6,11,52,22,57,42,57,53,52);
            }
            case 74 -> {
                pair(J,7,7,13,9,32,21,48,32,55);
                p(P,15,22,24,12,32,19,40,12,49,22,32,42);
                star(R,32,26,9);
            }
            case 75 -> {palm();dot(K,38,19,16);dot(V,38,19,12);star(H,38,19,9);}
            case 76 -> {
                ring(G,7,43,20,13);l(P,8,32,30,10,52);
                l(G,6,15,48,24,57);l(G,5,23,40,30,47);dot(I,43,20,5);
            }
            case 77 -> {
                p(B,4,30,32,15,60,30,60,42,32,57,4,42);
                l(V,5,6,31,32,45,58,31);pair(P,6,12,31,12,11);star(H,32,21,15);
            }
            case 78 -> {ring(G,5,32,32,25);star(P,32,32,24);dot(J,32,32,6);}
            case 79 -> {
                p(J,11,32,32,13,53,32,53,55,11,55);
                l(P,7,6,30,32,8,58,30);p(K,25,37,39,37,39,56,25,56);dot(G,34,45,2);
            }
        }
    }
    private void crown(int c){
        p(c,4,15,21,28,32,6,43,28,60,15,53,46,11,46);
        p(P,4,15,20,30,11,46);p(G,60,15,44,30,53,46);
        l(P,6,14,54,50,54);gem(K,32,33,11);
    }
    private void quarter(boolean north,boolean west,boolean allies){
        int x=west?15:49,y=north?15:49;
        int c=allies?J:F;
        if(allies){
            l(I,5,15,15,49,15,49,49,15,49,15,15);
            star(P,32,32,10);
        }else{
            ring(R,5,32,32,24);dot(K,32,32,15);
            p(P,22,27,32,38,42,27,32,46);
        }
        for(int a:new int[]{15,49})for(int b:new int[]{15,49}){
            if(a==x&&b==y)continue;
            dot(K,a,b,7);dot(c,a,b,4);
        }
        dot(K,x,y,15);
        if(allies)star(H,x,y,14);
        else p(P,x-11,y-11,x+11,y-11,x+11,y+11,x-11,y+11);
    }
    private void arena(int i){
        if(i>80&&i<85||i>86&&i<91){
            boolean allies=i>=87;
            int q=i-(allies?87:81);
            quarter(q<2,q%2==0,allies);
            return;
        }
        switch(i){
            case 80 -> {
                ring(R,6,32,32,24);
                arc(P,5,32,31,14,26,249);
                p(R,47,6,58,26,36,20);dot(H,31,31,6);
            }
            case 85 -> {crown(R);p(K,3,46,53,3,60,7,17,46);l(H,5,11,45,56,5);}
            case 86 -> {
                dot(G,32,15,9);dot(J,12,24,7);dot(J,52,24,7);
                wings(T,3,51,4,36,15,33,29,42,30,51);
                p(P,18,55,21,32,32,26,43,32,46,55);
            }
            case 91 -> {crown(J);dot(H,32,33,5);dot(H,16,36,4);dot(H,48,36,4);}
            case 92 -> {
                wings(R,32,34,22,15,4,6,6,34,15,25,23,45,32,52);
                wings(P,5,8,16,23,9,33);p(F,23,12,32,20,41,12,43,35,32,57,21,35);
                pair(K,4,25,28,29,32);
            }
            case 93 -> {horned(R);star(K,40,35,21);star(H,40,35,17);}
            case 94 -> {ring(V,6,32,32,24);shatter();star(H,46,22,14);star(J,18,47,11);}
            case 95 -> {
                wings(R,4,13,27,27,32,38,32,54,12,41);
                wings(H,7,13,19,22,16,34);wings(P,21,26,30,32,25,42);
                star(I,32,13,11);
            }
        }
    }
    private void laurel(){
        pair(G,5,6,28,12,45,25,55,32,56);
        wings(P,6,27,6,11,15,20,13,34);
        wings(P,13,46,19,34,25,43,23,51);
    }
    private void honours(int i){
        switch(i){
            case 96 -> {laurel();star(P,32,23,20);dot(R,32,23,5);}
            case 97 -> {
                arc(G,6,17,47,36,4,82);l(H,3,19,11,13,51,53,45);arrow(I);
            }
            case 98 -> blade(I);
            case 99 -> {
                ring(I,6,25,25,18);p(B,9,28,26,9,40,18,31,36);star(H,22,21,11);
                p(G,27,58,53,23,58,12,59,29,37,58);l(P,5,27,39,48,54);
            }
            case 100 -> {
                wings(R,6,7,20,13,32,14,32,38,20,42,9,31);
                pair(P,5,13,21,24,25);p(I,13,41,32,51,51,41,32,60);
                star(H,32,34,11);
            }
            case 101 -> {
                p(R,6,52,28,20,58,5,43,34);p(H,6,52,43,34,26,50);
                l(G,5,27,56,48,43,57,27);star(P,14,15,11);
            }
            case 102 -> {
                ring(J,5,32,32,24);ring(I,4,32,32,12);
                for(int j=0;j<5;j++){
                    double t=j*Math.PI*2/5;
                    dot(P,32+(int)Math.round(23*Math.sin(t)),32-(int)Math.round(23*Math.cos(t)),6);
                }
            }
            case 103 -> {
                p(R,15,25,20,10,32,5,44,10,49,25,58,39,6,39);
                p(P,7,45,57,45,57,57,7,57);dot(G,32,21,10);star(H,32,21,8);
            }
            case 104 -> {horned(G);star(H,32,23,12);pair(F,4,7,41,16,53);}
            case 105 -> {
                p(I,3,49,15,18,29,49);p(G,35,49,49,18,61,49);
                p(J,15,49,32,6,49,49);p(H,23,28,32,6,41,28,31,23);
                l(P,5,7,55,57,55);
            }
            case 106 -> {
                shield(R);pair(H,5,19,21,20,34);pair(P,5,27,18,28,39);
                l(K,5,14,36,48,19);
            }
            case 107 -> {
                p(F,29,5,6,18,8,40,29,57);p(J,35,5,58,18,56,40,35,57);
                star(K,32,31,23);star(H,32,31,14);
            }
            case 108 -> {
                p(B,10,18,32,6,54,18,49,45,15,45);l(I,6,13,17,32,10,51,17);
                l(K,7,18,26,46,26);l(P,5,32,14,32,43);
                pair(P,4,8,9,14,20);l(G,6,14,54,50,54);
            }
            case 109 -> {
                wings(P,7,5,20,22,14,28,5,18);
                p(I,9,24,20,12,44,12,55,24,49,43,32,48,15,43);
                pair(B,6,17,25,25,29);l(K,5,26,38,38,38);l(G,6,14,54,50,54);
            }
            case 110 -> {
                wings(P,5,8,10,19,19,21,15,31,5,24);
                p(A,14,12,32,17,50,12,46,44,18,44);pair(K,4,20,20,25,25);
                p(F,21,31,43,31,41,44,23,44);dot(K,27,37,3);dot(K,37,37,3);
                l(G,6,14,54,50,54);
            }
            case 111 -> crown(G);
        }
    }
    private void swift(int c){
        p(c,4,45,23,29,7,30,39,11,60,9,30,33,47,29,21,53,7,56,21,39);
        l(P,4,18,21,32,14);
    }
    private void mail(int c,int y){
        p(c,7,y,57,y,57,y+31,7,y+31);l(K,5,8,y+2,32,y+18,56,y+2);
        l(H,4,10,y+3,32,y+17,54,y+3);dot(R,32,y+19,6);
    }
    private void fork(int x){
        l(G,6,x,12,x,56);l(I,5,x-12,9,x-12,24,x,31,x+12,24,x+12,9);l(H,5,x,5,x,23);
    }
    private void shadows(int i){
        switch(i){
            case 112 -> {eye(V,31);star(P,13,10,8);star(J,49,52,9);}
            case 113 -> swift(V);
            case 114 -> {arc(V,6,31,31,23,72,223);star(I,35,32,23);star(H,51,13,8);}
            case 115 -> {blade(V);pair(I,4,6,31,10,18,21,9);}
            case 116 -> {
                p(V,4,54,29,32,5,25,59,8,37,31,55,34);p(H,4,54,37,31,55,34);
                l(I,4,12,12,26,12);l(I,4,35,54,53,54);
            }
            case 117 -> {
                dot(V,32,27,23);p(V,18,36,46,36,44,57,20,57);
                dot(K,21,26,7);dot(K,43,26,7);pair(K,4,27,46,27,58);
                l(H,4,8,51,56,8);
            }
            case 118 -> {mail(G,21);arc(J,4,29,24,17,55,98);p(J,8,19,16,4,24,19);}
            case 119 -> {l(P,5,18,7,46,7);l(G,5,12,15,52,15);mail(I,24);}
            case 120 -> {
                p(A,9,6,41,6,41,57,9,57);l(P,5,10,56,10,7,41,7,41,56);
                dot(H,31,32,4);l(G,5,47,21,56,15);l(J,5,48,33,58,33);l(G,5,47,44,56,50);
            }
            case 121 -> {
                p(J,32,5,49,26,51,34,40,43,24,43,13,34,15,26);
                p(I,32,6,32,33,17,34);star(H,32,28,9);wave(I,54);
            }
            case 122 -> {
                g.rotate(Math.PI/4,32,32);fork(32);g.rotate(-Math.PI/4,32,32);
                l(J,4,9,34,19,24);l(J,4,24,55,36,43);
            }
            case 123 -> {fork(32);pair(J,5,10,46,20,36);}
            case 124 -> {
                l(G,6,9,12,52,54);p(I,4,20,20,4,29,16,14,32);
                blade(P);l(R,4,15,42,23,50);
            }
            case 125 -> {
                l(I,4,7,8,13,36,27,54,54,57);l(I,4,8,9,32,14,57,38,55,56);
                l(I,4,9,10,54,55);arrow(G);
            }
            case 126 -> {
                l(I,6,49,7,49,57);l(B,5,56,17,56,31);l(B,5,56,40,56,49);
                p(J,6,26,23,5,40,26,29,26,29,56,17,56,17,26);
            }
            case 127 -> {
                l(G,6,10,7,44,41);p(G,7,6,20,6,25,20,11,19);
                blade(I);star(H,33,31,10);
            }
        }
    }
    private void draw(int index){
        if(index<16)mine(index);
        else if(index<32)realms(index);
        else if(index<48)relics(index);
        else if(index<64)grafts(index);
        else if(index<80)journeys(index);
        else if(index<96)arena(index);
        else if(index<112)honours(index);
        else shadows(index);
    }
    private static BufferedImage paint(){
        BufferedImage sheet=new BufferedImage(1024,512,BufferedImage.TYPE_INT_ARGB);
        for(int n=0;n<128;n++){
            var cell=sheet.getSubimage(n%16*64,n/16*64,64,64);
            var ink=cell.createGraphics();
            try{new QuestActionSheet(ink).draw(n);}
            finally{ink.dispose();}
        }
        return sheet;
    }
    private static void inspect(BufferedImage sheet){
        var seen=new HashSet<Integer>();
        var preview=new BufferedImage(12,12,BufferedImage.TYPE_INT_ARGB);
        for(int i=0;i<128;i++){
            var cell=sheet.getSubimage(i%16*64,i/16*64,64,64);
            for(int k=0;k<64;k++){
                int border=cell.getRGB(k,0)|cell.getRGB(k,63)|cell.getRGB(0,k)|cell.getRGB(63,k);
                if((border>>>24)!=0)throw new IllegalStateException("Edge: "+i);
            }
            var ink=preview.createGraphics();
            try{
                ink.setComposite(AlphaComposite.Src);
                ink.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                ink.drawImage(cell,0,0,12,12,null);
            }finally{ink.dispose();}
            var pixels=preview.getRGB(0,0,12,12,null,0,12);
            int count=0;
            for(int c:pixels)if((c>>>24)>127)count++;
            if(count<15||!seen.add(java.util.Arrays.hashCode(pixels)))throw new IllegalStateException("Icon: "+i);
        }
    }
    public static void main(String[] args) throws IOException {
        if(args.length>1)throw new IllegalArgumentException("QuestActionSheet [quest_actions.png]");
        BufferedImage sheet=paint();
        inspect(sheet);
        if(args.length==1){
            Path file=Path.of(args[0]);
            if(!file.getFileName().toString().equals("quest_actions.png"))throw new IllegalArgumentException(file.toString());
            ImageIO.setUseCache(false);
            var bytes=new ByteArrayOutputStream();
            if(!ImageIO.write(sheet,"png",bytes))throw new IOException("PNG");
            Files.write(file,bytes.toByteArray(),StandardOpenOption.CREATE_NEW);
        }
        System.out.println("QuestActionSheet OK 128 icons (64px, 12px)");
    }
}
