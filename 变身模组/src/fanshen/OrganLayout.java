package fanshen;

/** 以游戏逻辑像素排版。左右栏先给文字留位，中央图片保持 2:3，底栏始终可操作。 */
record OrganLayout(int w,int h,int list,int figure,int paperX,int row,int rows){
    static OrganLayout fit(int width,int height){
        int w=Math.min(518,width-8),h=Math.min(322,height-8);
        int list=Math.min(156,Math.max(94,w*30/100));
        int fig=Math.min((h-74)*2/3,Math.min(w/3,w-list-130));
        fig=Math.max(44,fig)&~1;
        int step=h>=284?25:22;
        int rows=Math.max(1,(h-98)/step);
        return new OrganLayout(w,h,list,fig,10+list+5+fig+5,step,rows);
    }
    int figureX(){return 15+list;}
    int figureH(){return figure*3/2;}
    int figureY(){return 36+(h-72-figureH())/2;}
    int paperW(){return w-9-paperX;}
    int paperH(){return h-72;}
    int foot(){return h-30;}
    int section(int percent){return 36+paperH()*percent/100;}
    int rowY(int i){return 61+i*row;}
}
