package com.math0235.noxecrans.creature;

import com.math0235.noxecrans.NoxEcrans;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Tortue : lente et tranquille. Elle rentre dans sa carapace si on la tape ou si on court près d'elle. */
public class Tortue extends Animal implements NoxAnimated {
    private static final EntityDataAccessor<Boolean> CACHEE = SynchedEntityData.defineId(Tortue.class, EntityDataSerializers.BOOLEAN);
    private int cacheTicks = 0;
    private int baille = 0;

    public Tortue(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CACHEE, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.MELON_SLICE) || stack.is(Items.DANDELION) || stack.is(Items.SEAGRASS);
    }

    public boolean isCachee() {
        return entityData.get(CACHEE);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (baille > 0) baille--;
            else if (!isCachee() && random.nextInt(900) == 0) baille = 80;
            return;
        }
        Player p = level().getNearestPlayer(this, 4.0);
        if (p != null && p.isSprinting()) cacheTicks = Math.max(cacheTicks, 80);
        if (cacheTicks > 0) {
            cacheTicks--;
            navigation.stop();
        }
        entityData.set(CACHEE, cacheTicks > 0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide) cacheTicks = 140;
        // Dans sa carapace, elle encaisse beaucoup mieux
        return super.hurt(source, isCachee() ? amount * 0.3f : amount);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return NoxEcrans.TORTUE.create(level);
    }

    @Override
    public String animation(float pt) {
        if (isCachee()) return "sit";
        float s = walkAnimation.speed(pt);
        if (s > 0.3f) return "run";
        if (s > 0.02f) return "walk";
        return baille > 0 ? "yawn" : "idle";
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }
}
