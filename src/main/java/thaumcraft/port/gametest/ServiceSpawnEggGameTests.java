package thaumcraft.port.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.port.service.ServiceSpawnEggs;

/** ConfigEntities' eleven remaining original eggs, exercised through real server item interaction. */
@GameTestHolder("thaumcraft")
@PrefixGameTestTemplate(false)
public final class ServiceSpawnEggGameTests {
    private record Fixture(String id,int primary,int secondary){}
    private static final List<Fixture> FIXTURES=List.of(
            new Fixture("cultist_portal_lesser",9438728,6316242),new Fixture("wisp",-16129,-1),
            new Fixture("firebat",-16129,-806354944),new Fixture("spellbat",-16129,-806354944),
            new Fixture("mind_spider",4996656,0x444444),new Fixture("eldritch_guardian",0x808080,0),
            new Fixture("cultist_knight",9438728,128),new Fixture("cultist_cleric",9438728,0x800000),
            new Fixture("thaumic_slime",10618530,-32513),new Fixture("taint_seed",10618530,0x442255),
            new Fixture("taint_seed_prime",10618530,0x553366));

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void remainingSpawnEggsKeepOriginalTypesAndColors(GameTestHelper h){
        h.assertValueEqual(ServiceSpawnEggs.ALL.size(),11,"Original remaining egg count changed");
        for(var fixture:FIXTURES){
            var egg=egg(fixture.id());var stack=new ItemStack(egg);var type=type(fixture.id());
            h.assertTrue(egg.getType(stack)==type,"Spawn egg resolves the wrong original entity: "+fixture.id());
            h.assertTrue(SpawnEggItem.byId(type)==egg,"Vanilla entity-to-egg lookup misses "+fixture.id());
            h.assertValueEqual(egg.getColor(0)&0xffffff,fixture.primary()&0xffffff,"Primary egg color differs from BETA26");
            h.assertValueEqual(egg.getColor(1)&0xffffff,fixture.secondary()&0xffffff,"Secondary egg color differs from BETA26");
            h.assertValueEqual(stack.getMaxStackSize(),64,"Ordinary spawn eggs must stack to 64");
        }
        h.assertFalse(BuiltInRegistries.ITEM.containsKey(id("taintacle_small_spawn_egg")),"BETA26's small taintacle must not gain an invented egg");
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void survivalEggUseSpawnsEveryOriginalEntityAndConsumesExactlyOne(GameTestHelper h){
        var player=GameTestPlayers.create(h);
        for(var fixture:FIXTURES){
            var stack=new ItemStack(egg(fixture.id()),2);var entity=spawn(h,player,fixture.id(),stack,InteractionHand.MAIN_HAND);
            h.assertValueEqual(stack.getCount(),1,"Survival egg use must consume exactly one item");entity.discard();
        }
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void creativeOffhandEggUsePreservesItemsAndStillSpawnsEveryEntity(GameTestHelper h){
        var player=GameTestPlayers.create(h);player.setGameMode(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK,7));
        for(var fixture:FIXTURES){
            var stack=new ItemStack(egg(fixture.id()),2);var entity=spawn(h,player,fixture.id(),stack,InteractionHand.OFF_HAND);
            h.assertValueEqual(stack.getCount(),2,"Creative interaction must preserve spawn eggs");
            h.assertValueEqual(player.getMainHandItem().getCount(),7,"Offhand egg use changed the other hand");entity.discard();
        }
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void namedCultistEggPreservesComponentsEquipmentAndEntitySaveState(GameTestHelper h){
        var player=GameTestPlayers.create(h);var stack=new ItemStack(egg("cultist_cleric"),2);
        stack.set(DataComponents.CUSTOM_NAME,Component.literal("Crimson egg fixture"));
        var savedStack=(CompoundTag)stack.save(h.getLevel().registryAccess());
        stack=ItemStack.parseOptional(h.getLevel().registryAccess(),savedStack);
        h.assertTrue(stack.is(egg("cultist_cleric"))&&stack.getCount()==2,"Saved egg lost item identity or count");
        var entity=spawn(h,player,"cultist_cleric",stack,InteractionHand.MAIN_HAND);
        h.assertTrue(entity.hasCustomName()&&entity.getCustomName().getString().equals("Crimson egg fixture"),"Spawn egg did not apply its custom name");
        var mob=(net.minecraft.world.entity.Mob)entity;
        h.assertTrue(mob.getItemBySlot(EquipmentSlot.CHEST).is(thaumcraft.port.boss.BossGear.ROBE_CHEST.get()),"Egg-spawned cleric skipped original equipment initialization");
        var saved=new CompoundTag();entity.saveWithoutId(saved);var type=entity.getType();entity.discard();
        var loaded=type.create(h.getLevel());loaded.load(saved);
        h.assertTrue(loaded.hasCustomName()&&loaded.getCustomName().getString().equals("Crimson egg fixture"),"Entity reload lost the egg's custom name");
        h.assertTrue(ItemStack.matches(((net.minecraft.world.entity.Mob)loaded).getItemBySlot(EquipmentSlot.CHEST),mob.getItemBySlot(EquipmentSlot.CHEST)),"Egg-created cultist lost its equipment on reload");
        h.assertTrue(loaded.getType()==type("cultist_cleric"),"Reload changed the egg-created entity type");loaded.discard();h.succeed();
    }

    private static Entity spawn(GameTestHelper h,ServerPlayer player,String name,ItemStack stack,InteractionHand hand){
        var level=h.getLevel();var floor=h.absolutePos(new BlockPos(8,2,8));
        level.setBlockAndUpdate(floor,Blocks.STONE.defaultBlockState());player.setPos(Vec3.atCenterOf(floor.offset(4,1,0)));
        var type=type(name);var area=new AABB(floor).inflate(5);
        var before=level.getEntities((Entity)null,area,e->e.getType()==type).stream().map(Entity::getUUID).toList();
        player.setItemInHand(hand,stack);
        var hit=new BlockHitResult(Vec3.atCenterOf(floor).add(0,.5,0),Direction.UP,floor,false);
        // Creative preservation is supplied by ServerPlayerGameMode, not SpawnEggItem.useOn itself.
        h.assertTrue(player.gameMode.useItemOn(player,level,stack,hand,hit).consumesAction(),"Spawn egg interaction was rejected: "+name);
        var created=level.getEntities((Entity)null,area,e->e.getType()==type&&!before.contains(e.getUUID()));
        h.assertValueEqual(created.size(),1,"One egg interaction must create exactly one requested entity: "+name);
        return created.getFirst();
    }
    private static SpawnEggItem egg(String name){return (SpawnEggItem)BuiltInRegistries.ITEM.get(id(name+"_spawn_egg"));}
    private static EntityType<?> type(String name){return BuiltInRegistries.ENTITY_TYPE.get(id(name));}
    private static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath("thaumcraft",name);}
    private ServiceSpawnEggGameTests(){}
}
