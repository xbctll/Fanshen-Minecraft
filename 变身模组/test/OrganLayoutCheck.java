package fanshen;

/** 直接检查移植页与点击区共用的逻辑像素。区间含起点，不含终点。 */
public final class OrganLayoutCheck {
    private static void check(boolean ok,OrganLayout p,String area){
        if(!ok)throw new AssertionError(area+" "+p);
    }
    private static void inspect(int width,int height){
        var p=OrganLayout.fit(width,height);
        int left=(width-p.w())/2,top=(height-p.h())/2;
        check(left>=4&&top>=4&&left+p.w()<=width-4&&top+p.h()<=height-4,p,"外框");
        int contentTop=36,contentEnd=p.h()-36;
        check(p.foot()>=contentEnd+6&&p.foot()+24<=p.h(),p,"页脚");
        check(p.list()>=94&&10+p.list()+5<=p.figureX(),p,"列表与人偶间距");
        check(p.rows()>0&&p.row()>0&&p.rowY(0)==61,p,"列表首项");
        int end=61+p.rows()*p.row();
        check(end<=contentEnd&&end<p.foot(),p,"末项进入页脚");
        for(int i=0;i<p.rows();i++){
            check(p.rowY(i)==61+i*p.row()&&p.rowY(i)+p.row()<=end,p,"行点击区");
        }
        check(p.figure()>=84&&p.figureH()>=126&&p.figure()*3==p.figureH()*2,p,"人偶比例");
        int above=p.figureY()-contentTop,below=contentEnd-p.figureY()-p.figureH();
        check(above>=0&&below>=0&&Math.abs(above-below)<=1,p,"人偶垂直居中");
        check(p.figureX()+p.figure()+5<=p.paperX(),p,"人偶与说明栏间距");
        check(p.paperW()>=98&&p.paperX()+p.paperW()<=p.w()-9,p,"说明栏宽度");
        check(p.paperH()==contentEnd-contentTop&&p.section(0)==contentTop
            &&p.section(100)==contentEnd,p,"说明栏高度");
    }
    public static void main(String[] args){
        inspect(320,240);
        inspect(320,272);
        inspect(320,273);
        inspect(560,291);
        inspect(560,292);
        inspect(560,350);
        // 覆盖全部未封顶的组合，并跨过行高切换、人偶取偶数宽和面板封顶的边界。
        for(int w=320;w<=560;w++)for(int h=240;h<=350;h++)inspect(w,h);
        var capped=OrganLayout.fit(560,350);
        for(int[] size:new int[][]{{854,480},{1280,720},{1920,1080},{2560,1440},{3840,2160}}){
            inspect(size[0],size[1]);
            inspect(320,size[1]);
            inspect(size[0],240);
            check(capped.equals(OrganLayout.fit(size[0],size[1])),capped,"大屏封顶");
        }
        System.out.println("OrganLayoutCheck OK 列表、页脚、人偶和说明栏");
    }
    private OrganLayoutCheck(){}
}
