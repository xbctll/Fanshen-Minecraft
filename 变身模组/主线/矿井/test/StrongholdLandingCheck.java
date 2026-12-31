package fanshen.mine;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;

public final class StrongholdLandingCheck {
    public static void main(String[] args){
        assert CompassTravel.passage(StrongholdPieces.FiveCrossing.class);
        assert CompassTravel.passage(StrongholdPieces.Straight.class);
        assert CompassTravel.passage(StrongholdPieces.RoomCrossing.class);
        assert CompassTravel.passage(StrongholdPieces.ChestCorridor.class);
        assert !CompassTravel.passage(StrongholdPieces.PortalRoom.class);
        assert !CompassTravel.passage(StrongholdPieces.Library.class);
        assert !CompassTravel.passage(StrongholdPieces.StairsDown.class);
        // 上次实测的洞穴在最低分件以下四格，原通用算法会接受。
        var extent=new BoundingBox(-562,-30,-1373,-411,24,-1233);
        assert !CompassTravel.insidePassage(extent,-498,-34,-1326);
        var hall=new BoundingBox(-500,-29,-1329,-496,-25,-1323);
        for(int x=-501;x<=-495;x++)for(int z=-1330;z<=-1322;z++)for(int y=-31;y<=-24;y++){
            boolean ok=x>=-499&&x<=-497&&z>=-1328&&z<=-1324&&y>=-28&&y<=-26;
            assert CompassTravel.insidePassage(hall,x,y,z)==ok;
        }
        assert CompassTravel.paved("minecraft:mossy_stone_bricks");
        assert !CompassTravel.paved("minecraft:deepslate");
        assert !CompassTravel.paved("minecraft:lava");
        assert !CompassTravel.paved("other:stone_bricks");
        System.out.println("StrongholdLandingCheck OK");
    }
}
