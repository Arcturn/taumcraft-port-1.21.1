package thaumcraft.port.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;
import thaumcraft.port.artifice.collapser.*;
import thaumcraft.port.world.*;

/** Real item use, inherited throwable flight, impact and rift-collapse reward paths. */
@GameTestHolder("thaumcraft")
@PrefixGameTestTemplate(false)
public final class CollapserGameTests {
    private static final Vec3 CENTER=new Vec3(8.5,4.5,8.5);

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void survivalOffhandThrowsConsumeOneEachWithoutCooldown(GameTestHelper h){
        var player=GameTestPlayers.create(h);player.setPos(h.absoluteVec(CENTER));
        var item=item();player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(item,2));
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK,3));
        h.assertValueEqual(new ItemStack(item).getMaxStackSize(),16,"Collapser lost its source stack limit");
        h.assertTrue(item.use(h.getLevel(),player,InteractionHand.OFF_HAND).getResult().consumesAction(),"Offhand throw failed");
        h.assertValueEqual(player.getOffhandItem().getCount(),1,"Survival throw did not consume exactly one collapser");
        h.assertValueEqual(player.getMainHandItem().getCount(),3,"Offhand throw changed the other hand");
        h.assertFalse(player.getCooldowns().isOnCooldown(item),"Source throw unexpectedly gained a cooldown");
        var first=h.getLevel().getEntitiesOfClass(CausalityCollapserProjectile.class,player.getBoundingBox().inflate(3));
        h.assertValueEqual(first.size(),1,"One use did not create exactly one registered projectile");
        h.assertTrue(first.getFirst().getOwner()==player,"Thrown collapser lost its owner");
        h.assertTrue(first.getFirst().getDeltaMovement().length()>.7&&first.getFirst().getDeltaMovement().length()<.9,"Thrown collapser has the wrong source speed");
        item.use(h.getLevel(),player,InteractionHand.OFF_HAND);
        h.assertTrue(player.getOffhandItem().isEmpty(),"A second immediate throw failed to consume the last item");
        var all=h.getLevel().getEntitiesOfClass(CausalityCollapserProjectile.class,player.getBoundingBox().inflate(3));
        h.assertValueEqual(all.size(),2,"A second immediate throw was suppressed or duplicated");all.forEach(CausalityCollapserProjectile::discard);h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void creativeThrowPreservesItemAndStillSpawnsOwnedProjectile(GameTestHelper h){
        var player=GameTestPlayers.create(h);player.setPos(h.absoluteVec(CENTER));player.setGameMode(GameType.CREATIVE);
        var item=item();player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item,3));item.use(h.getLevel(),player,InteractionHand.MAIN_HAND);
        h.assertValueEqual(player.getMainHandItem().getCount(),3,"Creative throw consumed a collapser");
        var all=h.getLevel().getEntitiesOfClass(CausalityCollapserProjectile.class,player.getBoundingBox().inflate(3));
        h.assertValueEqual(all.size(),1,"Creative throw failed to spawn exactly one projectile");
        h.assertTrue(all.getFirst().getOwner()==player,"Creative projectile lost its owner");all.forEach(CausalityCollapserProjectile::discard);h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void launchAlwaysUsesSourceSpeedAndNormalThrowableGravity(GameTestHelper h){
        var projectile=projectile(h,CENTER);projectile.shoot(1,0,0,4,0);
        close(h,projectile.getDeltaMovement().length(),.8,"Requested velocity overrode the fixed source launch speed");
        var start=projectile.position();projectile.tick();
        h.assertTrue(projectile.getX()>start.x+.7,"Throwable did not advance along the launch trajectory");
        h.assertTrue(projectile.getDeltaMovement().x<.8,"Air drag did not slow the throwable");
        h.assertTrue(projectile.getDeltaMovement().y<0,"Source throwable gravity did not bend its trajectory");
        projectile.discard();h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void flyingCollapserHasNoTimedFuse(GameTestHelper h){
        var projectile=projectile(h,CENTER);var rift=rift(h,CENTER,6);projectile.setNoGravity(true);projectile.setDeltaMovement(Vec3.ZERO);
        for(int i=0;i<240;i++)projectile.tick();
        h.assertTrue(projectile.isAlive(),"A timed fuse detonated a collapser before any collision");
        h.assertFalse(rift.collapsing(),"A noncollidable rift incorrectly triggered an impact");projectile.discard();rift.discard();h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void solidImpactImmediatelyDamagesTerrainAndCollapsesNearbyRift(GameTestHelper h){
        var projectile=projectile(h,CENTER);var glass=h.absolutePos(new BlockPos(9,4,8));
        h.getLevel().setBlockAndUpdate(glass,Blocks.GLASS.defaultBlockState());var rift=rift(h,CENTER.add(2,0,0),12);
        projectile.setNoGravity(true);projectile.setDeltaMovement(.8,0,0);projectile.tick();
        h.assertTrue(projectile.isRemoved(),"Solid impact left the explosive alive for a fuse tick");
        h.assertFalse(h.getLevel().getBlockState(glass).is(Blocks.GLASS),"Source terrain-damaging explosion left directly hit glass intact");
        h.assertTrue(rift.collapsing(),"Solid impact failed to begin the nearby rift collapse");
        h.assertValueEqual(rift.size(),12,"Explosion skipped the normal gradual rift-collapse path");
        h.assertFalse(rift.isRemoved(),"Impact deleted the rift before its collapse animation and reward");rift.discard();h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void livingEntityImpactDetonatesAndDamagesTheHitEntity(GameTestHelper h){
        var sheep=EntityType.SHEEP.create(h.getLevel());sheep.setPos(h.absoluteVec(CENTER.add(2,0,0)));sheep.setNoAi(true);sheep.setNoGravity(true);h.getLevel().addFreshEntity(sheep);
        var projectile=projectile(h,CENTER);projectile.setNoGravity(true);projectile.setDeltaMovement(.8,0,0);
        for(int i=0;i<4&&!projectile.isRemoved();i++)projectile.tick();
        h.assertTrue(projectile.isRemoved(),"Collapser passed through a living entity without exploding");
        h.assertTrue(!sheep.isAlive()||sheep.getHealth()<sheep.getMaxHealth(),"Explosion did not damage the struck entity");sheep.discard();h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void sourceCubeIncludesCornersAndIntersectingRiftsThroughWalls(GameTestHelper h){
        var projectile=projectile(h,CENTER);var corner=rift(h,CENTER.add(2.8,0,2.8),1);var intersecting=rift(h,CENTER.add(3.8,0,0),3);
        var shielded=rift(h,CENTER.add(0,0,-2.5),6);shielded.addStability(100);var far=rift(h,CENTER.add(-6,0,0),3);
        var wall=h.absolutePos(new BlockPos(8,4,7));h.getLevel().setBlockAndUpdate(wall,Blocks.OBSIDIAN.defaultBlockState());projectile.detonate();
        h.assertTrue(corner.collapsing(),"Cube-corner size-one rift was incorrectly filtered by spherical distance or size");
        h.assertTrue(intersecting.collapsing(),"Intersecting rift bounds were replaced with a center-distance test");
        h.assertTrue(shielded.collapsing(),"Solid wall or high stability incorrectly blocked collapse");
        h.assertTrue(h.getLevel().getBlockState(wall).is(Blocks.OBSIDIAN),"Fixture wall did not survive the explosion");
        h.assertFalse(far.collapsing(),"Rift outside the source cube collapsed");
        var late=rift(h,CENTER,3);projectile.detonate();h.assertFalse(late.collapsing(),"Removed projectile detonated twice");
        corner.discard();intersecting.discard();shielded.discard();far.discard();late.discard();h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void savedFlightKeepsOwnerPositionVelocityAndResumesOnImpact(GameTestHelper h){
        var owner=EntityType.SHEEP.create(h.getLevel());owner.setPos(h.absoluteVec(CENTER.add(-4,0,0)));owner.setNoAi(true);owner.setNoGravity(true);h.getLevel().addFreshEntity(owner);
        var projectile=projectile(h,CENTER);projectile.setOwner(owner);projectile.setNoGravity(true);projectile.setDeltaMovement(.8,0,0);
        var saved=new CompoundTag();projectile.saveWithoutId(saved);projectile.discard();
        var restored=CollapserContent.PROJECTILE.get().create(h.getLevel());restored.load(saved);h.getLevel().addFreshEntity(restored);
        h.assertTrue(restored.getOwner()==owner,"Reload lost the inherited projectile owner UUID");
        h.assertValueEqual(restored.position(),h.absoluteVec(CENTER),"Reload moved the flying collapser");
        close(h,restored.getDeltaMovement().x,.8,"Reload lost flight velocity");
        h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(9,4,8)),Blocks.GLASS.defaultBlockState());restored.tick();
        h.assertTrue(restored.isRemoved(),"Reloaded projectile did not resume impact behavior");owner.discard();h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void initiatedCollapsePersistsAndProducesNormalRewardsExactlyOnce(GameTestHelper h){
        var projectile=projectile(h,CENTER);var rift=rift(h,CENTER.add(2,0,0),4);projectile.detonate();
        var saved=new CompoundTag();rift.saveWithoutId(saved);var position=rift.position();rift.discard();
        var restored=WorldEntities.RIFT.get().create(h.getLevel());restored.load(saved);restored.setPos(position);restored.points();h.getLevel().addFreshEntity(restored);
        h.assertTrue(restored.collapsing(),"Reload lost the collapser-triggered collapse flag");
        h.assertValueEqual(saved.getInt("maxSize"),4,"Collapse saved the wrong reward-size snapshot");
        for(int i=0;i<3&&!restored.isRemoved();i++)restored.tick();
        h.assertTrue(restored.isRemoved(),"Collapser-triggered rift failed to finish its normal collapse");
        var seed=BuiltInRegistries.ITEM.get(ResourceLocation.parse("thaumcraft:void_seed"));
        int count=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(position,position).inflate(3)).stream().filter(e->e.getItem().is(seed)).mapToInt(e->e.getItem().getCount()).sum();
        h.assertValueEqual(count,2,"Collapse lost or duplicated the source sqrt(size) void-seed reward");h.succeed();
    }

    private static Item item(){return BuiltInRegistries.ITEM.get(ResourceLocation.parse("thaumcraft:causality_collapser"));}
    private static CausalityCollapserProjectile projectile(GameTestHelper h,Vec3 relative){var p=CollapserContent.PROJECTILE.get().create(h.getLevel());p.setPos(h.absoluteVec(relative));h.getLevel().addFreshEntity(p);return p;}
    private static FluxRift rift(GameTestHelper h,Vec3 relative,int size){
        var rift=WorldEntities.RIFT.get().create(h.getLevel());var saved=new CompoundTag();rift.saveWithoutId(saved);saved.putInt("size",size);saved.putInt("maxSize",size);saved.putFloat("stability",0);rift.load(saved);
        rift.setPos(h.absoluteVec(relative));rift.points();h.getLevel().addFreshEntity(rift);return rift;
    }
    private static void close(GameTestHelper h,double actual,double expected,String message){h.assertTrue(Math.abs(actual-expected)<.00001,message+": "+actual+" != "+expected);}
    private CollapserGameTests(){}
}
