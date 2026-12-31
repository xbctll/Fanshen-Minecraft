package fanshen;

import java.util.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** 不启动游戏。独立列出挥击、施放的时间区间，再核对成品中的调用次序。 */
public final class FormMotionCheck {
    private static final UUID A=new UUID(0,1),B=new UUID(0,2);
    private static final String IRON="minecraft:iron_golem",WOLF="minecraft:wolf";
    private static final long BASE=5_000_000_000L;
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        ++checks;
    }
    private static void expect(FormMotion.Frame f,boolean casting,float progress,String why){
        check(f.casting==casting&&Math.abs(f.progress-progress)<1e-6f,
                why+" 实际施放="+f.casting+" 进度="+f.progress);
    }
    private static void intervals(){
        var motions=new FormMotion();
        var f=new FormMotion.Frame();
        for(int length:new int[]{6,11,16})for(int start=-length-1;start<=12;start++){
            motions.start(A,IRON,BASE);
            int end=start+length;
            boolean interrupted=false;
            for(int tick=0;tick<=Math.max(12,end+1);tick++){
                boolean weapon=tick>=start&&tick<end;
                if(weapon)interrupted=true;
                boolean skill=tick<11&&!interrupted;
                for(float part:new float[]{0,.5f,.99f}){
                    motions.sample(f,A,IRON,BASE+tick,part,tick-start,length,false,0);
                    float progress=weapon?(tick-start+part)/length:skill?(tick+part)/11:0;
                    expect(f,skill,progress,"挥击 ["+start+","+end+") 第 "+tick+" 刻 "+part);
                }
            }
        }
        // 跳过整段挥击。第一帧观察到的攻击标记虽已过期，仍能识别此前的打断。
        motions.start(A,IRON,BASE);
        motions.sample(f,A,IRON,BASE+9,.5f,7,6,false,0);
        expect(f,false,0,"漏帧后不能接回战技");
        motions.start(A,IRON,BASE+10);
        motions.sample(f,A,IRON,BASE+10,.5f,8,6,false,0);
        expect(f,true,.5f/11,"旧挥击不能吃掉新战技");
        motions.sample(f,A,IRON,BASE+16,.5f,0,11,true,.75f);
        expect(f,false,.5f/11,"铁臂跟随新起手，不能取战技或原版残余进度");
        motions.sample(f,A,IRON,BASE+16,.5f,0,11,true,.75f);
        expect(f,false,.5f/11,"重复绘制不能推进动作");
    }
    private static void isolation(){
        var motions=new FormMotion();
        var f=new FormMotion.Frame();
        motions.start(A,IRON,BASE);
        motions.start(B,WOLF,BASE);
        motions.sample(f,A,IRON,BASE-1,.75f,-1,0,false,0);
        expect(f,false,0,"客户端时间暂时落后");
        motions.sample(f,A,IRON,BASE+2,.5f,-1,0,false,0);
        expect(f,true,2.5f/11,"无外部挥击标记仍能施放");
        motions.sample(f,A,WOLF,BASE+2,.5f,-1,0,false,0);
        expect(f,false,0,"不同形态和角色不能借用动作");
        motions.sample(f,A,IRON,BASE+3,0,-1,0,true,0);
        expect(f,false,0,"原版挥击首帧优先");
        motions.sample(f,A,IRON,BASE+4,.5f,-1,0,true,.375f);
        expect(f,false,.375f,"原版挥击按自身进度");
        motions.sample(f,A,IRON,BASE+9,.5f,-1,0,false,0);
        expect(f,false,0,"原版挥击结束不接残招");
        motions.sample(f,B,WOLF,BASE+9,.5f,-1,0,false,0);
        expect(f,true,9.5f/11,"甲挥击不打断乙");
        motions.remove(B);
        motions.sample(f,B,WOLF,BASE+10,0,-1,0,false,0);
        expect(f,false,0,"切回同形态也不能续播");
        motions.start(A,IRON,BASE+20);
        motions.start(A,null,BASE+21);
        motions.sample(f,A,IRON,BASE+22,.25f,-1,0,false,0);
        expect(f,false,0,"人形借技后立刻化形");
        motions.start(A,IRON,BASE+30);
        motions.clear();
        motions.sample(f,A,IRON,BASE+30,.5f,-1,0,false,0);
        expect(f,false,0,"重进不接残招");
    }
    private static void switchForm(){
        var motions=new FormMotion();
        var f=new FormMotion.Frame();
        Object level=new Object();
        for(String before:new String[]{null,WOLF})for(int age:new int[]{0,1,6,15}){
            var s=new FormMotion.Swing();
            s.observe(A,level,before,100,true,100,true,0,false);
            s.observe(A,level,before,100+age,true,100,true,age,true);
            check(s.age()==age&&s.arm(),"旧形态的攻击应正常显示");
            check(s.observe(A,level,IRON,100+age,true,100,true,age,true),"换形须重建替身");
            check(s.age()==-1&&!s.arm(),"旧武器和原版手臂不能移交给铁傀儡 "+age);
            motions.sample(f,A,IRON,BASE+age,.5f,s.age(),16,false,0);
            expect(f,false,0,"慢武器换铁傀儡不举臂");
            check(!s.observe(A,level,IRON,100+age,true,100,true,age,true)&&s.age()==-1,"重复绘制不能恢复旧刀");
            s.observe(A,level,IRON,101+age,true,100,false,0,true);
            check(!s.arm(),"松手后仍需屏蔽旧插值");
            motions.start(A,IRON,BASE+age+1);
            motions.sample(f,A,IRON,BASE+age+1,.5f,s.age(),16,false,0);
            expect(f,true,.5f/11,"旧刀不能打断新形态战技");
            s.observe(A,level,IRON,102+age,true,102+age,true,0,false);
            check(s.age()==0&&s.arm(),"新挥击首刻不能被吞");
            motions.sample(f,A,IRON,BASE+age+2,.5f,s.age(),16,true,0);
            expect(f,false,.5f/16,"新刀覆盖新形态的战技");
        }
        var s=new FormMotion.Swing();
        s.observe(A,level,null,200,true,198,false,0,false);
        s.observe(A,level,IRON,201,true,201,true,0,false);
        check(s.age()==0&&s.arm(),"首次看见新形态时已有新起手");
        s.observe(A,level,IRON,204,false,0,true,3,true);
        s.observe(A,level,WOLF,204,false,0,true,3,true);
        check(!s.arm(),"没有 Better Combat 标记也要隔离手臂");
        s.observe(A,level,WOLF,205,false,0,true,-1,true);
        check(s.age()==-1&&s.arm(),"原版连挥重置手臂后立即放行");
    }
    private static void lifecycle(){
        var s=new FormMotion.Swing();
        var first=new Object();
        var next=new Object();
        var respawn=new Object();
        s.observe(A,first,IRON,40,true,37,true,3,true);
        s.observe(A,first,IRON,41,true,41,true,0,false);
        check(s.age()==0,"原世界新刀");
        check(s.observe(A,next,IRON,42,true,41,true,1,true)&&s.age()==-1&&!s.arm(),"同形态切维");
        s.observe(A,next,IRON,43,true,43,true,0,false);
        check(s.age()==0&&s.arm(),"切维后的新起手");
        check(s.observe(respawn,next,IRON,0,true,43,false,0,false),"重生换玩家实例");
        for(int t:new int[]{0,42,43,44,50}){
            s.observe(respawn,next,IRON,t,true,43,false,0,false);
            check(s.age()==-1,"重生后旧标记不能在玩家刻追平时复活 "+t);
        }
        s.observe(respawn,next,IRON,51,true,51,false,0,false);
        check(s.age()==0,"重生后的真实新刀");
        check(s.observe(respawn,next,IRON,0,true,51,false,0,false)&&s.age()==-1,"同实例时钟回退");
        s.observe(B,next,IRON,80,false,0,false,0,false);
        s.observe(B,next,IRON,81,false,0,true,0,false);
        check(s.age()==-1&&s.arm(),"新角色的原版动作独立");
    }
    private static MethodNode method(String type,String name)throws Exception{
        var node=new ClassNode();
        try(var in=Objects.requireNonNull(FormMotionCheck.class.getResourceAsStream("/fanshen/"+type+".class"))){
            new ClassReader(in).accept(node,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        return node.methods.stream().filter(m->m.name.equals(name)).findFirst().orElseThrow();
    }
    private static void feedback()throws Exception{
        boolean nativeSwing=false,sampled=false,progress=false,casting=false;
        var reads=new HashSet<String>();
        for(var op:method("Visual","draw").instructions){
            if(op instanceof MethodInsnNode c){
                if(c.owner.equals("fanshen/FormMotion$Swing"))reads.add(c.name);
                if(c.name.equals("m_21324_"))nativeSwing=true;
                if(c.owner.equals("fanshen/FormMotion")&&c.name.equals("sample"))sampled=nativeSwing;
            }
            if(sampled&&op instanceof FieldInsnNode field&&field.owner.equals("fanshen/FormMotion$Frame")){
                if(field.name.equals("progress"))progress=true;
                if(field.name.equals("casting"))casting=true;
            }
        }
        check(progress&&casting,"替身须读取原版挥击并使用取样后的进度和施放状态");
        check(reads.containsAll(List.of("age","arm")),"替身须同时过滤武器和原版手臂");
        for(String name:List.of("watchSwing","draw")){
            boolean observes=false;
            for(var op:method("Visual",name).instructions)
                if(op instanceof MethodInsnNode c&&c.owner.equals("fanshen/Visual")&&c.name.equals("observe"))observes=true;
            check(observes,"人形、第一人称和替身渲染都须保留起手边界 "+name);
        }
        boolean stored=false,named=false,announced=false,started=false;
        int damage=0;
        for(var op:method("BeastArts","cast").instructions){
            if(!(op instanceof MethodInsnNode c))continue;
            if(c.owner.equals("fanshen/WildBook")&&c.name.equals("store"))stored=true;
            if(c.owner.equals("fanshen/Species")&&c.name.equals("art"))named=true;
            if(c.name.equals("m_5661_")&&named){
                check(stored&&!announced&&damage==0,"招式名只在确认施放后、伤害前发送一次");
                announced=true;
            }
            if(c.name.equals("m_6469_")){
                check(announced,"打断、破绽追击之后不能再报招式名");
                damage++;
            }
            if(c.owner.equals("fanshen/FormMotion")&&c.name.equals("start"))started=true;
        }
        check(started&&damage==2,"普通目标与多段目标都要保留伤害入口");
        for(String name:List.of("select","join","clear")){
            boolean clear=false;
            for(var op:method("WildBook",name).instructions)
                if(op instanceof MethodInsnNode c&&c.owner.equals("fanshen/FormMotion")&&c.name.equals("remove"))clear=true;
            check(clear,"未清理替身动作 "+name);
        }
    }
    private static void keys()throws Exception{
        List<Integer> keys=new ArrayList<>();
        for(var op:method("WildScreen$WildBindings","registerWild").instructions){
            if(!(op instanceof MethodInsnNode c)||!c.owner.equals("net/minecraft/client/KeyMapping")||!c.name.equals("<init>"))continue;
            var key=op.getPrevious().getPrevious();
            if(key instanceof IntInsnNode n)keys.add(n.operand);
            else{
                check(key.getOpcode()==Opcodes.ICONST_4&&key.getPrevious() instanceof FieldInsnNode t&&t.name.equals("MOUSE"),"鼠标侧键 5");
                keys.add(4);
            }
        }
        check(keys.equals(List.of(45,61,4)),"保留减号、等号和鼠标侧键");
        List<String> inputs=new ArrayList<>();
        int requests=0;
        for(var op:method("WildScreen","client").instructions){
            if(!(op instanceof MethodInsnNode c))continue;
            if(c.name.equals("m_90859_")&&op.getPrevious() instanceof FieldInsnNode field)inputs.add(field.name);
            if(c.owner.equals("java/util/Set")&&c.name.equals("add"))requests++;
        }
        check(inputs.equals(List.of("open","skill","side"))&&requests==1,"两个施放键都要消费，统一提交一次");
    }
    public static void main(String[] args)throws Exception{
        intervals();isolation();switchForm();lifecycle();feedback();keys();
        System.out.println("FormMotionCheck OK "+checks+" 项，替身动作、换形、反馈次序与按键");
    }
}
