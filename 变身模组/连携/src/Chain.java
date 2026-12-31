package fanshen.chain;

import java.util.Arrays;

final class Chain {
    static final int BLOCK=1, HIT=2, KILL=3, HURT=4, REMOVE=5;
    private long started=-1, readyAt;
    private int hits, previousTarget;
    private final long[] last=new long[6];

    Chain(){Arrays.fill(last,-1);}
    private void clear(){started=-1;hits=0;previousTarget=0;}
    private boolean within(long tick,int limit){
        return started>=0 && tick>=started && tick-started<=limit;
    }
    boolean fire(int mode,long tick,int event,int target){
        if(event<1 || event>REMOVE || tick<0)return false;
        if(event==REMOVE){clear();return false;}
        if(tick<=last[event])return false;
        last[event]=tick;
        if(tick<readyAt)return false;
        boolean triggered=false;
        switch(mode){
            case 0 -> {
                if(event==BLOCK)started=tick;
                if(event==HIT)triggered=within(tick,60);
            }
            case 1 -> {
                if(event!=HIT)return false;
                hits=previousTarget==target && within(tick,40)?hits+1:1;
                previousTarget=target;
                started=tick;
                triggered=hits>=3;
            }
            case 2 -> {
                if(event==HURT)started=tick;
                if(event==KILL)triggered=within(tick,100);
            }
            case 3 -> {
                if(event!=KILL)return false;
                triggered=previousTarget!=target && within(tick,100);
                previousTarget=target;
                started=tick;
            }
        }
        if(triggered){clear();readyAt=tick+120;}
        return triggered;
    }
}
