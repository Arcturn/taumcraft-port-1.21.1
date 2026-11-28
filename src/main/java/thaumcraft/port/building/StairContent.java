package thaumcraft.port.building;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import thaumcraft.port.content.PortContent;

public final class StairContent {
    public static final DeferredBlock<ThaumcraftStairBlock> STAIR_GREATWOOD=stairs("stairs_greatwood","plank_greatwood",true);
    public static final DeferredBlock<ThaumcraftStairBlock> STAIR_SILVERWOOD=stairs("stairs_silverwood","plank_silverwood",true);
    public static final DeferredBlock<ThaumcraftStairBlock> STAIR_ARCANE=stairs("stairs_arcane","arcane_stone",false);
    public static final DeferredBlock<ThaumcraftStairBlock> STAIR_ARCANE_BRICK=stairs("stairs_arcane_brick","arcane_brick",false);
    public static final DeferredBlock<ThaumcraftStairBlock> STAIR_ANCIENT=stairs("stairs_ancient","stone_ancient",false);
    public static final List<DeferredBlock<ThaumcraftStairBlock>> ALL=List.of(STAIR_GREATWOOD,STAIR_SILVERWOOD,STAIR_ARCANE,STAIR_ARCANE_BRICK,STAIR_ANCIENT);
    private static DeferredBlock<ThaumcraftStairBlock> stairs(String name,String baseName,boolean wooden){
        var block=PortContent.BLOCKS.register(name,()->{
            var base=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("thaumcraft",baseName));
            return new ThaumcraftStairBlock(base.defaultBlockState(),BlockBehaviour.Properties.ofFullCopy(base).strength(2,wooden?2:6).lightLevel(state->0),wooden);
        });
        PortContent.ITEMS.registerSimpleBlockItem(name,block);return block;
    }
    public static void register(){}
    private StairContent(){}
}
