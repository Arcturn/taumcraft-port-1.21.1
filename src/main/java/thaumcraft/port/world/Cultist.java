package thaumcraft.port.world;

import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.Difficulty;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import thaumcraft.port.boss.BossGear;
import thaumcraft.port.mob.MobArmor;

/** Portal cultists wear and drop the same equipment that players can recover from the encounter. */
public final class Cultist extends Monster implements RangedAttackMob {
    public Cultist(EntityType<? extends Cultist> type,Level l){
        super(type,l);xpReward=10;
        for(var slot:java.util.List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET))setDropChance(slot,.05f);
    }
    public boolean cleric(){return getType()==WorldEntities.CLERIC.get();}
    public static AttributeSupplier.Builder attributes(boolean cleric){return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,cleric?24:30).add(Attributes.ATTACK_DAMAGE,4).add(Attributes.FOLLOW_RANGE,32).add(Attributes.MOVEMENT_SPEED,.3);}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        if(cleric())goalSelector.addGoal(2,new RangedAttackGoal(this,1,20,40,24));
        goalSelector.addGoal(3,new MeleeAttackGoal(this,1,false));goalSelector.addGoal(5,new OpenDoorGoal(this,true));
        goalSelector.addGoal(7,new WaterAvoidingRandomStrollGoal(this,.8));goalSelector.addGoal(8,new LookAtPlayerGoal(this,Player.class,8));goalSelector.addGoal(8,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this).setAlertOthers());targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
        targetSelector.addGoal(4,new NearestAttackableTargetGoal<>(this,AbstractIllager.class,true));
    }
    @Override protected void populateDefaultEquipmentSlots(RandomSource random,DifficultyInstance difficulty){
        if(cleric()){
            setItemSlot(EquipmentSlot.HEAD,new ItemStack(BossGear.ROBE_HELM.get()));
            setItemSlot(EquipmentSlot.CHEST,new ItemStack(BossGear.ROBE_CHEST.get()));
            setItemSlot(EquipmentSlot.LEGS,new ItemStack(BossGear.ROBE_LEGS.get()));
            if(random.nextFloat()<(level().getDifficulty()==Difficulty.HARD?.3f:.1f))setItemSlot(EquipmentSlot.FEET,new ItemStack(BossGear.CRIMSON_BOOTS.get()));
        }else{
            setItemSlot(EquipmentSlot.HEAD,new ItemStack(MobArmor.HELM.get()));
            setItemSlot(EquipmentSlot.CHEST,new ItemStack(MobArmor.CHEST.get()));
            setItemSlot(EquipmentSlot.LEGS,new ItemStack(MobArmor.LEGS.get()));
            setItemSlot(EquipmentSlot.FEET,new ItemStack(BossGear.CRIMSON_BOOTS.get()));
            if(random.nextFloat()<(level().getDifficulty()==Difficulty.HARD?.05f:.01f)){
                if(random.nextInt(5)==0){
                    setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(BossGear.VOID_SWORD.get()));
                    setItemSlot(EquipmentSlot.HEAD,new ItemStack(BossGear.ROBE_HELM.get()));
                }else{
                    setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("thaumcraft:thaumium_sword"))));
                    if(random.nextBoolean())setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
                }
            }else setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_SWORD));
        }
    }
    @Override protected void populateDefaultEquipmentEnchantments(ServerLevelAccessor level,RandomSource random,DifficultyInstance difficulty){
        float special=difficulty.getSpecialMultiplier();
        if(!cleric()&&!getMainHandItem().isEmpty()&&random.nextFloat()<.25f*special){
            var enchantments=level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).get(net.minecraft.tags.EnchantmentTags.ON_RANDOM_LOOT);
            setItemSlot(EquipmentSlot.MAINHAND,EnchantmentHelper.enchantItem(random,getMainHandItem(),(int)(5+special*random.nextInt(18)),level.registryAccess(),enchantments));
        }
    }
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor l,DifficultyInstance d,MobSpawnType reason,SpawnGroupData data){
        populateDefaultEquipmentSlots(random,d);populateDefaultEquipmentEnchantments(l,random,d);
        var result=super.finalizeSpawn(l,d,reason,data);
        if(getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation nav)nav.setCanOpenDoors(true);
        return result;
    }
    @Override public void performRangedAttack(LivingEntity target,float power){
        if(random.nextFloat()>.66){
            var orb=WorldEntities.ORB.get().create(level());if(orb==null)return;orb.setOwner(this);orb.target(target);
            orb.setPos(getEyePosition());orb.setDeltaMovement(target.getEyePosition().subtract(getEyePosition()).normalize().scale(.66));level().addFreshEntity(orb);
        }else for(int i=0;i<3;i++){
            var delta=target.getEyePosition().subtract(getEyePosition()).add(random.nextGaussian()*Math.sqrt(power)*.5,0,random.nextGaussian()*Math.sqrt(power)*.5);
            var fireball=new SmallFireball(level(),this,delta.normalize());fireball.setPos(getX(),getY()+getBbHeight()*.5+.5,getZ());level().addFreshEntity(fireball);
        }
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }
}
