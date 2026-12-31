package fanshen;

import java.util.*;
import static fanshen.OrganRules.*;

public final class HarvestAccessCheck {
    public static void main(String[] args){
        var empty=new Context(100,0,Set.of());
        var hand=new Mount(new Piece("minecraft:zombie",Part.PALM),0);
        var eye=new Mount(new Piece("minecraft:spider",Part.EYE),0);
        var denied=new Context(100,0,Set.of("minecraft:zombie"));
        assert !HarvestAccess.active(null);
        assert !HarvestAccess.effective(empty,List.of());
        assert HarvestAccess.effective(empty,List.of(eye));
        assert !HarvestAccess.effective(denied,List.of(hand));
        assert HarvestAccess.effective(denied,List.of(hand,eye));
        assert !HarvestAccess.effective(new Context(100,hand.mask(),Set.of()),List.of(hand));
        assert !HarvestAccess.effective(new Context(23,0,Set.of()),List.of(hand));
        assert HarvestAccess.effective(new Context(24,0,Set.of()),List.of(hand));
        assert !HarvestAccess.effective(empty,List.of(new Mount(hand.piece(),-1)));
        System.out.println("HarvestAccessCheck OK");
    }
}
