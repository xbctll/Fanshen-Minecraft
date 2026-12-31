package fanshen;

/** 正面人偶的原图像素。身体左右沿用 Anatomy.body，角色的左侧在画面右侧。 */
final class OrganMap {
    private record Pin(int x,int y){}
    private static final Pin[] PINS={
        // 0–5 眼、心灯、双肺、脊柱、体表
        new Pin(538,173),new Pin(485,173),new Pin(512,395),
        new Pin(562,385),new Pin(512,525),new Pin(434,368),
        // 6–11 上臂、前臂、掌心
        new Pin(682,422),new Pin(764,564),new Pin(856,681),
        new Pin(341,422),new Pin(259,564),new Pin(167,681),
        // 12–17 大腿、小腿、足
        new Pin(615,789),new Pin(647,1100),new Pin(713,1373),
        new Pin(408,789),new Pin(376,1100),new Pin(310,1373),
        // 18–19 耳、颌
        new Pin(563,181),new Pin(512,222),
        // 20–29 先左后右。两手拇指外展，其余四指从食指到小指依次向内。
        new Pin(925,667),new Pin(941,740),new Pin(920,766),new Pin(894,775),new Pin(865,770),
        new Pin(98,667),new Pin(82,740),new Pin(103,766),new Pin(129,775),new Pin(158,770),
        // 30–35 额心、颈环、胸骨、肝、胃、肠
        new Pin(512,126),new Pin(512,278),new Pin(512,449),
        new Pin(474,460),new Pin(548,474),new Pin(512,571),
        // 36–38 臀、尾根、翼根。无尾翼的底图只标连接处。
        new Pin(512,615),new Pin(512,675),new Pin(656,338)
    };
    static final int COUNT=PINS.length;

    // 从源像素中心投影，返回相对画面左上角的坐标。镜像两侧不会偏一列。
    private static int scale(int pixel,int source,int size){
        if(size<=0)throw new IllegalArgumentException("人偶尺寸必须为正");
        return (int)((2L*pixel+1)*size/(2*source));
    }
    static int x(int bit,int width){return scale(PINS[bit].x,1024,width);}
    static int y(int bit,int height){return scale(PINS[bit].y,1536,height);}
    /** 这三项共用一个占位，另一侧的横坐标为 width-1-x。 */
    static boolean bilateral(int bit){return bit==3||bit==18||bit==38;}

    /** 复合部位主点由定义指定。其余占位仍按 Mount.mask() 逐位绘制。 */
    static int primary(OrganRules.Mount m){
        int[] bits=m.piece().part().bits;
        if(m.side()<0||m.side()>=bits.length)throw new IllegalArgumentException("无效的移植位置");
        return bits[m.side()];
    }
    private OrganMap(){}
}
