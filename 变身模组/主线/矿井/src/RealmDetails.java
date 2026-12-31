package fanshen.mine;

/**
 * 遗迹装饰在建造地基后执行一次。主路保留净空，阵地上只铺同高度的整方块图案。
 * 水与熔浆用染色玻璃表现，不引入流体、陷阱、掉落容器或刷怪笼。
 */
final class RealmDetails {
    private RealmDetails(){}
    static void dress(Haven.Mason m){
        new Work(m).decorate();
    }
    private static final class Work {
        final Haven.Mason m;
        final int d,s,r;
        final String inlay,accent,stone,beam,glass;
        Work(Haven.Mason mason){
            m=mason;d=m.d;s=m.s;r=s==5?23:17+s%3;back=r-2;
            inlay=switch(d){
                case 0->"cyan_terracotta";case 1->"yellow_terracotta";case 2->"light_blue_terracotta";
                case 3->"red_terracotta";default->"purple_terracotta";};
            accent=switch(d){
                case 0->"warped_planks";case 1->"cut_sandstone";case 2->"white_concrete";
                case 3->"orange_terracotta";default->"magenta_terracotta";};
            stone=switch(d){
                case 0->"prismarine";case 1->"cut_red_sandstone";case 2->"stone_bricks";
                case 3->"polished_basalt";default->"end_stone_bricks";};
            beam=switch(d){
                case 0->"stripped_spruce_log";case 1->"brown_terracotta";case 2->"spruce_log";
                case 3->"polished_blackstone_bricks";default->"deepslate_bricks";};
            glass=m.pal[5];
        }
        void decorate(){
            floor();threshold();wings();frieze();
            switch(d){
                case 0->tide();case 1->red();case 2->frost();case 3->kiln();case 4->space();
            }
            undercroft();
        }
        // 纹路与首领攻击读法一致。潮位在六格、冻环在四至九格、火线沿中轴。
        void floor(){
            for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++){
                int a=Math.abs(x),b=Math.abs(z),q=a*a+b*b;
                if(q<=4||q>106||a==0||b==0)continue;
                String kind=null;
                switch(d){
                    case 0->{
                        if(27<=q&&q<=34)kind=a+b==7?accent:stone;
                        if(q<22&&a==b)kind=inlay;
                    }
                    case 1->{
                        if(a+b==5||a+b==10)kind=a%3==0?accent:inlay;
                        if(a==4&&b==4)kind=beam;
                    }
                    case 2->{
                        if(q>=13&&q<=17||q>=77&&q<=85)kind=accent;
                        if(a==b||a+b==8)kind=inlay;
                    }
                    case 3->{
                        if(a==1||b==1)kind=(a+b)%4==0?accent:inlay;
                        if(a==3&&b==3)kind=stone;
                    }
                    case 4->{
                        if(a+b==7)kind=stone;
                        int k=(a-5)*(a-5)+(z-(x<0?-3:3))*(z-(x<0?-3:3));
                        if(k==2||k==4)kind=accent;
                        if(k==0||q==8)kind=inlay;
                    }
                }
                if(z<0&&a<=2&&b<=9&&(a+b==6||a+b==10))kind=accent;
                if(kind!=null)m.put(x,0,z,kind);
            }
        }

        final String bone="smooth_sandstone",soot="deepslate_tiles",gold="yellow_terracotta";
        final int back;
        // 坐标统一按玩家由负 Z 进场、向正 Z 望向远景。所有装饰留在本层地基内。
        void set(int x,int y,int z,String material){
            if(y<1||y>32||Math.abs(x)>r||Math.abs(z)>r||Math.abs(x)+Math.abs(z)>r*2-4)return;
            if(y<6&&(x*x+z*z<121||Math.abs(x)<4||Math.abs(z)<4))return;
            if(s==1||s==4){
                if(y<8&&Math.abs(x)>=11&&Math.abs(z)<=10)return;
                // 正 X 侧留给既有的折梯和上层回廊，保留两格头顶净空。
                int q=r-5,rise=8+s;
                int step=z-q+rise+1;
                if(x>=q&&x<=q+1&&step>0&&step<=rise+1&&y>=step&&y<=step+2)return;
                if(x>=4&&x<=q+1&&Math.abs(z-q)<=1&&y>=rise+2&&y<=rise+4)return;
            }
            m.put(x,y,z,material);
        }
        void post(int x,int z,int start,int end,String kind){
            for(int j=start;j<=end;j++)set(x,j,z,kind);
        }
        void bar(int a,int b,int y,int z,String kind){
            for(int i=a;i<=b;i++)set(i,y,z,kind);
        }
        void spar(int x,int a,int b,int y,String kind){
            for(int j=a;j<=b;j++)set(x,y,j,kind);
        }
        void slash(int x0,int y0,int x1,int y1,int z,String kind){
            int n=Math.max(1,Math.max(Math.abs(x0-x1),Math.abs(y0-y1)));
            for(int j=0;j<=n;j++){
                float f=j/(float)n;
                set(Math.round(x0+(x1-x0)*f),Math.round(y0+(y1-y0)*f),z,kind);
            }
        }
        void curve(int x,int y,int z,int radius,int vertical,int from,int to,String material){
            for(int i=from;i<=to;i+=5){
                double f=i*Math.PI/180;
                set(x+(int)Math.round(radius*Math.cos(f)),y+(int)Math.round(vertical*Math.sin(f)),z,material);
            }
        }
        void window(int x,int y,int z,int w,int h,String border,String color){
            for(int i=-w;i<=w;i++)for(int j=-h;j<=h;j++){
                int dist=i*i*h*h+j*j*w*w;
                if(dist<=w*w*h*h)set(x+i,y+j,z,dist<=(w-1)*(w-1)*h*h?color:border);
            }
        }
        void corbel(int x,int y,int z,int size,String kind){
            bar(x-size,x+size,y,z,kind);spar(x,z-size,z+size,y,kind);
        }
        void eaves(int x,int y,int z,int half,int rows,String ridge,String wall){
            // 两端挑起，出檐下另压一道收边，侧面能看清椽线。
            for(int i=-half;i<=half;i++){
                int j=Math.abs(i),tilt=j==half?2:j>=half-2?1:0;
                for(int k=-rows;k<=rows;k++){
                    int depth=rows-Math.abs(k);
                    int level=y+depth+tilt;
                    set(x+i,level,z+k,depth==rows||depth==0?ridge:wall);
                    if(Math.abs(k)==rows&&j>0&&j<half)set(x+i,level-1,z+k,wall);
                }
            }
            for(int dir:new int[]{-1,1})set(x+half*dir,y+rows+3,z,ridge);
        }
        void cloth(int x,int y,int z,int length,int dir,String silk,String trim){
            for(int i=0;i<=2;i++){
                int a=x+i*dir,end=y-length+(i==1?2:0);
                post(a,z,end,y,silk);
                set(a,y+1,z,beam);set(a,end,z,trim);
                set(a,y-(i==1?3:2),z-1,trim);
            }
        }
        void axle(int x,int z,int height){
            post(x,z,1,height,beam);corbel(x,1,z,1,stone);
            set(x,2,z-1,accent);corbel(x,height-1,z,1,stone);
            for(int i:new int[]{-1,1}){
                set(x+i,height,z,beam);set(x+i*2,height+1,z,beam);
                set(x+i,height-2,z,accent);
            }
            set(x,height+2,z,accent);
        }
        void lamps(int x,int y,int z,int length){
            post(x,z,y-length+1,y,beam);
            set(x,y-length,z,"shroomlight");
            set(x,y-length-1,z,stone);
        }
        void hall(int x,int y,int z,int width,int levels){
            for(int k=0;k<levels;k++){
                int high=y+4*k,w=width-k;
                for(int dir:new int[]{-1,1}){
                    post(x+dir*(w-1),z,high-2,high+1,beam);
                    post(x+dir*(w-2),z,high-1,high,glass);
                }
                bar(x-w,x+w,high+1,z,stone);
                eaves(x,high+1,z,w+1,1,soot,beam);
            }
            post(x,z,y+levels*4-1,y+levels*4+2,accent);
        }
        void threshold(){
            // 从内场望回去，入口永远由一对短旗标记。
            int z=-r+2,h=s==5?12:7;
            for(int dir:new int[]{-1,1}){
                int x=dir*6;axle(x,z,h);
                cloth(x+dir,h,z,4,dir,inlay,accent);
                lamps(x-dir*2,h,z,2);
                for(int j=1;j<=3;j++)set(x-dir*j,h-3+j,z,beam);
            }
            bar(-6,6,h,z,beam);bar(-7,7,h+1,z,stone);
            set(0,h,z,accent);
            switch(d){
                case 0->eaves(0,h+2,z,8,1,beam,accent);
                case 1->{for(int i=-8;i<=8;i+=2)set(i,h+2,z,accent);}
                case 2->{for(int i=-6;i<=6;i+=3)post(i,z,h+2,h+4-Math.abs(i)/3,glass);}
                case 3->{for(int i:new int[]{-6,6})corbel(i,h+2,z,2,soot);}
                case 4->{curve(0,h+2,z,6,6,0,180,accent);post(0,z,h+3,h+5,glass);}
            }
        }
        void wings(){
            // 足下的交叉纹与主通道同高。侧檐高于玩家和弓线，靠近基座外缘。
            for(int dir:new int[]{-1,1}){
                int x=(r-2)*dir,h=s==5?11:7;
                for(int z:new int[]{-9,9}){
                    if(s!=1&&s!=4)axle(x,z,h);
                    else post(x,z,8,h+4,beam);
                    for(int step=0;step<4;step++){
                        int a=x-dir*step;
                        set(a,h+step,z,stone);set(a,h+step+1,z,inlay);
                    }
                }
                if(s==2||s==5){
                    spar(x,-11,11,h+2,stone);spar(x+dir,-10,10,h+1,accent);
                    for(int z=-10;z<=10;z+=5){
                        spar(x-dir,z-1,z+1,h+1,inlay);
                        set(x-dir,h,z,glass);
                    }
                }
                // 同处遗迹中，边廊上的节纹数标明地点次序。
                for(int j=0;j<=s;j++){
                    int z=2*j-s;
                    set(x,h+3,z,inlay);set(x,h+4,z,accent);
                }
                spar(x,-12,12,h+2,beam);
                for(int a:new int[]{-1,1})post(x,12*a,1,h+2,beam);
            }
        }
        void frieze(){
            // 两侧只在高处作出符号。近看可辨出侧廊的地界，地面仍能直通四面出口。
            for(int dir:new int[]{-1,1}){
                int x=dir*(r-2);
                for(int a:new int[]{-1,1}){
                    int cap=Math.min(r-4,12)*a;
                    int h=s==5?13:9;
                    for(int k=0;k<4;k++){
                        int xo=x-dir*(2+k);
                        set(xo,h+2-k,cap,beam);set(xo,h+1-k,cap,inlay);
                    }
                    // 挂尾落在±12以外，避开侧翼楼梯。
                    for(int i=0;i<3;i++){
                        int v=cap-i*a;
                        if(Math.abs(v)<11)continue;
                        post(x-dir,v,h-5+i,h+2,glass);set(x-dir,h-5+i,v,accent);
                    }
                }
                int y=s==5?15:11;
                switch(d){
                    case 0->{
                        for(int i=-7;i<=7;i++){
                            int b=y+Math.abs(i)/2;
                            set(x,b,i,accent);set(x,b+1,i,beam);
                            if(Math.abs(i)>=3&&i%2==0)post(x,i,y-2,b-1,glass);
                        }
                        for(int q:new int[]{-1,1})post(x,q*7,8,y+4,beam);
                    }
                    case 1->{
                        for(int i=-8;i<=8;i++){
                            set(x,y,i,bone);if(i%2==0)set(x,y+1,i,stone);
                            if(i%4==0)post(x,i,8,y-1,stone);
                        }
                        post(x-dir,dir*4,y,y+6,beam);
                        for(int i=0;i<6;i++){
                            int v=dir*(4+i/2);
                            set(x-dir,y+4+i/2,v,"red_terracotta");set(x-dir,y+5+i/2,v,accent);
                        }
                    }
                    case 2->{
                        tree(dir*(r-6),-r+2,10);
                        for(int j=-8;j<=8;j+=4){
                            post(x,j,9,y+Math.abs(j)/2,glass);
                            set(x,y+Math.abs(j)/2,j,accent);
                            set(x-dir,9,j,stone);
                        }
                    }
                    case 3->{
                        for(int k=-9;k<=9;k++){
                            set(x,y+2,k,beam);
                            if(k%3==0)post(x,k,9,y+1,stone);
                            if(k%6==0)set(x-dir,y,k,glass);
                        }
                    }
                    case 4->{
                        for(int i=-8;i<=8;i++){
                            int h=y+3-(int)Math.round(Math.sqrt(64-i*i));
                            set(x,h,i,accent);set(x,y*2+4-h,i,glass);
                        }
                        post(x,0,y-3,y+5,beam);
                    }
                }
            }
        }
        // 上层横台在入口会遮住半个远景，这里把各处图记做成廊下可见的吊饰。
        void undercroft(){
            if(s!=1&&s!=4)return;
            int z=r-7,top=s==1?11:14;
            for(int q:new int[]{-1,1}){
                post(3*q,z,top-3,top-1,beam);
                set(3*q,top-3,z-1,accent);
                slash(q*3,top-1,q,top-3,z,stone);
            }
            if(s==1){
                switch(d){
                    case 0->{ // 桥下的小钟与檐顶大钟成对。
                        bar(-2,2,6,z,beam);bar(-1,1,7,z,"orange_terracotta");bar(-1,1,8,z,"orange_terracotta");
                        post(0,z,9,10,beam);set(0,7,z-1,bone);
                    }
                    case 1->{
                        wheel(0,8,z,2,inlay,beam);
                        for(int q:new int[]{-1,1})post(2*q,z,8,10,"red_terracotta");
                    }
                    case 2->{
                        for(int q:new int[]{-1,1}){
                            slash(q*3,10,q,7,z,beam);post(q,z,6,7,glass);
                            set(q,7,z-1,"snow_block");
                        }
                    }
                    case 3->{
                        for(int q:new int[]{-1,1}){wheel(q*2,8,z,2,"orange_terracotta",soot);set(q*2,8,z-1,glass);}
                    }
                    case 4->{
                        post(0,z,8,10,glass);window(0,7,z-1,1,1,bone,accent);
                    }
                }
            }else{
                switch(d){
                    case 0->{
                        for(int j=0;j<=2;j++){
                            bar(-2,2,8+j,z,glass);set(0,8+j,z-1,"yellow_stained_glass");
                        }
                        bar(-2,2,11,z,beam);bar(-2,2,7,z,beam);set(0,6,z,bone);
                        post(0,z,12,13,beam);set(0,9,z,"shroomlight");
                    }
                    case 1->{
                        for(int q:new int[]{-1,1}){
                            slash(2*q,12,0,9,z,bone);slash(2*q,6,0,9,z,bone);
                        }
                        bar(-2,2,12,z,beam);bar(-2,2,6,z,beam);set(0,9,z-1,gold);
                    }
                    case 2->{
                        for(int j=0;j<5;j++){
                            int b=6+j;bar(-j/2,j/2,b,z+j/2,glass);
                            set(0,b,z-1,"white_concrete");
                        }
                        post(0,z,11,13,accent);
                    }
                    case 3->{
                        for(int q:new int[]{-1,1}){
                            slash(3*q,11,0,7,z,soot);slash(3*q,10,0,6,z,glass);
                        }
                        set(0,7,z-1,accent);
                    }
                    case 4->{
                        curve(0,9,z,3,3,0,360,stone);
                        post(0,z-1,9,11,accent);bar(0,2,9,z-1,accent);
                        set(0,9,z-2,"shroomlight");
                    }
                }
            }
        }
        void bell(int y,int z,String rim,String shell){
            for(int dir:new int[]{-1,1}){
                post(dir*3,z,y,y+4,shell);post(dir*3,z-1,y+1,y+3,rim);
                set(2*dir,y+5,z,shell);
            }
            bar(-2,2,y+5,z,shell);bar(-4,4,y,z,rim);bar(-3,3,y+1,z,shell);
            bar(-2,2,y+2,z,glass);bar(-2,2,y+3,z,glass);bar(-2,2,y+4,z,shell);
            set(0,y+2,z-1,accent);set(0,y+3,z-1,rim);
            set(0,y-1,z,"shroomlight");post(0,z,y+6,y+7,beam);
        }
        void gable(int height){
            for(int side:new int[]{-1,1})axle(side*8,back,height-2);
            bar(-8,8,height-1,back,beam);bar(-9,9,height,back,accent);
        }
        void tower(int x,int z,int h){
            for(int y=1;y<=h;y++){
                int w=y<4?2:1;
                for(int i=-w;i<=w;i++)for(int j=-w;j<=w;j++){
                    if(Math.abs(i)+Math.abs(j)>w+1)continue;
                    set(x+i,y,z+j,y%4==0?inlay:stone);
                }
                if(y%4==2)set(x,y,z-w,glass);
            }
            for(int k:new int[]{-1,1}){
                post(x+k,z-1,h+1,h+4,beam);post(x+k,z+1,h+1,h+4,beam);
            }
            bar(x-2,x+2,h,z-1,beam);
            post(x,z,h+1,h+3,glass);set(x,h+2,z-1,"shroomlight");
            eaves(x,h+4,z,3,2,beam,accent);
        }
        void tide(){
            switch(s){
                case 0->{
                    // 盐沼码头：甲板两端翘起，帆脚斜收，前桅挂一面风向旗。
                    for(int side:new int[]{-1,1}){
                        int mast=side*6,h=side>0?13:16;
                        bar(side<0?-11:4,side<0?-4:11,2,back,beam);
                        bar(side<0?-11:4,side<0?-4:11,3,back-1,accent);
                        bar(side<0?-9:4,side<0?-4:9,4,back,beam);
                        post(mast,back,1,h,beam);bar(mast-3,mast+3,h-2,back,beam);
                        for(int j=0;j<8;j++){
                            int w=3-j/3;
                            bar(mast-w+1,mast+w,h-3-j,back-1,j==5?inlay:side<0?bone:"light_blue_terracotta");
                        }
                        bar(mast-3,mast+3,h-11,back,beam);
                        slash(mast,3,mast+side*5,6,back,beam);spar(mast,back-3,back+2,2,beam);
                        lamps(mast+2,h-2,back,3);bar(mast,mast+2,h,back,"red_terracotta");
                        post(mast+side*4,back-1,1,7,beam);set(mast+side*4,8,back-1,bone);
                    }
                }
                case 1->{
                    gable(19);bell(12,back,beam,"orange_terracotta");eaves(0,20,back,10,2,beam,stone);
                    for(int side:new int[]{-1,1})cloth(side*6,18,back-1,8,side,accent,bone);
                }
                case 2->{
                    // 鲸骨由大到小逐段收束，最后一对尾鳍在进场时可见。
                    for(int k=0;k<5;k++){
                        int z=back-k,r0=11-k;
                        curve(0,6,z,r0,9-k,0,180,bone);
                        set(0,15-k,z,accent);
                        for(int side:new int[]{-1,1})post(side*r0,z,1,7,bone);
                    }
                    for(int side:new int[]{-1,1}){
                        slash(0,15,8*side,21,back,bone);slash(0,17,8*side,21,back,bone);
                        slash(8*side,21,5*side,16,back,stone);
                    }
                }
                case 3->{
                    for(int z=back;z>=back-3;z-=3){
                        curve(0,5,z,10,9,0,180,accent);curve(0,5,z,9,8,0,180,glass);
                        for(int side:new int[]{-1,1})post(10*side,z,1,5,beam);
                    }
                    for(int side:new int[]{-1,1}){
                        tower(10*side,back-1,9);
                        for(int x=6;x<10;x++)post(side*x,back,1,7,glass);
                    }
                }
                case 4->{
                    tower(-8,back,16);tower(8,back,12);
                    hall(0,14,back,6,2);window(0,15,back-1,3,3,accent,glass);set(0,15,back-2,"shroomlight");
                    for(int side:new int[]{-1,1})slash(side*8,16,0,21,back-1,beam);
                }
                case 5->{
                    gable(16);hall(0,16,back,11,3);
                    curve(0,10,back-1,10,8,0,360,accent);curve(0,10,back-2,7,6,-40,275,glass);
                    bell(8,back-3,beam,"orange_terracotta");
                    for(int side:new int[]{-1,1}){tower(side*14,back-5,11);cloth(side*9,15,back-2,11,side,inlay,bone);}
                }
            }
        }

        void pennant(int x,int y,int z,int dir){
            post(x,z,y-4,y+2,beam);
            for(int j=1;j<=5;j++){
                int yy=y+2-j/3;
                post(x+dir*j,z,yy-(j==4?0:1),yy,j==1?gold:"red_terracotta");
            }
        }
        void wheel(int x,int y,int z,int w,String hub,String spoke){
            curve(x,y,z,w,w,0,360,spoke);
            for(int i=0;i<8;i++){
                double a=i*Math.PI/4;
                int dx=(int)Math.round(Math.cos(a)*w),dy=(int)Math.round(Math.sin(a)*w);
                slash(x,y,x+dx,y+dy,z,hub);set(x+dx,y+dy,z-1,spoke);
            }
            corbel(x,y,z-1,1,spoke);
        }
        void red(){
            String light="smooth_sandstone",clay="red_terracotta",cap="chiseled_sandstone";
            switch(s){
                case 0->{
                    // 横跨断流的水渠，三拱处留出通向背后栈桥的高洞。
                    for(int i:new int[]{-8,0,8}){
                        curve(i,10,back,4,5,0,180,light);
                        curve(i,10,back+1,4,5,0,180,stone);
                        curve(i,5,back,4,5,0,180,light);
                        curve(i,5,back+1,4,5,0,180,stone);
                        for(int k=-4;k<=4;k++)if(Math.abs(k)>1)post(i+k,back,11-Math.abs(k)/2,11,stone);
                    }
                    for(int j:new int[]{-12,-4,4,12}){axle(j,back,9);set(j,10,back-1,cap);}
                    for(int b=10;b<=11;b++)bar(-12,12,b,back,b==10?stone:light);
                    for(int x:new int[]{-12,-4,4,12})post(x,back,10,14,light);
                    bar(-12,12,15,back,stone);bar(-12,12,16,back,"cyan_stained_glass");
                    for(int i:new int[]{-1,1})pennant(i*9,19,back,i);
                }
                case 1->{
                    gable(15);
                    for(int dir:new int[]{-1,1}){
                        int x=dir*9;
                        for(int b=-2;b<=2;b++){
                            post(x+b,back,4,19,Math.abs(b)==2?stone:light);
                            if(b%2==0)set(x+b,20,back,light);
                            bar(x-2,x+2,13,back+b,beam);
                        }
                        post(x,back-1,15,17,soot);
                        pennant(x-dir,22,back,dir);
                        cloth(dir*4,14,back-1,8,dir,"red_terracotta",bone);
                    }
                    bar(-6,6,16,back,light);
                    for(int x=-6;x<=6;x+=2)set(x,17,back,stone);
                }
                case 2->{
                    // 日轮像一面铜镜，背面嵌盐白刻度。
                    window(0,12,back,6,6,clay,glass);
                    curve(0,12,back-1,7,7,0,360,light);
                    for(int dir:new int[]{-1,1}){
                        axle(dir*8,back,9);
                        slash(dir*7,16,dir*9,18,back-1,light);
                        for(int i=0;i<3;i++){
                            int a=dir*(5+2*i);post(a,back-2,1,6-i,cap);set(a,7-i,back-2,light);
                        }
                    }
                    post(0,back-1,18,21,light);set(0,12,back-1,"shroomlight");
                    bar(-7,7,7,back-1,clay);
                }
                case 3->{
                    for(int dir:new int[]{-1,1}){
                        int x=dir*8;
                        tower(x,back,9);pennant(x+dir*2,15,back,-dir);
                        for(int i=0;i<=9;i++)set(i*dir,9+i*i/23,back-2,i%3==0?cap:beam);
                        for(int i=2;i<9;i+=2)post(i*dir,back-2,8,9+i*i/23,light);
                        post(x+dir,back-1,15,18,"orange_stained_glass");
                    }
                    bar(-10,10,7,back-2,stone);bar(-10,10,7,back-1,light);
                    lamps(0,9,back,2);
                }
                case 4->{
                    // 倒悬的沙漏，从近处能看见中间一粒砂。
                    gable(23);
                    for(int dir:new int[]{-1,1}){
                        slash(dir*5,22,0,17,back,light);slash(dir*5,12,0,17,back,light);
                        for(int j=0;j<4;j++){
                            bar(-j,j,18+j,back,glass);bar(-j,j,16-j,back,glass);
                        }
                        post(dir*5,back,12,22,clay);
                    }
                    bar(-6,6,12,back,cap);bar(-6,6,22,back,cap);set(0,17,back-1,"shroomlight");
                    for(int j=-9;j<=9;j+=3)set(j,24,back,light);
                }
                case 5->{
                    // 玉座两翼像从崖壁劈开的岩片，正前方刻出金眼。
                    for(int dir:new int[]{-1,1}){
                        tower(dir*13,back-3,15);pennant(dir*13,21,back-3,-dir);
                        for(int i=1;i<=5;i++){
                            int h=26-i*3+(i==3?4:0),a=dir*(3+i*2);
                            post(a,back,3,h,stone);post(a+dir,back,5,h-1,clay);
                            post(a,back-1,7,h-3,i%2==1?cap:inlay);
                            set(a,h+1,back,light);
                        }
                        slash(dir*9,22,0,16,back-2,light);slash(dir*9,8,0,16,back-2,light);
                        cloth(dir*10,13,back-5,10,dir,clay,gold);
                    }
                    window(0,15,back,5,9,light,glass);
                    window(0,16,back-2,2,4,clay,"yellow_stained_glass");set(0,16,back-3,"shroomlight");
                    bar(-10,10,8,back-4,light);bar(-10,10,7,back-4,stone);
                }
            }
        }
        void tree(int x,int z,int h){
            post(x,z,1,h,beam);
            for(int j=0;j<3;j++){
                int y=h-2-j*3,w=j+1;
                corbel(x,y,z,w,"green_terracotta");
                corbel(x,y+1,z,w-1,"snow_block");
                for(int ax:new int[]{-1,1})for(int az:new int[]{-1,1})
                    if(w>=2)set(x+ax*(w-1),y,z+az*(w-1),w==2?"snow_block":"cyan_terracotta");
            }
            post(x,z,h,h+1,"snow_block");
        }
        void spire(int x,int z,int base,int height){
            for(int i=0;i<height;i++){
                int size=i<height/2?2:i<height-2?1:0;
                corbel(x,i+base,z,size,i%4==0?"snow_block":glass);
                set(x,i+base,z,i==height-2?"light_blue_terracotta":"white_concrete");
            }
        }
        void frost(){
            String chalk="white_concrete",face="light_blue_terracotta";
            switch(s){
                case 0->{
                    tower(-7,back,13);tree(7,back,15);tree(-12,back-2,11);tree(11,back-1,9);
                    for(int j=0;j<17;j++){
                        int y=13-Math.min(j,16-j)/2;
                        set(j-8,y,back,beam);if(j%3==0)set(j-8,y-1,back,glass);
                    }
                }
                case 1->{
                    for(int dir:new int[]{-1,1}){
                        tower(10*dir,back,15);
                        slash(10*dir,19,4*dir,16,back,soot);
                        slash(4*dir,16,2*dir,11,back,beam);
                        for(int i=0;i<3;i++){
                            int a=(i*2+5)*dir;post(a,back,13,15+i,beam);
                            set(a,13,back-1,chalk);
                        }
                        bar(dir<0?-10:4,dir<0?-4:10,12,back,face);
                    }
                    post(-2,back-1,11,14,glass);post(3,back-1,12,14,glass);
                }
                case 2->{
                    // 白鹿的两支角穿过屋脊，鹿眼留在进场视线高度。
                    for(int dir:new int[]{-1,1}){
                        int q=dir;
                        tree(q*10,back-1,14);
                        slash(q*2,12,q*10,20,back-2,chalk);
                        slash(q*4,14,q*5,21,back-2,chalk);
                        slash(q*7,17,q*8,23,back-2,chalk);
                        slash(q*7,17,q*12,16,back-2,chalk);
                        post(q*2,back-2,9,13,chalk);set(q*2,12,back-3,soot);
                    }
                    window(0,10,back-1,3,5,chalk,face);
                    set(0,7,back-2,soot);set(0,13,back-3,"shroomlight");
                    bar(-7,7,6,back,stone);
                }
                case 3->{
                    gable(15);bell(8,back,soot,face);
                    eaves(0,16,back,11,2,chalk,beam);
                    for(int i=-9;i<=9;i+=3)post(i,back-2,12+Math.abs(i/3)%2,14,glass);
                }
                case 4->{
                    // 由断续的冰梁引向天窗。
                    for(int dir:new int[]{-1,1}){
                        spire(dir*9,back-1,1,20);spire(dir*13,back-3,1,13);
                        for(int j=0;j<=5;j++){
                            int x=dir*(8-j),y=13+j;
                            bar(x-1,x+1,y,back,chalk);
                            bar(x-1,x+1,y,back-1,glass);
                            if(j%2==0)set(x,y-1,back-1,face);
                        }
                    }
                    window(0,21,back,4,4,chalk,glass);set(0,21,back-1,"shroomlight");
                }
                case 5->{
                    for(int dir:new int[]{-1,1}){
                        for(int i=0;i<4;i++)spire((5+3*i)*dir,back-i*2,1,25-i*4);
                        slash(2*dir,12,11*dir,20,back-3,glass);
                        slash(2*dir,12,11*dir,19,back-3,chalk);
                        slash(2*dir,12,6*dir,24,back-3,chalk);
                        post(dir*9,back-4,6,12,face);
                    }
                    spire(0,back,9,19);
                    window(0,13,back-3,3,5,chalk,glass);
                    set(0,13,back-4,"shroomlight");
                    curve(0,7,back-6,12,14,0,180,face);
                }
            }
        }

        void flare(int x,int z,int y,int h){
            for(int i=0;i<h;i++){
                int a=x+(i>h/2?1:0);
                set(a,i+y,z,"red_stained_glass");set(a,i+y,z-1,i%2==0?glass:"yellow_stained_glass");
                if(i<h-2)set(a-1,i+y,z,"red_terracotta");
                if(i<h/2)set(a+1,i+y,z,"orange_terracotta");
            }
            set(x,y,z-1,"shroomlight");
        }
        void kiln(){
            String hot="orange_stained_glass",ash="gray_terracotta",iron="cracked_polished_blackstone_bricks";
            switch(s){
                case 0->{
                    // 锻台上悬着工匠砸断的锤头，仍有两截铁索吊住它。
                    for(int i=0;i<4;i++)bar(-5+i,5-i,6+i,back,beam);
                    bar(-7,9,10,back,ash);bar(-9,11,11,back,iron);bar(-8,10,11,back-1,accent);
                    slash(-2,14,10,19,back,ash);
                    for(int i=0;i<5;i++)slash(-7+i,14-i,-3+i,19-i,back-1,i==0?accent:soot);
                    for(int dir:new int[]{-1,1}){
                        axle(dir*8,back,18);post(dir*4,back-1,15,23,iron);
                        flare(dir*10,back-3,2,7);
                    }
                    bar(-9,10,22,back,beam);
                }
                case 1->{
                    // 车轮与悬轨。原料色以玻璃表现，不把成矿方块当装饰。
                    bar(-13,13,12,back,beam);bar(-12,12,11,back-1,ash);
                    for(int dir:new int[]{-1,1}){
                        wheel(dir*6,11,back-4,3,soot,accent);axle(dir*9,back,11);
                        slash(dir*5,14,dir*9,19,back-3,ash);
                    }
                    for(int j=0;j<5;j++)bar(-5-j/2,5+j/2,13+j,back-3,j==4?iron:ash);
                    for(int i=-6;i<=6;i++)post(i,back-3,18,19+Math.floorMod(i,3),hot);
                    bar(-8,8,16,back-4,soot);set(0,15,back-4,"shroomlight");
                }
                case 2->{
                    for(int dir:new int[]{-1,1}){
                        for(int j=0;j<3;j++){
                            int a=(5+j*3)*dir,h=16-j*3;
                            slash(dir,7,a,h,back-j,"red_terracotta");
                            slash(dir,6,a,h-1,back-j,hot);
                            slash(a,h,dir*(3+j*2),h-6,back-1-j,accent);
                        }
                        axle(dir*7,back,7);
                    }
                    bar(-10,10,7,back-2,beam);flare(0,back-3,8,8);
                }
                case 3->{
                    for(int i=0;i<5;i++)bar(-5-i,5+i,6+i,back,i==4?iron:beam);
                    bar(-9,9,10,back-1,hot);
                    for(int dir:new int[]{-1,1}){
                        int x=dir*6;
                        axle(x,back,18);
                        post(x,back-2,11,17,hot);post(x-dir,back-2,13,17,"red_stained_glass");
                        bar(x-1,x+1,18,back-2,ash);spar(x,back-2,back,19,beam);
                    }
                    flare(-1,back-1,11,5);
                }
                case 4->{
                    gable(19);
                    for(int i=-9;i<=9;i++){
                        int height=21-Math.abs(i)/2;
                        set(i,height,back,iron);set(i,height-1,back,accent);
                        if(i%2==0)post(i,back,12,height-2,beam);
                    }
                    bar(-10,10,14,back-1,stone);
                    for(int dir:new int[]{-1,1})flare(dir*9,back-2,12,7);
                }
                case 5->{
                    for(int dir:new int[]{-1,1}){
                        for(int i=0;i<3;i++){
                            int x=dir*(6+i*4),h=23-4*i;
                            for(int a=-1;a<=1;a++){
                                post(x+a,back-i*2,1,h,a==0?iron:beam);
                                if(a==0)post(x+a,back-i*2-1,3,h-3,hot);
                            }
                            corbel(x,h-1,back-i*2,2,ash);flare(x,back-i*2,h,4);
                        }
                        slash(dir*3,8,dir*13,17,back-3,accent);
                        slash(dir*3,9,dir*13,18,back-3,beam);
                    }
                    window(0,15,back-1,7,8,iron,hot);
                    curve(0,15,back-2,7,8,0,360,ash);
                    for(int x=-4;x<=4;x+=2)post(x,back-3,9,20,beam);
                    bar(-6,6,11,back-4,iron);bar(-6,6,19,back-4,iron);flare(0,back-5,11,6);
                }
            }
        }
        void orbit(int x,int y,int z,int w,int h,int slope,String frame){
            for(int j=0;j<120;j++){
                double f=j*Math.PI/60;
                int dx=(int)Math.round(w*Math.cos(f)),dy=(int)Math.round(h*Math.sin(f)+slope*Math.cos(f));
                set(x+dx,y+dy,z,j%15==0?bone:frame);
            }
        }
        void space(){
            String dark="polished_deepslate",violet="magenta_stained_glass",boneWhite="white_concrete";
            switch(s){
                case 0->{
                    // 折损的星盘倾斜在一侧，准星偏离圆心。
                    orbit(0,13,back,10,5,4,accent);orbit(0,13,back-2,11,3,-4,glass);
                    curve(0,13,back-1,7,7,-70,200,stone);
                    window(0,13,back-3,3,3,dark,violet);set(1,14,back-4,"shroomlight");
                    for(int side:new int[]{-1,1})post(8*side,back,1,8+(side==1?5:0),dark);
                }
                case 1->{
                    for(int dir:new int[]{-1,1}){
                        int a=8*dir;
                        for(int i=0;i<=2;i++){
                            int x=a+dir*i;
                            post(x,back,1,16-i,i==1?glass:dark);
                        }
                        slash(a,16,dir*3,21,back,stone);
                        slash(a+dir,16,dir*4,21,back,beam);
                        post(dir*3,back,18,21,accent);post(dir*3,back-1,15,17,violet);
                    }
                    post(0,back-1,11,16,boneWhite);
                    bar(-1,1,14,back-1,violet);
                }
                case 2->{
                    // 断层书墙用杂色陶片代替可拆的书架。
                    String[] pages={stone,glass,"purple_terracotta",bone,"brown_terracotta"};
                    for(int side:new int[]{-1,1}){
                        for(int j=0;j<4;j++){
                            int y=3+4*j,z=back-j%2;
                            for(int i=5;i<=12;i++){
                                int x=side*i;
                                post(x,z,y,y+2,pages[Math.floorMod(7*i+j+side,5)]);
                                set(x,y+3,z,dark);
                            }
                            post(side*5,back-2,y,y+3,accent);post(side*12,back-2,y,y+3,dark);
                        }
                        for(int j=1;j<=4;j++)post(side*j,back-3,10+j/2,16+j/2,boneWhite);
                        slash(side*5,18,0,16,back-4,violet);slash(side*5,12,0,10,back-4,violet);
                    }
                    post(0,back-4,10,16,dark);
                }
                case 3->{
                    for(int dir:new int[]{-1,1}){
                        for(int i=0;i<3;i++){
                            int a=dir*(4*i+4);
                            post(a,back-i*2,2,16-3*i,beam);
                            slash(a,16-3*i,a+dir*2,13-3*i,back-2*i,accent);
                            post(a+dir,back-i*2,3,15-3*i,glass);
                        }
                    }
                    window(0,12,back,5,8,boneWhite,violet);window(0,12,back-1,4,7,dark,glass);
                    slash(-2,15,1,18,back-2,boneWhite);
                    slash(0,8,3,11,back-2,boneWhite);
                }
                case 4->{
                    int y=17;
                    orbit(0,y,back,8,8,0,stone);orbit(0,y,back-1,6,6,0,accent);
                    for(int i=0;i<12;i++){
                        double f=i*Math.PI/6;
                        set((int)Math.round(Math.cos(f)*7),y+(int)Math.round(Math.sin(f)*7),back-2,boneWhite);
                    }
                    lathClock(y,boneWhite);
                    post(0,back-2,8,10,beam);window(0,7,back-3,2,2,accent,glass);
                    for(int dir:new int[]{-1,1})axle(dir*10,back,16);
                }
                case 5->{
                    for(int dir:new int[]{-1,1}){
                        for(int i=0;i<3;i++){
                            int x=dir*(10+2*i),z=back-i*3;
                            post(x,z,1,17+i*3,beam);post(x+dir,z,10+i*3,17+i*3,violet);
                            set(x,18+i*3,z,boneWhite);
                        }
                        slash(dir*13,21,dir*7,11,back-4,accent);
                    }
                    orbit(0,15,back-3,12,6,0,boneWhite);
                    orbit(0,15,back-1,11,11,0,glass);
                    window(0,15,back-4,6,6,violet,beam);
                    window(0,15,back-5,2,5,boneWhite,glass);
                    set(0,15,back-6,"shroomlight");set(1,17,back-6,boneWhite);
                    orbit(0,15,back-6,15,4,6,accent);
                }
            }
        }
        void lathClock(int y,String pointer){
            post(0,back-2,y,y+6,pointer);bar(0,4,y,back-2,pointer);
            set(0,y,back-3,"shroomlight");
        }
    }
}
