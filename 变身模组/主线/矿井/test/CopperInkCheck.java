package fanshen.mine;

import java.util.HashSet;

/** 只校验逻辑坐标及回声读数，不依赖图形设备。 */
public final class CopperInkCheck {
    private static void check(boolean expected,String why){
        if(!expected)throw new AssertionError(why);
    }
    private static void fixed(int w,int h,int scale,int x,int y){
        var pos=CopperBand.place(w,h,scale);
        check(pos.x()==x&&pos.y()==y,w+"×"+h+" 放大 "+scale+" 倍，铜匣位置 "+pos);
    }
    private static void clearance(int w,int h,int scale){
        var pos=CopperBand.place(w,h,scale);
        int x=pos.x(),y=pos.y(),right=x+CopperBand.WIDTH,bottom=y+CopperBand.HEIGHT;
        String note=w+"×"+h+" 放大 "+scale+" 倍 "+pos+" ";
        check(x>=0&&y>=0&&right<=w&&bottom<=h,note+"越出画面");
        // run1770-pull 满聊天占物理行 372 至 641，预留逻辑高度 130。
        check(bottom+4<=h-130,note+"满聊天上沿净空不足");
        check(right<=w/2-8||x>=w/2+8||bottom<=h/2-8||y>=h/2+8,note+"挡住准星");
        // 追踪框取 JourneyScreen.drawTracked 的独立坐标，不能随铜匣一起平移。
        int trackX=w-Math.min(151,w/2-16)-5,trackY=Math.max(42,Math.min(h/2-34,h-152));
        check(right<=trackX||bottom<=trackY||y>=trackY+31,note+"挡住追踪框");
        if(scale==3){
            // run1768-echo 地图右缘 208，坐标阴影下缘 236，均为物理像素。
            check(x>=70+3||y>=79+3,note+"压住三倍地图坐标");
        }else{
            // 1024×640 与 1200×760 的地图大小不同，后者坐标底在逻辑 118。
            int mapBottom=h==380?118:104;
            check(x>=104+4||y>=mapBottom+4,note+"压住二倍地图坐标");
            if(h<=265)check(x>=108&&bottom<=trackY-4,note+"备用位置未避开地图和追踪框");
        }
    }
    private static void layouts(){
        check(CopperBand.WIDTH==144&&CopperBand.HEIGHT==24,"铜匣底板尺寸");
        fixed(320,240,3,8,82);
        fixed(400,253,3,8,82);
        fixed(400,254,3,8,82);
        fixed(512,320,2,8,108);
        fixed(600,380,2,8,132);
        fixed(400,266,2,8,108);
        for(int w:new int[]{320,321,333,334,335,400,512,600})
            for(int h:new int[]{240,241,253,254,264,265,266,267,320,380}){
                clearance(w,h,2);
                clearance(w,h,3);
            }
    }
    private static void stored(){
        check(CopperBand.STORED.equals("物品已留在铜匣"),"满包应说明物品仍在匣中");
        check(CopperBand.RETRY.equals("腾好背包再右击粗铜块"),"缺少腾包后的领取入口");
        // 两行均为中文，按每字 9 个逻辑像素预估，真实字体另看截图。
        for(String line:new String[]{CopperBand.STORED,CopperBand.RETRY})
            check(line.length()*9<=104,"留匣文案超宽 "+line);
    }
    public static void main(String[] args){
        layouts();
        stored();
        int[] fromLeft={-8,-10,-12,-14};
        var marks=new HashSet<String>();
        for(int i=0;i<4;i++){
            check(CopperBand.key(i)==TrackEcho.index(fromLeft[i],30,19),"铜壁左右反向");
            marks.add(CopperBand.metal(i)+"/"+CopperBand.diamond(i));
            int center=CopperBand.center(i)-CopperBand.X;
            check(center-5>=56&&center+5<106,"亮格挤压文字");
            if(i>0)check(CopperBand.center(i)-CopperBand.center(i-1)>10,"亮格相连");
        }
        check(marks.size()==4,"四格应以颜色和形状区分");
        check(CopperBand.X+CopperBand.WIDTH<=320/2-8,"挡住窄窗准星");
        check(CopperBand.Y>=80&&CopperBand.Y+CopperBand.HEIGHT<240/2-8,"覆盖小地图或准星");
        for(int size:new int[]{3,4}){
            for(int beat=1;beat<=size;beat++)for(int key=0;key<4;key++)
                check(CopperBand.count(key,beat,size,0).equals(beat+"/"+size),"演示拍数");
            for(int progress=0;progress<=size;progress++)
                check(CopperBand.count(-1,size,size,progress).equals(progress+"/"+size),"应答进度");
        }
        System.out.println("CopperInkCheck OK 铜壁顺序、位置、拍数和应答进度");
    }
    private CopperInkCheck(){}
}
