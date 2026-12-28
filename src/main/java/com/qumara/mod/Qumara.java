package com.qumara.mod;

import com.qumara.mod.entity.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

public class Qumara implements ModInitializer {
    public static final String ID = "qumara";

    public static final EntityType<QumaraEntity> BOSS = entity("qumara",
            EntityType.Builder.of(QumaraEntity::new, MobCategory.MONSTER).sized(9.0f, 15.0f).clientTrackingRange(10));
    public static final EntityType<BulboEntity> BULBO = entity("bulbo",
            EntityType.Builder.of(BulboEntity::new, MobCategory.MISC).sized(2.0f, 2.5f).clientTrackingRange(10));
    public static final EntityType<AzaleaEntity> AZALEA = entity("azalea",
            EntityType.Builder.of(AzaleaEntity::new, MobCategory.MONSTER).sized(0.7f, 2.1f).clientTrackingRange(8));
    public static final EntityType<PimpolloEntity> PIMPOLLO = entity("pimpollo",
            EntityType.Builder.of(PimpolloEntity::new, MobCategory.MISC).sized(3.0f, 3.0f).clientTrackingRange(8));
    public static final EntityType<BombaEntity> BOMBA = entity("bomba",
            EntityType.Builder.<BombaEntity>of(BombaEntity::new, MobCategory.MISC).sized(0.8f, 0.8f).clientTrackingRange(8).updateInterval(2));

    public static final EntityType<BulbaEntity> BULBA = entity("bulba",
            EntityType.Builder.of(BulbaEntity::new, MobCategory.MISC).sized(2.5f, 3.2f).clientTrackingRange(10));
    public static final EntityType<FloralEntity> FLORAL = entity("floral",
            EntityType.Builder.<FloralEntity>of(FloralEntity::new, MobCategory.MISC).sized(0.6f, 0.6f).clientTrackingRange(8).updateInterval(2));

    public static final EntityType<ZonaEntity> ZONA = entity("zona",
            EntityType.Builder.<ZonaEntity>of(ZonaEntity::new, MobCategory.MISC).sized(0.5f, 0.5f).noSave().clientTrackingRange(8));
    public static final net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> INFECCION =
            Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, ResourceLocation.fromNamespaceAndPath(ID, "infeccion"), new Infeccion());
    public static final Item PASTILLA = item("pastilla", new com.qumara.mod.item.PastillaItem(new Item.Properties().stacksTo(16)));

    public static final Item PIMPOLLO_FLORAL = item("pimpollo_floral", new com.qumara.mod.item.FloralItem(new Item.Properties().stacksTo(1)));
    public static final Item BULBA_EGG = item("bulba_spawn_egg", new SpawnEggItem(BULBA, 0x311c54, 0xb7e447, new Item.Properties()));
    public static final Item BULBO_EGG = item("bulbo_spawn_egg", new SpawnEggItem(BULBO, 0x5b2a9e, 0x6b7a1e, new Item.Properties()));
    public static final Item BOSS_EGG = item("qumara_spawn_egg", new SpawnEggItem(BOSS, 0x8a3fd1, 0xd62869, new Item.Properties()));
    public static final Item AZALEA_EGG = item("azalea_spawn_egg", new SpawnEggItem(AZALEA, 0x4a4a16, 0xa463d9, new Item.Properties()));

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static <T extends Entity> EntityType<T> entity(String name, EntityType.Builder<T> builder) {
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, id(name), builder.build(name));
    }

    private static Item item(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id(name), item);
    }

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(BOSS, QumaraEntity.attributes());
        FabricDefaultAttributeRegistry.register(BULBO, BulboEntity.attributes());
        FabricDefaultAttributeRegistry.register(AZALEA, AzaleaEntity.attributes());
        FabricDefaultAttributeRegistry.register(PIMPOLLO, PimpolloEntity.attributes());
        FabricDefaultAttributeRegistry.register(BULBA, BulbaEntity.attributes());
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(Salto.TYPE, Salto.CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(Salto.TYPE, (payload, context) -> {
            var player = context.player();
            for (QumaraEntity boss : player.serverLevel().getEntitiesOfClass(QumaraEntity.class, player.getBoundingBox().inflate(80))) {
                boss.press(player);
            }
        });
        CreativeModeTab tab = FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.qumara"))
                .icon(() -> new ItemStack(PIMPOLLO_FLORAL))
                .displayItems((params, out) -> {
                    out.accept(BULBO_EGG);
                    out.accept(BOSS_EGG);
                    out.accept(BULBA_EGG);
                    out.accept(AZALEA_EGG);
                    out.accept(PIMPOLLO_FLORAL);
                    out.accept(PASTILLA);
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("tab"), tab);
    }
}
