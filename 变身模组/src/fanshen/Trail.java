package fanshen;

enum Trail {
    START("村口的委托","以人形找到一位成年村民","主手留空，潜行右键交谈"),
    HUNT("栅栏外的脚印","保持人形，近战击杀普通僵尸","弓箭、宠物和变身击杀不计"),
    DISGUISE("借来的面孔","按 G 化身僵尸，再找成年村民","主手留空，潜行右键让村民辨认"),
    RETURN("认得回家的路","按 G 恢复人形，留一个背包空位","空手潜行右键成年村民，领取罗盘"),
    DONE("归途","你带着村庄的罗盘踏上旅程","罗盘沿用原版指向规则");
    final String title,goal,hint;
    Trail(String title,String goal,String hint){this.title=title;this.goal=goal;this.hint=hint;}
    Trail talk(Form f,boolean room){
        return switch(this){
            case START -> f==Form.HUMAN?HUNT:this;
            case DISGUISE -> f==Form.ZOMBIE?RETURN:this;
            case RETURN -> f==Form.HUMAN && room?DONE:this;
            default -> this;
        };
    }
    Trail kill(Form f,boolean zombie,boolean melee){
        return this==HUNT && f==Form.HUMAN && zombie && melee?DISGUISE:this;
    }
    static Trail read(String s){
        if(s.isEmpty()) return START;
        for(Trail t:values()) if(t.name().equals(s)) return t;
        return DONE; // 未知存档阶段不发奖，也不改写。
    }
}
