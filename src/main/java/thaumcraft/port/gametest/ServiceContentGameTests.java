package thaumcraft.port.gametest;

import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;
import thaumcraft.port.content.*;
import thaumcraft.port.research.*;
import thaumcraft.port.service.*;
import thaumcraft.port.world.*;

/** Original creative tools remain usable when obtained, but have no invented survival recipes. */
@GameTestHolder("thaumcraft")
@PrefixGameTestTemplate(false)
public final class ServiceContentGameTests {
    @GameTest(template="elemental_tools_empty",timeoutTicks=80)
    public static void spongeDrainsOnlyEightyOneChunksWithSourceCapWithoutSpendingVisOrItem(GameTestHelper h){
        var level=h.getLevel();var player=GameTestPlayers.create(h);var center=h.absolutePos(new BlockPos(8,3,8));player.setPos(Vec3.atCenterOf(center));
        var saved=new LinkedHashMap<BlockPos,AuraState>();
        for(int x=-4;x<=5;x++)for(int z=-4;z<=4;z++){
            var pos=center.offset(16*x,0,16*z);var chunk=level.getChunkAt(pos);saved.put(pos,chunk.getData(AuraSystem.AURA));
            chunk.setData(AuraSystem.AURA,new AuraState(100,73,600.75f));
        }
        var item=ServiceContent.CREATIVE_FLUX_SPONGE.get();var sponge=new ItemStack(item);player.setItemInHand(InteractionHand.OFF_HAND,sponge);
        try{
            item.use(level,player,InteractionHand.OFF_HAND);
            for(var pos:saved.keySet()){
                var aura=AuraSystem.get(level,pos);h.assertValueEqual(aura.vis(),73f,"Sponge consumed vis");
                h.assertValueEqual(aura.flux(),pos.getX()==center.getX()+80?600.75f:100.75f,"Sponge changed the source 9x9 chunk bounds or 500 cap");
            }
            h.assertValueEqual(sponge.getCount(),1,"Sponge was consumed in survival");
            h.assertValueEqual(sponge.getRarity(),Rarity.EPIC,"Sponge rarity changed");h.assertValueEqual(sponge.getMaxStackSize(),1,"Sponge stack limit changed");
        }finally{saved.forEach((pos,aura)->level.getChunkAt(pos).setData(AuraSystem.AURA,aura));}
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void sneakingSpongeRemovesCubeCornerRiftsWithoutCollapseRewards(GameTestHelper h){
        var level=h.getLevel();var player=GameTestPlayers.create(h);var center=h.absoluteVec(new Vec3(8,104,8));player.setPos(center);
        // Other tests own live rifts and aura in this same dimension. Keep this cube above
        // their structures and mutate copies of loaded aura attachments, then restore them.
        var saved=new LinkedHashMap<net.minecraft.world.level.chunk.LevelChunk,AuraState>();
        var origin=player.blockPosition();
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
            var pos=origin.offset(16*x,0,16*z);var chunk=level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
            if(chunk!=null){var aura=chunk.getData(AuraSystem.AURA);saved.put(chunk,aura);chunk.setData(AuraSystem.AURA,new AuraState(aura.base(),aura.vis(),aura.flux()));}
        }
        var corner=rift(h,center.add(30,0,30));var outside=rift(h,center.add(64,0,0));
        try{
            var item=ServiceContent.CREATIVE_FLUX_SPONGE.get();player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));
            item.use(level,player,InteractionHand.MAIN_HAND);h.assertFalse(corner.isRemoved(),"Ordinary sponge use removed a rift");
            player.setShiftKeyDown(true);var area=new AABB(corner.position(),corner.position()).inflate(4);int before=level.getEntitiesOfClass(ItemEntity.class,area).size();
            item.use(level,player,InteractionHand.MAIN_HAND);
            h.assertTrue(corner.isRemoved(),"Source cube corner was incorrectly filtered by spherical range");
            h.assertFalse(outside.isRemoved(),"Sponge removed a rift outside its cube");
            h.assertValueEqual(level.getEntitiesOfClass(ItemEntity.class,area).size(),before,"Sponge removal created collapse loot");
        }finally{corner.discard();outside.discard();saved.forEach((chunk,aura)->chunk.setData(AuraSystem.AURA,aura));}
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void placeholderIsAlwaysShinyAndHarvestsRealObsidianWithoutWear(GameTestHelper h){
        var player=GameTestPlayers.create(h);var stack=new ItemStack(ServiceContent.ENCHANTED_PLACEHOLDER.get());var level=h.getLevel();
        h.assertTrue(stack.hasFoil(),"Placeholder lost unconditional enchantment shine");h.assertFalse(stack.isEnchantable(),"Placeholder unexpectedly accepts enchanting");
        h.assertValueEqual(stack.getRarity(),Rarity.RARE,"Placeholder rarity changed");h.assertValueEqual(stack.getMaxStackSize(),1,"Placeholder stack limit changed");
        for(var block:List.of(Blocks.OBSIDIAN,Blocks.DIAMOND_ORE,Blocks.OAK_LOG,Blocks.WHITE_WOOL))h.assertTrue(stack.isCorrectToolForDrops(block.defaultBlockState()),"Placeholder lost universal harvest permission");
        var pos=h.absolutePos(new BlockPos(5,3,5));level.setBlockAndUpdate(pos,Blocks.OBSIDIAN.defaultBlockState());player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        h.assertTrue(player.gameMode.destroyBlock(pos),"Placeholder failed a real survival block-break transaction");
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2)).stream().anyMatch(e->e.getItem().is(Items.OBSIDIAN)),"Obsidian harvest lost its drop");
        h.assertFalse(stack.isDamageableItem(),"Placeholder gained durability");h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void emptySpaceRemainsSolidTransparentBeaconBaseWithOwnDrop(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(5,3,5));var level=h.getLevel();var block=ServiceContent.EMPTY.get();var state=block.defaultBlockState();level.setBlockAndUpdate(pos,state);
        h.assertFalse(state.isAir(),"Empty space must be glass material, not air");h.assertTrue(Block.isShapeFullBlock(state.getCollisionShape(level,pos)),"Empty space lost full collision");
        h.assertTrue(state.isFaceSturdy(level,pos,Direction.UP),"Empty space cannot support blocks");h.assertFalse(state.isSolidRender(level,pos),"Empty space became opaque");
        h.assertTrue(state.is(BlockTags.BEACON_BASE_BLOCKS),"Empty space lost original beacon-base support");h.assertValueEqual(state.getDestroySpeed(level,pos),.5f,"Empty space hardness changed");
        h.assertTrue(state.skipRendering(state,Direction.EAST),"Adjacent empty-space faces should be culled");
        var drops=Block.getDrops(state,level,pos,null,null,ItemStack.EMPTY);h.assertTrue(drops.size()==1&&drops.getFirst().is(block.asItem()),"Empty space must drop itself without a tool");h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void shockUsesOriginalDamageSlowdownLightAndRandomExpiry(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(5,3,5));var block=ServiceContent.SHOCK.get();var state=block.defaultBlockState();level.setBlockAndUpdate(pos,state);
        var cow=h.spawn(EntityType.COW,new BlockPos(5,3,5));cow.setNoAi(true);float before=cow.getHealth();state.entityInside(level,pos,cow);
        h.assertValueEqual(cow.getHealth(),before-1,"Shock must inflict exactly one magic damage");
        var slow=cow.getEffect(MobEffects.MOVEMENT_SLOWDOWN);h.assertTrue(slow!=null&&slow.getDuration()==20&&slow.getAmplifier()==0&&slow.isAmbient()&&slow.isVisible(),"Shock slowdown preset changed");
        h.assertTrue(state.isAir()&&state.getCollisionShape(level,pos).isEmpty()&&state.getShape(level,pos).isEmpty(),"Shock gained a physical or targetable cube");
        h.assertValueEqual(state.getLightEmission(level,pos),7,"Shock source light changed");h.assertTrue(block.getCloneItemStack(level,pos,state).isEmpty(),"Shock pick-block exposed an item");
        state.randomTick(level,pos,RandomSource.create(0));h.assertTrue(level.getBlockState(pos).is(Blocks.AIR),"Shock must vanish at its first random tick");cow.discard();h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void cheatSheetConfigGatesAllResearchAndHiddenFlagsAndSurvivesItemSave(GameTestHelper h){
        boolean previous=WorldConfig.ALLOW_CHEAT_SHEET.get();var level=h.getLevel();var player=GameTestPlayers.create(h);var item=PortContent.THAUMONOMICON.get();var stack=ThaumonomiconItem.cheatStack();
        player.setItemInHand(InteractionHand.OFF_HAND,stack);var state=ResearchStorage.get(level.getServer()).player(player.getUUID());
        try{
            WorldConfig.ALLOW_CHEAT_SHEET.set(false);item.use(level,player,InteractionHand.OFF_HAND);
            h.assertTrue(state.stages().isEmpty(),"Disabled cheat sheet granted research");
            WorldConfig.ALLOW_CHEAT_SHEET.set(true);item.use(level,player,InteractionHand.OFF_HAND);
            for(var entry:ResearchCatalog.all()){
                h.assertTrue(state.knows(entry.key()),"Cheat sheet left incomplete research "+entry.key());
                for(var stage:entry.stages())for(String requirement:ResearchCatalog.strings(stage,"required_research"))h.assertTrue(state.knows(requirement),"Cheat sheet missed hidden stage discovery "+requirement);
            }
            h.assertTrue(state.knows("!gotdream"),"Cheat sheet missed recursive sibling discovery");
            int xp=player.totalExperience,warp=state.permanentWarp()+state.normalWarp();item.use(level,player,InteractionHand.OFF_HAND);
            h.assertValueEqual(player.totalExperience,xp,"Repeated cheat use duplicated research rewards");h.assertValueEqual(state.permanentWarp()+state.normalWarp(),warp,"Repeated cheat use duplicated warp");
            var restored=ItemStack.parseOptional(level.registryAccess(),(CompoundTag)stack.save(level.registryAccess()));
            h.assertTrue(restored.is(item)&&ThaumonomiconItem.isCheatSheet(restored),"Cheat variant failed component save/load");h.assertValueEqual(restored.getRarity(),Rarity.EPIC,"Cheat sheet rarity was not preserved");
        }finally{WorldConfig.ALLOW_CHEAT_SHEET.set(previous);}h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void ordinaryBookRepairsKnownResearchSiblingUnlocks(GameTestHelper h){
        var player=GameTestPlayers.create(h);var state=ResearchStorage.get(h.getLevel().getServer()).player(player.getUUID());state.stage("FIRSTSTEPS",1);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(PortContent.THAUMONOMICON.get()));PortContent.THAUMONOMICON.get().use(h.getLevel(),player,InteractionHand.MAIN_HAND);
        h.assertTrue(state.knows("KNOWLEDGETYPES")&&state.knows("!gotdream"),"Opening the normal book did not synchronize siblings of started research");
        h.assertValueEqual(state.stage("FIRSTSTEPS"),1,"Opening the normal book completed its partially known parent");
        h.assertFalse(state.knows("RIFTCLOSER"),"Normal book granted unrelated research");
        var other=GameTestPlayers.create(h);var partial=ResearchStorage.get(h.getLevel().getServer()).player(other.getUUID());
        partial.stage("FIRSTSTEPS",1);partial.stage("KNOWLEDGETYPES",1);other.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(PortContent.THAUMONOMICON.get()));
        PortContent.THAUMONOMICON.get().use(h.getLevel(),other,InteractionHand.MAIN_HAND);
        h.assertValueEqual(partial.stage("KNOWLEDGETYPES"),1,"Opening the normal book completed a sibling that was already started");h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void creativeTabPreservesSourceVisibleAndHiddenTechnicalItems(GameTestHelper h){
        var tab=BuiltInRegistries.CREATIVE_MODE_TAB.get(ResourceLocation.parse("thaumcraft:thaumcraft"));boolean previous=WorldConfig.ALLOW_CHEAT_SHEET.get();
        var params=new CreativeModeTab.ItemDisplayParameters(h.getLevel().enabledFeatures(),true,h.getLevel().registryAccess());
        try{
            WorldConfig.ALLOW_CHEAT_SHEET.set(false);tab.buildContents(params);
            for(String id:List.of("creative_flux_sponge","enchanted_placeholder","empty","effect_shock","effect_sap","effect_glimmer"))h.assertTrue(tab.getDisplayItems().stream().anyMatch(stack->stack.is(BuiltInRegistries.ITEM.get(ResourceLocation.parse("thaumcraft:"+id)))),"Original creative entry missing: "+id);
            for(String id:ServiceContent.HIDDEN_ITEMS){
                var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("thaumcraft:"+id));h.assertTrue(item instanceof BlockItem,"Hidden command ItemBlock missing: "+id);
                h.assertFalse(tab.getDisplayItems().stream().anyMatch(stack->stack.is(item)),"Hidden technical item leaked into creative tab: "+id);
            }
            h.assertFalse(tab.getDisplayItems().stream().anyMatch(ThaumonomiconItem::isCheatSheet),"Disabled cheat sheet leaked into creative tab");
            WorldConfig.ALLOW_CHEAT_SHEET.set(true);tab.buildContents(params);h.assertValueEqual(tab.getDisplayItems().stream().filter(ThaumonomiconItem::isCheatSheet).count(),1L,"Enabled cheat variant missing or duplicated");
        }finally{WorldConfig.ALLOW_CHEAT_SHEET.set(previous);tab.buildContents(params);}h.succeed();
    }
    private static FluxRift rift(GameTestHelper h,Vec3 position){var rift=WorldEntities.RIFT.get().create(h.getLevel());var tag=new CompoundTag();rift.saveWithoutId(tag);tag.putInt("size",4);tag.putInt("maxSize",4);rift.load(tag);rift.setPos(position);rift.points();h.getLevel().addFreshEntity(rift);return rift;}
    private ServiceContentGameTests(){}
}
