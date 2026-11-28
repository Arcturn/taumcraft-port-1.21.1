package thaumcraft.port.artifice.collapser.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import thaumcraft.port.artifice.collapser.*;
import thaumcraft.port.client.AlumentumFireParticle;
import thaumcraft.port.client.SalisMundusParticle;

/** Original orange fire motes and white eight-frame flashes, three of each per tick. */
@EventBusSubscriber(modid="thaumcraft",bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class CollapserClient {
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(CollapserContent.PROJECTILE.get(),NoopRenderer::new);}
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){event.enqueueWork(()->CollapserContent.clientTick=CollapserClient::tick);}
    private static void tick(CausalityCollapserProjectile projectile){
        if(!(projectile.level() instanceof ClientLevel level))return;
        var random=level.random;var engine=Minecraft.getInstance().particleEngine;
        for(int i=0;i<3;i++){
            double fraction=i/3d;
            engine.add(new AlumentumFireParticle(level,
                    projectile.xo+(projectile.getX()-projectile.xo)*fraction,
                    projectile.yo+(projectile.getY()-projectile.yo)*fraction+projectile.getBbHeight()/2,
                    projectile.zo+(projectile.getZ()-projectile.zo)*fraction,
                    .0125*(random.nextFloat()-.5),.0125*(random.nextFloat()-.5),.0125*(random.nextFloat()-.5),
                    .8f+random.nextFloat()*.2f,.3f+random.nextFloat()*.1f,random.nextFloat()*.1f));
            engine.add(new FlashParticle(level,projectile.getX()+random.nextGaussian()*.2,
                    projectile.getY()+random.nextGaussian()*.2,projectile.getZ()+random.nextGaussian()*.2));
        }
    }
    private static final class FlashParticle extends TextureSheetParticle {
        FlashParticle(ClientLevel level,double x,double y,double z){
            super(level,x,y,z,0,0,0);xd=yd=zd=0;hasPhysics=false;friction=.98f;
            lifetime=8;quadSize=.03f;alpha=.7f;setColor(1,1,1);
        }
        private int frame(){return 448+Math.min(7,age);}
        @Override protected float getU0(){return (frame()%64+.01f)/64f;}
        @Override protected float getU1(){return (frame()%64+.99f)/64f;}
        @Override protected float getV0(){return (frame()/64+.01f)/64f;}
        @Override protected float getV1(){return (frame()/64+.99f)/64f;}
        @Override public ParticleRenderType getRenderType(){return SalisMundusParticle.legacyLayer(false);}
    }
    private CollapserClient(){}
}
