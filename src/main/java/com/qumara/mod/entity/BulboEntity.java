package com.qumara.mod.entity;

import com.qumara.mod.Qumara;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Bulbo dormido: cuando un jugador se acerca, tiembla y sale Qumara. */
public class BulboEntity extends Mob implements Animated {
    private int waking;

    public BulboEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public String animName() { return "capullo"; }

    @Override
    public float animSeconds(float partialTick) { return (tickCount + partialTick) / 20f; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        if (waking == 0 && tickCount > 40) {
            boolean near = !level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(9),
                    EntitySelector.NO_SPECTATORS).isEmpty();
            if (near) {
                waking = 1;
                playSound(SoundEvents.RAVAGER_ROAR, 2.0f, 0.4f);
            }
        } else if (waking > 0) {
            waking++;
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + 1.5, getZ(), 15, 1.5, 1, 1.5, 0);
            if (waking >= 40) {
                QumaraEntity boss = Qumara.BOSS.create(level);
                if (boss != null) {
                    boss.moveTo(getX(), getY(), getZ(), getYRot(), 0);
                    level.addFreshEntity(boss);
                }
                discard();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypes.GENERIC_KILL) && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() { return false; }
}
