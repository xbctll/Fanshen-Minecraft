package fanshen.mine;

import java.util.*;

/** 沿塔顶同层的红石粉找木板。断线、越界或区块未加载时，不把陷阱本体标成踏板。 */
final class SkyCircuit {
    enum Part { WIRE, PLATE, OTHER }
    record Cell(int x,int z){}
    interface Floor { Part at(int x,int z); }
    static Cell plate(int x,int z,Floor floor){
        var queue=new ArrayDeque<Cell>();
        var seen=new HashSet<Cell>();
        var origin=new Cell(x,z);
        queue.add(origin);seen.add(origin);
        while(!queue.isEmpty()){
            Cell pos=queue.remove();
            for(int i=0;i<4;i++){
                var next=new Cell(pos.x+CompassRule.DIRS[i][0],pos.z+CompassRule.DIRS[i][1]);
                if(Math.abs(next.x-x)+Math.abs(next.z-z)>8||!seen.add(next))continue;
                var part=floor.at(next.x,next.z);
                if(part==Part.PLATE)return next;
                if(part==Part.WIRE)queue.add(next);
            }
        }
        return null;
    }
    private SkyCircuit(){}
}
