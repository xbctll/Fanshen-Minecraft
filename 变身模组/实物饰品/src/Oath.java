package fanshen.worn;

final class Oath {
    static final String RING="enigmaticlegacy:cursed_ring", SCROLL="enigmaticlegacy:cursed_scroll";
    // Anatomy.LIMIT 中戒指、项链、耳饰、腕轮和护符共占前 34 格，随后是 6 格卷轴。
    private static final int SCROLL_START=10+4+4+4+12, SCROLL_END=SCROLL_START+6;
    // 万物化身 0.7 的 v1 数据：击杀数、八项库存、五十个收藏、三十个身体位置。
    static double factor(boolean ring,boolean physical,String raw){
        if(!ring)return 1;
        boolean virtual=false;
        int bits=0;
        String[] fields=raw.split(",",-1);
        if(fields.length==89){
            try{
                int kills=Integer.parseInt(fields[0]);
                if(kills<0||kills>31)throw new NumberFormatException();
                for(int i=0;i<50;i++){
                    int v=Integer.parseInt(fields[9+i]);
                    if(v<0||v>16||2*v-1>kills)throw new NumberFormatException();
                    if(v==1 && i>=SCROLL_START && i<SCROLL_END)virtual=true;
                    if(v>=13)bits|=1<<(v-13);
                }
            }catch(NumberFormatException invalid){bits=0;virtual=false;}
        }
        if(!physical&&!virtual)return 1;
        int marks=Integer.bitCount(bits);
        // 收藏卷轴自身已写入攻击属性，补足差额即可。
        int total=7+marks;
        return (1+.03*Math.min(total,10)+.01*Math.max(0,total-10))/(virtual?1+.03*marks:1);
    }
}
