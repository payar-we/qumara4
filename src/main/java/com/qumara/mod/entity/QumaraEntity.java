package com.qumara.mod.entity;

import com.qumara.mod.Qumara;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class QumaraEntity extends Monster implements Animated {
    public static final int INTRO = 0, IDLE = 1, SWEEP = 2, THROW = 3, SUMMON = 4, GRAB = 5;
    public static final int PRESSES = 20;
    public static final int INTRO_TICKS = 280;
    public static final int SWEEP_HIT = 40;
    public static final float SWEEP_RADIUS = 20.0f;

    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(QumaraEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> HELD =
            SynchedEntityData.defineId(QumaraEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PRESS =
            SynchedEntityData.defineId(QumaraEntity.class, EntityDataSerializers.INT);
    private int budsLeft;

    public int stateTicks;
    private int cooldown = 40;
    private int turn;
    private int phase;
    private boolean locked;
    private final List<Vec3> spawns = new ArrayList<>();
    private final ServerBossEvent bar = new ServerBossEvent(
            Component.translatable("entity.qumara.qumara"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);

    public QumaraEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 200;
        setPersistenceRequired();
        bar.setVisible(false); // se usa la barra propia (BossHud)
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 900.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, INTRO);
        builder.define(HELD, -1);
        builder.define(PRESS, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key) && level().isClientSide) stateTicks = 0;
    }

    public int state() { return entityData.get(STATE); }

    private void setState(int state) {
        entityData.set(STATE, state);
        entityData.set(HELD, -1);
        entityData.set(PRESS, 0);
        stateTicks = 0;
    }

    public int held() { return entityData.get(HELD); }
    public int presses() { return entityData.get(PRESS); }

    public void press(Player player) {
        if (state() != GRAB || held() != player.getId()) return;
        entityData.set(PRESS, presses() + 1);
        if (presses() >= PRESSES) rest();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        stateTicks++;
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (level().isClientSide || !isAlive()) return;
        ServerLevel level = (ServerLevel) level();
        bar.setProgress(getHealth() / getMaxHealth());

        List<Player> players = level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(64),
                p -> p.isAlive() && EntitySelector.NO_SPECTATORS.test(p));
        Player target = null;
        for (Player p : players) {
            if (target == null || distanceToSqr(p) < distanceToSqr(target)) target = p;
        }
        if (target != null && state() != SWEEP) face(target);

        switch (state()) {
            case INTRO -> {
                if (stateTicks == 60 || stateTicks == 200) playSound(SoundEvents.RAVAGER_ROAR, 3.0f, 0.6f);
                if (stateTicks % 10 == 0) {
                    level.sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + 3, getZ(), 60, 3, 2, 3, 0);
                }
                if (stateTicks >= INTRO_TICKS) {
                    setState(IDLE);
                    spawnBulbs(level);
                    for (Player p : players) p.displayClientMessage(Component.translatable("qumara.aviso"), false);
                }
            }
            case IDLE -> {
                if (!locked && target != null && --cooldown <= 0) chooseAttack(target);
            }
            case SWEEP -> {
                if (stateTicks == SWEEP_HIT) sweep(level);
                if (stateTicks >= 60) rest();
            }
            case THROW -> {
                if (stateTicks == 14 && target != null) throwBombs(level, target);
                if (stateTicks >= (phase >= 3 ? 18 : 30)) rest();
            }
            case GRAB -> {
                if (target == null) rest();
                else if (stateTicks >= 160) {
                    setState(SWEEP);
                    playSound(SoundEvents.RAVAGER_ROAR, 3.0f, 0.8f);
                }
            }
            case SUMMON -> {
                if (stateTicks == 1) markSpawns(level, target);
                if (stateTicks == 40) summon(level);
                if (stateTicks >= 70) rest();
            }
            default -> setState(IDLE);
        }
        if (tickCount % 10 == 0) {
            for (BulbaEntity b : level.getEntitiesOfClass(BulbaEntity.class, getBoundingBox().inflate(64))) b.setClosed(locked);
        }
        if (locked && tickCount % 20 == 0) tickBud(level);
    }

    private void face(Player target) {
        float yaw = (float) (Math.atan2(target.getZ() - getZ(), target.getX() - getX()) * 180.0 / Math.PI) - 90.0f;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void chooseAttack(Player target) {
        turn++;
        if (phase >= 3) {
            // Fase final: se vuelve loco y casi solo dispara
            setState(turn % 6 == 0 ? SWEEP : THROW);
        } else if (turn % 5 == 2) {
            setState(GRAB);
            entityData.set(HELD, target.getId());
            playSound(SoundEvents.RAVAGER_ROAR, 3.0f, 1.0f);
        } else if (turn % 5 == 0 && distanceTo(target) <= SWEEP_RADIUS) {
            setState(SWEEP);
        } else if (phase >= 1 && turn % 5 == 4) {
            setState(SUMMON);
            playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 2.0f, 0.8f);
        } else {
            setState(THROW);
        }
    }

    private void rest() {
        setState(IDLE);
        cooldown = phase >= 3 ? 4 : getHealth() < getMaxHealth() / 2 ? 18 : 30;
    }

    private void sweep(ServerLevel level) {
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0f, 0.6f);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            level.sendParticles(ParticleTypes.SWEEP_ATTACK,
                    getX() + Math.cos(a) * 11, getY() + 1, getZ() + Math.sin(a) * 11, 1, 0, 0, 0, 0);
        }
        for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(SWEEP_RADIUS))) {
            double dx = p.getX() - getX();
            double dz = p.getZ() - getZ();
            if (dx * dx + dz * dz <= SWEEP_RADIUS * SWEEP_RADIUS && Math.abs(p.getY() - getY()) < 4) {
                if (p.hurt(damageSources().mobAttack(this), 20.0f)) {
                    p.knockback(4.5, -dx, -dz);
                    p.setDeltaMovement(p.getDeltaMovement().add(0, 0.7, 0));
                    p.hurtMarked = true;
                }
            }
        }
    }

    private void throwBombs(ServerLevel level, Player target) {
        playSound(SoundEvents.WITCH_THROW, 3.0f, 0.6f);
        List<Player> players = nearbyPlayers(level);
        int count = phase >= 3 ? 12 : getHealth() < getMaxHealth() / 2 ? 8 : 5;
        for (int i = 0; i < count; i++) {
            Player aim = players.isEmpty() ? target : players.get(i % players.size());
            double spread = i < players.size() ? 0 : phase >= 3 ? 7 : 4;
            double tx = aim.getX() + random.nextGaussian() * spread;
            double tz = aim.getZ() + random.nextGaussian() * spread;
            double ty = groundY(level, tx, tz);
            BombaEntity bomb = new BombaEntity(Qumara.BOMBA, level);
            bomb.setPos(getX(), getY() + 13.0, getZ());
            bomb.setOwner(this);
            bomb.infected = random.nextInt(4) == 0;
            // Caida en 30 ticks contando el rozamiento (0.99) y la gravedad (0.05)
            double sum = (1 - Math.pow(0.99, 30)) / 0.01;
            bomb.setDeltaMovement((tx - bomb.getX()) / sum,
                    (ty - bomb.getY() + 0.05 * (30 - sum) * 100) / sum, (tz - bomb.getZ()) / sum);
            level.addFreshEntity(bomb);
            ZonaEntity.spawn(level, tx, ty, tz, 2.3f, 32);
        }
    }

    private List<Player> nearbyPlayers(ServerLevel level) {
        return level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(64),
                p -> p.isAlive() && EntitySelector.NO_SPECTATORS.test(p));
    }

    /** Elige hasta 2 puntos alrededor del jugador (maximo 3 zombies vivos). */
    private void markSpawns(ServerLevel level, Player target) {
        spawns.clear();
        if (target == null) return;
        int alive = level.getEntitiesOfClass(AzaleaEntity.class, getBoundingBox().inflate(64)).size();
        double start = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 2 && alive + i < 3; i++) {
            double a = start + Math.PI * i;
            double x = target.getX() + Math.cos(a) * 4;
            double z = target.getZ() + Math.sin(a) * 4;
            double y = groundY(level, x, z);
            spawns.add(new Vec3(x, y, z));
            ZonaEntity.spawn(level, x, y, z, 1.6f, 40);
        }
    }

    private void summon(ServerLevel level) {
        for (Vec3 p : spawns) {
            AzaleaEntity zombie = Qumara.AZALEA.create(level);
            if (zombie == null) return;
            zombie.moveTo(p.x, p.y - 2.0, p.z, random.nextFloat() * 360, 0);
            zombie.rise();
            level.addFreshEntity(zombie);
        }
        spawns.clear();
    }

    /** Busca suelo cerca de la altura del boss (funciona tambien dentro de cuevas). */
    private double groundY(ServerLevel level, double x, double z) {
        for (int dy = 6; dy >= -8; dy--) {
            var pos = net.minecraft.core.BlockPos.containing(x, getY() + dy, z);
            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.below()).isAir()) return pos.getY();
        }
        return getY();
    }

    /** Mantiene en pie los Pimpollos Grandes que faltan (uno por jugador, maximo 4). */
    private void tickBud(ServerLevel level) {
        if (!level.getEntitiesOfClass(PimpolloEntity.class, getBoundingBox().inflate(64)).isEmpty()) return;
        int players = Math.max(1, nearbyPlayers(level).size());
        double start = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < budsLeft; i++) {
            PimpolloEntity fresh = Qumara.PIMPOLLO.create(level);
            if (fresh == null) return;
            double a = start + Math.PI * 2 * i / budsLeft;
            double x = getX() + Math.cos(a) * 28;
            double z = getZ() + Math.sin(a) * 28;
            fresh.moveTo(x, groundY(level, x, z), z, 0, 0);
            fresh.setBoss(getUUID(), 5 + 3 * (players - 1));
            level.addFreshEntity(fresh);
        }
    }

    public void budDestroyed() {
        if (locked && --budsLeft <= 0) {
            locked = false;
            phase++;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL)) return false;
        if (state() == INTRO && !source.is(DamageTypes.GENERIC_KILL)) return false;
        if (source.is(DamageTypes.GENERIC_KILL)) return super.hurt(source, amount);
        if (phase >= 3) return super.hurt(source, Math.min(amount, 20f));
        if (locked) return false;
        // La vida no baja del siguiente nudo hasta reventar el Pimpollo Grande
        float floor = getMaxHealth() * (3 - phase) / 4f;
        boolean done = super.hurt(source, Math.min(Math.min(amount, 20f), Math.max(0.1f, getHealth() - floor)));
        if (done && getHealth() <= floor + 0.5f) {
            setHealth(floor);
            locked = true;
            setState(IDLE);
            budsLeft = Math.max(1, Math.min(4, nearbyPlayers((ServerLevel) level()).size()));
            playSound(SoundEvents.RAVAGER_ROAR, 3.0f, 0.5f);
        }
        return done;
    }

    private void spawnBulbs(ServerLevel level) {
        if (!level.getEntitiesOfClass(BulbaEntity.class, getBoundingBox().inflate(64)).isEmpty()) return;
        for (int side = -1; side <= 1; side += 2) {
            BulbaEntity bulb = Qumara.BULBA.create(level);
            if (bulb == null) return;
            double x = getX() + side * 28;
            bulb.moveTo(x, groundY(level, x, getZ()), getZ(), 0, 0);
            level.addFreshEntity(bulb);
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= 52 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        bar.setProgress(0);
        if (level() instanceof ServerLevel level) {
            level.getEntitiesOfClass(PimpolloEntity.class, getBoundingBox().inflate(64)).forEach(Entity::discard);
            level.getEntitiesOfClass(BulbaEntity.class, getBoundingBox().inflate(64)).forEach(Entity::discard);
        }
    }

    @Override
    public String animName() {
        if (isDeadOrDying()) return "death";
        return switch (state()) {
            case INTRO -> "intro";
            case SWEEP -> stateTicks >= 26 && stateTicks < 56 ? "attack" : "idle";
            case THROW, SUMMON, GRAB -> "attack";
            default -> "idle";
        };
    }

    @Override
    public float animSeconds(float partialTick) {
        if (isDeadOrDying()) return (deathTime + partialTick) / 20f;
        int ticks = state() == SWEEP && animName().equals("attack") ? stateTicks - 26 : stateTicks;
        return (ticks + partialTick) / 20f;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("IntroDone", state() != INTRO);
        tag.putInt("Buds", budsLeft);
        tag.putInt("Phase", phase);
        tag.putBoolean("Locked", locked);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("IntroDone")) entityData.set(STATE, IDLE);
        phase = tag.getInt("Phase");
        locked = tag.getBoolean("Locked");
        budsLeft = tag.getInt("Buds");
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
}
