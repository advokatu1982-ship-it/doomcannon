package com.example.doomcannon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

import java.util.List;

public class EnergySphereEntity extends Projectile {
    private static final EntityDataAccessor<Float> CHARGE_RATIO = SynchedEntityData.defineId(EnergySphereEntity.class, EntityDataSerializers.FLOAT);
    private static final DustParticleOptions CORE_PARTICLE = new DustParticleOptions(new Vector3f(1.0f, 0.42f, 0.05f), 2.6f);

    private Vec3 startPos;
    private float maxDistance = 32.0f;
    private float craterRadius = 6.0f;
    private float damage = 45.0f;

    public EnergySphereEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    public void configureStats(float maxDist, float radius, float dmg, float ratio) {
        this.maxDistance = maxDist;
        this.craterRadius = radius;
        this.damage = dmg;
        this.entityData.set(CHARGE_RATIO, ratio);
    }

    public float getChargeRatio() {
        return this.entityData.get(CHARGE_RATIO);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(CHARGE_RATIO, 1.0f);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.startPos == null) {
            this.startPos = this.position();
        }

        Vec3 motion = this.getDeltaMovement();
        HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);

        if (hitResult.getType() != HitResult.Type.MISS) {
            detonate(hitResult.getLocation());
            return;
        }

        Vec3 nextPos = this.position().add(motion);
        this.setPos(nextPos.x, nextPos.y, nextPos.z);

        if (this.level().isClientSide) {
            float ratio = getChargeRatio();
            int trailCount = 3 + (int)(ratio * 6);
            for (int i = 0; i < trailCount; i++) {
                double spread = 0.25 + ratio * 0.45;
                this.level().addParticle(CORE_PARTICLE,
                        getX() + (random.nextDouble() - 0.5) * spread,
                        getY() + (random.nextDouble() - 0.5) * spread,
                        getZ() + (random.nextDouble() - 0.5) * spread,
                        0, 0, 0);
            }
            this.level().addParticle(ParticleTypes.LAVA, getX(), getY(), getZ(), 0, 0, 0);
        }

        if (this.position().distanceTo(this.startPos) >= this.maxDistance || this.tickCount > 100) {
            detonate(this.position());
        }
    }

    private void detonate(Vec3 center) {
        if (!this.level().isClientSide) {
            BlockPos origin = BlockPos.containing(center);
            int r = Math.round(this.craterRadius);
            double rSq = this.craterRadius * this.craterRadius;

            for (int x = -r; x <= r; x++) {
                for (int y = -r; y <= r; y++) {
                    for (int z = -r; z <= r; z++) {
                        if (x * x + y * y + z * z <= rSq) {
                            BlockPos target = origin.offset(x, y, z);
                            BlockState state = this.level().getBlockState(target);
                            if (!state.isAir() && state.getDestroySpeed(this.level(), target) >= 0) {
                                this.level().setBlock(target, Blocks.AIR.defaultBlockState(), 3);
                            }
                        }
                    }
                }
            }

            AABB box = new AABB(center, center).inflate(this.craterRadius + 2.0);
            List<Entity> victims = this.level().getEntities(this, box);
            for (Entity victim : victims) {
                if (victim instanceof LivingEntity living && victim != this.getOwner()) {
                    living.hurt(this.damageSources().explosion(this, this.getOwner()), this.damage);
                    living.setSecondsOnFire(5);
                }
            }

            this.level().playSound(null, origin, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 3.0f, 0.75f);
            this.discard();
        } else {
            for (int i = 0; i < 45; i++) {
                this.level().addParticle(ParticleTypes.EXPLOSION_EMITTER,
                        center.x + (random.nextDouble() - 0.5) * 3.0,
                        center.y + (random.nextDouble() - 0.5) * 3.0,
                        center.z + (random.nextDouble() - 0.5) * 3.0,
                        0, 0, 0);
            }
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}

