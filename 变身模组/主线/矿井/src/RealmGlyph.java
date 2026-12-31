package fanshen.mine;

/** 只读这一轮起招时锁定的方向。剩余血量和当前站位都不能改变招式图。 */
enum RealmGlyph {
    TIDE_IN(119),SAND(120),FROST(121),CROSS(122),STARS(123),
    TIDE_OUT(120),PILLARS(11),FROST_IN(119),DIAGONAL(23),TURNED_STARS(29),
    COUNTER(124);

    final int stamp;
    RealmGlyph(int stamp){this.stamp=stamp;}

    static RealmGlyph pick(int mode,boolean reverse,boolean counter){
        if(counter)return COUNTER;
        // 双柱、斜火和转向星核用各自的界主印记，方位以战场边线为准。
        return switch(mode){
            case 0->reverse?TIDE_OUT:TIDE_IN;
            case 1->reverse?PILLARS:SAND;
            case 2->reverse?FROST_IN:FROST;
            case 3->reverse?DIAGONAL:CROSS;
            case 4->reverse?TURNED_STARS:STARS;
            default->null;
        };
    }

    enum State { DANGER,SAFE,OUTSIDE,OPEN }
    State state(boolean threatened,boolean outside){
        if(this==COUNTER)return State.OPEN;
        if(threatened)return State.DANGER;
        return outside?State.OUTSIDE:State.SAFE;
    }
}
