package thaumcraft.port.artifice.collapser;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CollapserContent {
    private static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,"thaumcraft");
    public static final Supplier<EntityType<CausalityCollapserProjectile>> PROJECTILE=ENTITIES.register("causality_collapser",()->
            EntityType.Builder.<CausalityCollapserProjectile>of(CausalityCollapserProjectile::new,MobCategory.MISC)
                    .sized(.25f,.25f).clientTrackingRange(4).updateInterval(20).build("thaumcraft:causality_collapser"));
    public static Consumer<CausalityCollapserProjectile> clientTick=projectile->{};
    public static void register(IEventBus bus){ENTITIES.register(bus);}
    private CollapserContent(){}
}
