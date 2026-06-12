package io.github.smile_ns.jumboMobs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.bukkit.boss.BarStyle;
import org.jspecify.annotations.NonNull;


public class CustomZombie extends net.minecraft.world.entity.monster.Zombie {

    private final org.bukkit.boss.BossBar bossBar = org.bukkit.Bukkit.createBossBar(
            this.getName().getString(),
            org.bukkit.boss.BarColor.RED,
            BarStyle.SEGMENTED_10
    );

    public CustomZombie(EntityType<? extends Zombie> type, Level world) {
        super(type, world);
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, Player.class, true, false
        ) {
            @Override
            protected @NonNull AABB getTargetSearchArea(double range) {
                return this.mob.getBoundingBox().inflate(range, 16.0, range);
            }
        });
    }

    @Override
    public void tick() {
        super.tick();
        if (super.isSunBurnTick()) {
            this.hurt(this.damageSources().onFire(), 32.0F);
            this.setRemainingFireTicks(20);
        }

        if (this.isDeadOrDying()) bossBar.removeAll();
        else displayBossBar(32);
    }


    @Override
    public boolean isSunBurnTick() {
        return false;
    }

    private void displayBossBar(int distance) {
        org.bukkit.entity.Entity bukkitEntity = this.getBukkitEntity();
        bossBar.setProgress(this.getHealth() / getMaxHealth());
        for (org.bukkit.entity.Player player : this.level().getWorld().getPlayers()) {
            if (player.getLocation().distance(bukkitEntity.getLocation()) < distance) {
                bossBar.addPlayer(player);
            } else if (bossBar.getPlayers().contains(player)) {
                bossBar.removePlayer(player);
            }
        }
    }

    @Override
    public void die(@NonNull DamageSource damageSource) {
        super.die(damageSource);
        bossBar.removeAll();
    }

    @Override
    public SpawnGroupData finalizeSpawn(@NonNull ServerLevelAccessor level, @NonNull DifficultyInstance difficulty, MobSpawnType spawnType, SpawnGroupData spawnGroupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        setGiantAttribute(Attributes.SCALE, 16.0);
        setGiantAttribute(Attributes.JUMP_STRENGTH, 16.0);
        setGiantAttribute(Attributes.GRAVITY, 16.0);
        setGiantAttribute(Attributes.MAX_HEALTH, 16.0);
        setGiantAttribute(Attributes.FOLLOW_RANGE, 16.0);
        setGiantAttribute(Attributes.SAFE_FALL_DISTANCE, 16.0);
        setGiantAttribute(Attributes.ATTACK_DAMAGE, 2.0);
        this.setHealth(this.getHealth() * 16.0F);

        return data;
    }

    private void setGiantAttribute(Holder<Attribute> holder, double scale) {
        AttributeInstance attribute = this.getAttribute(holder);
        if (attribute != null) {
            attribute.setBaseValue(attribute.getBaseValue() * scale);
        }
    }

    @Override
    protected @NonNull PathNavigation createNavigation(@NonNull Level level) {
        GroundPathNavigation navigation = new GroundPathNavigation(this, level);
        navigation.setCanOpenDoors(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected int getBaseExperienceReward() {
        return super.getBaseExperienceReward() * 16;
    }

    @Override
    public boolean checkSpawnRules(@NonNull LevelAccessor level, @NonNull MobSpawnType spawnType) {
        int chunkX = ((this.getBlockX() >> 4) << 4);
        int chunkZ = ((this.getBlockZ() >> 4) << 4);
        int blockCount = 0;
        for (int i = 0;i < 16 * 32 * 16;i++) {
            int[] pos = indexToPos(i);
            BlockState block = level.getBlockState(new BlockPos(
                    pos[0] + chunkX, pos[1] + this.getBlockY(), pos[2] + chunkZ
            ));
            if (!block.isAir()) blockCount++;
        }

        if (blockCount >= 2048) return false;

        return super.checkSpawnRules(level, spawnType);
    }

    private static int[] indexToPos(int i) {
        return new int[]{i & 15, i >> 8, (i >> 4) & 15};
    }
    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        EntityDimensions dimensions = this.getDimensions(this.getPose());
        float width = dimensions.width();
        float height = dimensions.height();
        double reach = width/2 + 1.5;
        double dx = this.getX() - target.getX();
        double dy = this.getY() - target.getY();
        double dz = this.getZ() - target.getZ();
        return dx * dx + dz * dz <= reach * reach && - height <= dy && dy <= 0;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();

        this.goalSelector.getAvailableGoals().removeIf(
                goal -> goal.getGoal() instanceof MeleeAttackGoal
        );

        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            public boolean canContinueToUse() {
                LivingEntity target = CustomZombie.this.getTarget();
                if (target == null) return false;
                // 攻撃範囲内に入ったら追跡をやめる
                if (CustomZombie.this.isWithinMeleeAttackRange(target)) {
                    CustomZombie.this.getNavigation().stop();
                    return true;
                }
                return super.canContinueToUse();
            }
        });
    }

    @Override
    public float getSoundVolume() {
        return super.getSoundVolume() * 16.0F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6F;
    }

    @Override
    public float maxUpStep() {
        return super.maxUpStep() * 32.0F;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.type().equals(this.damageSources().inWall().type())) {
            amount *= 16.0F;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected float getKnockback(@NonNull Entity target, @NonNull DamageSource damageSource) {
        return 16.0F;
    }

    @Override
    public void doPush(@NonNull Entity other) {
        if (other instanceof ServerPlayer) {
            double dx = other.getX() - this.getX();
            double dz = other.getZ() - this.getZ();
            double length = Math.sqrt(dx * dx + dz * dz);

            if (length > 0) {
                double strength = 0.5;
                dx = dx / length * strength;
                dz = dz / length * strength;

                other.setDeltaMovement(
                        other.getDeltaMovement().add(dx, 0.4, dz)
                );
                other.hurtMarked = true;
            }
        }
        super.doPush(other);
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        Vec3 newVec = type == MoverType.SELF ? movement.multiply(new Vec3(3.0, 1.0, 3.0)) : movement;
        super.move(type, newVec);
    }
}
