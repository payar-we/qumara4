package com.qumara.mod.entity;

import com.qumara.mod.Qumara;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;

/** Fruta que lanza Qumara. Algunas dejan humo rosa que infecta. */
public class BombaEntity extends ThrowableProjectile implements Animated {
    public boolean infected;

    public BombaEntity(EntityType<? extends BombaEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) { }

    @Override
    protected double getDefaultGravity() { return 0.05; }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity instanceof Player && super.canHitEntity(entity);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 4, 0.8, 0.4, 0.8, 0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 1.5f, 1.3f);
        for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(2.5))) {
            p.hurt(damageSources().thrown(this, getOwner()), 12.0f);
        }
        if (infected) {
            AreaEffectCloud cloud = new AreaEffectCloud(level, getX(), getY(), getZ());
            cloud.setParticle(new DustParticleOptions(new Vector3f(1f, 0.35f, 0.7f), 2.5f));
            cloud.setRadius(3.0f);
            cloud.setWaitTime(0);
            cloud.setDuration(120);
            cloud.addEffect(new MobEffectInstance(Qumara.INFECCION, -1));
            level.addFreshEntity(cloud);
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Infected", infected);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        infected = tag.getBoolean("Infected");
    }
}
