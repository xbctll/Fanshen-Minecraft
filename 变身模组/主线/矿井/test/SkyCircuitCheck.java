package fanshen.mine;

import static fanshen.mine.SkyCircuit.*;
import java.util.*;

public final class SkyCircuitCheck {
    static int checks;
    static void check(boolean ok){if(!ok)throw new AssertionError("case "+checks);checks++;}
    public static void main(String[] args){
        for(int dx:new int[]{1,-1})for(int dz:new int[]{1,-1}){
            var floor=new HashMap<Cell,Part>();
            int x=-1572,z=-1528;
            for(int i=1;i<=3;i++)floor.put(new Cell(x,z+i*dz),Part.WIRE);
            for(int i=1;i<=2;i++)floor.put(new Cell(x+i*dx,z+3*dz),Part.WIRE);
            var dest=new Cell(x+3*dx,z+3*dz);
            floor.put(dest,Part.PLATE);
            floor.put(new Cell(x-dx,z-dz),Part.PLATE);
            Floor sample=(a,b)->floor.getOrDefault(new Cell(a,b),Part.OTHER);
            check(dest.equals(plate(x,z,sample)));
            floor.remove(new Cell(x,z+dz));
            check(plate(x,z,sample)==null);
        }
        check(plate(0,0,(x,z)->Math.abs(x)>8?Part.PLATE:Part.WIRE)==null);
        check(plate(0,0,(x,z)->Part.OTHER)==null);
        check(JourneyData.PEAKS[24].equals("fanshen.roadmap.max.24"));
        check(JourneyData.PEAKS[452].endsWith(".x.feat_portal"));
        check(JourneyData.progress(452,1,0,0,6,false)==0);
        check(JourneyData.progress(119,1,0,0,1,false)==0);
        check(JourneyData.progress(452,1,0,0,6,true)==1);
        check(JourneyData.progress(452,1,0,1,6,false)==1);
        check(JourneyData.progress(452,1,1,0,6,false)==1);
        check(JourneyData.progress(67,12,2,0,7,false)==7);
        check(JourneyData.progress(67,12,13,0,0,false)==12);
        check(new HashSet<>(List.of(JourneyData.PEAKS)).size()==1122);
        System.out.println("SkyCircuitCheck OK "+checks);
    }
}
