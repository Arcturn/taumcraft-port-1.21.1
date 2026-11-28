package thaumcraft.port.service;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import thaumcraft.port.auromancy.entity.AuromancyEntities;
import thaumcraft.port.auromancy.firebat.FireBatContent;
import thaumcraft.port.content.PortContent;
import thaumcraft.port.warp.entity.WarpEntities;
import thaumcraft.port.world.WorldEntities;

/** Remaining BETA26 eggs, using the original ConfigEntities colors and existing mob types. */
public final class ServiceSpawnEggs {
    public static final DeferredItem<SpawnEggItem> PORTAL=egg("cultist_portal_lesser",WorldEntities.PORTAL,9438728,6316242);
    public static final DeferredItem<SpawnEggItem> WISP=egg("wisp",WorldEntities.WISP,-16129,-1);
    public static final DeferredItem<SpawnEggItem> FIREBAT=egg("firebat",FireBatContent.FIREBAT,-16129,-806354944);
    public static final DeferredItem<SpawnEggItem> SPELLBAT=egg("spellbat",AuromancyEntities.BAT,-16129,-806354944);
    public static final DeferredItem<SpawnEggItem> MIND_SPIDER=egg("mind_spider",WarpEntities.MIND_SPIDER,4996656,0x444444);
    public static final DeferredItem<SpawnEggItem> GUARDIAN=egg("eldritch_guardian",WarpEntities.ELDRITCH_GUARDIAN,0x808080,0);
    public static final DeferredItem<SpawnEggItem> KNIGHT=egg("cultist_knight",WorldEntities.KNIGHT,9438728,128);
    public static final DeferredItem<SpawnEggItem> CLERIC=egg("cultist_cleric",WorldEntities.CLERIC,9438728,0x800000);
    public static final DeferredItem<SpawnEggItem> SLIME=egg("thaumic_slime",WorldEntities.SLIME,10618530,-32513);
    public static final DeferredItem<SpawnEggItem> SEED=egg("taint_seed",WorldEntities.SEED,10618530,0x442255);
    public static final DeferredItem<SpawnEggItem> PRIME=egg("taint_seed_prime",WorldEntities.PRIME,10618530,0x553366);
    public static final List<DeferredItem<SpawnEggItem>> ALL=List.of(PORTAL,WISP,FIREBAT,SPELLBAT,MIND_SPIDER,GUARDIAN,KNIGHT,CLERIC,SLIME,SEED,PRIME);

    private static DeferredItem<SpawnEggItem> egg(String id,Supplier<? extends EntityType<? extends Mob>> type,int primary,int secondary){
        return PortContent.ITEMS.registerItem(id+"_spawn_egg",properties->new DeferredSpawnEggItem(type,primary,secondary,properties));
    }
    public static void register(){}
    private ServiceSpawnEggs(){}
}
