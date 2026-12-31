package fanshen;

import java.util.HashSet;
import fanshen.OrganRules.Part;

/** 逐项核对尺寸、色阶、轮廓辨识和重复查询的对象复用。 */
public final class OrganSigilsCheck {
    private static void check(boolean ok,Part p,String message){
        if(!ok)throw new AssertionError(p.name()+" "+message);
    }

    public static void main(String[] args){
        var shapes=new HashSet<String>();
        for(Part p:Part.values()){
            String[] rows=OrganSigils.icon(p);
            check(rows!=null&&rows.length==13,p,"图标必须有 13 行");
            check(rows==OrganSigils.icon(p),p,"重复取图不应重新分配");
            var shape=new StringBuilder(169);
            int fill=0,shadow=0,light=0;
            for(int y=0;y<13;y++){
                var row=rows[y];
                check(row!=null&&row.length()==13,p,"第 "+(y+1)+" 行须有 13 列");
                for(int x=0;x<13;x++){
                    char pixel=row.charAt(x);
                    switch(pixel){
                        case '.' -> {}
                        case '#' -> fill++;
                        case '+' -> shadow++;
                        case '*' -> light++;
                        default -> throw new AssertionError(p.name()+" 非法像素 "+x+","+y);
                    }
                    shape.append(pixel=='.'?'.':'#');
                }
            }
            check(fill>0&&shadow>0&&light>0&&fill+shadow+light<169,p,"缺失色阶或留白");
            check(shapes.add(shape.toString()),p,"与其他部位轮廓相同");
        }
        System.out.println("OrganSigilsCheck OK "+shapes.size()+" 种部位，13×13 像素");
    }
}
