package thaumcraft.port.world.ancient;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import thaumcraft.port.content.PortContent;

/** BETA26's ordinary ancient cubes; the doorway is a barrier, not a working door or portal. */
public final class AncientBlocks {
    public static final DeferredBlock<AncientStoneBlock> TILE=stone("stone_ancient_tile",2);
    public static final DeferredBlock<AncientStoneBlock> ROCK=stone("stone_ancient_rock",-1);
    public static final DeferredBlock<AncientStoneBlock> DOORWAY=stone("stone_ancient_doorway",-1);
    public static final DeferredBlock<AncientStoneBlock> GLYPHED=stone("stone_ancient_glyphed",2);

    private static DeferredBlock<AncientStoneBlock> stone(String id,float hardness){
        // Old Block.setResistance(10) stores 30 and exposes 30/5 to explosions.
        var block=PortContent.BLOCKS.register(id,()->new AncientStoneBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE).sound(SoundType.STONE).requiresCorrectToolForDrops().strength(hardness,6)));
        PortContent.ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    public static final class AncientStoneBlock extends Block {
        public static final MapCodec<AncientStoneBlock> CODEC=simpleCodec(AncientStoneBlock::new);
        public AncientStoneBlock(Properties properties){super(properties);}
        @Override public MapCodec<AncientStoneBlock> codec(){return CODEC;}
        @Override public boolean canEntityDestroy(BlockState state,BlockGetter level,BlockPos pos,Entity entity){
            return state.getDestroySpeed(level,pos)>=0;
        }
    }

    public static void register(){}
    private AncientBlocks(){}
}
