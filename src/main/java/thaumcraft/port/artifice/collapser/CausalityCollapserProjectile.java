package thaumcraft.port.artifice.collapser;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import thaumcraft.port.world.FluxRift;

/** BETA26's impact-triggered explosive; it has no fuse and no rendered item model. */
public final class CausalityCollapserProjectile extends ThrowableProjectile {
    public CausalityCollapserProjectile(EntityType<? extends CausalityCollapserProjectile> type,Level level){super(type,level);}
    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder){}
    @Override public void shoot(double x,double y,double z,float velocity,float inaccuracy){super.shoot(x,y,z,.8f,inaccuracy);}
    @Override public void tick(){super.tick();if(level().isClientSide&&!isRemoved())CollapserContent.clientTick.accept(this);}
    @Override protected void onHit(HitResult result){super.onHit(result);detonate();}
    public void detonate(){
        if(level().isClientSide||isRemoved())return;
        // Old World.createExplosion(..., true) damages terrain; its boolean does not ignite fire.
        level().explode(this,getX(),getY(),getZ(),2,Level.ExplosionInteraction.TNT);
        var area=new AABB(position(),position()).inflate(3);
        for(var rift:level().getEntitiesOfClass(FluxRift.class,area))rift.collapse();
        discard();
    }
}
