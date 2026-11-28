package thaumcraft.port.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.port.building.StairContent;

/** Real crafting/placement and the source stair geometry, drops, mining and fire properties. */
@GameTestHolder("thaumcraft")
@PrefixGameTestTemplate(false)
public final class StairGameTests {
    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void fiveStairsKeepSourceMiningFireFuelAndLoot(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(7,3,7));
        for(int i=0;i<StairContent.ALL.size();i++){
            var block=StairContent.ALL.get(i).get();var state=block.defaultBlockState();boolean wooden=i<2;
            h.assertValueEqual(state.getDestroySpeed(level,pos),2f,"Source stair hardness changed");
            h.assertValueEqual(block.getExplosionResistance(),wooden?2f:6f,"Source effective blast resistance changed");
            h.assertValueEqual(state.getLightEmission(),0,"Stairs must not emit light");
            h.assertTrue(state.is(BlockTags.STAIRS)&&new ItemStack(block).is(ItemTags.STAIRS),"Stair block/item tag missing");
            h.assertValueEqual(state.is(BlockTags.WOODEN_STAIRS),wooden,"Wrong wooden-stairs classification");
            h.assertValueEqual(new ItemStack(block).is(ItemTags.WOODEN_STAIRS),wooden,"Wrong wooden-stairs item classification");
            h.assertTrue(state.is(wooden?BlockTags.MINEABLE_WITH_AXE:BlockTags.MINEABLE_WITH_PICKAXE),"Source mining tool tag missing");
            h.assertValueEqual(new ItemStack(block).getBurnTime(RecipeType.SMELTING),wooden?300:0,"Source wood fuel behavior changed");
            h.assertValueEqual(state.requiresCorrectToolForDrops(),!wooden,"Stone stairs must require a pickaxe; wood must not");
            h.assertTrue(new ItemStack(wooden?Items.WOODEN_AXE:Items.WOODEN_PICKAXE).isCorrectToolForDrops(state),"Basic matching tool cannot harvest stairs");
            for(var direction:Direction.values()){
                h.assertValueEqual(block.getFlammability(state,level,pos,direction),wooden?20:0,"Source stair flammability changed");
                h.assertValueEqual(block.getFireSpreadSpeed(state,level,pos,direction),wooden?5:0,"Source fire-spread speed changed");
            }
            var drops=Block.getDrops(state,level,pos,null,null,new ItemStack(wooden?Items.WOODEN_AXE:Items.WOODEN_PICKAXE));
            h.assertValueEqual(drops.size(),1,"Stairs must have one ordinary drop");
            h.assertTrue(drops.getFirst().is(block.asItem())&&drops.getFirst().getCount()==1,"Stair loot is not itself exactly once");
        }
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void stairPlacementConsumesOneAndRetainsFacingHalfAndWater(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(7,3,7));var player=GameTestPlayers.create(h);
        player.setPos(Vec3.atCenterOf(pos.offset(3,0,3)));
        for(var entry:StairContent.ALL){
            var block=entry.get();
            for(var facing:Direction.Plane.HORIZONTAL)for(var half:Half.values()){
                level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
                var support=half==Half.BOTTOM?pos.below():pos.above();var face=half==Half.BOTTOM?Direction.UP:Direction.DOWN;
                level.setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());player.setYRot(facing.toYRot());
                var stack=new ItemStack(block,2);player.setItemInHand(InteractionHand.MAIN_HAND,stack);
                var hit=new BlockHitResult(Vec3.atCenterOf(support).add(0,half==Half.BOTTOM?.5:-.5,0),face,support,false);
                var result=stack.getItem().useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,hit));
                h.assertTrue(result.consumesAction(),"Real stair placement failed");
                var placed=level.getBlockState(pos);
                h.assertTrue(placed.is(block),"Stair placement produced the wrong block");
                h.assertValueEqual(placed.getValue(StairBlock.FACING),facing,"Placement facing changed");
                h.assertValueEqual(placed.getValue(StairBlock.HALF),half,"Upper/lower placement changed");
                h.assertValueEqual(stack.getCount(),1,"Survival placement must consume exactly one stair");
                h.assertTrue(block.placeLiquid(level,pos,placed,Fluids.WATER.getSource(false)),"Modern stairs must support waterlogging");
                h.assertTrue(level.getBlockState(pos).getFluidState().isSource(),"Waterlogged stair lost its water source");
                var encoded=BlockState.CODEC.encodeStart(NbtOps.INSTANCE,level.getBlockState(pos)).getOrThrow();
                h.assertValueEqual(BlockState.CODEC.parse(NbtOps.INSTANCE,encoded).getOrThrow(),level.getBlockState(pos),"Saved stair lost facing, half or water");
                level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());
            }
        }
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void stairCornersUpdateAndAllShapesKeepSourceCollisionVolume(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(7,3,7));
        for(var entry:StairContent.ALL){
            var block=entry.get();
            for(var half:Half.values()){
                var base=block.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH).setValue(StairBlock.HALF,half);
                level.setBlockAndUpdate(pos,base);
                level.setBlockAndUpdate(pos.north(),base.setValue(StairBlock.FACING,Direction.WEST));
                h.assertValueEqual(level.getBlockState(pos).getValue(StairBlock.SHAPE),StairsShape.OUTER_LEFT,"Front perpendicular stair must form an outer corner");
                level.setBlockAndUpdate(pos.north(),Blocks.AIR.defaultBlockState());
                h.assertValueEqual(level.getBlockState(pos).getValue(StairBlock.SHAPE),StairsShape.STRAIGHT,"Removing front neighbor must restore a straight stair");
                level.setBlockAndUpdate(pos.south(),base.setValue(StairBlock.FACING,Direction.WEST));
                h.assertValueEqual(level.getBlockState(pos).getValue(StairBlock.SHAPE),StairsShape.INNER_LEFT,"Rear perpendicular stair must form an inner corner");
                level.setBlockAndUpdate(pos.south(),Blocks.AIR.defaultBlockState());
                h.assertValueEqual(level.getBlockState(pos).getValue(StairBlock.SHAPE),StairsShape.STRAIGHT,"Removing rear neighbor must restore a straight stair");
            }
            for(var state:block.getStateDefinition().getPossibleStates()){
                if(!state.getValue(StairBlock.WATERLOGGED))h.assertValueEqual(state.getLightBlock(level,pos),0,"Original stairs must not block skylight");
                double expected=switch(state.getValue(StairBlock.SHAPE)){case STRAIGHT->.75;case INNER_LEFT,INNER_RIGHT->.875;case OUTER_LEFT,OUTER_RIGHT->.625;};
                double volume=state.getCollisionShape(level,pos).toAabbs().stream().mapToDouble(box->box.getXsize()*box.getYsize()*box.getZsize()).sum();
                h.assertTrue(Math.abs(volume-expected)<.00001,"Stair collision differs from source half-block plus quarter/eighth steps");
                var rotated=state.rotate(level,pos,Rotation.CLOCKWISE_90);
                h.assertValueEqual(rotated.getValue(StairBlock.FACING),state.getValue(StairBlock.FACING).getClockWise(),"Stair rotation lost facing");
                h.assertValueEqual(rotated.getValue(StairBlock.HALF),state.getValue(StairBlock.HALF),"Rotation changed the stair half");
                h.assertValueEqual(rotated.getValue(StairBlock.WATERLOGGED),state.getValue(StairBlock.WATERLOGGED),"Rotation lost water");
                h.assertValueEqual(state.mirror(Mirror.LEFT_RIGHT).mirror(Mirror.LEFT_RIGHT),state,"Mirroring twice must restore all stair properties");
            }
        }
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=80)
    public static void fiveOriginalStairRecipesCraftFourAndPaySixBlocks(GameTestHelper h){
        var fixtures=Map.of("stairs_greatwood","plank_greatwood","stairs_silverwood","plank_silverwood","stairs_arcane","arcane_stone","stairs_arcane_brick","arcane_brick","stairs_ancient","stone_ancient");
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(7,3,7));level.setBlockAndUpdate(pos,Blocks.CRAFTING_TABLE.defaultBlockState());
        var player=GameTestPlayers.create(h);player.setPos(Vec3.atCenterOf(pos.above()));
        for(var fixture:fixtures.entrySet()){
            var id=ResourceLocation.fromNamespaceAndPath("thaumcraft",fixture.getKey());
            var recipe=level.getRecipeManager().byKey(id).orElseThrow().value();
            h.assertTrue(recipe instanceof ShapedRecipe,"Stairs must use ordinary shaped crafting");
            var ingredient=BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("thaumcraft",fixture.getValue()));
            var result=BuiltInRegistries.ITEM.get(id);
            for(boolean mirror:List.of(false,true)){
                var input=new ArrayList<ItemStack>();
                for(int row=0;row<3;row++)for(int column=0;column<3;column++)input.add((mirror?2-column:column)<=row?new ItemStack(ingredient):ItemStack.EMPTY);
                h.assertTrue(((ShapedRecipe)recipe).matches(CraftingInput.of(3,3,input),level),"Original or mirrored stair pattern does not match");
                player.getInventory().clearContent();var menu=new CraftingMenu(1,player.getInventory(),ContainerLevelAccess.create(level,pos));player.containerMenu=menu;
                for(int i=0;i<9;i++)menu.getSlot(i+1).set(input.get(i).copyWithCount(2));
                menu.slotsChanged(menu.getSlot(1).container);
                h.assertTrue(menu.getSlot(0).getItem().is(result)&&menu.getSlot(0).getItem().getCount()==4,"Vanilla crafting table must offer four stairs");
                menu.clicked(0,0,ClickType.PICKUP,player);
                h.assertTrue(menu.getCarried().is(result)&&menu.getCarried().getCount()==4,"Taking the result lost or duplicated stairs");
                for(int i=0;i<9;i++)h.assertTrue(input.get(i).isEmpty()?menu.getSlot(i+1).getItem().isEmpty():menu.getSlot(i+1).getItem().is(ingredient)&&menu.getSlot(i+1).getItem().getCount()==1,"Stair crafting must consume exactly six base blocks");
                player.containerMenu=player.inventoryMenu;
            }
        }
        h.succeed();
    }
    private StairGameTests(){}
}
