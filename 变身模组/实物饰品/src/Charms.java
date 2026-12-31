package fanshen.worn;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.*;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

final class Charms extends Item implements ICurioItem {
    Charms(){super(new Item.Properties().m_41487_(1));}
    static void register(FMLJavaModLoadingContext context){
        DeferredRegister<Item> items=DeferredRegister.create(ForgeRegistries.ITEMS,"fanshen_worn");
        for(String key:new String[]{"reed","bell","salt","wick"})items.register(key,Charms::new);
        items.register(context.getModEventBus());
    }
}
