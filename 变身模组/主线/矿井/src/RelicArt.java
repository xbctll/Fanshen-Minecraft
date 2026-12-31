package fanshen.mine;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 只替换本包四枚护符。原模型仍可在资源缺失时兜底。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class RelicArt {
    private static ResourceLocation model(String id){return new ResourceLocation("fanshen_mine","item/road_"+id);}
    @SubscribeEvent public static void load(ModelEvent.RegisterAdditional event){
        for(String id:Trophies.IDS)event.register(model(id));
    }
    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event){
        var models=event.getModels();
        for(String id:Trophies.IDS){
            var next=models.get(model(id));
            if(next!=null)models.replace(new ModelResourceLocation("fanshen_mine",id,"inventory"),next);
        }
    }
}
