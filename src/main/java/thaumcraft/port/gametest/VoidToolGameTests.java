package thaumcraft.port.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.port.boss.BossGear;
import thaumcraft.port.infusion.content.InfusionCraftingContent;
import thaumcraft.port.infusion.content.VoidTools;
import thaumcraft.port.infusion.content.WarpingGear;

/** Independent BETA26 fixtures for void equipment and the ordinary crafting-table route. */
@GameTestHolder("thaumcraft")
@PrefixGameTestTemplate(false)
public final class VoidToolGameTests {
    private static List<Item> tools(){return List.of(InfusionCraftingContent.VOID_PICK.get(),InfusionCraftingContent.VOID_SHOVEL.get(),
            InfusionCraftingContent.VOID_AXE.get(),InfusionCraftingContent.VOID_HOE.get(),BossGear.VOID_SWORD.get());}
    private static Item ingot(){return BuiltInRegistries.ITEM.get(ResourceLocation.parse("thaumcraft:ingot_void"));}
    private static TagKey<Item> tag(String path){return TagKey.create(Registries.ITEM,ResourceLocation.withDefaultNamespace(path));}

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void sourceStatsRepairIngredientsAndModernEnchantments(GameTestHelper h){
        var player=GameTestPlayers.create(h);
        for(var item:tools()){
            var stack=new ItemStack(item);
            h.assertValueEqual(stack.getMaxDamage(),150,"Void tool durability must be 150: "+item);
            h.assertValueEqual(item.getEnchantmentValue(),10,"Void tool enchantability must be 10: "+item);
            h.assertValueEqual(((WarpingGear)item).gearWarp(stack,player),1,"Void tool warping must be one");
            h.assertValueEqual(stack.getRarity(),Rarity.COMMON,"Original unenchanted void tools are common");
            h.assertTrue(item.isValidRepairItem(stack,new ItemStack(ingot())),"Void ingot must repair "+item);
            h.assertFalse(item.isValidRepairItem(stack,new ItemStack(Items.IRON_INGOT)),"Iron must not repair void metal");
            h.assertTrue(stack.is(tag("enchantable/durability")),"Void tool missing durability enchantments: "+item);
        }
        var mining=List.of(InfusionCraftingContent.VOID_PICK.get(),InfusionCraftingContent.VOID_SHOVEL.get(),InfusionCraftingContent.VOID_AXE.get(),InfusionCraftingContent.VOID_HOE.get());
        for(var item:mining){var stack=new ItemStack(item);h.assertTrue(stack.is(tag("enchantable/mining"))&&stack.is(tag("enchantable/mining_loot")),"Void tool missing mining enchantments: "+item);}
        h.assertTrue(new ItemStack(InfusionCraftingContent.VOID_AXE.get()).is(ItemTags.AXES),"Void axe must act as a modern axe");
        h.assertTrue(new ItemStack(InfusionCraftingContent.VOID_HOE.get()).is(ItemTags.HOES),"Void hoe must act as a modern hoe");
        var sword=new ItemStack(BossGear.VOID_SWORD.get());
        h.assertTrue(sword.is(ItemTags.SWORDS)&&sword.is(tag("enchantable/sword"))&&sword.is(tag("enchantable/weapon")),"Void sword missing combat enchantments");
        assertAttack(h,InfusionCraftingContent.VOID_PICK.get(),5,1.2);
        assertAttack(h,InfusionCraftingContent.VOID_SHOVEL.get(),5.5,1);
        assertAttack(h,InfusionCraftingContent.VOID_AXE.get(),9,1);
        assertAttack(h,InfusionCraftingContent.VOID_HOE.get(),1,4);
        assertAttack(h,BossGear.VOID_SWORD.get(),7,1.6);
        h.assertValueEqual(VoidTools.VOID.getSpeed(),8f,"Original void mining speed changed");
        var boots=new ItemStack(BossGear.VOID_BOOTS.get());
        h.assertValueEqual(boots.getMaxDamage(),130,"Void boots durability must be 130");
        h.assertValueEqual(BossGear.VOID_BOOTS.get().getDefense(),3,"Void boots armor changed");
        h.assertValueEqual(BossGear.VOID_BOOTS.get().getToughness(),1f,"Void boots toughness changed");
        h.assertValueEqual(BossGear.VOID_BOOTS.get().getEnchantmentValue(),10,"Void boots enchantability changed");
        h.assertValueEqual(BossGear.VOID_BOOTS.get().gearWarp(boots,player),1,"Void boots warping changed");
        h.assertValueEqual(boots.getRarity(),Rarity.UNCOMMON,"Void armor must remain uncommon");
        h.assertTrue(BossGear.VOID_BOOTS.get().isValidRepairItem(boots,new ItemStack(ingot())),"Void boots must repair with void ingots");
        h.assertFalse(BossGear.VOID_BOOTS.get().isValidRepairItem(boots,new ItemStack(Items.IRON_INGOT)),"Void boots must reject iron repair");
        for(var path:List.of("foot_armor","enchantable/foot_armor","enchantable/armor","enchantable/durability"))h.assertTrue(boots.is(tag(path)),"Void boots missing tag "+path);
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void toolsSapOnLeftClickButSwordOnlyOnHit(GameTestHelper h){
        var player=GameTestPlayers.create(h);var target=h.spawn(EntityType.COW,new BlockPos(5,2,5));
        for(var item:tools()){
            var stack=new ItemStack(item);player.setItemInHand(InteractionHand.MAIN_HAND,stack);target.removeEffect(MobEffects.WEAKNESS);
            h.assertFalse(item.onLeftClickEntity(stack,player,target),"Void ability must preserve ordinary melee");
            if(item==BossGear.VOID_SWORD.get()){
                h.assertFalse(target.hasEffect(MobEffects.WEAKNESS),"Sword must wait for a successful hit");
                item.hurtEnemy(stack,target,player);h.assertValueEqual(target.getEffect(MobEffects.WEAKNESS).getDuration(),60,"Sword must sap for three seconds");
            }else{
                h.assertTrue(target.hasEffect(MobEffects.WEAKNESS),"Tool failed to sap on left click: "+item);
                h.assertValueEqual(target.getEffect(MobEffects.WEAKNESS).getDuration(),80,"Tool must sap for four seconds");
                target.removeEffect(MobEffects.WEAKNESS);item.hurtEnemy(stack,target,player);
                h.assertFalse(target.hasEffect(MobEffects.WEAKNESS),"Tool must not add a separate successful-hit effect");
            }
            h.assertFalse(target.hasEffect(MobEffects.HUNGER),"Ordinary void gear must not gain crimson hunger");
        }
        target.discard();h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void allVoidSappingRespectsServerPvp(GameTestHelper h){
        // NeoForge's ordinary FakePlayer always vetoes player combat. This fixture permits
        // the team check so the test specifically exercises the independent server PvP flag.
        var player=new net.neoforged.neoforge.common.util.FakePlayer(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"tc-void-pvp")){
            @Override public boolean canHarmPlayer(net.minecraft.world.entity.player.Player target){return true;}
        };
        var target=GameTestPlayers.create(h);var server=h.getLevel().getServer();boolean previous=server.isPvpAllowed();
        try{
            for(var item:tools()){
                var stack=new ItemStack(item);target.removeEffect(MobEffects.WEAKNESS);server.setPvpAllowed(false);
                item.onLeftClickEntity(stack,player,target);item.hurtEnemy(stack,target,player);
                h.assertFalse(target.hasEffect(MobEffects.WEAKNESS),"Void gear bypassed disabled PvP: "+item);
                server.setPvpAllowed(true);item.onLeftClickEntity(stack,player,target);item.hurtEnemy(stack,target,player);
                h.assertTrue(target.hasEffect(MobEffects.WEAKNESS),"Enabled PvP incorrectly blocks void sapping: "+item);
            }
        }finally{server.setPvpAllowed(previous);target.discard();}
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void selfRepairTimingWornArmorAndSaveState(GameTestHelper h){
        var player=GameTestPlayers.create(h);var level=h.getLevel();var gear=new ArrayList<>(tools());gear.add(BossGear.VOID_BOOTS.get());
        for(var item:gear){
            var stack=new ItemStack(item);stack.setDamageValue(7);player.tickCount=19;item.inventoryTick(stack,level,player,0,false);
            h.assertValueEqual(stack.getDamageValue(),7,"Self repair ran between second boundaries");
            player.tickCount=20;item.inventoryTick(stack,level,player,0,false);h.assertValueEqual(stack.getDamageValue(),6,"Carried void gear must repair exactly one point");
            var dropped=new ItemEntity(level,0,0,0,stack);dropped.tickCount=20;item.inventoryTick(stack,level,dropped,0,false);
            h.assertValueEqual(stack.getDamageValue(),6,"Dropped gear must not self repair");
            var loaded=ItemStack.parseOptional(level.registryAccess(),(CompoundTag)stack.save(level.registryAccess()));
            h.assertTrue(loaded.is(item),"Void item identity failed save/load");h.assertValueEqual(loaded.getDamageValue(),6,"Repair state failed save/load");
            stack.setDamageValue(1);item.inventoryTick(stack,level,player,0,false);item.inventoryTick(stack,level,player,0,false);
            h.assertValueEqual(stack.getDamageValue(),0,"Repeated repair must stop at undamaged");
        }
        var boots=new ItemStack(BossGear.VOID_BOOTS.get());boots.setDamageValue(7);player.setItemSlot(EquipmentSlot.FEET,boots);
        player.tickCount=20;player.getInventory().tick();
        h.assertValueEqual(boots.getDamageValue(),5,"Worn source armor receives inventory repair plus armor repair");
        player.setItemSlot(EquipmentSlot.FEET,ItemStack.EMPTY);player.getInventory().setItem(4,boots);player.tickCount=40;player.getInventory().tick();
        h.assertValueEqual(boots.getDamageValue(),4,"Unequipped boots must return to one point of repair");
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void voidToolsRetainMiningAndSingleBlockUtility(GameTestHelper h){
        var player=GameTestPlayers.create(h);var level=h.getLevel();var pos=h.absolutePos(new BlockPos(5,2,5));
        var pick=new ItemStack(InfusionCraftingContent.VOID_PICK.get());
        h.assertTrue(pick.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()),"Original level-four void pick must harvest obsidian");
        h.assertValueEqual(pick.getDestroySpeed(Blocks.STONE.defaultBlockState()),8f,"Void pick mining speed changed");
        h.assertValueEqual(new ItemStack(InfusionCraftingContent.VOID_AXE.get()).getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()),8f,"Void axe lacks axe mining behavior");
        h.assertValueEqual(new ItemStack(InfusionCraftingContent.VOID_SHOVEL.get()).getDestroySpeed(Blocks.DIRT.defaultBlockState()),8f,"Void shovel lacks shovel mining behavior");
        var hoe=new ItemStack(InfusionCraftingContent.VOID_HOE.get());player.setItemInHand(InteractionHand.MAIN_HAND,hoe);
        level.setBlockAndUpdate(pos,Blocks.DIRT.defaultBlockState());level.setBlockAndUpdate(pos.east(),Blocks.DIRT.defaultBlockState());
        InfusionCraftingContent.VOID_HOE.get().useOn(context(player,pos));
        h.assertTrue(level.getBlockState(pos).is(Blocks.FARMLAND),"Void hoe failed to till soil");
        h.assertTrue(level.getBlockState(pos.east()).is(Blocks.DIRT),"Void hoe must not gain elemental area tilling");
        h.assertValueEqual(hoe.getDamageValue(),1,"Ordinary tilling must cost one durability");
        var axe=new ItemStack(InfusionCraftingContent.VOID_AXE.get());player.setItemInHand(InteractionHand.MAIN_HAND,axe);
        level.setBlockAndUpdate(pos,Blocks.OAK_LOG.defaultBlockState());InfusionCraftingContent.VOID_AXE.get().useOn(context(player,pos));
        h.assertTrue(level.getBlockState(pos).is(Blocks.STRIPPED_OAK_LOG),"Void axe must retain modern vanilla axe actions");
        h.assertValueEqual(axe.getDamageValue(),1,"Axe utility must cost ordinary durability");h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=80)
    public static void sixOriginalRecipesCraftAndPayAtVanillaTable(GameTestHelper h){
        var fixtures=Map.of("void_pick",List.of("III"," S "," S "),"void_shovel",List.of("I","S","S"),
                "void_axe",List.of("II","SI","S "),"void_hoe",List.of("II","S ","S "),
                "void_sword",List.of("I","I","S"),"void_boots",List.of("I I","I I"));
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(5,2,5));level.setBlockAndUpdate(pos,Blocks.CRAFTING_TABLE.defaultBlockState());
        var player=GameTestPlayers.create(h);player.setPos(Vec3.atCenterOf(pos.above()));
        for(var fixture:fixtures.entrySet()){
            var id=ResourceLocation.fromNamespaceAndPath("thaumcraft",fixture.getKey());var value=level.getRecipeManager().byKey(id).orElseThrow().value();
            h.assertTrue(value instanceof ShapedRecipe,"Void equipment must use ordinary shaped crafting: "+id);var recipe=(ShapedRecipe)value;
            var pattern=fixture.getValue();int width=pattern.getFirst().length(),height=pattern.size();
            for(boolean mirror:List.of(false,true)){
                var input=new ArrayList<ItemStack>();
                for(var row:pattern)for(int x=0;x<width;x++)input.add(ingredient(row.charAt(mirror?width-1-x:x),1));
                h.assertTrue(recipe.matches(CraftingInput.of(width,height,input),level),"Original source pattern failed: "+id);
                var wrong=new ArrayList<>(input);for(int i=0;i<wrong.size();i++)if(wrong.get(i).is(ingot())){wrong.set(i,new ItemStack(Items.IRON_INGOT));break;}
                h.assertFalse(recipe.matches(CraftingInput.of(width,height,wrong),level),"Recipe accepted iron instead of void metal: "+id);
                player.getInventory().clearContent();var menu=new CraftingMenu(1,player.getInventory(),ContainerLevelAccess.create(level,pos));
                player.containerMenu=menu;
                // Offset the small patterns to the bottom right, exercising normalization in the real menu.
                for(int y=0;y<height;y++)for(int x=0;x<width;x++)menu.getSlot(1+(3-width)+x+((3-height)+y)*3).set(input.get(x+y*width).copyWithCount(2));
                menu.slotsChanged(menu.getSlot(1).container);var expected=BuiltInRegistries.ITEM.get(id);
                h.assertTrue(menu.getSlot(0).getItem().is(expected),"Vanilla crafting table failed to expose "+id);
                menu.clicked(0,0,ClickType.PICKUP,player);
                h.assertTrue(menu.getCarried().is(expected)&&menu.getCarried().getCount()==1,"Crafting did not produce exactly one "+id);
                for(int y=0;y<height;y++)for(int x=0;x<width;x++){
                    var original=input.get(x+y*width);var remaining=menu.getSlot(1+(3-width)+x+((3-height)+y)*3).getItem();
                    h.assertTrue(original.isEmpty()?remaining.isEmpty():remaining.is(original.getItem())&&remaining.getCount()==1,"Crafting failed to consume exactly one input for "+id);
                }
                player.containerMenu=player.inventoryMenu;
            }
        }
        h.succeed();
    }
    private static ItemStack ingredient(char key,int count){return key=='I'?new ItemStack(ingot(),count):key=='S'?new ItemStack(Items.STICK,count):ItemStack.EMPTY;}
    private static void assertAttack(GameTestHelper h,Item item,double damage,double speed){
        var stack=new ItemStack(item);h.assertTrue(Math.abs(attribute(stack,Attributes.ATTACK_DAMAGE,1)-damage)<.00001,"Source attack damage changed: "+item);
        h.assertTrue(Math.abs(attribute(stack,Attributes.ATTACK_SPEED,4)-speed)<.00001,"Source attack speed changed: "+item);
    }
    private static double attribute(ItemStack stack,Holder<Attribute> attribute,double base){
        for(var entry:stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY).modifiers())if(entry.attribute().equals(attribute))base+=entry.modifier().amount();
        return base;
    }
    private static UseOnContext context(net.minecraft.world.entity.player.Player player,BlockPos pos){return new UseOnContext(player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));}
    private VoidToolGameTests(){}
}
