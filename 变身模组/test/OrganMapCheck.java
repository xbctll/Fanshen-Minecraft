package fanshen;

import java.util.HashSet;
import static fanshen.OrganRules.*;

/** 只检查图上落点与实际占位的对应关系，不启动客户端。 */
public final class OrganMapCheck {
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    private static void point(int width,int height,int bit,HashSet<Integer> seen){
        int x=OrganMap.x(bit,width),y=OrganMap.y(bit,height);
        check(x>=0&&x<width&&y>=0&&y<height,"越界 "+bit);
        check(seen.add(y*width+x),"重叠 "+bit+" @ "+width+"×"+height);
        if(OrganMap.bilateral(bit))
            check(seen.add(y*width+width-1-x),"双侧重叠 "+bit);
    }
    private static void inspect(int width,int height){
        var seen=new HashSet<Integer>();
        for(int i=0;i<OrganMap.COUNT;i++)point(width,height,i,seen);
        check(seen.size()==42,"双肺、耳和翼根应各有两点");
        for(int i=0;i<30;i++){
            String name=Anatomy.body(i);
            if(!name.startsWith("左"))continue;
            int j=i<2?i+1:i<20?i+3:i+5;
            check(Anatomy.body(j).equals("右"+name.substring(1)),name+" 编号");
            check(OrganMap.x(i,width)>width/2&&OrganMap.x(i,width)+OrganMap.x(j,width)==width-1,
                name+" 镜像");
            check(OrganMap.y(i,height)==OrganMap.y(j,height),name+" 高低");
        }
        for(int start:new int[]{20,25}){
            check(OrganMap.y(start,height)<OrganMap.y(start+1,height),"拇指应高于食指");
            for(int i=start+1;i<start+4;i++){
                int a=OrganMap.x(i,width),b=OrganMap.x(i+1,width);
                check(start==20?a>b:a<b,"手指次序 "+Anatomy.body(i));
            }
        }
    }
    private static void mount(Part part,int side,int expected,long occupied){
        var m=new Mount(new Piece("minecraft:zombie",part),side);
        check(OrganMap.primary(m)==expected,"主点错误 "+part+" "+side);
        check(m.mask()==occupied,"覆盖区域错误 "+part+" "+side);
        check((occupied>>>OrganMap.COUNT)==0,"存在未定位的占位");
    }
    public static void main(String[] args){
        check(OrganMap.COUNT==39,"部位数量已变");
        inspect(1024,1536);
        for(int w=84;w<=464;w++)inspect(w,w*3/2);
        // 按原图的眼缝、心灯、掌心与指尖复核小图。仅检查镜像无法发现双手整体错位。
        int[][] landmarks={{0,44,14},{2,42,32},{8,70,55},{20,75,54},{21,77,60},
            {22,75,62},{23,73,63},{24,70,63},{30,42,10},{31,42,22},{36,42,50}};
        for(int[] p:landmarks)
            check(OrganMap.x(p[0],84)==p[1]&&OrganMap.y(p[0],126)==p[2],"小图落点 "+p[0]);
        for(int bit:new int[]{3,18,38})check(OrganMap.bilateral(bit),"漏画双侧 "+bit);
        mount(Part.ARM,0,6,(7L<<6)|(31L<<20));
        mount(Part.ARM,1,9,(7L<<9)|(31L<<25));
        mount(Part.HEAD,0,30,(1L<<30)|3L|(3L<<18));
        mount(Part.TORSO,0,32,(1L<<32)|(15L<<2)|(7L<<33));
        for(int side=0;side<10;side++)mount(Part.DIGIT,side,20+side,1L<<(20+side));
        for(Part part:Part.values())for(int side=0;side<part.bits.length;side++){
            var m=new Mount(new Piece("minecraft:zombie",part),side);
            int bit=OrganMap.primary(m);
            check(bit>=0&&bit<OrganMap.COUNT&&(m.mask()&(1L<<bit))!=0,"主点不在占位内 "+part);
        }
        System.out.println("OrganMapCheck OK 39 个占位，42 个落点，十指与复合位置");
    }
    private OrganMapCheck(){}
}
