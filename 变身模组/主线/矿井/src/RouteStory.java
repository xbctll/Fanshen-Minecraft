package fanshen.mine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** 路线号从零开始。信札和行动提示分栏，不读写角色数据。 */
public final class RouteStory {
    private record Page(String line,String after,String supply,List<String> links,List<String> steps){}
    private static final Map<Integer,Page> PAGES=load();

    private static Map<Integer,Page> load(){
        var pages=new HashMap<Integer,Page>();
        InputStream input=RouteStory.class.getResourceAsStream("/route_story.tsv");
        if(input==null)return Map.of();
        try(var in=new BufferedReader(new InputStreamReader(input,StandardCharsets.UTF_8))){
            int n=0;
            for(String row;(row=in.readLine())!=null;){
                n++;
                if(row.isBlank()||row.startsWith("#"))continue;
                String[] a=row.split("\\|",-1);
                if(a.length!=11)throw new IOException("路线信札列数不符，行 "+n);
                int index=Integer.parseInt(a[0]);
                if(index<0||pages.containsKey(index))throw new IOException("路线编号有误，行 "+n);
                var links=List.of(a[4].split(",",-1));
                if(!a[4].isEmpty()&&links.size()!=6)throw new IOException("路线连线列数有误，行 "+n);
                for(int j=0;j<links.size();j++){
                    String edges=links.get(j);
                    if(edges.isEmpty()||edges.equals("-"))continue;
                    if(!edges.matches("[0-4]([&/][0-4]){0,2}")||edges.contains("&")&&edges.contains("/"))
                        throw new IOException("前置条件格式错误，行 "+n);
                    for(String parent:edges.split("[&/]"))if(Integer.parseInt(parent)>=j)
                        throw new IOException("路线只能引用前面的目标，行 "+n);
                }
                pages.put(index,new Page(a[1],a[2],a[3],links,List.copyOf(Arrays.asList(a).subList(5,11))));
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        return Map.copyOf(pages);
    }
    public static String line(int route){
        Page p=PAGES.get(route);return p==null?"":p.line();
    }
    public static String after(int route){
        Page p=PAGES.get(route);return p==null?"":p.after();
    }
    public static String supply(int route){
        Page p=PAGES.get(route);return p==null?"":p.supply();
    }
    /** 空串沿用默认双支。减号回到该路线的章节入口，其余为此路线内的相对编号。 */
    public static String links(int route,int offset){
        Page p=PAGES.get(route);
        return p==null||offset<0||offset>=p.links().size()?"":p.links().get(offset);
    }
    public static String step(int route,int offset){
        Page p=PAGES.get(route);return p==null||offset<0||offset>=6?"":p.steps().get(offset);
    }
    private RouteStory(){}
}
