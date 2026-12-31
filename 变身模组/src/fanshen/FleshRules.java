package fanshen;

import java.util.*;

/** 既有七种永久移植不拆除。临时组织的负担在卸下后立刻释放。
 * 旧档若超量，只暂停冲突格，原位置和仓库数量保留。
 */
final class FleshRules {
    static final int RESERVE=20;
    // 在原有 50 个收藏格之后，次序沿用 Anatomy.BODY。
    static int site(Form f){
        return switch(f){
            case ZOMBIE->59;case WOLF->63;case SPIDER->64;case COW->55;
            case RABBIT->66;case CHICKEN->56;case IRON_GOLEM->54;default->-1;
        };
    }
    static int burden(int slot){
        if(slot<50||slot>=80)return 0;
        if(slot>=70)return 1;
        return slot<=55?5:3;
    }
    static int trial(char kind){
        return switch(kind){
            case '刃','血','甲'->6;
            case '稳','捷','火','毒'->5;
            case '跳','采','翎','鳃','眼'->3;
            default->0;
        };
    }
    static String describe(char kind){
        return switch(kind){
            case '刃'->"护甲 -1";case '甲'->"移速 -3%";case '血'->"移速 -4%";
            case '捷'->"护甲 -1";case '稳'->"移速 -2%";default->"卸下返还";
        };
    }
    static String permanent(Form f){
        return switch(f){
            case IRON_GOLEM->"移速 -8%";case ZOMBIE->"攻速 -0.15";case COW->"移速 -4%";
            case WOLF->"护甲 -1";case SPIDER->"攻速 -0.05";default->"保留移动能力";
        };
    }
    static double pace(Growth g){return (g.grafts.contains(Form.IRON_GOLEM)?-.08:0)+(g.grafts.contains(Form.COW)?-.04:0);}
    static double plate(Growth g){return g.grafts.contains(Form.WOLF)?-1:0;}
    static double tempo(Growth g){return (g.grafts.contains(Form.ZOMBIE)?-.15:0)+(g.grafts.contains(Form.SPIDER)?-.05:0);}
    record Plan(int free,boolean preview,String obstacle,boolean[] active,String[] reason,double[] stats){}
    static Plan plan(Growth g,Anatomy body,Form donor,char trait){
        int free=Deal.mind(g);
        int[] trunk=new int[8],finger=new int[8];
        boolean[] active=new boolean[80];
        String[] why=new String[80];Arrays.fill(why,"");
        double[] values=body.totals(false);
        double[] add=new double[5];
        for(int i=50;i<80;i++){
            int v=body.slots[i];if(v==0)continue;
            Form source=Form.values()[v];
            boolean conflict=false;
            for(Form f:g.grafts)if(site(f)==i){why[i]=Growth.part(f)+"已占此处";conflict=true;break;}
            if(conflict)continue;
            if(g.grafts.contains(source)){why[i]="同源永久移植已生效";continue;}
            int[] counts=i<70?trunk:finger;
            if(counts[v]>=2){why[i]=i<70?"同源主位上限 2":"同源指节上限 2";continue;}
            if(free-burden(i)<RESERVE){why[i]="须保留 20 意识";continue;}
            int s=Anatomy.stat(i,v);
            add[s]+=Anatomy.points(i,v);
            free-=burden(i);active[i]=true;counts[v]++;
        }
        double[] caps={2.4,4.0,10,.6,1.8};
        for(int i=0;i<5;i++)values[i]+=Math.min(caps[i],add[i]);
        String whyNot="";
        int cost=trial(trait);
        if(donor!=Form.HUMAN){
            int i=site(donor);
            if(g.grafts.contains(donor))whyNot="同源已永久移植";
            else if(trunk[donor.ordinal()]+finger[donor.ordinal()]>0)whyNot="先卸下同源血肉";
            else if(i>=0&&active[i])whyNot=Anatomy.label(i)+"已有组织";
        }
        if(whyNot.isEmpty()&&free-cost<RESERVE)whyNot="须保留 20 意识";
        boolean live=cost>0&&whyNot.isEmpty();
        return new Plan(free-(live?cost:0),live,whyNot,active,why,values);
    }
    static Plan account(Growth g,Anatomy a,Species s){
        return plan(g,a,s==null?Form.HUMAN:s.legacy(),s==null?' ':s.trait());
    }
    static String equip(Growth g,Anatomy a,Species trial,int slot,int choice){
        if(slot<50||choice==0)return "";
        if(!a.available(slot,choice))return "组织不足或已在位";
        Anatomy newer=Anatomy.read(a.encode());
        if(!newer.equip(slot,choice))return "无法装配";
        var now=account(g,a,trial);var next=account(g,newer,trial);
        if(!next.active()[slot])return next.reason()[slot];
        return displacement(now,next,slot);
    }
    private static String displacement(Plan old,Plan next,int except){
        if(old.preview()&&!next.preview())return "先卸下万灵谱试接";
        for(int i=50;i<80;i++)if(i!=except&&old.active()[i]&&!next.active()[i])return "先卸下"+Anatomy.label(i);
        return "";
    }
    static String graft(Growth g,Anatomy a,Species trial,Form f){
        if(f==Form.HUMAN||g.grafts.contains(f))return "重复移植";
        if(trial!=null&&trial.legacy()==f)return "先在万灵谱卸下同源试接";
        if(a.slots[site(f)]!=0)return "先卸下"+Anatomy.label(site(f))+"的组织";
        Growth copy=Growth.read(g.encode());copy.grafts.add(f);
        return displacement(account(g,a,trial),account(copy,a,trial),-1);
    }
    private FleshRules(){}
}
