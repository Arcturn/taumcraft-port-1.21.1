package thaumcraft.port.service;

import com.mojang.serialization.Codec;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import thaumcraft.port.content.PortContent;
import thaumcraft.port.auromancy.effect.FocusEffectContent;
import thaumcraft.port.infusion.armor.InfusionEnchantments;
import thaumcraft.port.infusion.bauble.InfusionBaubles;
import thaumcraft.port.artifice.furnace.InfernalFurnaceContent;
import thaumcraft.port.golem.GolemContent;

/** BETA26's registered creative and internal identities, without adding survival recipes. */
public final class ServiceContent {
    public static final Supplier<DataComponentType<Boolean>> CHEAT_SHEET=PortContent.COMPONENTS.register("cheat_sheet",()->
            DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final DeferredItem<CreativeFluxSpongeItem> CREATIVE_FLUX_SPONGE=PortContent.ITEMS.registerItem("creative_flux_sponge",p->new CreativeFluxSpongeItem(p.stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<EnchantmentPlaceholderItem> ENCHANTED_PLACEHOLDER=PortContent.ITEMS.registerItem("enchanted_placeholder",p->new EnchantmentPlaceholderItem(p.stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredBlock<TransparentBlock> EMPTY=PortContent.BLOCKS.register("empty",()->new TransparentBlock(BlockBehaviour.Properties.of().strength(.5f,1.5f).sound(SoundType.STONE).noOcclusion()));
    public static final DeferredBlock<ShockBlock> SHOCK=PortContent.BLOCKS.register("effect_shock",()->new ShockBlock(BlockBehaviour.Properties.of().noCollission().replaceable().air().noLootTable().strength(1.5f,199.8f).lightLevel(s->7).randomTicks()));
    public static final Set<String> HIDDEN_ITEMS=Set.of("hole","barrier","thaumatorium","thaumatorium_top","placeholder_brick","placeholder_obsidian","placeholder_bars","placeholder_anvil","placeholder_cauldron","placeholder_table");
    static {
        PortContent.ITEMS.registerSimpleBlockItem("empty",EMPTY);
        PortContent.ITEMS.registerSimpleBlockItem("effect_shock",SHOCK);
        PortContent.ITEMS.registerSimpleBlockItem("effect_sap",FocusEffectContent.SAP);
        PortContent.ITEMS.registerSimpleBlockItem("effect_glimmer",InfusionEnchantments.GLIMMER);
        PortContent.ITEMS.registerSimpleBlockItem("hole",FocusEffectContent.HOLE);
        PortContent.ITEMS.registerSimpleBlockItem("barrier",InfusionBaubles.BARRIER);
        PortContent.ITEMS.registerSimpleBlockItem("placeholder_brick",InfernalFurnaceContent.BRICK);
        PortContent.ITEMS.registerSimpleBlockItem("placeholder_obsidian",InfernalFurnaceContent.OBSIDIAN);
        PortContent.ITEMS.registerSimpleBlockItem("placeholder_bars",GolemContent.BUILDER_BARS);
        PortContent.ITEMS.registerSimpleBlockItem("placeholder_anvil",GolemContent.BUILDER_ANVIL);
        PortContent.ITEMS.registerSimpleBlockItem("placeholder_cauldron",GolemContent.BUILDER_CAULDRON);
        PortContent.ITEMS.registerSimpleBlockItem("placeholder_table",GolemContent.BUILDER_TABLE);
    }
    public static void register(){}
    private ServiceContent(){}
}
