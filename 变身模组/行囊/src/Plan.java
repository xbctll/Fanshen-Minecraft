package fanshen.kit;

final class Plan {
    static int budget(String growth){
        String first=growth.split(",",2)[0];
        return first.matches("[0-9]{1,3}")?Math.min(100,Integer.parseInt(first))/10:0;
    }
    static int spend(int code,int limit,int choice){
        if(code<0 || code>1330 || choice==3) return 0;
        int used=code%11+code/11%11+code/121;
        if(used>limit)return 0;
        if(choice<0 || choice>2 || used>=limit)return code;
        return code+new int[]{1,11,121}[choice];
    }
}
