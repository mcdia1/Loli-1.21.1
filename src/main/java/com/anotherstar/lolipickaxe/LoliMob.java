package com.anotherstar.lolipickaxe;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class LoliMob extends PathfinderMob {
    LoliMob(EntityType<? extends LoliMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, .7));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true,
            living -> Settings.AGGRESSIVE.get() && !living.getMainHandItem().is(LoliPickaxe.DISPEL.get())));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, true, living -> living instanceof Enemy));
    }

    @Override public void aiStep() {
        super.aiStep();
        var target = getTarget();
        if (!level().isClientSide && tickCount % 20 == 0) {
            var speed = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(Settings.SPEED.get());
        }
        if (!level().isClientSide && Settings.TELEPORT.get() && target != null && tickCount % 40 == 0 && distanceToSqr(target) > 144)
            randomTeleport(target.getX()+2, target.getY()+1, target.getZ(), true);
    }
}
