package thaumcraft.port.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import thaumcraft.port.content.*;
import thaumcraft.port.service.ShockBlock;

@EventBusSubscriber(modid="thaumcraft",bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ServiceClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){event.enqueueWork(()->{
        ItemProperties.register(PortContent.THAUMONOMICON.get(),ResourceLocation.parse("thaumcraft:cheat_sheet"),(stack,level,entity,seed)->ThaumonomiconItem.isCheatSheet(stack)?1:0);
        ShockBlock.ambient=ServiceClient::shock;
    });}
    private static void shock(Level world,BlockPos pos){
        if(!(world instanceof ClientLevel level))return;var random=level.random;float h=random.nextFloat()*.33f;
        var point=new Vec3(pos.getX()+random.nextFloat(),pos.getY()+.1515+h/2,pos.getZ()+random.nextFloat());
        var particle=FocusEffectParticle.shockSpark(level,point,3+h*6,.65f+random.nextFloat()*.1f);
        var client=Minecraft.getInstance();if(FocusParticleAdmission.allows(client.options.particles().get(),client.getFps(),random.nextInt(3)))client.particleEngine.add(particle);
        if(random.nextInt(50)==0)level.playLocalSound(pos.getX(),pos.getY(),pos.getZ(),PortSounds.get("jacobs"),SoundSource.AMBIENT,.25f,1+(random.nextFloat()-random.nextFloat())*.2f,false);
    }
    private ServiceClient(){}
}
