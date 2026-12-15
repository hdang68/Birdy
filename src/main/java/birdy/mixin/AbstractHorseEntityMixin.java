package birdy.mixin;

import birdy.util.IStaminaHorse;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.GiantEntity;
import net.minecraft.entity.mob.RavagerEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CamelEntity;
import net.minecraft.entity.passive.DonkeyEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.MuleEntity;
import net.minecraft.entity.passive.SnifferEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(AbstractHorseEntity.class)
public abstract class AbstractHorseEntityMixin extends AnimalEntity implements IStaminaHorse {

    @Unique
    private static final TrackedData<Integer> BIRDY$STAMINA = DataTracker.registerData(AbstractHorseEntity.class, TrackedDataHandlerRegistry.INTEGER);

    @Unique
    private static final TrackedData<Boolean> BIRDY$SPRINTING = DataTracker.registerData(AbstractHorseEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    @Unique
    private boolean birdy$staminaInitialized = false;

    @Unique
    private double birdy$lastTickX = 0;

    @Unique
    private double birdy$lastTickZ = 0;

    @Unique
    private int birdy$recoveryCooldown = 0;

    @Unique
    private int birdy$recoveryTickCounter = 0;

    @Unique
    private int birdy$ramCooldown = 0;

    protected AbstractHorseEntityMixin(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void birdy$initDataTracker(DataTracker.Builder builder, CallbackInfo ci) {
        builder.add(BIRDY$STAMINA, -1);
        builder.add(BIRDY$SPRINTING, false);
    }

    @Override
    public int getStamina() {
        int val = this.dataTracker.get(BIRDY$STAMINA);
        if (val == -1) {
            return getMaxStamina();
        }
        return val;
    }

    @Override
    public int getMaxStamina() {
        float health = this.getMaxHealth();
        // Sức bền tính theo Máu tối đa của từng con và phân loại: Ngựa < Lừa < La
        if ((Object) this instanceof MuleEntity) {
            // La: Trâu bò nhất, sức bền dẻo dai nhất (máu * 10)
            return (int) (health * 10);
        } else if ((Object) this instanceof DonkeyEntity) {
            // Lừa: Sức bền tốt hơn ngựa (máu * 8)
            return (int) (health * 8);
        } else {
            // Ngựa: Chạy nhanh nhưng thể lực cơ bản (máu * 5)
            return (int) (health * 5);
        }
    }

    @Override
    public void setStamina(int stamina) {
        this.dataTracker.set(BIRDY$STAMINA, Math.max(0, Math.min(stamina, getMaxStamina())));
    }

    @Override
    public boolean isHorseSprinting() {
        return this.dataTracker.get(BIRDY$SPRINTING);
    }

    @Override
    public void setHorseSprinting(boolean sprinting) {
        this.dataTracker.set(BIRDY$SPRINTING, sprinting);
        this.setSprinting(sprinting);
    }

    @Inject(method = "getSaddledSpeed", at = @At("RETURN"), cancellable = true)
    private void birdy$modifyHorseSpeed(PlayerEntity controllingPlayer, CallbackInfoReturnable<Float> cir) {
        if (!this.isHorseSprinting() || this.getStamina() <= 0) {
            // Đi bộ (hoặc hết stamina): lấy tốc độ cưỡi bình thường của con ngựa chia 2
            cir.setReturnValue(cir.getReturnValue() / 2.0f);
        }
        // Sprint (và còn stamina): giữ nguyên 100% tốc độ cưỡi bình thường của chính con ngựa đó
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void birdy$tickStamina(CallbackInfo ci) {
        if (!this.getWorld().isClient()) {
            if (!this.birdy$staminaInitialized) {
                this.birdy$staminaInitialized = true;
                if (this.dataTracker.get(BIRDY$STAMINA) == -1) {
                    this.setStamina(this.getMaxStamina());
                }
                this.birdy$lastTickX = this.getX();
                this.birdy$lastTickZ = this.getZ();
            }

            // Cooldown giữa các lần va chạm
            if (this.birdy$ramCooldown > 0) {
                this.birdy$ramCooldown--;
            }

            // Tính toán di chuyển so với tick trước trên Server
            double dx = this.getX() - this.birdy$lastTickX;
            double dz = this.getZ() - this.birdy$lastTickZ;
            boolean isMoving = (dx * dx + dz * dz) > 0.0005;
            this.birdy$lastTickX = this.getX();
            this.birdy$lastTickZ = this.getZ();

            boolean isRidden = this.hasPassengers() && this.getControllingPassenger() instanceof PlayerEntity;
            
            if (isRidden) {
                if (this.isHorseSprinting()) {
                    // ĐANG SPRINT: TUYỆT ĐỐI CHỈ TIÊU HAO, KHÔNG HỒI
                    if (this.getStamina() > 0) {
                        setStamina(this.getStamina() - 1);
                        if (this.getStamina() <= 0) {
                            setHorseSprinting(false);
                        }
                    } else {
                        setHorseSprinting(false);
                    }
                    // Đặt cooldown 20 tick (1 giây) sau khi ngừng sprint mới bắt đầu hồi phục
                    this.birdy$recoveryCooldown = 20;

                    // KIỂM TRA VA CHẠM VỚI MOB KHÁC KHI ĐANG CHẠY
                    if (isMoving && this.birdy$ramCooldown <= 0 && this.getStamina() > 0) {
                        this.birdy$checkHorseRamCollision(dx, dz);
                    }
                } else {
                    // KHÔNG SPRINT: Kiểm tra thời gian hồi sức sau khi tiêu hao
                    if (this.birdy$recoveryCooldown > 0) {
                        this.birdy$recoveryCooldown--;
                    } else {
                        // Bắt đầu hồi phục: Đi bộ hồi chậm hơn đứng im rất nhiều
                        birdy$recoveryTickCounter++;
                        if (!isMoving) {
                            // 1. ĐỨNG IM: Cứ 2 tick hồi 1 stamina (10 stamina/giây)
                            if (birdy$recoveryTickCounter % 2 == 0) {
                                setStamina(this.getStamina() + 1);
                            }
                        } else {
                            // 2. ĐI BỘ: Cứ 6 tick mới hồi 1 stamina (~3.3 stamina/giây, chậm hơn 3 lần so với đứng im)
                            if (birdy$recoveryTickCounter % 6 == 0) {
                                setStamina(this.getStamina() + 1);
                            }
                        }
                    }
                }
            } else {
                setHorseSprinting(false);
                this.birdy$recoveryCooldown = 0;
                // 3. KHÔNG CÓ AI CƯỠI: Hồi phục bình thường (mỗi tick hồi 1 stamina = 20 stamina/giây)
                setStamina(this.getStamina() + 1);
            }
        }
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void birdy$writeCustomDataToNbt(NbtCompound nbt, CallbackInfo ci) {
        nbt.putInt("BirdyStamina", this.getStamina());
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void birdy$readCustomDataFromNbt(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains("BirdyStamina")) {
            this.birdy$staminaInitialized = true;
            this.setStamina(nbt.getInt("BirdyStamina"));
        }
    }

    @Inject(method = "startJumping", at = @At("HEAD"), cancellable = true)
    private void birdy$onJump(int height, CallbackInfo ci) {
        if (height > 0) {
            int jumpCost = 30; // Tiêu hao 30 stamina mỗi lần nhảy
            if (this.getStamina() >= jumpCost) {
                if (!this.getWorld().isClient()) {
                    this.setStamina(this.getStamina() - jumpCost);
                    // Đặt cooldown 25 tick sau khi nhảy mới được hồi thể lực
                    this.birdy$recoveryCooldown = 25;
                }
            } else if (this.getStamina() > 0) {
                if (!this.getWorld().isClient()) {
                    this.setStamina(0);
                    this.birdy$recoveryCooldown = 25;
                }
            } else {
                // Nếu hết stamina thì không cho nhảy
                ci.cancel();
            }
        }
    }

    @Unique
    private void birdy$checkHorseRamCollision(double moveX, double moveZ) {
        // Mở rộng bounding box theo hướng di chuyển hiện tại để bắt chính xác va chạm
        Box ramBox = this.getBoundingBox().stretch(moveX * 1.5, 0.0, moveZ * 1.5).expand(0.2, 0.1, 0.2);
        List<LivingEntity> targets = this.getWorld().getEntitiesByClass(
            LivingEntity.class,
            ramBox,
            e -> e != this && !this.isConnectedThroughVehicle(e) && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStandEntity)
        );

        if (targets.isEmpty()) {
            return;
        }

        // Tốn một lượng tương đối lớn thể lực (35 stamina)
        int ramCost = 35;
        int currentStamina = this.getStamina();
        int newStamina = Math.max(0, currentStamina - ramCost);
        this.setStamina(newStamina);
        this.birdy$recoveryCooldown = 35; // Cooldown trước khi bắt đầu hồi phục thể lực
        this.birdy$ramCooldown = 15; // Cooldown 15 tick (0.75 giây) để tránh spam va chạm liên tục mỗi tick

        if (newStamina <= 0) {
            this.setHorseSprinting(false);
        }

        boolean hitBigMob = false;

        for (LivingEntity target : targets) {
            if (birdy$isTooBig(target)) {
                hitBigMob = true;
            } else {
                // Mob không quá to: Bị knockback mạnh văng ra xa theo hướng húc tới
                double kx = this.getX() - target.getX();
                double kz = this.getZ() - target.getZ();
                if (kx * kx + kz * kz < 1.0E-4) {
                    if (moveX * moveX + moveZ * moveZ > 1.0E-4) {
                        kx = -moveX;
                        kz = -moveZ;
                    } else {
                        float yawRad = this.getYaw() * ((float) Math.PI / 180F);
                        kx = MathHelper.sin(yawRad);
                        kz = -MathHelper.cos(yawRad);
                    }
                }

                // Lực đẩy lùi mạnh mẽ (1.4f)
                target.takeKnockback(1.4, kx, kz);
                target.velocityModified = true;

                // Hiệu ứng hạt Crit khi va chạm
                if (this.getWorld() instanceof ServerWorld serverWorld) {
                    serverWorld.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(), 10, 0.2, 0.2, 0.2, 0.15);
                }
            }
        }

        if (hitBigMob) {
            // Đâm phải mob quá to (Warden, Iron Golem, Ravager, Boss...):
            // Ngựa bị dội ngược lại / khựng lại hoàn toàn và mất đà chạy
            this.setVelocity(this.getVelocity().multiply(-0.25, 1.0, -0.25));
            this.velocityModified = true;
            this.setHorseSprinting(false);

            // Âm thanh va chạm nặng
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_RAVAGER_STEP, SoundCategory.NEUTRAL, 1.2f, 0.7f);

            if (this.getWorld() instanceof ServerWorld serverWorld) {
                serverWorld.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.5, this.getZ(), 8, 0.3, 0.2, 0.3, 0.05);
            }
        } else {
            // Đâm trúng mob bình thường:
            // Ngựa giảm nhẹ một chút tốc độ do lực cản va chạm
            this.setVelocity(this.getVelocity().multiply(0.75, 1.0, 0.75));
            this.velocityModified = true;

            // Âm thanh húc văng mob
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.NEUTRAL, 1.0f, 1.0f);
        }
    }

    @Unique
    private boolean birdy$isTooBig(LivingEntity mob) {
        if (mob instanceof WardenEntity ||
            mob instanceof WitherEntity ||
            mob instanceof EnderDragonEntity ||
            mob instanceof ElderGuardianEntity ||
            mob instanceof GiantEntity ||
            mob instanceof RavagerEntity ||
            mob instanceof IronGolemEntity ||
            mob instanceof SnifferEntity ||
            mob instanceof CamelEntity) {
            return true;
        }
        if (mob instanceof SlimeEntity slime && slime.getSize() >= 4) {
            return true;
        }
        // Kiểm tra chỉ số kháng knockback tối đa (100% kháng knockback)
        if (mob.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE) >= 1.0) {
            return true;
        }
        // Kiểm tra thể tích hoặc kích thước vật lý quá lớn
        double volume = mob.getWidth() * mob.getWidth() * mob.getHeight();
        if (volume > 4.5 || mob.getWidth() > 1.8f) {
            return true;
        }
        return false;
    }
}
