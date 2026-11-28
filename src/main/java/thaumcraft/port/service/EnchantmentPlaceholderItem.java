package thaumcraft.port.service;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;

public final class EnchantmentPlaceholderItem extends Item {
    public EnchantmentPlaceholderItem(Properties properties){super(properties);}
    @Override public boolean isFoil(ItemStack stack){return true;}
    @Override public boolean isEnchantable(ItemStack stack){return false;}
    @Override public boolean isCorrectToolForDrops(ItemStack stack,BlockState state){return true;}
    @Override public boolean isValidRepairItem(ItemStack stack,ItemStack repair){return false;}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> tooltip,TooltipFlag flag){
        super.appendHoverText(stack,context,tooltip,flag);
        tooltip.add(Component.translatable("item.enchanted_placeholder.text").withStyle(ChatFormatting.ITALIC,ChatFormatting.DARK_AQUA));
    }
}
