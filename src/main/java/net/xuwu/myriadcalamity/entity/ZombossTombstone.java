package net.xuwu.myriadcalamity.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.world.PixelFx;
import net.xuwu.myriadcalamity.world.PixelFx.Kind;
import net.xuwu.myriadcalamity.world.PixelFx.Mode;
import net.xuwu.myriadcalamity.world.ZombossArena;

/** An attackable marker is paired with the vanilla-minable base beneath it. */
public final class ZombossTombstone extends Mob {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ZombossTombstone.class, EntityDataSerializers.INT);
    static final ZombossTombstoneRules.Kind[] KINDS = ZombossTombstoneRules.Kind.values();
    private BlockPos base;
    private Zomboss boss;

    public ZombossTombstone(EntityType<? extends ZombossTombstone> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, ZombossTombstoneRules.HEALTH).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, 0);
    }

    void bind(Zomboss owner, BlockPos pos, ZombossTombstoneRules.Kind kind) {
        boss = owner;
        base = pos.immutable();
        entityData.set(KIND, kind.ordinal());
        Vec3 marker = Vec3.atBottomCenterOf(pos).add(0, ZombossTombstoneRules.BASE_HEIGHT, 0);
        snapTo(marker.x, marker.y, marker.z, 0, 0);
    }

    public ZombossTombstoneRules.Kind kind() { return KINDS[entityData.get(KIND)]; }

    boolean active() {
        return !isRemoved() && ZombossTombstoneRules.active(boss != null && boss.isAlive() && !boss.isDying(),
            base != null && level().getBlockState(base).is(MyriadCalamity.ZOMBOSS_TOMBSTONE_BASE.get())
                && ZombossArena.hasSolidTombstoneSupport(level(), base),
            getHealth());
    }

    ZombossTombstoneRules.Aura aura() { return new ZombossTombstoneRules.Aura(Vec3.atBottomCenterOf(base), kind()); }

    void removeMarker() {
        if (base != null && level() instanceof ServerLevel server) {
            ZombossArena.removeTombstoneBase(server, base);
            base = null;
        }
        discard();
    }

    @Override public Component getName() { return Component.translatable("entity.myriad_calamity.zomboss_tombstone." + kind().key); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isInWall() { return false; }
    @Override public void move(MoverType type, Vec3 motion) {}

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!active() || source.getEntity() == boss
                || source.getEntity() != null && boss.ownsSummon(source.getEntity())) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (isDeadOrDying()) removeMarker();
    }

    @Override
    public void tick() {
        if (!level().isClientSide() && !active()) {
            removeMarker();
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        if (level().isClientSide() && tickCount % 4 == 1) auraFx();
    }

    private void auraFx() {
        int color = kind().color;
        if (tickCount % 12 == 1) {
            float radius = (float) ZombossTombstoneRules.RADIUS;
            PixelFx.spawnLocal(Kind.WARNING_RING, Mode.GROUND_RING, new Vec3(getX(), ZombossArena.FLOOR, getZ()),
                Vec3.ZERO, radius, radius, 12, color, false);
        }
        for (int i = 0; i < 2; i++) {
            double angle = tickCount * .22 + i * Math.PI;
            Vec3 offset = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 glyph = position().add(offset.scale(.85)).add(0, .35 + i * .4, 0);
            PixelFx.spawnLocal(Kind.TOMBSTONE_RUNE, Mode.BILLBOARD, glyph, offset.scale(.025).add(0, .065, 0),
                .42F, .58F, 17, color, true);
        }
    }
}
