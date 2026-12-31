package fanshen.mine;

/** 河西各站共用纸签和命中框。窄屏三签等宽，双签居中。 */
record LedgerLayout(int x,int y,int w,int h,int count,int gap,int cardW){
    static LedgerLayout fit(int width,int height,int count){
        int w=Math.min(count==2?364:456,width-12),h=Math.min(274,height-12);
        int gap=w>=356?9:6;
        int cardW=(w-12-(count-1)*gap)/count;
        return new LedgerLayout((width-w)/2,(height-h)/2,w,h,count,gap,cardW);
    }
    int cardX(int i){return x+(w-count*cardW-(count-1)*gap)/2+i*(cardW+gap);}
    int cardY(){return y+52;}
    int cardH(){return h-77;}
    int textW(){return cardW-16;}
    int footY(){return y+h-16;}
    int sceneryW(){return Math.min(106,(w-166)/2);}
    int footW(){return w-sceneryW()*2-12;}

    record Access(boolean full,int cost,int missing){
        boolean enabled(){return !full&&missing==0;}
        String action(String normal){
            if(missing>0)return "差 "+missing+" 矿心";
            if(!full)return normal;
            return cost>0?"背包已满":normal.replace("领取","待领");
        }
    }
    static boolean givesItem(Delve.Page kind){
        return kind==Delve.Page.TROPHY||kind==Delve.Page.SMITH;
    }
    // 只取服务端开页时传来的余额与标价。若旧菜单格式不同，仍让服务端裁定。
    private static int amount(String text){
        int end=0;
        while(end<text.length()&&text.charAt(end)>='0'&&text.charAt(end)<='9')end++;
        if(end==0||end<text.length()&&!Character.isWhitespace(text.charAt(end)))return -1;
        try{return Integer.parseInt(text,0,end,10);}
        catch(NumberFormatException invalid){return -1;}
    }
    static Access access(Delve.Page kind,boolean full,String sub,String raw){
        if(kind!=Delve.Page.SMITH)return new Access(full&&givesItem(kind),0,0);
        String prefix="可用矿心";
        int balance=sub.startsWith(prefix)?amount(sub.substring(prefix.length()).stripLeading()):-1;
        int cost=amount(raw.stripLeading());
        int missing=balance>=0&&cost>balance?cost-balance:0;
        return new Access(full,Math.max(0,cost),missing);
    }
    static String footer(Delve.Page kind,boolean full){
        if(full&&givesItem(kind))return "Esc · 背包已满，腾出一格后"+(kind==Delve.Page.SMITH?"再锻造":"再领");
        return "Esc  收起  ·  回到原处可再次打开";
    }
}
