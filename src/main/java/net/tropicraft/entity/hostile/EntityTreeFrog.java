package net.tropicraft.entity.hostile;

import java.util.Random;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIArrowAttack;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.tropicraft.entity.EntityTropicraftAnimal;
import net.tropicraft.entity.projectile.EntityPoisonBlot;
import net.tropicraft.registry.TCItemRegistry;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

public abstract class EntityTreeFrog extends EntityTropicraftAnimal
    implements IEntityAdditionalSpawnData, IRangedAttackMob {

    /**
     * Smallest gap, in ticks, between leaps. The old code rolled 0-3, so a frog could leap again almost immediately.
     */
    static final int MIN_JUMP_DELAY = 4;

    /** Largest gap, in ticks, between leaps. */
    static final int MAX_JUMP_DELAY = 9;

    public int type;
    public int jumpDelay;
    public int jumpDelayMax;
    public boolean wasOnGround;
    public double leapVecX;
    public double leapVecZ;

    public EntityTreeFrog(final World world) {
        super(world);
        this.type = 0;
        this.jumpDelay = 0;
        this.jumpDelayMax = 10;
        this.wasOnGround = false;
        this.setSize(0.8f, 0.8f);
        this.entityCollisionReduction = 0.8f;
        this.experienceValue = 5;
        this.getNavigator()
            .setAvoidsWater(true);
        this.tasks.addTask(0, (EntityAIBase) new EntityAISwimming(this));
        this.tasks.addTask(1, (EntityAIBase) new EntityAIArrowAttack((IRangedAttackMob) this, 1.0, 60, 10.0f));
        this.tasks.addTask(2, (EntityAIBase) new EntityAIWander((EntityCreature) this, 1.0));
        this.targetTasks.addTask(
            1,
            (EntityAIBase) new EntityAINearestAttackableTarget((EntityCreature) this, EntityPlayer.class, 0, true));
    }

    public EntityTreeFrog(final World world, final int parType) {
        this(world);
        this.type = parType;
    }

    public boolean isAIEnabled() {
        return true;
    }

    /**
     * Ticks to wait before the next leap. Bounded below by {@link #MIN_JUMP_DELAY} so the leap loop cannot
     * retrigger every other tick, which read as the frogs running at "mach 9" (issue #63).
     */
    static int rollJumpDelay(final Random rand) {
        return MIN_JUMP_DELAY + rand.nextInt(MAX_JUMP_DELAY - MIN_JUMP_DELAY + 1);
    }

    @Override
    public boolean getCanSpawnHere() {
        // Frogs live in the creature list now (see BiomeGenTropicraft), which vanilla spawns on peaceful too.
        // They were in the monster list before, where peaceful suppressed them, and their poison attack is
        // already peaceful-gated - keep the spawn itself peaceful-gated so that does not change.
        if (this.worldObj != null && this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) {
            return false;
        }
        return super.getCanSpawnHere();
    }

    /** Frogs leap constantly; a 5-health mob taking fall damage from its own leaps is not the point (issue #63). */
    @Override
    protected void fall(final float f) {}

    public void updateAITasks() {
        super.updateAITasks();
        if (!this.getNavigator()
            .noPath() || this.getAttackTarget() != null) {
            if (this.onGround || this.isInWater()) {
                if (this.jumpDelay > 0) {
                    --this.jumpDelay;
                }
                if (this.jumpDelay <= 0) {
                    this.jumpDelay = rollJumpDelay(this.rand);
                    this.getNavigator()
                        .onUpdateNavigation();
                    this.jump();
                    this.motionY += -0.01 + this.rand.nextDouble() * 0.1;
                    double speed = 0.4;
                    Label_0237: {
                        if (this.getNavigator()
                            .getPath() != null) {
                            try {
                                if (this.getNavigator()
                                    .getPath()
                                    .getCurrentPathIndex()
                                    > this.getNavigator()
                                        .getPath()
                                        .getCurrentPathLength()) {
                                    this.getNavigator()
                                        .clearPathEntity();
                                    return;
                                }
                                final Vec3 pos = this.getNavigator()
                                    .getPath()
                                    .getPosition(this);
                                this.leapVecX = pos.xCoord - this.posX;
                                this.leapVecZ = pos.zCoord - this.posZ;
                                speed = 0.2;
                                break Label_0237;
                            } catch (Exception ex) {
                                return;
                            }
                        }
                        if (this.getAttackTarget() != null) {
                            this.leapVecX = this.getAttackTarget().posX - this.posX;
                            this.leapVecZ = this.getAttackTarget().posZ - this.posZ;
                        }
                    }
                    if (this.leapVecX != 0.0) {
                        final double dist2 = Math.sqrt(this.leapVecX * this.leapVecX + this.leapVecZ * this.leapVecZ);
                        this.motionX += this.leapVecX / dist2 * speed;
                        this.motionZ += this.leapVecZ / dist2 * speed;
                    }
                }
            } else if (this.leapVecX != 0.0) {
                // Halved from the original 0.1 / 0.2: this fired every tick while airborne, compounding with the
                // launch speed, so a frog accelerated through the whole leap instead of travelling on it.
                double speed = 0.05;
                if (this.isInWater()) {
                    speed = 0.1;
                }
                final double dist2 = Math.sqrt(this.leapVecX * this.leapVecX + this.leapVecZ * this.leapVecZ);
                this.motionX += this.leapVecX / dist2 * speed;
                this.motionZ += this.leapVecZ / dist2 * speed;
            }
            if (this.isInWater()) {
                this.motionY += 0.07;
            }
        }
        this.wasOnGround = this.onGround;
    }

    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(5.0);
    }

    protected void dropFewItems(final boolean par1, final int par2) {
        for (int j = 2, k = 0; k < j; ++k) {
            this.dropItem(TCItemRegistry.frogLeg, 1);
        }
    }

    public EntityAgeable createChild(final EntityAgeable var1) {
        return null;
    }

    public void writeSpawnData(final ByteBuf buf) {
        buf.writeInt(this.type);
    }

    public void readSpawnData(final ByteBuf buf) {
        this.type = buf.readInt();
    }

    public void attackEntityWithRangedAttack(final EntityLivingBase entity, final float f) {
        if (this.type == 0) {
            return;
        }
        if (f < 4.0f && !this.worldObj.isRemote
            && this.attackTime == 0
            && this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL) {
            final double d = entity.posX - this.posX;
            final double d2 = entity.posZ - this.posZ;
            final EntityPoisonBlot entityPoisonBlot;
            final EntityPoisonBlot entitypoisonblot = entityPoisonBlot = new EntityPoisonBlot(this.worldObj, this);
            entityPoisonBlot.posY += 1.4f;
            final double d3 = entity.posY + entity.getEyeHeight() - 0.2f - entitypoisonblot.posY;
            final float f2 = MathHelper.sqrt_double(d * d + d2 * d2) * 0.2f;
            this.worldObj.playSoundAtEntity(this, "frogspit", 1.0f, 1.0f / (this.rand.nextFloat() * 0.4f + 0.8f));
            this.worldObj.spawnEntityInWorld(entitypoisonblot);
            entitypoisonblot.setThrowableHeading(d, d3 + f2, d2, 0.6f, 12.0f);
            this.attackTime = 50;
            this.rotationYaw = (float) (Math.atan2(d2, d) * 180.0 / 3.1415927f) - 90.0f;
            this.hasAttacked = true;
        }
    }

    public float getShadowSize() {
        return 0.0f;
    }
}
