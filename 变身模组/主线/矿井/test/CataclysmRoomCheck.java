package fanshen.mine;

import java.util.List;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class CataclysmRoomCheck {
    public static void main(String[] args){
        // FirstRoad 实测的卫城起点偏在东侧，锻造厂含上下两层及旁边的附房。
        var city=new BoundingBox(6663,199,-1024,6704,244,-981);
        var hall=new BoundingBox(-960,63,-2864,-928,103,-2824);
        var forge=new BoundingBox(-960,21,-2864,-928,62,-2824);
        var wing=new BoundingBox(-927,21,-2864,-906,62,-2824);
        assert CompassTravel.room("cataclysm:acropolis",List.of(city))==city;
        assert CompassTravel.room("cataclysm:soul_black_smith",List.of(hall,wing,forge))==forge;
        assert CompassTravel.room("cataclysm:soul_black_smith",List.of(hall,wing))==null;
        assert CompassTravel.room("cataclysm:acropolis",List.of())==null;
        assert CompassTravel.room("twilightforest:dark_tower",List.of(city))==null;
        assert forge.m_162394_().m_123342_()+3==45;
        System.out.println("CataclysmRoomCheck OK");
    }
}
