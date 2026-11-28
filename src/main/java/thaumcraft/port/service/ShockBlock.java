package thaumcraft.port.service;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

public final class ShockBlock extends Block {
    public static BiConsumer<Level,BlockPos> ambient=(level,pos)->{};
    public ShockBlock(Properties properties){super(properties);}
    @Override public net.minecraft.world.item.ItemStack getCloneItemStack(LevelReader level,BlockPos pos,BlockState state){return net.minecraft.world.item.ItemStack.EMPTY;}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.INVISIBLE;}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return Shapes.empty();}
    @Override protected void entityInside(BlockState state,Level level,BlockPos pos,Entity entity){
        if(!level.isClientSide){
            if(entity instanceof LivingEntity living){living.hurt(level.damageSources().magic(),1);living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,20,0,true,true));}
            if(level.random.nextInt(100)==0)level.removeBlock(pos,false);
        }
    }
    @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){level.removeBlock(pos,false);}
    @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){level.removeBlock(pos,false);}
    @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random){ambient.accept(level,pos);}

}
