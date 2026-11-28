package thaumcraft.port.building;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The five ordinary TC6 stair blocks, including the original wooden fire behavior. */
public final class ThaumcraftStairBlock extends StairBlock {
    private final boolean wooden;
    public ThaumcraftStairBlock(BlockState base,Properties properties,boolean wooden){super(base,properties);this.wooden=wooden;}
    // Modern StairBlock delegates resistance to its base block. Keep the original
    // effective values even when another mod changes the base block's properties.
    @Override public float getExplosionResistance(){return wooden?2:6;}
    @Override public int getFlammability(BlockState state,BlockGetter level,BlockPos pos,Direction face){return wooden?20:0;}
    @Override public int getFireSpreadSpeed(BlockState state,BlockGetter level,BlockPos pos,Direction face){return wooden?5:0;}
}
