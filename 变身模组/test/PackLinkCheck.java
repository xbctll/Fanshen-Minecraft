package fanshen;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.IntPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** 单编核对公开桥接签名，整包时再把核心真正写出的成长数据交给主线和实物饰品解读。 */
public final class PackLinkCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        ++checks;
        if(!ok)throw new AssertionError(why);
    }
    private static Method method(String type,String name,Class<?>... parameters)throws Exception{
        Method m=Class.forName(type).getDeclaredMethod(name,parameters);
        check(Modifier.isStatic(m.getModifiers()),name+" 应为静态方法");
        m.setAccessible(true);
        return m;
    }
    private static void chapter()throws Exception{
        Method proof=method("fanshen.mine.ChapterRoad","proof",CompoundTag.class,IntPredicate.class,int.class,boolean.class);
        Form[] forms=Arrays.stream(Form.values()).filter(f->f!=Form.HUMAN).toArray(Form[]::new);
        for(int mask=0;mask<(1<<forms.length);mask++){
            Growth record=new Growth();
            for(int i=0;i<forms.length;i++){
                if((mask&(1<<i))!=0)check(record.offer(forms[i],8),"有效的同族交易");
                else record.grafts.add(forms[i]);
            }
            var tag=new CompoundTag();
            String store=record.encode();
            tag.m_128359_(Kin.KEY,store);
            check(Growth.read(store).respect.equals(record.respect),"认可回读");
            for(int gate:new int[]{-1,54,55}){
                IntPredicate done=n->n==gate;
                boolean pass=(boolean)proof.invoke(null,tag,done,9,false);
                check(pass==(gate>=0&&record.respect.size()>=3),"三族与裂界 "+mask+"/"+gate);
                check(!(boolean)proof.invoke(null,tag,done,9,true),"认可不替代掠夺借技");
            }
            check(tag.m_128431_().size()==1&&store.equals(tag.m_128461_(Kin.KEY)),"不得补写信件和救助");
        }
    }
    private static void scroll()throws Exception{
        Method factor=method("fanshen.worn.Oath","factor",boolean.class,boolean.class,String.class);
        for(int slot=0;slot<50;slot++)for(int marks=0;marks<=4;marks++){
            var rack=new Anatomy();
            rack.kills=31;
            check(rack.equip(slot,1),"槽位 "+slot);
            for(int j=0;j<marks;j++)check(rack.equip((slot+1+j)%50,13+j),"咒印 "+j);
            String data=rack.encode();
            var restored=Anatomy.read(data);
            check(data.equals(restored.encode()),"不得挪动双卷或改写装备");
            double intrinsic=restored.totals(true)[5];
            boolean virtual=Anatomy.type(slot)==5;
            check((intrinsic>0)==(virtual&&marks>0),"核心识别卷轴槽 "+slot);
            for(boolean ring:new boolean[]{false,true})for(boolean actual:new boolean[]{false,true}){
                double multiplier=(double)factor.invoke(null,ring,actual,data);
                double expected=ring&&(actual||virtual)?1+Anatomy.curseBonus(7+marks):1+intrinsic;
                check(Math.abs(multiplier*(1+intrinsic)-expected)<1.e-8,
                        "同一角色双算或漏算 "+(slot+1)+"/"+marks+" "+actual+" "+ring);
            }
        }
    }
    public static void main(String[] args)throws Exception{
        Method active=HarvestAccess.class.getMethod("active",ServerPlayer.class);
        check(Modifier.isStatic(active.getModifiers())&&active.getReturnType()==boolean.class,"矿监读取凭证的接口");
        check(Modifier.isPublic(HarvestAccess.class.getModifiers()),"凭证类须对主线可见");
        check(!HarvestAccess.active(null),"空角色不可取证");
        if(args.length==0){
            System.out.println("PackLinkCheck 核心接口通过；整包在 --linked 下另验");
            return;
        }
        check(Arrays.equals(args,new String[]{"--linked"}),"参数");
        chapter();
        scroll();
        System.out.println("PackLinkCheck OK "+checks+" 项：实际认可存储→裂界两路、实际五十栏→七咒合计");
    }
}
