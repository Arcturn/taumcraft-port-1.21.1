package thaumcraft.port.service;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import thaumcraft.port.content.PortSounds;
import thaumcraft.port.world.AuraSystem;
import thaumcraft.port.world.FluxRift;

public final class CreativeFluxSpongeItem extends Item {
    public CreativeFluxSpongeItem(Properties properties){super(properties);}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        if(level.isClientSide){
            player.swing(hand);level.playLocalSound(player.getX(),player.getY(),player.getZ(),PortSounds.get("craftstart"),SoundSource.PLAYERS,.15f,1,false);
        }else if(level instanceof ServerLevel server){
            int drained=0;var center=player.blockPosition();
            // The original drains at most 500 per chunk and truncates each accumulated subtotal.
            for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)drained=(int)(drained+AuraSystem.drain(server,center.offset(16*x,0,16*z),500,true,false));
            player.sendSystemMessage(Component.translatable("item.thaumcraft.creative_flux_sponge.drained",drained).withStyle(ChatFormatting.GREEN));
            if(player.isShiftKeyDown()){
                var rifts=server.getEntitiesOfClass(FluxRift.class,new AABB(player.position(),player.position()).inflate(32));
                rifts.forEach(FluxRift::discard);
                player.sendSystemMessage(Component.translatable("item.thaumcraft.creative_flux_sponge.removed",rifts.size()).withStyle(ChatFormatting.DARK_AQUA));
            }
        }
        // BETA26 labels this creative-only, but imposes no game-mode gate or consumption.
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> tooltip,TooltipFlag flag){
        super.appendHoverText(stack,context,tooltip,flag);
        tooltip.add(Component.translatable("item.thaumcraft.creative_flux_sponge.drain_hint").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("item.thaumcraft.creative_flux_sponge.rift_hint").withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("item.thaumcraft.creative_only").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
