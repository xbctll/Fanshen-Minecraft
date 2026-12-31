package fanshen.mine;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import static fanshen.mine.FaunaRules.*;

/** 无世界写入。验收分支互通、重复触发、时序、伤害上界及模型完整性。 */
public final class FaunaCheck {
    static int faces;
    static double span;
    static void check(boolean ok,String detail){
        if(!ok)throw new AssertionError(detail);
    }
    // 用实际判定路径替换背包交付这一步。拒绝交付时，每个角色字段都应保留。
    static final java.util.function.Predicate<Offer> UNUSED=offer->{
        throw new AssertionError("未确认或不合条件时不应交付 "+offer);
    };
    static final String[] PAY={"chorus_fruit","prismarine_crystals","gold_nugget","snowball","glowstone_dust"};
    static Hand payment(int d){return new Hand(PAY[d],2,1,false);}
    static CompoundTag oldGifts(){
        var t=new CompoundTag();
        for(int d=0;d<5;d++){
            mark(t,d,"bond");mark(t,d,"gift");
        }
        return t;
    }
    static void heldReturns(){
        // 按实际回礼独立列出预期。主手用尽时可能接到首礼，也可能接到补给。
        var outputs=List.of(Set.of("nautilus_shell","sea_lantern"),Set.of("golden_carrot"),
            Set.of("powder_snow_bucket","packed_ice"),Set.of("fire_charge"),Set.of("ender_pearl"));
        for(int d=0;d<5;d++){
            for(var kinds:outputs)for(String held:kinds)for(int flags=0;flags<8;flags++){
                boolean young=(flags&1)!=0,off=(flags&2)!=0,sneak=(flags&4)!=0;
                boolean expected=flags==0&&outputs.get(d).contains(held);
                check(guardReturn(d,young,!off,sneak,held)==expected,"回礼连按 "+d+" "+held+" "+flags);
            }
            check(!guardReturn(d,false,true,false,PAY[d]),"送礼和雪球降温仍走原分支 "+d);
            check(!guardReturn(d,false,true,false,"book"),"普通物品放行 "+d);
        }
        check(!guardReturn(2,true,true,false,"air"),"空手牵幼鹿");
        check(!guardReturn(-1,false,true,false,"ender_pearl"),"离开收礼兽后不拦截");
        check(!guardReturn(4,false,true,false,""),"其他命名空间不能被当作回礼");
    }
    static void gifts(){
        String[] first={"nautilus_shell","golden_carrot","powder_snow_bucket","fire_charge","ender_pearl"};
        String[] repeat={"sea_lantern","golden_carrot","packed_ice","fire_charge","ender_pearl"};
        int[] counts={1,2,2,1,1};
        UUID a=new UUID(1,2),b=new UUID(2,1);
        check(owns(a,a,3,3)&&!owns(a,b,3,3)&&!owns(a,a,2,3)&&!owns(a,null,3,3),"异主或异种");
        for(var result:Result.values())
            check(result.giftXp()==(result==Result.FIRST_GIFT||result==Result.FIFTH_GIFT?10:0),"首礼以外不发赠礼经验 "+result);
        for(int last=0;last<5;last++){
            var t=new CompoundTag();
            var actual=new ArrayList<Offer>();
            for(int i=1;i<=5;i++){
                int d=(last+i)%5;
                var visit=new GiftSession(d);
                var hand=new Hand(PAY[d],1,1,false);
                check(visit.press(t,0,hand,0,0,UNUSED)==Result.UNMET,"上一界无记录 "+d);
                resolve(t,previous(d),i%2==0,0);
                var before=t.m_6426_();
                check(visit.press(t,10,hand,12,0,x->false)==Result.FULL&&before.equals(t),"满包首礼 "+d);
                check(visit.press(t,20,hand,24,0,actual::add)==(i==5?Result.FIFTH_GIFT:Result.FIRST_GIFT),"首礼 "+d);
                Offer gift=actual.get(i-1);
                check(gift.item().equals(first[d])&&gift.count()==1&&gift.cost()==1,"原回礼 "+d);
                check(t.m_128441_(LAST_TRADE)==(i==5)&&complete(t)==(i==5)&&!legacyHint(t),"只有第五份才计时");
                check(visit.press(t,21,hand,28,0,UNUSED)==Result.SILENT,"首礼连点");
                if(i<5)check(visit.press(t,32,hand,36,0,UNUSED)==Result.GIVEN,"未齐时重复赠礼");
            }
            check(actual.size()==5&&remaining(t,20)==24000&&remaining(t,19)==24001,"收齐或回拨");
            var reload=t.m_6426_();
            for(int d=0;d<5;d++)check(new GiftSession(d).press(reload,24019,payment(d),0,0,UNUSED)==Result.REST,"跨界抢跑 "+d);
            var visit=new GiftSession(last);
            var pay=payment(last);
            check(visit.press(reload,24020,pay,0,0,UNUSED)==Result.QUOTE,"到期仅报价");
            check(visit.press(reload,24030,pay,12,0,x->false)==Result.FULL&&t.equals(reload),"满包复购不得记账");
            check(visit.press(reload,24040,pay,24,0,UNUSED)==Result.QUOTE,"腾格后须重新确认");
            check(visit.press(reload,24050,pay,36,0,actual::add)==Result.TRADE,"复购 "+last);
            var deal=actual.get(5);
            check(deal.item().equals(repeat[last])&&deal.count()==counts[last]&&deal.cost()==2,"补给表 "+last);
            check(deal.price(last).contains("×2")&&deal.price(last).contains(deal.name()),"报价须含数量和物品");
            t.m_128356_(LAST_TRADE,24050);
            check(t.equals(reload)&&actual.size()==6,"复购只更新共用计时");
            check(new GiftSession((last+1)%5).press(reload,24051,payment((last+1)%5),0,0,UNUSED)==Result.REST,"复购后跨界");
        }
    }
    static void confirmation(){
        var t=oldGifts();
        var hand=payment(2);
        var v=new GiftSession(2);
        var old=t.m_6426_();
        check(legacyHint(old)&&!legacyHint(old.m_6426_())&&remaining(old,0)==0,"旧档只补一次提示，不启动冷却");
        check(v.press(t,0,hand,0,0,UNUSED)==Result.QUOTE,"旧档首次询价");
        for(int i=4;i<=140;i+=4)check(v.press(t,i,hand,i,0,UNUSED)==Result.SILENT,"长按不能确认 "+i);
        check(v.press(t,150,hand,150,0,UNUSED)==Result.QUOTE,"持续长按跨过期时间");
        check(v.press(t,270,hand,270,0,UNUSED)==Result.QUOTE,"六秒过期");
        v.check(274,hand,false);
        check(v.press(t,280,hand,280,0,UNUSED)==Result.QUOTE,"远离后返回");
        check(v.press(t,290,new Hand("gold_nugget",2,2,false),290,0,UNUSED)==Result.QUOTE,"换格后不能确认");
        check(v.press(t,300,new Hand("gold_nugget",2,2,true),300,0,UNUSED)==Result.TAGGED&&!v.pending(),"有标签");
        check(v.press(t,310,new Hand("gold_nugget",1,2,false),310,0,UNUSED)==Result.SHORT,"付款不足");
        check(v.press(t,320,new Hand("gold_ingot",3,2,false),320,0,UNUSED)==Result.SILENT,"金锭不能代替金粒");
        check(v.press(t,330,hand,330,0,UNUSED)==Result.QUOTE,"重新询价");
        check(new GiftSession(2).press(t,340,hand,0,0,UNUSED)==Result.QUOTE,"换场或重进不能沿用报价");
        check(t.equals(oldGifts()),"只询价不改旧档");
        check(v.press(t,340,hand,340,0,x->true)==Result.TRADE,"原场确认");
        check(remaining(old,340)==0&&remaining(t,340)==24000,"玩家之间不共用冷却");
        check(v.press(t,350,hand,350,0,UNUSED)==Result.REST,"成功后重复确认");
    }
    static void kiln(){
        var t=new CompoundTag();
        resolve(t,2,false,0);
        var pay=payment(3);
        var v=new GiftSession(3);
        check(v.press(t,44,pay,44,0,x->true)==Result.FIRST_GIFT,"冷态先送礼");
        for(int i=48;i<=88;i+=4)check(v.press(t,i,pay,i,0,UNUSED)==Result.SILENT,"跨发红边界连点 "+i);
        check(v.rapid(92),"最后一枚用完后空手连点");
        check(v.press(t,104,pay,104,0,UNUSED)==Result.COOL,"松手后可单独降温");
        t=oldGifts();v=new GiftSession(3);
        check(v.press(t,44,pay,44,0,UNUSED)==Result.QUOTE,"冷态复购报价");
        check(v.press(t,56,pay,56,0,UNUSED)==Result.HOT,"报价后转热不扣料");
        check(v.press(t,120,pay,120,0,x->true)==Result.TRADE,"冷却后确认");
        t=new CompoundTag();resolve(t,2,false,0);v=new GiftSession(3);
        check(v.press(t,116,pay,116,0,UNUSED)==Result.COOL,"热态优先救助");
        resolve(t,3,false,116);
        check(v.press(t,128,pay,128,116,UNUSED)==Result.STEAM&&!knows(t,3,"gift"),"转冷未满16刻");
        check(v.press(t,140,pay,140,116,x->true)==Result.FIRST_GIFT&&knows(t,3,"peace"),"先降温后送礼");
    }
    static void invalidSnow(){
        var t=oldGifts();
        // 既可能在点击时发现换格，也可能在两次点击间已由轮询撤销报价。
        for(boolean tick:new boolean[]{false,true})for(var hand:List.of(
                new Hand("snowball",2,2,false),new Hand("snowball",1,1,false))){
            var v=new GiftSession(3);
            check(v.press(t,44,payment(3),44,0,UNUSED)==Result.QUOTE,"失效前须有报价");
            if(tick)v.check(48,hand,true);
            check(v.press(t,56,hand,56,0,UNUSED)==Result.CANCELLED&&!v.pending(),"失效确认不能降温 "+tick+hand);
            check(v.press(t,60,hand,60,0,UNUSED)==Result.SILENT,"失效后按住也不能扣料");
            check(v.press(t,72,hand,72,0,UNUSED)==Result.COOL,"另一次主动操作仍可降温");
        }
        var v=new GiftSession(3);
        check(v.press(t,44,payment(3),44,0,UNUSED)==Result.QUOTE,"过期前报价");
        v.check(164,payment(3),true);
        check(v.press(t,176,payment(3),176,0,UNUSED)==Result.CANCELLED,"超时后发红也不扣雪球");
        check(t.equals(oldGifts()),"失效报价不更改记录");
    }
    static void tradeClock(){
        var t=oldGifts();
        t.m_128356_(LAST_TRADE,50000);
        check(remaining(t,20000)==54000&&waitSeconds(t,20000)==2700,"回退后的实际剩余时间");
        check(remaining(t,73999)==1&&waitSeconds(t,73999)==1&&waitSeconds(t,74000)==0,"秒数向上取整");
        check(new GiftSession(0).press(t,73999,payment(0),4,0,UNUSED)==Result.REST,"回拨不能提早换");
        check(new GiftSession(1).press(t,74000,payment(1),4,0,UNUSED)==Result.QUOTE,"回拨后按原期限到期");
        t.m_128356_(LAST_TRADE,Long.MAX_VALUE);
        check(remaining(t,0)==Long.MAX_VALUE&&remaining(t,Long.MIN_VALUE)==Long.MAX_VALUE,"回拨不得溢出");
        check(waitSeconds(t,0)==Long.MAX_VALUE/20+1&&remaining(t,Long.MAX_VALUE)==24000,"上限附近仍有倒计时");
    }
    static void departure(){
        var t=oldGifts();
        var v=new GiftSession(0);
        check(v.press(t,2360,payment(0),2360,0,UNUSED)==Result.QUOTE&&v.quoteSeconds()==2,"离场前只剩两秒");
        check(v.press(t,2372,payment(0),2372,0,x->true)==Result.TRADE,"期限内仍能确认");
        t=oldGifts();v=new GiftSession(0);
        check(v.press(t,2364,payment(0),2364,0,UNUSED)==Result.LEAVING&&!v.pending(),"临近离场拒绝新报价");
        v=new GiftSession(2);
        check(v.press(t,200,payment(2),200,100,UNUSED)==Result.QUOTE&&v.quoteSeconds()==4,"救助后剩四秒");
        check(v.press(t,280,payment(2),280,100,UNUSED)==Result.LEAVING&&!v.pending(),"缩短的报价到期，不能续留");
        v=new GiftSession(3);
        check(v.press(t,120,payment(3),120,48,UNUSED)==Result.QUOTE&&v.quoteSeconds()==5,"退热后仍可询价");
        check(v.press(t,132,payment(3),132,48,x->true)==Result.TRADE,"降温与补给独立");
        t=oldGifts();v=new GiftSession(3);
        check(v.press(t,2280,payment(3),2280,0,UNUSED)==Result.QUOTE&&v.quoteSeconds()==2,"最后冷态只报安全时间");
        check(v.press(t,2292,payment(3),2292,0,x->true)==Result.TRADE,"最后冷态仍能成交");
        t=oldGifts();v=new GiftSession(3);
        check(v.press(t,2324,payment(3),2324,0,UNUSED)==Result.LEAVING,"最后四刻冷态不够确认");
        check(v.press(t,2336,payment(3),2336,0,UNUSED)==Result.COOL,"最后一轮高温仍能降温");
        var first=new CompoundTag();
        mark(first,4,"bond");
        check(new GiftSession(0).press(first,2396,payment(0),2396,0,x->true)==Result.FIRST_GIFT,"首礼无须等待确认");
    }
    static void tide(){
        var dock=VaultPlans.draw(0);
        // run1305 出生在 (255,65,154)，初始三格为空，向东游会碰到 (257,65,155) 的柱。
        java.util.function.BiPredicate<Integer,Integer> open=(x,z)->
            dock.containsKey(new VaultPlans.Cell(x,0,z))&&!dock.containsKey(new VaultPlans.Cell(x,1,z))&&
            !dock.containsKey(new VaultPlans.Cell(x,2,z));
        assert open.test(7,-14)&&!open.test(9,-13);
        assert !clearsWalk(0,(x,z)->open.test(x+7,z-14));
        assert nearVault(0,-24)&&!nearVault(0,-64);
        assert bearing(-20,29).equals("西南")&&bearing(20,29).equals("东南");
        assert LOCATE<LEAVE;
        for(var pad:VaultPlans.NESTS){
            assert clearsWalk(0,(x,z)->open.test(x+pad.x(),z+pad.z()));
            assert Math.hypot(pad.x()-VaultPlans.LAND.x(),pad.z()-VaultPlans.LAND.z())<LOCATE;
        }
        var home=new Vec3(255.5,65.75,154.5);
        double half=KINDS[0].width()/2;
        for(int side:new int[]{1,-1}){
            var start=home;
            for(int stage=1;stage<=3;stage++){
                var target=tidePoint(home,stage,side);
                for(int i=0;i<12;i++){
                    var q=warningPoint(start,target,i);
                    assert Math.abs(q.f_82479_-home.f_82479_)+half+.38<2.5;
                    assert Math.abs(q.f_82481_-home.f_82481_)+half+.38<2.5;
                }
                var visitor=target.m_82520_(.96,-.90,0);
                var away=target.m_82520_(-1.35,0,0);
                assert crossed(target,away,visitor,true,true);
                assert !crossed(target,away,visitor,false,true);
                assert !crossed(target,away,visitor,true,false);
                assert !crossed(target,away,home,true,true);
                assert !crossed(target,target.m_82520_(3,0,0),visitor,true,true);
                start=target;
            }
        }
    }
    public static void main(String[] args){
        tide();
        gifts();heldReturns();confirmation();kiln();invalidSnow();tradeClock();departure();
        assert net.minecraft.world.entity.NeutralMob.class.isAssignableFrom(RealmFauna.class);
        assert net.minecraft.world.entity.monster.Enemy.class.isAssignableFrom(RealmFauna.class);
        // 初次链电、范围借技不触发敌对。主动近战、箭矢和三叉戟开战后允许战技连携。
        assert !acceptsHit(false,false,false,false,false);
        assert acceptsHit(false,false,false,true,false)&&acceptsHit(false,false,false,false,true);
        assert acceptsHit(false,false,true,false,false);
        for(int flags=0;flags<8;flags++){
            boolean aggro=(flags&1)!=0,melee=(flags&2)!=0,shot=(flags&4)!=0;
            assert !acceptsHit(true,false,aggro,melee,shot);
            assert !acceptsHit(false,true,aggro,melee,shot);
        }
        Set<String> ids=new HashSet<>(),gifts=new HashSet<>();
        var t=new CompoundTag();
        t.m_128405_("fanshen.trails.d1loot",1);
        for(int d=0;d<KINDS.length;d++){
            Kind k=KINDS[d];
            assert ids.add(k.id())&&gifts.add(k.yieldId());
            assert !accepts(new CompoundTag(),d,KINDS[previous(d)].yieldId());
            int beats=0;
            for(int time=0;time<k.period();time+=4)if(time>=k.period()-20)beats++;
            assert beats==5&&k.strength()<=7&&k.period()>=48;
            int baseline=(int)Math.ceil(k.hp()/(8*multiplier(d,false,false)));
            int opening=(int)Math.ceil(k.hp()/(8*multiplier(d,false,true)));
            assert opening>=3&&opening<=5&&baseline>=opening&&baseline<=10;
            for(boolean hunt:new boolean[]{true,false}){
                var old=t.m_6426_();
                assert resolve(old,d,hunt,80);
                assert knows(old,d,"bond")&&knows(old,d,"meet")&&knows(old,d,hunt?"hunt":"peace");
                assert !knows(old,d,hunt?"peace":"hunt")&&!resolve(old,d,hunt,80);
                assert rests(old,d,81)&&rests(old,d,1279)&&!rests(old,d,1280)&&!rests(old,d,60);
                assert resolve(old,d,!hunt,1281);
                assert old.m_128451_(key(d,"bond"))==1;
                assert old.m_128451_("fanshen.trails.d1loot")==1;
            }
            resolve(t,d,false,0);
            int next=(d+1)%5;
            assert accepts(t,next,k.yieldId())&&!accepts(t,next,"dirt");
            assert mark(t,next,"gift")&&!accepts(t,next,k.yieldId())&&!mark(t,next,"gift");
            int stress=0;
            for(int i=0;i<30;i++){
                faces=0;span=0;
                new FaunaShape((a,b,c,r,color,glow)->{
                    for(var p:List.of(a,b,c,r)){
                        assert Double.isFinite(p.dot(p))&&p.dot(p)<9;
                        span=Math.max(span,Math.abs(p.x()));
                    }
                    var normal=c.sub(a).cross(r.sub(b));
                    assert normal.dot(normal)>1e-16;
                    faces++;
                },d,i*3.3,i%2,i%3==0,i%5==0,d==2&&i%4==0);
                assert faces>50&&faces<450&&span>.25;
                stress=Math.max(stress,faces);
            }
            System.out.printf("%s HP=%d 8点原始伤害常态/开口=%d/%d次 反击=%d/%d刻 峰值面数=%d%n",
                k.id(),k.hp(),baseline,opening,k.strength(),k.period(),stress);
        }
        for(int d=0;d<5;d++)assert knows(t,d,"gift");
        assert !hot(47)&&hot(48)&&hot(119)&&!hot(120);
        var winter=new CompoundTag();
        assert snow(47,0,false,false)==Snow.KEEP;
        assert snow(48,0,false,false)==Snow.COOL;
        resolve(winter,2,false,50);
        assert accepts(winter,3,"snowball");
        assert snow(48,0,false,true)==Snow.COOL;
        assert snow(48,0,true,true)==Snow.KEEP;
        resolve(winter,3,false,119);
        assert knows(winter,3,"peace")&&!knows(winter,3,"gift");
        assert snow(119,119,false,true)==Snow.WAIT&&snow(120,119,false,true)==Snow.WAIT;
        assert snow(104,48,false,true)==Snow.WAIT;
        assert snow(120,48,false,true)==Snow.GIFT&&snow(135,119,false,true)==Snow.GIFT;
        assert mark(winter,3,"gift")&&!accepts(winter,3,"snowball");
        assert snow(136,119,false,false)==Snow.KEEP;
        for(int sign:new int[]{1,-1}){
            var from=new Vec3(1,64,-2);var locked=new Vec3(1+11*sign,64,-2-22*sign);
            for(int i=0;i<12;i++)
                assert warningPoint(from,locked,i).m_82554_(new Vec3(1+sign*i,64,-2-2*sign*i))<1e-6;
        }
        assert behind(0,-1,0)&&!behind(0,1,0)&&behind(1,0,90)&&!behind(-1,0,90);
        assert still(36,0,0,true)==40&&still(36,.2,0,true)==0&&still(36,0,0,false)==0;
        assert light(47)&&!light(48)&&light(96);
        assert answer(0,true,false,true)==0&&answer(0,true,true,false)==1;
        assert answer(1,true,true,false)==1&&answer(1,false,false,true)==2&&answer(2,true,true,false)==3;
        System.out.println("FaunaCheck OK 五种生物、双解、跨界回礼、数值与动态模型");
    }
    private FaunaCheck(){}
}
