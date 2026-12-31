package fanshen.kit;
public class Checks{
    public static void main(String[] args){
        assert Plan.budget("")==0;
        assert Plan.budget("99,pzombie")==9;
        assert Plan.budget("101")==10;
        int checks=0;
        for(int a=0;a<=10;a++)for(int b=0;b<=10-a;b++)for(int c=0;c<=10-a-b;c++){
            int code=a+11*b+121*c;
            assert Plan.spend(code,10,3)==0;
            assert Plan.spend(code,10,-1)==code;
            for(int i=0;i<3;i++){
                assert Plan.spend(code,a+b+c,i)==code;
                if(a+b+c<10)assert Plan.spend(code,10,i)==code+(i==0?1:i==1?11:121);
            }
            checks++;
        }
        System.out.println("OK "+checks+" talent allocations");
    }
}
