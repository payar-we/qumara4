package com.qumara.mod.entity;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Pimpollo grande: 5 Pimpollos Florales lanzados lo revientan y Qumara pasa de fase. */
public class PimpolloEntity extends Mob implements Animated {
    private int fed;
    private int need = 5;
    private UUID boss;

    public PimpolloEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public void setBoss(UUID id, int hits) {
        boss = id;
        need = hits;
    }

    /** Lo llama el Pimpollo Floral al acertar. Aguanta mas cuantos mas jugadores revienta. */
    public void receive() {
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        fed++;
        level.broadcastDamageEvent(this, damageSources().generic());
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 2, getZ(), 3, 1, 1, 1, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 3, getZ(), 30, 1, 1, 1, 0.02);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0f, 1.1f);
        String icons = "■".repeat(Math.max(0, need - fed)) + "□".repeat(Math.min(need, fed));
        for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(32))) {
            p.displayClientMessage(Component.translatable("qumara.faltan", icons), true);
        }
        if (fed >= need) explode(level);
    }

    private void explode(ServerLevel level) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 2, 0.5, 0.5, 0.5, 0);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0f, 0.9f);
        if (boss != null && level.getEntity(boss) instanceof QumaraEntity qumara) qumara.budDestroyed();
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypes.GENERIC_KILL) && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Fed", fed);
        tag.putInt("Need", need);
        if (boss != null) tag.putUUID("Boss", boss);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fed = tag.getInt("Fed");
        need = Math.max(5, tag.getInt("Need"));
        if (tag.hasUUID("Boss")) boss = tag.getUUID("Boss");
    }
}
