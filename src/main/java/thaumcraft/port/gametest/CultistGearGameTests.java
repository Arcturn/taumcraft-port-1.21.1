package thaumcraft.port.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.port.boss.BossGear;
import thaumcraft.port.aspect.Aspect;
import thaumcraft.port.aspect.RecipeAspects;
import thaumcraft.port.content.RevealingEquipment;
import thaumcraft.port.infusion.armor.InfusionEquipmentEvents;
import thaumcraft.port.mob.MobArmor;
import thaumcraft.port.world.Cultist;
import thaumcraft.port.world.WorldEntities;

@GameTestHolder("thaumcraft")
@PrefixGameTestTemplate(false)
public final class CultistGearGameTests {
    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void crimsonRobesKeepOriginalAspectsAndAcceptArmorEnchantments(GameTestHelper h){
        var robes=List.of(BossGear.ROBE_HELM.get(),BossGear.ROBE_CHEST.get(),BossGear.ROBE_LEGS.get());
        var leather=List.of(Items.LEATHER_HELMET,Items.LEATHER_CHESTPLATE,Items.LEATHER_LEGGINGS);
        int[] protection={8,20,16};
        var enchantments=h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for(int i=0;i<robes.size();i++){
            var stack=new ItemStack(robes.get(i));
            var expected=new java.util.EnumMap<Aspect,Integer>(Aspect.class);
            expected.putAll(RecipeAspects.get(new ItemStack(leather.get(i)),h.getLevel()));
            expected.merge(Aspect.MAGIC,5,Integer::sum);expected.merge(Aspect.ELDRITCH,5,Integer::sum);
            expected.merge(Aspect.PROTECT,protection[i],Math::max);
            h.assertValueEqual(RecipeAspects.get(stack,h.getLevel()),expected,"Crimson robes must keep leather aspects plus five magic and eldritch, with their own armor protection bonus");
            for(var key:List.of(Enchantments.PROTECTION,Enchantments.UNBREAKING,Enchantments.MENDING))
                h.assertTrue(enchantments.getOrThrow(key).value().canEnchant(stack),"Crimson robe cannot receive "+key.location());
        }
        h.assertTrue(enchantments.getOrThrow(Enchantments.RESPIRATION).value().canEnchant(new ItemStack(BossGear.ROBE_HELM.get())),"Crimson hood cannot receive helmet enchantments");
        h.assertFalse(enchantments.getOrThrow(Enchantments.RESPIRATION).value().canEnchant(new ItemStack(BossGear.ROBE_CHEST.get())),"Crimson chest robe accepted a helmet-only enchantment");
        h.succeed();
    }
    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void crimsonRobesKeepOriginalStatsAndPlayerDiscount(GameTestHelper h){
        var player=GameTestPlayers.create(h);
        var robes=List.of(BossGear.ROBE_HELM.get(),BossGear.ROBE_CHEST.get(),BossGear.ROBE_LEGS.get());
        int[] durability={187,272,255},defense={2,5,4};
        for(int i=0;i<robes.size();i++){
            var item=robes.get(i);var stack=new ItemStack(item);
            h.assertValueEqual(stack.getMaxDamage(),durability[i],"Crimson robe durability");
            h.assertValueEqual(item.getDefense(),defense[i],"Crimson robe armor");
            h.assertValueEqual(item.getEnchantmentValue(),13,"Crimson robe enchantability");
            h.assertValueEqual(item.getToughness(),0f,"Crimson robe toughness");
            h.assertValueEqual(stack.getRarity(),Rarity.UNCOMMON,"Crimson robe rarity");
            h.assertTrue(item.isValidRepairItem(stack,new ItemStack(Items.IRON_INGOT)),"Crimson robes must repair with iron");
            h.assertFalse(item.isValidRepairItem(stack,new ItemStack(Items.LEATHER)),"Crimson robes must not gain leather repair");
            player.setItemSlot(item.getEquipmentSlot(),stack);
        }
        player.setItemSlot(EquipmentSlot.FEET,new ItemStack(BossGear.CRIMSON_BOOTS.get()));
        h.assertValueEqual(RevealingEquipment.discountedVis(100,player),96,"Full crimson robes and boots must save four percent vis");
        h.assertValueEqual(InfusionEquipmentEvents.gearWarp(player),4,"Full crimson robes and boots must add four gear warp");
        var chest=player.getItemBySlot(EquipmentSlot.CHEST);chest.setDamageValue(20);player.tickCount=20;
        chest.getItem().inventoryTick(chest,h.getLevel(),player,0,false);
        h.assertValueEqual(chest.getDamageValue(),20,"Crimson robes must not inherit void-robe self repair");
        player.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);player.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.LEGS,ItemStack.EMPTY);player.setItemSlot(EquipmentSlot.FEET,ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.MAINHAND,chest);
        h.assertValueEqual(RevealingEquipment.discountedVis(100,player),100,"Carried robes must not save vis");
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void cultistsSpawnWithSourceEquipmentAndPersistFivePercentArmorDrops(GameTestHelper h){
        var cleric=spawn(h,true,seedFor(h,false,0));
        var knight=spawn(h,false,seedFor(h,false,0));
        h.assertTrue(cleric.getItemBySlot(EquipmentSlot.HEAD).is(BossGear.ROBE_HELM.get())
                &&cleric.getItemBySlot(EquipmentSlot.CHEST).is(BossGear.ROBE_CHEST.get())
                &&cleric.getItemBySlot(EquipmentSlot.LEGS).is(BossGear.ROBE_LEGS.get()),"Cleric lacks its original robes");
        h.assertTrue(cleric.getItemBySlot(EquipmentSlot.FEET).isEmpty()&&cleric.getMainHandItem().isEmpty(),"Ordinary cleric gained boots or a weapon");
        h.assertTrue(knight.getItemBySlot(EquipmentSlot.HEAD).is(MobArmor.HELM.get())
                &&knight.getItemBySlot(EquipmentSlot.CHEST).is(MobArmor.CHEST.get())
                &&knight.getItemBySlot(EquipmentSlot.LEGS).is(MobArmor.LEGS.get())
                &&knight.getItemBySlot(EquipmentSlot.FEET).is(BossGear.CRIMSON_BOOTS.get())
                &&knight.getMainHandItem().is(Items.IRON_SWORD),"Knight lacks its original plate, boots, and iron sword");
        for(var cultist:List.of(cleric,knight)){
            cultist.getItemBySlot(EquipmentSlot.CHEST).setDamageValue(29);
            var saved=new CompoundTag();cultist.addAdditionalSaveData(saved);
            var chances=saved.getList("ArmorDropChances",Tag.TAG_FLOAT);
            h.assertValueEqual(chances.size(),4,"Armor drop chances missing from save");
            for(int i=0;i<4;i++)h.assertValueEqual(chances.getFloat(i),.05f,"Original armor drop chance must be five percent");
            h.assertValueEqual(saved.getList("HandDropChances",Tag.TAG_FLOAT).getFloat(0),.085f,"Knight weapon drop chance must retain the vanilla default");
            var loaded=(cultist.cleric()?WorldEntities.CLERIC:WorldEntities.KNIGHT).get().create(h.getLevel());
            loaded.readAdditionalSaveData(saved);
            h.assertTrue(ItemStack.matches(loaded.getItemBySlot(EquipmentSlot.CHEST),cultist.getItemBySlot(EquipmentSlot.CHEST)),"Crimson equipment or durability changed on reload");
        }
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void rareKnightLoadoutsAndClericBootsFollowOriginalRolls(GameTestHelper h){
        var voidKnight=spawn(h,false,seedFor(h,true,1));
        var thaumiumKnight=spawn(h,false,seedFor(h,true,2));
        h.assertTrue(voidKnight.getMainHandItem().is(BossGear.VOID_SWORD.get())&&voidKnight.getItemBySlot(EquipmentSlot.HEAD).is(BossGear.ROBE_HELM.get()),"Rare void-sword knight must wear the crimson hood");
        h.assertTrue(thaumiumKnight.getMainHandItem().is(BuiltInRegistries.ITEM.get(ResourceLocation.parse("thaumcraft:thaumium_sword"))),"Rare knight must carry a real thaumium sword");
        h.assertTrue(thaumiumKnight.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),"Selected thaumium knight roll must remove the helmet");
        var bootedCleric=spawn(h,true,seedFor(h,true,0));
        h.assertTrue(bootedCleric.getItemBySlot(EquipmentSlot.FEET).is(BossGear.CRIMSON_BOOTS.get()),"Cleric's successful boot roll must equip crimson boots");
        h.succeed();
    }

    @GameTest(template="elemental_tools_empty",timeoutTicks=40)
    public static void wornCrimsonRobesBecomeRealPlayerLoot(GameTestHelper h){
        var cleric=spawn(h,true,seedFor(h,true,0));
        cleric.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(new BlockPos(3,3,3))));
        var area=cleric.getBoundingBox().inflate(2);
        h.getLevel().getEntitiesOfClass(ItemEntity.class,area).forEach(Entity::discard);
        // Force the vanilla equipment-drop branch while testing the actual death/drop integration.
        for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET))cleric.setDropChance(slot,2);
        cleric.setHealth(0);cleric.die(h.getLevel().damageSources().genericKill());
        var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,area);
        for(var item:List.of(BossGear.ROBE_HELM.get(),BossGear.ROBE_CHEST.get(),BossGear.ROBE_LEGS.get(),BossGear.CRIMSON_BOOTS.get()))
            h.assertValueEqual(drops.stream().filter(drop->drop.getItem().is(item)).mapToInt(drop->drop.getItem().getCount()).sum(),1,"Cultist death must drop the worn crimson equipment");
        drops.forEach(Entity::discard);h.succeed();
    }

    private static Cultist spawn(GameTestHelper h,boolean cleric,long seed){
        var cultist=(cleric?WorldEntities.CLERIC:WorldEntities.KNIGHT).get().create(h.getLevel());
        cultist.setNoAi(true);cultist.setNoGravity(true);cultist.getRandom().setSeed(seed);
        cultist.finalizeSpawn(h.getLevel(),h.getLevel().getCurrentDifficultyAt(h.absolutePos(BlockPos.ZERO)),MobSpawnType.SPAWN_EGG,null);
        return cultist;
    }
    /** Find stable seeds for actual spawn rolls without changing shared world difficulty. */
    private static long seedFor(GameTestHelper h,boolean rare,int kind){
        float chance=h.getLevel().getDifficulty()==Difficulty.HARD?.05f:.01f;
        float boots=h.getLevel().getDifficulty()==Difficulty.HARD?.3f:.1f;
        for(long seed=0;seed<100000;seed++){
            var random=RandomSource.create(seed);float roll=random.nextFloat();
            if(!rare&&roll>=boots)return seed;
            if(rare&&kind==0&&roll<boots)return seed;
            if(rare&&kind!=0&&roll<chance){int sword=random.nextInt(5);if(kind==1&&sword==0||kind==2&&sword!=0&&random.nextBoolean())return seed;}
        }
        throw new IllegalStateException("No deterministic cultist loadout seed");
    }
    private CultistGearGameTests(){}
}
