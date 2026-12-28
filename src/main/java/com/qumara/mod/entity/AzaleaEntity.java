package com.qumara.mod.entity;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;

public class AzaleaEntity extends Zombie implements Animated {
    public AzaleaEntity(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Zombie.createAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    private int rising;

    /** Empieza enterrado y sale del suelo en 30 ticks. */
    public void rise() {
        rising = 30;
        noPhysics = true;
        setNoAi(true);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || rising <= 0) return;
        noPhysics = true;
        setPos(getX(), getY() + 2.0 / 30, getZ());
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
                getX(), Math.ceil(getY()), getZ(), 6, 0.4, 0.1, 0.4, 0);
        if (--rising == 0) {
            noPhysics = false;
            setNoAi(false);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Rise", rising);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        rising = tag.getInt("Rise");
    }

    @Override
    protected boolean isSunSensitive() { return false; }

    @Override
    protected boolean convertsInWater() { return false; }
}
