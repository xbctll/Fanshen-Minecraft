package fanshen.mine;

import com.google.gson.JsonParser;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** 从测试类路径中的实际模组包核对资源，避免把工作树里的新声音当成已打包。 */
public final class MusicAssetsCheck {
    private static final String ROOT="/assets/fanshen_mine/";
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static byte[] asset(String name) throws IOException {
        try(var in=MusicAssetsCheck.class.getResourceAsStream(ROOT+name)){
            check(in!=null,"成品缺声音资源 "+name);
            return in.readAllBytes();
        }
    }

    // Vorbis 识别包标明采样率、声道与版本。逐页核对分段长度及末页采样数，不假装已听过音频。
    private static double seconds(String name,byte[] bytes,boolean music){
        ByteBuffer b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int at=0,page=0,serial=0,rate=0;
        long samples=-1;
        while(at<bytes.length){
            check(bytes.length-at>=27&&b.getInt(at)==0x5367674f&&b.get(at+4)==0,"Ogg 页头 "+name);
            int flags=bytes[at+5]&255,count=bytes[at+26]&255,start=at+27+count;
            check(start<=bytes.length,"Ogg 分段表截断 "+name);
            int size=0;
            for(int i=at+27;i<start;i++)size+=bytes[i]&255;
            check(size<=bytes.length-start,"Ogg 页截断 "+name);
            if(page==0){
                serial=b.getInt(at+14);
                check(flags==2&&count==1&&size==30,"Vorbis 起始页 "+name);
                check(bytes[start]==1&&"vorbis".equals(new String(bytes,start+1,6,StandardCharsets.US_ASCII))
                        &&b.getInt(start+7)==0&&bytes[start+29]==1,"需要 Vorbis 音轨 "+name);
                check(bytes[start+11]==(music?2:1),name+" 应为"+(music?"双声道音乐":"单声道音效"));
                rate=b.getInt(start+12);
                check(rate==44100||rate==48000,"采样率异常 "+name);
            }
            check(serial==b.getInt(at+14)&&page==b.getInt(at+18),"Ogg 页序不连续 "+name);
            samples=b.getLong(at+6);
            at=start+size;
            check(((flags&4)!=0)==(at==bytes.length),"Ogg 尾页异常 "+name);
            page++;
        }
        check(page>=3&&samples>0,"缺少音频数据 "+name);
        return samples/(double)rate;
    }
    private static void reject(byte[] bad,boolean music){
        try{seconds("反例",bad,music);}
        catch(AssertionError expected){return;}
        throw new AssertionError("损坏片段漏检");
    }
    public static void main(String[] args)throws IOException{
        var music=new TreeSet<String>();
        for(var track:MusicPlan.Track.values())if(!track.id.isEmpty())music.add(track.id);
        var expected=new TreeSet<>(music);
        expected.addAll(Set.of("roar","signal","stamp","chapter"));
        check(expected.equals(new TreeSet<>(Score.NAMES))&&Score.NAMES.size()==expected.size(),"注册事件与曲目不符");
        var events=JsonParser.parseString(new String(asset("sounds.json"),StandardCharsets.UTF_8)).getAsJsonObject();
        check(events.keySet().equals(expected),"sounds.json 与注册事件不符");
        for(String name:expected){
            var files=events.getAsJsonObject(name).getAsJsonArray("sounds");
            check(files.size()==1,"声音文件数异常 "+name);
            var row=files.get(0).getAsJsonObject();
            check(("fanshen_mine:"+name).equals(row.get("name").getAsString()),"声音路径不符 "+name);
            var streaming=row.getAsJsonPrimitive("stream");
            boolean track=music.contains(name);
            check(streaming.isBoolean()&&streaming.getAsBoolean()==track,"流式播放配置不符 "+name);
            byte[] source=asset("sounds/"+name+".ogg");
            double length=seconds(name,source,track);
            check(track?length>=20:length<10,"音乐与短音效时长错位 "+name);
            if(name.equals("stamp")||name.equals("lantern")){
                reject(source,!track);
                reject(Arrays.copyOf(source,source.length-1),track);
                source[29]=0;
                reject(source,track);
            }
        }
        System.out.println("MusicAssetsCheck OK "+checks+" 项，六首双声道流式配乐与四份单声道短效");
    }
}
