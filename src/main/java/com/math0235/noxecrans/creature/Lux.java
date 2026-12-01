package com.math0235.noxecrans.creature;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * LUX : le compagnon NØX.
 * Clic droit dessus = il devient ton ami. Ensuite il te suit partout, te défend contre les monstres,
 * clic droit = il s'assoit / repart, et tu le soignes avec de la nourriture.
 */
public class Lux extends TamableAnimal {
    public enum Mode { NONE, VENIR, FILM }
    public Mode mode = Mode.NONE;
    public java.util.UUID invocateur;
    public net.minecraft.core.BlockPos cible, regard;
    public boolean agressif = true;
    public int danse = 0;
    private int venirTicks = 0, toc = -1;

    public Lux(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        setCustomName(Component.literal("LUX"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.15, 6f, 2f));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                e -> isTame() && agressif && !(e instanceof Creeper)));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0f);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.has(DataComponents.FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level().isClientSide) return InteractionResult.CONSUME;
        if (!isTame()) {
            tame(player);
            navigation.stop();
            setTarget(null);
            level().broadcastEntityEvent(this, (byte) 7);
            player.displayClientMessage(Component.literal("§dLUX §fest maintenant ton compagnon ! Il te suivra partout."), true);
            return InteractionResult.SUCCESS;
        }
        if (!isOwnedBy(player)) return InteractionResult.PASS;
        var food = stack.get(DataComponents.FOOD);
        if (food != null && getHealth() < getMaxHealth()) {
            usePlayerItem(player, hand, stack);
            heal(Math.max(2f, food.nutrition() * 1.5f));
            level().broadcastEntityEvent(this, (byte) 7);
            return InteractionResult.SUCCESS;
        }
        boolean sit = !isOrderedToSit();
        setOrderedToSit(sit);
        setShiftKeyDown(sit);
        jumping = false;
        navigation.stop();
        setTarget(null);
        player.displayClientMessage(Component.literal(sit ? "§dLUX §fattend ici." : "§dLUX §fte suit."), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            setShiftKeyDown(isOrderedToSit());
            // Se soigne doucement tout seul
            if (tickCount % 80 == 0 && getHealth() < getMaxHealth()) heal(1f);
            if (danse > 0 && --danse == 0) LuxBrain.sync(this, -1);
            if (mode == Mode.VENIR) venir();
            if (mode == Mode.FILM && cible != null) {
                if (distanceToSqr(cible.getX() + 0.5, cible.getY(), cible.getZ() + 0.5) < 2.5) {
                    getNavigation().stop();
                    setOrderedToSit(true);
                    mode = Mode.NONE;
                } else if (tickCount % 20 == 0) {
                    getNavigation().moveTo(cible.getX() + 0.5, cible.getY(), cible.getZ() + 0.5, 1.1);
                }
            }
            if (isOrderedToSit() && regard != null) getLookControl().setLookAt(regard.getX() + 0.5, regard.getY() + 0.5, regard.getZ() + 0.5);
        }
    }

    /** Marche jusqu'à la personne qui l'a invoqué, puis toque. */
    private void venir() {
        Player p = invocateur == null ? null : level().getPlayerByUUID(invocateur);
        if (p == null) { mode = Mode.NONE; return; }
        venirTicks++;
        if (toc >= 0) {
            getNavigation().stop();
            getLookControl().setLookAt(p, 30f, 30f);
            if (toc == 0 || toc == 8 || toc == 16) {
                level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR,
                        net.minecraft.sounds.SoundSource.NEUTRAL, 0.35f, 1.7f);
                swing(InteractionHand.MAIN_HAND);
            }
            if (++toc > 30) {
                tame(p);
                setOrderedToSit(false);
                mode = Mode.NONE;
                invocateur = null;
                toc = -1;
                if (p instanceof net.minecraft.server.level.ServerPlayer sp) {
                    LuxBrain.say(sp, "*toc toc toc* C'est moi, LUX ! Ça va super, et toi ? Je reste avec toi maintenant.");
                    LuxBrain.say(sp, "Appuie sur §dF8§f pour me dire quoi faire (ou écris-moi sur le PC).");
                }
                level().broadcastEntityEvent(this, (byte) 7);
            }
            return;
        }
        double d = distanceTo(p);
        if (d < 2.8) { toc = 0; return; }
        if (venirTicks > 1200) {                     // perdu en route : il se rapproche
            teleportTo(p.getX() + 2, p.getY(), p.getZ() + 1);
            return;
        }
        if (venirTicks % 10 == 1) getNavigation().moveTo(p, d > 10 ? 1.25 : 1.0);
    }

    @Override
    public boolean wantsToAttack(net.minecraft.world.entity.LivingEntity target, net.minecraft.world.entity.LivingEntity owner) {
        return !(target instanceof Player) && !(target instanceof TamableAnimal t && t.isTame()) && !(target instanceof Creeper);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }
}
