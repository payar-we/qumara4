package com.qumara.mod.item;

import com.qumara.mod.Qumara;
import com.qumara.mod.entity.FloralEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Al cogerlo empieza una cuenta atras de 25 s. Clic derecho para lanzarlo. */
public class FloralItem extends Item {
    private static final int TIME = 500;

    public FloralItem(Properties properties) { super(properties); }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof Player player) || player.isCreative()) return;
        long end = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLong("fin");
        long now = level.getGameTime();
        if (end == 0) {
            CompoundTag tag = new CompoundTag();
            tag.putLong("fin", now + TIME);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        } else if (now >= end) {
            stack.shrink(1);
            server.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 1, player.getZ(), 3, 0.4, 0.4, 0.4, 0);
            server.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), player.getSoundSource(), 1.5f, 1.2f);
            player.hurt(player.damageSources().explosion(null, null), 8.0f);
        } else {
            player.displayClientMessage(Component.translatable("qumara.cuenta", (end - now + 19) / 20), true);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            FloralEntity floral = new FloralEntity(Qumara.FLORAL, level);
            floral.setPos(player.getX(), player.getEyeY() - 0.2, player.getZ());
            floral.setOwner(player);
            floral.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 1.3f, 0.5f);
            level.addFreshEntity(floral);
            if (!player.isCreative()) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
