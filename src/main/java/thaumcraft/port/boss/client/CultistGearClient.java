package thaumcraft.port.boss.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import thaumcraft.port.boss.BossGear;
import thaumcraft.port.infusion.armor.client.RobeArmorModel;

/** The original crimson and void robes share ModelRobe geometry, but not their texture or dye. */
@EventBusSubscriber(modid="thaumcraft",bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class CultistGearClient {
    @SubscribeEvent public static void extensions(RegisterClientExtensionsEvent event){
        event.registerItem(new IClientItemExtensions(){
            private RobeArmorModel outer,inner;
            @Override public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity,ItemStack stack,EquipmentSlot slot,HumanoidModel<?> original){
                if(outer==null){outer=new RobeArmorModel(false);inner=new RobeArmorModel(true);}
                return slot==EquipmentSlot.CHEST||slot==EquipmentSlot.FEET?outer:inner;
            }
            @Override public void setupModelAnimations(LivingEntity entity,ItemStack stack,EquipmentSlot slot,Model model,float swing,float amount,float partial,float age,float yaw,float pitch){
                if(model instanceof RobeArmorModel robe)robe.animateCloth(swing,amount);
            }
        },BossGear.ROBE_HELM,BossGear.ROBE_CHEST,BossGear.ROBE_LEGS);
    }
    private CultistGearClient(){}
}
