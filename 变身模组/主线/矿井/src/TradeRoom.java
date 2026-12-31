package fanshen.mine;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** 服务端同步交付一份礼物。调用方只在成功后登记资格、冷却和经验。 */
public final class TradeRoom {
    private static final int MAIN=36;

    private static boolean valid(ItemStack stack,int limit){
        int count=stack.m_41613_();
        return !stack.m_41619_()&&count>0&&count<=limit&&count<=stack.m_41741_()
            &&(count==1||stack.m_41753_());
    }

    public static boolean exchange(ServerPlayer p,ItemStack payment,int cost,ItemStack gift){
        if(p==null||!p.m_6084_()||p.m_5833_()||payment==null||gift==null||cost<0)return false;
        Inventory bag=p.m_150109_();
        int size=bag.m_6643_(),limit=bag.m_6893_(),hand=bag.f_35977_;
        if(size<MAIN||!valid(gift,limit)||gift==payment)return false;
        if(cost==0){
            if(payment!=ItemStack.f_41583_)return false;
        }else if(!Inventory.m_36045_(hand)||p.m_21205_()!=payment||bag.m_8020_(hand)!=payment
            ||!valid(payment,limit)||payment.m_41782_()||payment.m_41613_()<cost)return false;

        // 装备、副手只排查误传的原件，不借用它们的空间。已扣过的旧手持引用也不能再次付款。
        for(int i=0;i<size;i++){
            var held=bag.m_8020_(i);
            if(held==gift||cost>0&&i!=hand&&held==payment)return false;
        }
        // 没有安排写入的格子为 null。先计算扣料后的手位，再把回礼分到兼容的已有堆。
        var changes=new ItemStack[MAIN];
        if(cost>0){
            int rest=payment.m_41613_()-cost;
            changes[hand]=rest==0?ItemStack.f_41583_:payment.m_255036_(rest);
        }
        int left=gift.m_41613_(),empty=-1;
        for(int i=0;i<MAIN&&left>0;i++){
            if(!bag.m_7013_(i,gift))continue;
            var have=changes[i]!=null?changes[i]:bag.m_8020_(i);
            if(have.m_41619_()){
                if(empty<0)empty=i;
                continue;
            }
            if(!have.m_41753_()||!ItemStack.m_150942_(have,gift))continue;
            int cap=Math.min(limit,Math.min(have.m_41741_(),gift.m_41741_()));
            int count=have.m_41613_();
            if(count>=cap)continue;
            int add=Math.min(left,cap-count);
            changes[i]=have.m_255036_(count+add);
            left-=add;
        }
        // 入参已限定为一叠，合并后的余量至多需要一个空格。
        if(left>0){
            if(empty<0)return false;
            changes[empty]=gift.m_255036_(left);
        }
        for(int i=0;i<MAIN;i++)if(changes[i]!=null)bag.m_6836_(i,changes[i]);
        bag.m_6596_();
        return true;
    }

    private TradeRoom(){}
}
