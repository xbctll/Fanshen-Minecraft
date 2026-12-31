package fanshen.mine;

import java.util.*;

/** 局部图纸。北面上岸，两翼留出兽径，南面沿台阶登上心灯台。 */
final class VaultPlans {
    record Cell(int x,int y,int z){}
    static final Cell LAND=new Cell(0,1,-24), TABLET=new Cell(0,2,-17), HEART=new Cell(0,6,19);
    static final Cell[] DIALS={new Cell(-12,2,-1),new Cell(0,2,5),new Cell(12,2,-1)};
    static final Cell[] STEPS={new Cell(-10,0,-5),new Cell(0,0,0),new Cell(10,0,5)};
    static final Cell[] NESTS={new Cell(-20,1,5),new Cell(20,1,5)};
    static final String[] STELA={"chiseled_stone_bricks","chiseled_red_sandstone","chiseled_deepslate",
        "chiseled_polished_blackstone","chiseled_quartz_block"};
    static final String[] MARK={"cyan_glazed_terracotta","yellow_glazed_terracotta","light_blue_glazed_terracotta",
        "orange_glazed_terracotta","purple_glazed_terracotta"};
    static final String[] LIGHT={"sea_lantern","shroomlight","sea_lantern","shroomlight","pearlescent_froglight"};
    // 只保护谜物及给出答案的嵌灯、刻度与白箍。通道、墙面和普通地板仍可开采。
    static String critical(int d,Cell c){
        if(TABLET.equals(c))return STELA[d];
        if(HEART.equals(c))return LIGHT[d];
        for(int i=0;i<3;i++){
            if(d==2){
                Cell a=STEPS[i];
                if(c.equals(a))return MARK[d];
                if(c.y==0&&c.z==a.z-1&&c.x>=a.x&&c.x<=a.x+i)return LIGHT[d];
            }else if((i!=1||d==1||d==3)&&c.equals(DIALS[i]))return MARK[d];
        }
        if(d==0&&c.z==10&&Math.abs(c.x)==13&&c.y>=1&&c.y<=5)
            return c.y<=(c.x<0?1:3)?LIGHT[0]:"cyan_stained_glass";
        if(d==1&&c.x==12&&(c.y==7&&c.z==-4||c.y==10&&c.z==-3))return "smooth_sandstone";
        if(d==3&&Math.abs(c.x)==12&&c.y==13&&c.z==2)
            return c.x<0?"oxidized_copper":"light_blue_stained_glass";
        if(d==4&&c.y==0&&c.z==-4&&(c.x>=-13&&c.x<=-11||c.x==11))return LIGHT[4];
        return null;
    }
    private final Map<Cell,String> blocks=new LinkedHashMap<>();
    private final int d;
    private final String stone,rib,trim,glass,lamp;

    static Map<Cell,String> draw(int realm){
        var plan=new VaultPlans(realm);
        plan.court();
        switch(realm){
            case 0->plan.dock();
            case 1->plan.kilns();
            case 2->plan.roost();
            case 3->plan.foundry();
            case 4->plan.orbits();
            default->throw new IllegalArgumentException("未知界域");
        }
        plan.shrine();
        // 只在图纸上裁掉侵入兽径的船肋和树枝，不清理世界中的任何方块。
        for(Cell nest:NESTS)for(int a=-2;a<=2;a++)for(int c=-2;c<=2;c++)for(int h=1;h<=3;h++)
            plan.blocks.remove(new Cell(nest.x+a,h,nest.z+c));
        return Collections.unmodifiableMap(plan.blocks);
    }
    private VaultPlans(int realm){
        d=realm;
        String[] p=Haven.SETS[d];
        stone=p[0];rib=p[1];trim=p[2];glass=p[5];lamp=LIGHT[d];
    }
    void put(int x,int y,int z,String material){blocks.put(new Cell(x,y,z),material);}
    void shaft(int x,int z,int low,int high,String material){
        for(int y=low;y<=high;y++)put(x,y,z,material);
    }
    void lintel(int a,int b,int y,int z,String material){
        for(int x=a;x<=b;x++)put(x,y,z,material);
    }
    void arch(int x,int z,int r,int h){
        for(int i=-r;i<=r;i++){
            int y=h+(int)Math.round(0.75*Math.sqrt(r*r-i*i));
            put(x+i,y,z,Math.abs(i)%4==0?trim:rib);
            put(x+i,y+1,z,stone);
            if(Math.abs(i)==r)shaft(x+i,z,1,h-1,rib);
        }
        put(x,h+r*3/4-1,z,"chain");put(x,h+r*3/4-2,z,lamp);
    }
    void court(){
        // 各座轮廓不同。两条横向兽径共用同一宽度，避免把生物刷进墙里。
        for(int z=-27;z<=25;z++){
            int width=z<-19?9+(z+27):z>13?Math.max(13,26-(z-13)):25;
            if(d==4&&z>=-18&&z<=12)width=24+(int)Math.round(2*Math.cos(z*.52));
            if(d==2&&z<0&&z>=-16)width=21;
            for(int x=-width;x<=width;x++){
                int a=Math.abs(x);
                boolean border=a==width||z==-27||z==25;
                String floor=border?rib:a==3||Math.abs(z-5)==3&&a>=6?trim:stone;
                if(a<3&&z%6==0||a==18&&z%4==0)floor=lamp;
                if(a==0&&z%6!=0)floor=Haven.SETS[d][4];
                put(x,0,z,floor);
                if(border){
                    put(x,-1,z,rib);
                    put(x,1,z,(x+z)%5==0?lamp:trim);
                }
                if((a==5||a==15)&&z%9==0)shaft(x,z,-3,-1,rib);
            }
        }
        for(int sign:new int[]{-1,1}){
            for(int z:new int[]{-16,-10,11,15}){
                shaft(sign*17,z,1,6,rib);put(sign*17,7,z,lamp);
                lintel(sign*17-1,sign*17+1,5,z,trim);
            }
            for(int z=-16;z<=14;z++)put(sign*17,6,z,z%5==0?lamp:stone);
        }
        arch(0,-20,6,5);
    }
    void dock(){
        // 干船坞的对称龙骨与不等高水尺。玻璃下面有潮光，舷外留出水草的剪影。
        for(int sign:new int[]{-1,1}){
            int cx=sign*12;
            for(int z=-13;z<=11;z++){
                int half=5-Math.max(0,(Math.abs(z+1)-5)/2);
                for(int dx=-half;dx<=half;dx++){
                    put(cx+dx,0,z,Math.abs(dx)==half?"warped_planks":glass);
                    if((dx+z)%4==0)put(cx+dx,-1,z,lamp);
                }
                if((z+13)%4==0){
                    for(int k:new int[]{-1,1})for(int j=1;j<=5;j++){
                        int x=cx+k*(half+j/2);
                        put(x,j,z,j==5?trim:"stripped_warped_stem");
                        if(j%2==0)put(x,j-1,z,trim);
                    }
                }
            }
            arch(cx,9,5,5);
            for(int h=1;h<=5;h++){
                put(cx, h, 10,(h%2==1)?stone:rib);
                put(cx+sign,h,10,h<=(sign<0?1:3)?lamp:glass);
            }
            for(int j=0;j<7;j++){
                int x=sign*(20+j%3),z=-16+2*j;
                shaft(x,z,1,1+j%4,"warped_wart_block");
                put(x,2+j%4,z,j%2==0?"cyan_stained_glass":trim);
            }
        }
    }
    void kilns(){
        // 三眼风井，只有中井直通天光。双白箍窑藏在右侧残墙后。
        for(int i=0;i<DIALS.length;i++){
            Cell c=DIALS[i];
            int h=i==1?14:10+i;
            for(int y=1;y<=h;y++){
                int r=y>h-3?2:y>6?3:4;
                String band=y==7||i==2&&y==10?"smooth_sandstone":y%3==0?trim:rib;
                for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++){
                    if(Math.max(Math.abs(a),Math.abs(b))!=r||Math.abs(a)+Math.abs(b)>2*r-1)continue;
                    if(y<5&&(Math.abs(a)<2||Math.abs(b)<2))continue;
                    put(c.x+a,y,c.z+b,y==4&&Math.abs(a)==2?lamp:band);
                }
            }
            if(i!=1)for(int k=-2;k<=2;k++)lintel(c.x-2,c.x+2,h+1,c.z+k,rib);
        }
        for(int side:new int[]{-1,1})for(int t=0;t<7;t++){
            int x=side*(19+t%2),z=-17+t*2,h=2+(t*3)%7;
            for(int y=1;y<=h;y++)put(x,y,z,y%4==0?"yellow_terracotta":"red_terracotta");
            if(t%2==1){shaft(x+side,z,1,4,"mangrove_roots");put(x+side,5,z,"brown_mushroom_block");}
        }
    }
    void roost(){
        for(int side:new int[]{-1,1}){
            for(int t=0;t<4;t++){
                int x=side*(t%2==0?18:15),z=t<2?-15+t*6:11+(t-2)*4;
                int h=9+t;
                shaft(x,z,1,h,"spruce_log");
                for(int y=4;y<=h;y+=2){
                    int r=1+(h-y)/3;
                    for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++)if(Math.abs(a)+Math.abs(b)<=r){
                        put(x+a,y,z+b,"green_terracotta");
                        put(x+a,y+1,z+b,"snow_block");
                    }
                }
                for(int j=-1;j<=1;j++)put(x+j,3,z+1,"spruce_planks");
                put(x,4,z+1,"hay_block");
            }
            for(int x=-14;x<=14;x++){
                int z=x/2+side*2;
                put(x,0,z,"spruce_planks");
                put(x,8+x*x/30,z,"stripped_spruce_log");
                if(x%7==0)shaft(x,z,2,7+x*x/30,"chain");
                if(x%7==0)put(x,1,z,lamp);
            }
        }
        for(int x=-12;x<12;x++)put(x,0,x/2,x%2==0?"spruce_planks":"stripped_spruce_log");
        // 由浅到深的脚印与相邻铆钉一一对应。
        for(int i=0;i<3;i++){
            Cell c=STEPS[i];put(c.x,0,c.z,MARK[d]);
            for(int j=0;j<=i;j++)put(c.x+j,0,c.z-1,lamp);
        }
    }
    void foundry(){
        for(int side:new int[]{-1,1}){
            int x=side*12;
            for(int z=-14;z<=10;z++){
                for(int w=-2;w<=2;w++){
                    put(x+w,-1,z,(z+w)%3==0?lamp:trim);
                    put(x+w,0,z,Math.abs(w)==2?"polished_basalt":glass);
                }
                put(x,11,z,z%4==0?lamp:"polished_blackstone_bricks");
                if(z%6==0){shaft(x,z,7,10,"chain");put(x,6,z,lamp);}
            }
            for(int i=0;i<6;i++){
                int a=side*(20+i%3),b=-14+i*3;
                if(b>0)break;
                shaft(a,b,1,1+i%3,"crimson_stem");
                lintel(a-1,a+1,2+i%3,b,"nether_wart_block");put(a,3+i%3,b,lamp);
            }
            for(int j=0;j<4;j++){
                int a=side*(8+j*2);
                shaft(a,12,1,11+j*2,rib);shaft(a,13,1,11+j*2,stone);
                put(a,12+j*2,12,lamp);
            }
            for(int i=0;i<64;i++){
                double a=i*Math.PI/32;
                int dx=(int)Math.round(Math.cos(a)*5),y=8+(int)Math.round(Math.sin(a)*5);
                put(x+dx,y,2,side<0?"oxidized_copper":"light_blue_stained_glass");
                if(i%8==0)for(int j=1;j<5;j++)put(x+dx*j/5,8+(y-8)*j/5,2,trim);
            }
        }
        arch(0,7,6,8);
        for(int j=-1;j<=1;j++){
            shaft(0,5+j,10,18,"chain");
            lintel(-3,3,8,5+j,stone);lintel(-3,3,9,5+j,rib);
        }
    }
    // 无法在顶下找到足够净空时，封闭的炉胆隔开基岩顶。吊顶有炉肋、风帽和熔光窗。
    static Map<Cell,String> casing(Map<Cell,String> source){
        Map<Cell,String> hull=new LinkedHashMap<>(source);
        for(int x=-26;x<=26;x++)for(int z=-27;z<=27;z++){
            int a=Math.abs(x),b=Math.abs(z);
            hull.putIfAbsent(new Cell(x,0,z),"polished_basalt");
            boolean beam=x%7==0||z%7==0;
            int r=x*x+z*z;
            hull.put(new Cell(x,20,z),r<=9||r>=81&&r<=90?"shroomlight":
                beam?"polished_basalt":"polished_blackstone_bricks");
            if(a<26&&b<27)continue;
            int t=a==26?b:a;
            for(int h=1;h<20;h++){
                boolean slit=h>=6&&h<=14&&t%7==3;
                String block=slit?(h%4==2?"shroomlight":"orange_stained_glass"):
                    t%7==0?"polished_basalt":h==4||h==16?"red_nether_bricks":"blackstone";
                hull.putIfAbsent(new Cell(x,h,z),block);
            }
        }
        return hull;
    }
    void orbits(){
        for(int j=0;j<3;j++)for(int i=0;i<160;i++){
            double a=i*Math.PI/80;
            int x=(int)Math.round(16*Math.sin(a)),y=14+(int)Math.round(9*Math.cos(a));
            int z=4+(int)Math.round((j-1)*10*Math.sin(a)+Math.cos(a)*4);
            put(x,y,z,i%10==0?lamp:j==1?glass:trim);
            if(i%20==0)put(x,y+1,z,"amethyst_block");
        }
        for(int side:new int[]{-1,1}){
            int x=side*12;
            for(int i=0;i<(side<0?3:1);i++)put(x+i-1,0,-4,lamp);
            for(int j=0;j<5;j++){
                int a=side*(19+j%3),z=-14+j*3;
                shaft(a,z,1,1+j%4,"purpur_pillar");
                put(a,2+j%4,z,"magenta_stained_glass");put(a+side,2+j%4,z,lamp);
            }
        }
    }
    void shrine(){
        // 台阶每两格上升一格。灯台下留横穿的暗廊，中央台面有两侧护栏。
        for(int i=0;i<8;i++)lintel(-3,3,1+i/2,8+i,Haven.SETS[d][4]);
        for(int z=16;z<=23;z++){
            lintel(-8,8,4,z,stone);
            for(int side:new int[]{-1,1}){
                put(8*side,5,z,z%3==0?lamp:trim);
                if(z%3==1)shaft(7*side,z,1,3,rib);
            }
        }
        arch(0,21,6,10);
        for(int x=-5;x<=5;x++){
            int h=11+(5-Math.abs(x))/2;
            for(int z=16;z<=23;z++)put(x,h,z,z%3==0?rib:trim);
        }
        if(d!=2)for(int i=0;i<3;i++){
            if((d==0||d==4)&&i==1)continue;
            pedestal(DIALS[i],MARK[d]);
        }
        pedestal(TABLET,STELA[d]);pedestal(HEART,lamp);
    }
    void pedestal(Cell c,String top){
        put(c.x,c.y-1,c.z,rib);put(c.x,c.y,c.z,top);
        put(c.x-1,c.y-1,c.z,trim);put(c.x+1,c.y-1,c.z,trim);
    }
}
