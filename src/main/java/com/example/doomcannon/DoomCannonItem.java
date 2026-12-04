package com.example.doomcannon;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class DoomCannonItem extends Item implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final DustParticleOptions ORANGE_ENERGY = new DustParticleOptions(new Vector3f(1.0f, 0.35f, 0.0f), 1.4f);

    public DoomCannonItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GeoItemRenderer<DoomCannonItem> renderer;
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new GeoItemRenderer<>(new DefaultedItemGeoModel<>(new ResourceLocation(DoomCannonMod.MODID, "doom_cannon4")) {
@Override
                        public ResourceLocation getAnimationResource(DoomCannonItem animatable) {
                            return new ResourceLocation(DoomCannonMod.MODID, "animations/doom_cannon.animation.json");
                        }
@Override
                        public ResourceLocation getTextureResource(DoomCannonItem animatable) {
                            return new ResourceLocation(DoomCannonMod.MODID, "textures/item/doom_cannon_texture.png");
                        }
                    });
                }
                return this.renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("charge_anim", RawAnimation.begin().thenPlay("animation")));
    }
    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            triggerAnim(player, GeoItem.getOrAssignId(stack, serverLevel), "main_controller", "charge_anim");
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    DoomCannonMod.CANNON_CHARGE_SOUND.get(), SoundSource.PLAYERS, 1.8f, 1.0f);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        int ticksHeld = getUseDuration(stack) - remainingUseDuration;
        float chargeRatio = Math.min(ticksHeld / 140.0f, 1.0f);

        Vec3 look = entity.getLookAngle();
        Vec3 muzzle = entity.getEyePosition().add(look.scale(1.4)).subtract(0, 0.25, 0);
        RandomSource rand = level.getRandom();

        int count = 3 + (int)(chargeRatio * 10);
        double radius = 1.2 + chargeRatio * 1.8;

        for (int i = 0; i < count; i++) {
            double ox = (rand.nextDouble() - 0.5) * 2.0 * radius;
            double oy = (rand.nextDouble() - 0.5) * 2.0 * radius;
            double oz = (rand.nextDouble() - 0.5) * 2.0 * radius;
            Vec3 spawnPos = muzzle.add(ox, oy, oz);
            Vec3 pullVel = muzzle.subtract(spawnPos).scale(0.18);

            level.addParticle(ORANGE_ENERGY, spawnPos.x, spawnPos.y, spawnPos.z, pullVel.x, pullVel.y, pullVel.z);
            if (chargeRatio > 0.5f && rand.nextFloat() < 0.35f) {
                level.addParticle(ParticleTypes.FLAME, spawnPos.x, spawnPos.y, spawnPos.z, pullVel.x, pullVel.y, pullVel.z);
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeCharged) {
        int ticksHeld = getUseDuration(stack) - timeCharged;
        if (ticksHeld < 5) return;

        float chargeRatio = Math.min(ticksHeld / 140.0f, 1.0f);
        float maxDistance = 10.0f + chargeRatio * 22.0f;
        float craterRadius = 2.0f + chargeRatio * 4.0f;
        float damage = 8.0f + chargeRatio * 37.0f;

        if (!level.isClientSide) {
            if (entity instanceof ServerPlayer sp) {
                sp.connection.send(new ClientboundStopSoundPacket(new ResourceLocation(DoomCannonMod.MODID, "cannon_fire"), SoundSource.PLAYERS));
            }
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    DoomCannonMod.CANNON_SHOOT_SOUND.get(), SoundSource.PLAYERS, 1.4f + chargeRatio * 1.2f, 0.85f + chargeRatio * 0.25f);

            EnergySphereEntity sphere = new EnergySphereEntity(DoomCannonMod.ENERGY_SPHERE.get(), level);
            Vec3 look = entity.getLookAngle();
            Vec3 spawnPos = entity.getEyePosition().add(look.scale(1.5)).subtract(0, 0.2, 0);
            sphere.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            sphere.setOwner(entity);
            sphere.configureStats(maxDistance, craterRadius, damage, chargeRatio);
            sphere.shoot(look.x, look.y, look.z, 1.6f + chargeRatio * 0.6f, 0.0f);
            level.addFreshEntity(sphere);
        } else if (entity instanceof Player player && player.isLocalPlayer()) {
            int interferenceTicks = Math.max(20, (int)(chargeRatio * 100));
            SonicInterferenceOverlay.trigger(interferenceTicks, chargeRatio);
        }

        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(this, 20);
        }
    }
}
