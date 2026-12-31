package fanshen.mine;

import java.util.List;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class PyramidGateCheck {
    public static void main(String[] args){
        var vault=new BoundingBox(6823,27,1465,6869,74,1511);
        var east=new BoundingBox(6917,62,1467,6929,109,1491);
        var west=new BoundingBox(6917,62,1443,6929,109,1467);
        var gate=CompassTravel.room("cataclysm:cursed_pyramid",List.of(vault,east,west));
        assert gate!=null&&gate.m_162394_().equals(new net.minecraft.core.BlockPos(6923,66,1467));
        var loaded=new BoundingBox(6917,62,1443,6929,109,1466);
        assert CompassTravel.pyramidGate(List.of(east,loaded)).m_162394_().equals(gate.m_162394_());
        var a=new BoundingBox(-24,-3,20,0,44,32);
        var b=new BoundingBox(0,-3,20,24,44,32);
        assert CompassTravel.pyramidGate(List.of(b,a)).m_162394_().equals(new net.minecraft.core.BlockPos(0,1,26));
        assert CompassTravel.pyramidGate(List.of(vault,west))==null;
        assert CompassTravel.pyramidGate(List.of(west,west))==null;
        assert CompassTravel.pyramidGate(List.of(west,b))==null;
        assert CompassTravel.pyramidGate(List.of(b,a,a))==null;
        System.out.println("PyramidGateCheck OK");
    }
}
