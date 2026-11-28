package thaumcraft.port.content;

import java.util.ArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.port.network.JournalPayload;
import thaumcraft.port.research.ResearchStorage;

public final class ThaumonomiconItem extends Item {
    public ThaumonomiconItem(Properties properties) { super(properties); }

    public static boolean isCheatSheet(ItemStack stack){return stack.getOrDefault(thaumcraft.port.service.ServiceContent.CHEAT_SHEET.get(),false);}
    public static ItemStack cheatStack(){
        var stack=new ItemStack(PortContent.THAUMONOMICON.get());stack.set(thaumcraft.port.service.ServiceContent.CHEAT_SHEET.get(),true);
        stack.set(net.minecraft.core.component.DataComponents.RARITY,net.minecraft.world.item.Rarity.EPIC);return stack;
    }
    @Override public net.minecraft.network.chat.Component getName(ItemStack stack){return isCheatSheet(stack)?net.minecraft.network.chat.Component.translatable("item.thaumonomicon.cheat.name"):super.getName(stack);}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,java.util.List<net.minecraft.network.chat.Component> tooltip,net.minecraft.world.item.TooltipFlag flag){
        super.appendHoverText(stack,context,tooltip,flag);
        if(isCheatSheet(stack))tooltip.add(net.minecraft.network.chat.Component.translatable("item.thaumcraft.creative_only").withStyle(net.minecraft.ChatFormatting.DARK_PURPLE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if(isCheatSheet(player.getItemInHand(hand))&&thaumcraft.port.world.WorldConfig.ALLOW_CHEAT_SHEET.get())
                thaumcraft.port.service.CheatSheetResearch.grantAll(serverPlayer);
            else thaumcraft.port.service.CheatSheetResearch.synchronizeSiblings(serverPlayer);
            thaumcraft.port.research.ResearchProgress.show(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
