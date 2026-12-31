package fanshen.mine;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import fanshen.mine.ChapterChart.Link;
import fanshen.mine.ChapterChart.Point;
import static fanshen.mine.JourneyData.GRAPH;

/** 离线审图。点位、线段和图集来自本次构建，示例进度只在内存里，不读取玩家数据。 */
public final class ChapterPreview {
    public static void main(String[] args)throws IOException{
        if(args.length==0){
            System.out.println("章节图预览另行运行，未绘图。");
            return;
        }
        if(args.length!=3||!"--preview".equals(args[0])||!args[2].matches("[0-9]|10"))
            throw new IllegalArgumentException("用法：--preview <新建 PNG 绝对路径> <章节 0..10>");
        Path out=Path.of(args[1]);
        if(!out.isAbsolute()||out.getFileName()==null||!out.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".png"))
            throw new IllegalArgumentException("请指定 PNG 绝对路径");
        if(Files.exists(out,LinkOption.NOFOLLOW_LINKS))throw new FileAlreadyExistsException(out.toString());
        try(ZipFile assets=vanilla()){
            var page=new ChapterPreview(Integer.parseInt(args[2]),assets);
            var buffer=new ByteArrayOutputStream();
            try(var stream=new MemoryCacheImageOutputStream(buffer)){
                if(!ImageIO.write(page.paint(),"png",stream))throw new IOException("缺少 PNG 编码器");
            }
            Files.write(out,buffer.toByteArray(),StandardOpenOption.CREATE_NEW);
            System.out.println("离线章节预览，示意进度，非实机截图。"+out);
            if(!page.fallback.isEmpty())System.out.println("以下物品使用行卷替代图标："+page.fallback);
        }
    }

    // 受管编译的客户端类与纹理分包。只在同版本客户端库旁找原版资源，已在类路径中的资源优先。
    private static ZipFile vanilla()throws IOException{
        for(String entry:System.getProperty("java.class.path").split(File.pathSeparator)){
            if(!entry.endsWith("client-1.20.1-20230612.114412-srg.jar"))continue;
            Path file=Path.of(entry.replace("-srg.jar","-extra.jar"));
            if(Files.isRegularFile(file))return new ZipFile(file.toFile());
        }
        return null;
    }
    private static final int W=384,H=240,SCALE=4,LEFT=52,TOP=47,END=181;
    private static final int GOLD=0xffcd78,JADE=0x87e9cb,TEXT=0xffedc8,MUTED=0xa6bfc2,INK=0x07171e;
    private static final String GUI="assets/fanshen_mine/textures/gui/";
    private final ZipFile assets;
    private final Map<String,BufferedImage> images=new HashMap<>();
    private final Set<String> fallback=new LinkedHashSet<>();
    private final int chapter,selected;
    private final ChapterChart chart;
    private final boolean[] done=new boolean[GRAPH.size()];
    private final BufferedImage folio,seals;
    private Graphics2D g;
    private final Font font=new Font("Microsoft YaHei",Font.PLAIN,9);

    private ChapterPreview(int c,ZipFile assets)throws IOException{
        this.assets=assets;
        chapter=c;
        chart=ChapterChart.of(c);
        camera.layout(chart,LEFT+3,48,W-3,END);
        camera.center(chart.task(c*6));
        selected=switch(c){case 2->305;case 1,5->c*6+3;default->c*6+4;};
        for(int i=0;i<c*6;i++)done[i]=true;
        if(c==0)mark(0,1,2,90,92,108,109,114,144);
        else if(c==2)mark(12,13,14,270,271,272,294,295,296,297,302,304,305,348,349);
        else for(int i=c*6;i<selected;i++)done[i]=true;
        folio=sheet("journey_folio");
        seals=sheet("quest_seals");
    }
    private void mark(int... ids){for(int id:ids)done[id]=true;}
    private BufferedImage sheet(String name)throws IOException{
        BufferedImage result=image(GUI+name+".png");
        if(result==null)throw new FileNotFoundException(GUI+name+".png");
        return result;
    }
    private BufferedImage image(String name)throws IOException{
        if(images.containsKey(name))return images.get(name);
        InputStream in=ChapterPreview.class.getResourceAsStream("/"+name);
        if(in==null&&assets!=null&&name.startsWith("assets/minecraft/")){
            var entry=assets.getEntry(name);
            if(entry!=null)in=assets.getInputStream(entry);
        }
        BufferedImage result=null;
        if(in!=null)try(var raw=in;var stream=new MemoryCacheImageInputStream(raw)){
            var reader=ImageIO.getImageReadersByFormatName("png").next();
            try{reader.setInput(stream);result=reader.read(0);}
            finally{reader.dispose();}
        }
        images.put(name,result);
        return result;
    }
    private void blit(BufferedImage img,int x,int y,int w,int h,int u,int v,int a,int b){
        g.drawImage(img,x,y,x+w,y+h,u,v,u+a,v+b,null);
    }
    private void fill(int x,int y,int w,int h,int argb){
        g.setColor(new Color(argb,true));g.fillRect(x,y,w,h);
    }
    private int width(String s){return g.getFontMetrics().stringWidth(s);}
    private String fit(String s,int limit){
        if(width(s)<=limit)return s;
        while(!s.isEmpty()&&width(s+"…")>limit)s=s.substring(0,s.length()-1);
        return s+"…";
    }
    private void text(String s,int x,int cy,int rgb){
        int y=cy+(g.getFontMetrics().getAscent()-g.getFontMetrics().getDescent())/2;
        g.setColor(new Color(0x90000a10,true));g.drawString(s,x,y+1);
        g.setColor(new Color(rgb));g.drawString(s,x,y);
    }
    private void center(String s,int x,int cy,int rgb){text(s,x-width(s)/2,cy,rgb);}
    private void banner(int kind,int x,int y,int w,int h,String s){
        blit(folio,x,y,w,h,kind*384,1024,384,96);
        center(s,x+w/2,y+h/2,TEXT);
    }
    private BufferedImage paint()throws IOException{
        var frame=new BufferedImage(W*SCALE,H*SCALE,BufferedImage.TYPE_INT_RGB);
        g=frame.createGraphics();
        try{
            g.scale(SCALE,SCALE);
            g.setFont(font);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            // 与 JourneySeals.landscape 在 384×240 窗口中的裁切相同。
            blit(sheet("journey_land"+chapter/4),0,0,W,H,4+768*(chapter%2),13+512*(chapter/2%2),760,475);
            fill(0,0,W,H,0x88081720);
            fill(LEFT,TOP,W-LEFT,END-TOP,0x77091724);
            g.setClip(LEFT,TOP,W-LEFT,END-TOP);
            for(int pass=0;pass<2;pass++){
                for(Link link:chart.stems)line(link,true,pass);
                for(Link link:chart.links)line(link,false,pass);
            }
            for(Point p:chart.points)if(y(p.y())>=TOP&&y(p.y())<END)node(p);
            g.setClip(null);
            chrome();
            details();
        }finally{g.dispose();}
        return frame;
    }
    private void chrome()throws IOException{
        fill(0,0,LEFT,H,0xe609171e);
        fill(LEFT-2,0,1,H,0xff76684a);
        fill(LEFT-1,0,1,H,0x88456867);
        for(int i=0;i<11;i++){
            int t=10+20*i;
            if(i==chapter)banner(0,1,t,50,20,ChapterChart.label(i));
            else center(ChapterChart.label(i),26,t+10,0xe2d5b6);
        }
        g.setPaint(new GradientPaint(0,0,new Color(0xf207151c,true),0,64,new Color(0x00061519,true)));
        g.fillRect(LEFT,0,W-LEFT,64);
        blit(folio,61,5,21,21,chapter*128,336,128,128);
        int letters=chapter==0?5:4;
        blit(folio,86,4,letters*19,22,chapter%4*512,chapter/4*112,letters*101+5,112);
        int total=0;
        for(Point p:chart.points)if(!p.portal()&&done[p.id()])total++;
        int x=93+letters*19;
        text(total+" / 102",x,16,GOLD);
        fill(x,23,38,1,0xff5d5446);fill(x,23,38*total/102,1,0xffe9b461);
        center("委托",248,14,TEXT);center("驿路",277,14,TEXT);
        center("流派 · 战士",324,14,TEXT);glyph(14,370,14,17);
        banner(1,56,26,39,19,"路线");
        boolean branch=selected>=Trails.BASE;
        String route=branch?Trails.ROUTES.get(Trails.route(selected)).name():"主线";
        int right=selected==305?278:branch?336:378;
        text(fit(route,right-143),99,35,GOLD);
        String hint="滚轮缩放 · 拖动移图";
        if(99+width(route)+14+width(hint)<=right-44)text(hint,111+width(route),35,MUTED);
        banner(1,right-42,26,42,20,"两途");
        if(selected==305)banner(2,280,26,98,20,"领 铜锭 ×2");
        else if(branch)banner(1,338,26,40,20,"主线");
        fill(56,46,324,1,0x995d5542);
    }
    private void details(){
        var q=GRAPH.get(selected);
        blit(folio,LEFT,183,W-LEFT,57,0,1192,2048,320);
        String title=fit(q.name(),85);
        int status=73+width(title);
        text(title,62,195,GOLD);
        text((done[selected]?"已完成 ":"可做 ")+(done[selected]?q.need():0)+"/"+q.need(),status,195,done[selected]?JADE:GOLD);
        text("经验 +"+q.xp()+(selected==305?" · 铜锭 ×2":""),status+65,195,JADE);
        banner(done[selected]?3:0,299,187,76,20,done[selected]?"已完成":"追踪目标");
        String goal=q.tip();
        int cut=goal.length();
        while(cut>0&&width(goal.substring(0,cut))>306)cut--;
        text(goal.substring(0,cut),65,211,TEXT);
        if(cut<goal.length())text(fit(goal.substring(cut),306),65,222,TEXT);
        String rule=ChapterChart.rule(selected);
        String info=selected==305?"平滑玄武岩、紫水晶块任选一项 · 补给待领":
            selected==4?"铁与火、寻找同伴任选一项":rule.isEmpty()?"前置已达成":"前置 · "+rule;
        g.setFont(font.deriveFont(8f));
        text(fit(info,222),65,233,MUTED);
        text("预览 · 示意进度",309,233,MUTED);
    }

    private final ChartCamera camera=new ChartCamera();
    private int x(int u){return camera.x(u);}
    private int y(int v){return camera.y(v);}
    private int radius(Point p){return camera.radius(p)+(p.id()==selected&&!p.portal()?1:0);}
    private void line(Link link,boolean stem,int pass){
        boolean focus=link.to()==chart.task(selected)||link.from()==chart.task(selected);
        if(focus!=(pass==1))return;
        int[] a=link.xy();
        var path=new Path2D.Double();
        path.moveTo(x(a[0]),y(a[1]));
        for(int i=2;i<a.length;i+=2)path.lineTo(x(a[i]),y(a[i+1]));
        if(path.getBounds2D().getMaxY()<TOP||path.getBounds2D().getMinY()>=END)return;
        int color=focus?0xfff6cf82:done[link.from().id()]?0xc57db8a8:0xbe849397;
        g.setColor(new Color(color,true));
        g.setStroke(new BasicStroke((focus?2.1f:!stem&&link.to().id()<66?1.6f:1.24f)/SCALE,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(path);
    }
    private void node(Point p)throws IOException{
        int id=p.id(),cx=x(p.x()),cy=y(p.y()),r=radius(p);
        boolean focus=id==selected,ready=JourneyData.complete(id,GRAPH.get(id),done);
        if(p.portal()){
            int ink=done[id]?0xff75b5a0:0xff889894;
            if(Math.abs(p.y())==31)fill(cx-1,cy-1,2,2,ink);
            else{
                var shape=new Polygon(new int[]{cx,cx+r,cx,cx-r},new int[]{cy-r,cy,cy+r,cy},4);
                g.setColor(new Color(INK));g.fill(shape);
                g.setColor(new Color(ink,true));g.setStroke(new BasicStroke(.55f));g.draw(shape);
            }
            return;
        }
        int style=(focus?3:0)+(done[id]?2:ready?1:0);
        if(focus)blit(seals,cx-r-2,cy-r-2,r*2+4,r*2+4,192,128,192,192);
        blit(folio,cx-r,cy-r,r*2,r*2,style*192,576,192,192);
        if(done[id]&&(r>=7||id==305))blit(seals,cx-r,cy-r,r*2,r*2,id==305?576:0,128,192,192);
        int code=QuestSymbols.symbol(id,-1);
        int size=Math.max(6,(int)Math.round(r*(r<=5?1.7:1.45)));
        if(code<0)item(GRAPH.get(id).icon(),cx,cy,size);
        else glyph(code,cx,cy,size);
        int stamp=id==305?3:done[id]&&(r>=6||focus)?2:!ready&&focus?0:-1;
        int offset=r*3/4,over=r-(focus?1:0);
        if(stamp>=0)blit(seals,cx+offset-over/2,cy-offset-over/2,over,over,stamp*128,0,128,128);
        if(focus){
            int verb=QuestSymbols.actionSymbol(QuestSymbols.action(id));
            if(verb!=0&&r>=6)glyph(verb,cx-offset,cy+offset,over);
            fill(cx-2,cy+r+1,5,1,0xffffcd78);
        }
    }
    private void glyph(int code,int cx,int cy,int size)throws IOException{
        int l=cx-size/2,t=cy-size/2;
        if(code>=1000){
            String name=switch(code/1000){case 1->"quest_main";case 2->"quest_actions";default->"quest_entities";};
            int index=code%1000;
            blit(sheet(name),l,t,size,size,index%16*64,index/16*64,64,64);
        }else if(code>=100){
            int index=code-100;
            blit(sheet("journey_marks"),l,t,size,size,index%16*128,index/16*128,128,128);
        }else if(code>=18)blit(folio,l,t,size,size,1160+(code-18)%8*112,576+(code-18)/8*96,96,96);
        else if(code>=0)blit(folio,l,t,size,size,code*112,464,112,112);
    }

    private void item(String key,int cx,int cy,int size)throws IOException{
        String[] id=key.split(":",2);
        String base="assets/"+id[0]+"/textures/",name=id[1];
        String sprite=switch(name){
            case "compass"->"compass_16";case "clock"->"clock_00";case "crossbow"->"crossbow_standby";
            default->name;
        };
        BufferedImage icon=image(base+"item/"+sprite+".png");
        String block=base+"block/"+name;
        if(icon==null&&name.equals("ladder"))icon=image(block+".png");
        if(icon==null&&id[0].equals("minecraft"))icon=modelIcon(base,name);
        BufferedImage side=null;
        if(icon==null){
            side=image(block+".png");
            if(side==null)side=image(block+"_side.png");
            if(side==null&&name.equals("respawn_anchor"))side=image(block+"_side0.png");
        }
        if(icon==null&&side==null){
            fallback.add(key);
            glyph(switch(name){case "shield"->6;case "chest"->13;case "oak_fence","oak_fence_gate"->12;default->QuestSymbols.ORE;},cx,cy,size);
            return;
        }
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        if(icon!=null)blit(icon,cx-size/2,cy-size/2,size,size,0,0,icon.getWidth(),Math.min(icon.getHeight(),icon.getWidth()));
        else{
            BufferedImage top=image(block+"_top.png");
            // 用原版三个面近似物品栏视角，跳过动画的后续帧。
            var old=g.getTransform();
            g.translate(cx,cy);g.scale(size/16.,size/16.);
            face(top==null?side:top,7,3,-7,3,0,-8,0);
            face(side,7,3,0,9,-7,-5,38);
            face(side,7,-3,0,9,0,-2,80);
            g.setTransform(old);
        }
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
    // 这些物品使用实体或组合模型。按原材质上的正面取样，离线图不模拟游戏光照。
    private BufferedImage modelIcon(String base,String name)throws IOException{
        String part=switch(name){
            case "shield"->"entity/shield_base_nopattern";
            case "chest"->"entity/chest/normal";
            case "trapped_chest"->"entity/chest/trapped";
            case "ender_chest"->"entity/chest/ender";
            case "wither_skeleton_skull"->"entity/skeleton/wither_skeleton";
            case "oak_fence","oak_fence_gate"->"block/oak_planks";
            default->null;
        };
        if(part==null)return null;
        var tex=image(base+part+".png");
        if(tex==null)return null;
        var icon=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
        var pen=icon.createGraphics();
        try{
            switch(name){
                case "shield"->pen.drawImage(tex,3,0,13,16,1,1,13,23,null);
                case "wither_skeleton_skull"->pen.drawImage(tex,1,1,15,15,8,8,16,16,null);
                case "oak_fence","oak_fence_gate"->{
                    pen.drawImage(tex,0,4,16,7,0,4,16,7,null);
                    pen.drawImage(tex,0,10,16,13,0,10,16,13,null);
                    int inset=name.equals("oak_fence")?2:0;
                    for(int col:new int[]{inset,12-inset})
                        pen.drawImage(tex,col,0,col+4,16,col,0,col+4,16,null);
                }
                default->{
                    pen.drawImage(tex,1,1,15,6,14,19,28,14,null);
                    pen.drawImage(tex,1,6,15,16,14,43,28,33,null);
                    pen.drawImage(tex,7,4,9,8,1,5,3,1,null);
                }
            }
        }finally{pen.dispose();}
        return icon;
    }
    private void face(BufferedImage tex,int a,int b,int c,int d,int e,int f,int shade){
        var old=g.getTransform();
        g.transform(new AffineTransform(a/16.,b/16.,c/16.,d/16.,e,f));
        blit(tex,0,0,16,16,0,0,tex.getWidth(),tex.getWidth());
        if(shade!=0)fill(0,0,16,16,shade<<24);
        g.setTransform(old);
    }
}
