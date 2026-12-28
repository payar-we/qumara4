package com.qumara.mod.entity;

import com.qumara.mod.Qumara;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Circulo rojo de aviso en el suelo (frutas y zombies). */
public class ZonaEntity extends Entity {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(ZonaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(ZonaEntity.class, EntityDataSerializers.INT);

    public ZonaEntity(EntityType<? extends ZonaEntity> type, Level level) { super(type, level); }

    public static void spawn(Level level, double x, double y, double z, float radius, int life) {
        ZonaEntity zone = new ZonaEntity(Qumara.ZONA, level);
        zone.setPos(x, y, z);
        zone.entityData.set(RADIUS, radius);
        zone.entityData.set(LIFE, life);
        level.addFreshEntity(zone);
    }

    public float radius() { return entityData.get(RADIUS); }
    public int life() { return entityData.get(LIFE); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= life()) discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 2f);
        builder.define(LIFE, 30);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) { }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) { }
}
