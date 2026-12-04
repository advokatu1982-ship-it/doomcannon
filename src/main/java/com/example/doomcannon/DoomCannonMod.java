
package com.example.doomcannon;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.GeckoLib;

@Mod(DoomCannonMod.MODID)
public class DoomCannonMod {
    public static final String MODID = "doomcannon";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MODID);

    public static final RegistryObject<SoundEvent> CANNON_CHARGE_SOUND = SOUNDS.register("cannon_fire",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "cannon_fire")));
    public static final RegistryObject<SoundEvent> CANNON_SHOOT_SOUND = SOUNDS.register("cannon_shoot",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "cannon_shoot")));

    public static final RegistryObject<EntityType<EnergySphereEntity>> ENERGY_SPHERE = ENTITIES.register("energy_sphere",
            () -> EntityType.Builder.<EnergySphereEntity>of(EnergySphereEntity::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f).clientTrackingRange(64).updateInterval(1).build("energy_sphere"));

    public static final RegistryObject<Item> DOOM_CANNON = ITEMS.register("doom_cannon",
            () -> new DoomCannonItem(new Item.Properties().stacksTo(1)));

    public DoomCannonMod() {
        GeckoLib.initialize();
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modEventBus);
        ENTITIES.register(modEventBus);
        SOUNDS.register(modEventBus);
        modEventBus.addListener(this::addCreative);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(DOOM_CANNON);
        }
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ENERGY_SPHERE.get(), EnergySphereRenderer::new);
        }
    }
}

