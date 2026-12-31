package fanshen.mine;

final class CompassRule {
    static final int[][] DIRS={{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}};
    // 优先选有退路的底层。地表只作同高度的偏好，避免一律降在塔顶。
    static double score(int dx,int dz,int dy,int exits,boolean outside){
        return Math.abs(dy)*2.5+Math.hypot(dx,dz)+3*(4-exits)-(outside?9:0);
    }
    private CompassRule(){}
}
