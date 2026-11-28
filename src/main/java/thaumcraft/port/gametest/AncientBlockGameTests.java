package thaumcraft.port.gametest;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.port.aspect.Aspect;
import thaumcraft.port.aspect.RecipeAspects;
import thaumcraft.port.infusion.structure.StructureContent;
import thaumcraft.port.research.ResearchState;
import thaumcraft.port.research.ScanDiscoveries;
import thaumcraft.port.theory.ResearchTableEntity;
import thaumcraft.port.theory.TheoryContent;
import thaumcraft.port.world.ancient.AncientBlocks;

/** Source fixtures exercise the four missing ancient cubes through their real world integrations. */
@GameTestHolder("thaumcraft")
@PrefixGameTestTemplate(false)
public final class AncientBlockGameTests {
    private static List<Block> blocks(){return List.of(AncientBlocks.TILE.get(),AncientBlocks.ROCK.get(),AncientBlocks.DOORWAY.get(),AncientBlocks.GLYPHED.get());}

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void ancientCubesPreserveSourceHardnessCollisionAndEntityProtection(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(4,3,4));var player=GameTestPlayers.create(h);
        var dragon=EntityType.ENDER_DRAGON.create(level);var wither=EntityType.WITHER.create(level);
        for(var block:blocks()){
            var state=block.defaultBlockState();boolean unbreakable=block==AncientBlocks.ROCK.get()||block==AncientBlocks.DOORWAY.get();
            h.assertValueEqual(state.getDestroySpeed(level,pos),unbreakable?-1f:2f,"Original ancient hardness changed: "+block);
            h.assertValueEqual(block.getExplosionResistance(),6f,"Old resistance10 must expose modern resistance6");
            h.assertValueEqual(state.getCollisionShape(level,pos).bounds(),new AABB(0,0,0,1,1,1),"Ancient stone lost full-cube collision");
            h.assertTrue(state.isSolidRender(level,pos)&&!state.hasBlockEntity(),"Source ordinary ancient cube gained transparency or a block entity");
            h.assertValueEqual(state.getLightEmission(),0,"Ancient cube gained a source-less light emission");
            h.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE),"Ancient stone lacks pickaxe behavior");
            h.assertValueEqual(state.canEntityDestroy(level,pos,dragon),!unbreakable,"Source dragon-destruction policy changed");
            h.assertValueEqual(state.canEntityDestroy(level,pos,wither),!unbreakable,"Source wither-destruction policy changed");
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            h.assertFalse(player.hasCorrectToolForDrops(state),"Ancient stone became hand-harvestable");
            player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WOODEN_PICKAXE));
            h.assertTrue(player.hasCorrectToolForDrops(state),"Original minimum wooden pickaxe cannot harvest ancient stone");
            if(unbreakable)h.assertValueEqual(state.getDestroyProgress(player,level,pos),0f,"Survival mining can progress through ancient rock or barrier");
        }
        dragon.discard();wither.discard();h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void allAncientItemsPlaceRealCubesAndConsumeExactlyOne(GameTestHelper h){
        var level=h.getLevel();var player=GameTestPlayers.create(h);int i=0;
        for(var block:blocks()){
            var support=h.absolutePos(new BlockPos(3+3*i++,2,4));level.setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
            player.setPos(Vec3.atCenterOf(support.south(2).above()));player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(block,2));
            var result=player.gameMode.useItemOn(player,level,player.getMainHandItem(),InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(support).add(0,.5,0),Direction.UP,support,false));
            h.assertTrue(result.consumesAction(),"Ancient block item failed placement: "+block);
            h.assertTrue(level.getBlockState(support.above()).is(block),"Placed ancient item did not create its registered block");
            h.assertValueEqual(player.getMainHandItem().getCount(),1,"Ancient placement did not consume exactly one item");
            var itemId=BuiltInRegistries.ITEM.getKey(block.asItem());
            h.assertValueEqual(itemId,BuiltInRegistries.BLOCK.getKey(block),"Block item identity differs from source registry");
        }
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void breakableAncientBlocksPayOneDropOnlyWithTheCorrectTool(GameTestHelper h){
        var level=h.getLevel();var player=GameTestPlayers.create(h);var pos=h.absolutePos(new BlockPos(6,3,6));
        player.setPos(Vec3.atCenterOf(pos.south(2)));var area=new AABB(pos).inflate(2);
        for(var block:List.of(AncientBlocks.TILE.get(),AncientBlocks.GLYPHED.get())){
            level.getEntitiesOfClass(ItemEntity.class,area).forEach(ItemEntity::discard);
            level.setBlockAndUpdate(pos,block.defaultBlockState());player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WOODEN_PICKAXE));
            h.assertTrue(player.gameMode.destroyBlock(pos),"Finished pickaxe harvest did not break ancient block");
            h.assertValueEqual(level.getEntitiesOfClass(ItemEntity.class,area).stream().filter(e->e.getItem().is(block.asItem())).mapToInt(e->e.getItem().getCount()).sum(),1,"Pickaxe harvest lost or duplicated the ancient block");
            level.getEntitiesOfClass(ItemEntity.class,area).forEach(ItemEntity::discard);
            level.setBlockAndUpdate(pos,block.defaultBlockState());player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);player.gameMode.destroyBlock(pos);
            h.assertFalse(level.getEntitiesOfClass(ItemEntity.class,area).stream().anyMatch(e->e.getItem().is(block.asItem())),"Hand mining incorrectly dropped ancient stone");
        }
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=140)
    public static void everyAncientVariantActivatesAnActualBeaconPyramid(GameTestHelper h){
        var level=h.getLevel();var positions=List.of(new BlockPos(4,3,4),new BlockPos(10,3,4),new BlockPos(4,3,10),new BlockPos(10,3,10));
        for(int i=0;i<blocks().size();i++){
            var pos=h.absolutePos(positions.get(i));var block=blocks().get(i);
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)level.setBlockAndUpdate(pos.offset(x,-1,z),block.defaultBlockState());
            level.setBlockAndUpdate(pos,Blocks.BEACON.defaultBlockState());
        }
        h.succeedWhen(()->{
            for(var relative:positions){
                var beacon=(BeaconBlockEntity)level.getBlockEntity(h.absolutePos(relative));
                h.assertTrue(beacon!=null&&beacon.saveWithoutMetadata(level.registryAccess()).getInt("Levels")==1,"Ancient base did not activate a one-level beacon: "+relative);
            }
        });
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void originalAspectsScanningAndGlyphTheoryAidAreReachable(GameTestHelper h){
        var level=h.getLevel();var earth=Map.of(Aspect.EARTH,5,Aspect.ELDRITCH,5);
        for(var block:List.of(StructureContent.STONE_ANCIENT.get(),StructureContent.STONE_ELDRITCH_TILE.get(),AncientBlocks.TILE.get(),AncientBlocks.ROCK.get()))h.assertValueEqual(RecipeAspects.get(new ItemStack(block),level),earth,"Original ancient earth/eldritch aspects changed");
        h.assertValueEqual(RecipeAspects.get(new ItemStack(AncientBlocks.DOORWAY.get()),level),Map.of(Aspect.METAL,5,Aspect.ELDRITCH,5,Aspect.TRAP,5),"Original barrier aspects changed");
        h.assertValueEqual(RecipeAspects.get(new ItemStack(AncientBlocks.GLYPHED.get()),level),Map.of(Aspect.METAL,5,Aspect.ELDRITCH,5,Aspect.MIND,5),"Original glyph aspects changed");
        for(String prefix:List.of("item:","block:")){
            var state=new ResearchState();
            h.assertTrue(ScanDiscoveries.apply(state,prefix+"thaumcraft:stone_ancient_tile")&&state.knows("!ORBLOCK1"),"Ancient tile scan failed its source discovery");
            h.assertTrue(ScanDiscoveries.apply(state,prefix+"thaumcraft:stone_ancient_glyphed")&&state.knows("!ORBLOCK3"),"Glyph stone scan failed its source discovery");
            h.assertFalse(ScanDiscoveries.apply(state,prefix+"thaumcraft:stone_ancient_rock"),"Ancient rock invented a scan discovery");
        }
        var tablePos=h.absolutePos(new BlockPos(8,3,8));level.setBlockAndUpdate(tablePos,TheoryContent.TABLE.get().defaultBlockState());
        var table=(ResearchTableEntity)level.getBlockEntity(tablePos);var glyph=tablePos.offset(4,1,4);
        level.setBlockAndUpdate(glyph,AncientBlocks.GLYPHED.get().defaultBlockState());
        h.assertTrue(table.nearbyAids().contains("GlyphedStone"),"Real glyph block did not enable the original Glyphs theory aid");
        level.removeBlock(glyph,false);level.setBlockAndUpdate(glyph.above(),AncientBlocks.GLYPHED.get().defaultBlockState());
        h.assertFalse(table.nearbyAids().contains("GlyphedStone"),"Glyph aid ignored the source vertical range");
        h.succeed();
    }
    private AncientBlockGameTests(){}
}
