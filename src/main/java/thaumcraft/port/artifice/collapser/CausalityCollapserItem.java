package thaumcraft.port.artifice.collapser;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class CausalityCollapserItem extends Item {
    public CausalityCollapserItem(Properties properties){super(properties.stacksTo(16));}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(!level.isClientSide){
            var projectile=CollapserContent.PROJECTILE.get().create(level);
            if(projectile==null)return InteractionResultHolder.fail(stack);
            projectile.setOwner(player);projectile.setPos(player.getX(),player.getEyeY()-.1,player.getZ());
            projectile.shootFromRotation(player,player.getXRot(),player.getYRot(),-5,.8f,2);
            if(!level.addFreshEntity(projectile))return InteractionResultHolder.fail(stack);
            if(!player.isCreative())stack.shrink(1);
            level.playSound(null,player.blockPosition(),SoundEvents.EGG_THROW,SoundSource.PLAYERS,.3f,.4f/(level.random.nextFloat()*.4f+.8f));
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
