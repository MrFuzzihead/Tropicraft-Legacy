package net.tropicraft.entity.passive;

import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.tropicraft.entity.EntityCoroAI;
import net.tropicraft.registry.TCItemRegistry;

import CoroUtil.componentAI.AIAgent;
import CoroUtil.componentAI.ICoroAI;
import CoroUtil.componentAI.jobSystem.JobBase;
import CoroUtil.componentAI.jobSystem.JobPlay;
import CoroUtil.componentAI.jobSystem.JobTamable;
import CoroUtil.diplomacy.TeamTypes;

public class VMonkey extends EntityCoroAI {

    public boolean isSitting;
    public boolean isClimbing;
    public int noMoveTicks;
    public Vec3 prevPos;

    public VMonkey(final World par1World) {
        super(par1World);
        this.noMoveTicks = 0;
        this.prevPos = null;
        this.setSize(0.8f, 0.8f);
        this.agent.jobMan.addJob((JobBase) new JobTamable(this.agent.jobMan, new ItemStack(TCItemRegistry.cocktail)));
        this.agent.jobMan.addJob((JobBase) new JobPlay(this.agent.jobMan));
        this.agent.dipl_info = TeamTypes.getType("animal");
        this.experienceValue = 4;
    }

    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(30.0);
    }

    public boolean getCanSpawnHere() {
        final int i = MathHelper.floor_double(this.posX);
        final int j = MathHelper.floor_double(this.boundingBox.minY);
        final int k = MathHelper.floor_double(this.posZ);
        // The block below must have a solid top, not be air: SpawnerAnimals.canCreatureTypeSpawnAtLocation
        // (and PassiveCreatureSpawner.canPlaceHere) only ever offer a spot one block above a solid top, so
        // requiring air below made the v-monkey unspawnable by any natural path.
        return World.doesBlockHaveSolidTopSurface(this.worldObj, i, j - 1, k)
            && this.worldObj.getFullBlockLightValue(i, j, k) > 8
            && super.getCanSpawnHere();
    }

    public void entityInit() {
        super.entityInit();
        this.getDataWatcher()
            .addObject(16, 0);
    }

    public void checkNewAgent() {
        if (this.agent == null) {
            this.agent = new AIAgent((ICoroAI) this, true);
        }
    }

    public boolean isEnemy(final Entity ent) {
        return false;
    }

    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.worldObj.isRemote) {
            final Vec3 curPos = Vec3.createVectorHelper(this.posX, this.posY, this.posZ);
            if (this.prevPos == null) {
                this.prevPos = curPos;
            }
            final double speed = Math
                .sqrt(this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ);
            if (curPos.distanceTo(this.prevPos) < 0.01 && this.onGround) {
                ++this.noMoveTicks;
            } else {
                this.noMoveTicks = 0;
            }
            this.isSitting = (this.noMoveTicks > 5);
            this.isClimbing = false;
            this.prevPos = curPos;
        }
    }

    public boolean attackEntityFrom(final DamageSource par1DamageSource, final float par2) {
        this.worldObj.playSoundAtEntity(this, "monkeyhurt", 1.0f, 1.0f);
        return super.attackEntityFrom(par1DamageSource, par2);
    }

    public void attackMelee(final Entity ent, final float dist) {
        super.attackMelee(ent, dist);
        this.worldObj
            .playSoundAtEntity(this, (this.worldObj.rand.nextInt(3) == 0) ? "monkeyangry" : "monkeyhiccup", 1.0f, 1.0f);
    }

    protected String getLivingSound() {
        return "tropicraft:" + (this.isPotionActive(Potion.confusion.id) ? "monkeyhiccup" : "monkeyliving");
    }

    protected String getHurtSound() {
        return "tropicraft:monkeyhurt";
    }

    protected String getDeathSound() {
        return null;
    }

    public boolean allowLeashing() {
        return true;
    }
}
