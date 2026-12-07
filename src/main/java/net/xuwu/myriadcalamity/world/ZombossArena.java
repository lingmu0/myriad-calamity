package net.xuwu.myriadcalamity.world;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.entity.MutantZombie;
import net.xuwu.myriadcalamity.entity.Zomboss;
import net.xuwu.myriadcalamity.entity.ZombossProjectile;

/** One enclosed room in an isolated void dimension. */
@EventBusSubscriber(modid = MyriadCalamity.ID)
public final class ZombossArena {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(MyriadCalamity.ID, "zomboss_realm");
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ID);
    public static final int MIN_X = -20, MAX_X = 20, MIN_Z = -16, MAX_Z = 16;
    public static final int FLOOR = 129, CEILING = 143;
    public static final int VICTORY_EXIT_TICKS = 400;
    public static final AABB ROOM = new AABB(MIN_X, FLOOR, MIN_Z, MAX_X, CEILING, MAX_Z);
    private static final Vec3 ENTRY = new Vec3(.5, FLOOR, 11.5);
    private static final BlockPos TICKET = new BlockPos(0, FLOOR, 0);
    private static final int TICKET_DISTANCE = 5;
    private static final int TIME_LIMIT = 30 * 60 * 20;
    private static final Set<UUID> TRANSFERRING = new HashSet<>();

    private ZombossArena() {}

    public static boolean inRealm(Level level) { return LEVEL.equals(level.dimension()); }

    public static boolean allowsCelestialOrb(ResourceKey<Level> dimension) {
        return !LEVEL.equals(dimension);
    }

    public static boolean addResurrectedSummon(ServerLevel level, MutantZombie summoner, Zombie zombie) {
        if (!inRealm(level)) return false;
        Zomboss boss = ZombossArenaData.get(level.getServer()).boss;
        return boss != null && boss.isAlive() && !boss.isDying() && boss.ownsSummon(summoner) && boss.addResurrectedSummon(level, zombie);
    }

    public static Vec3 clamp(Vec3 pos, double halfWidth, double below, double above) {
        return new Vec3(Mth.clamp(pos.x, MIN_X + halfWidth, MAX_X - halfWidth),
            Mth.clamp(pos.y, FLOOR + below, CEILING - above),
            Mth.clamp(pos.z, MIN_Z + halfWidth, MAX_Z - halfWidth));
    }

    public static boolean encloses(AABB box) {
        double tolerance = 1.0E-5;
        return box.minX >= MIN_X - tolerance && box.maxX <= MAX_X + tolerance
            && box.minY >= FLOOR - tolerance && box.maxY <= CEILING + tolerance
            && box.minZ >= MIN_Z - tolerance && box.maxZ <= MAX_Z + tolerance;
    }

    public static AABB clipToRoom(AABB box) { return ROOM.intersects(box) ? ROOM.intersect(box) : null; }

    static boolean tombstoneSite(BlockPos pos) {
        return pos.getY() == FLOOR && pos.getX() >= MIN_X && pos.getX() < MAX_X && pos.getZ() >= MIN_Z && pos.getZ() < MAX_Z;
    }

    public static boolean hasSolidTombstoneSupport(Level level, BlockPos pos) {
        if (!tombstoneSite(pos)) return false;
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    private static BlockState floorStateFor(int x, int z) {
        boolean rim = x == MIN_X || x == MAX_X - 1 || z == MIN_Z || z == MAX_Z - 1;
        boolean marker = rim && (Math.floorMod(x, 6) == 0 || Math.floorMod(z, 6) == 0);
        if (x == 0 && z == 11) marker = true;
        if (marker) return Blocks.SEA_LANTERN.defaultBlockState();
        return (rim || (x ^ z) % 2 == 0)
            ? Blocks.POLISHED_BLACKSTONE.defaultBlockState()
            : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    }

    static boolean canMineTombstone(boolean challenger, boolean tracked, boolean isBase) {
        return challenger && tracked && isBase;
    }

    public static boolean hasTombstoneBase(ServerLevel level, BlockPos pos) {
        if (!inRealm(level) || !tombstoneSite(pos)) return false;
        var data = ZombossArenaData.get(level.getServer());
        return data.boss != null && data.tombstoneBases.contains(pos);
    }

    public static boolean placeTombstoneBase(ServerLevel level, Zomboss owner, BlockPos pos) {
        if (!inRealm(level) || !tombstoneSite(pos)
                || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above()) || !level.isEmptyBlock(pos.above(2))) {
            return false;
        }
        // Guarantee solid arena floor directly underneath before placing any tombstone base (never float in mid-air!)
        if (!hasSolidTombstoneSupport(level, pos)) {
            BlockPos below = pos.below();
            level.setBlock(below, floorStateFor(pos.getX(), pos.getZ()), 2);
            if (!hasSolidTombstoneSupport(level, pos)) return false;
        }
        var data = ZombossArenaData.get(level.getServer());
        if (data.boss != owner || !data.tombstoneBases.add(pos.immutable())) return false;
        data.setDirty();
        var block = MyriadCalamity.ZOMBOSS_TOMBSTONE_BASE.get();
        if (!level.setBlockAndUpdate(pos, block.defaultBlockState())) {
            data.tombstoneBases.remove(pos);
            return false;
        }
        level.scheduleTick(pos, block, 40);
        return true;
    }

    public static void removeTombstoneBase(ServerLevel level, BlockPos pos) {
        if (!inRealm(level) || !tombstoneSite(pos)) return;
        var data = ZombossArenaData.get(level.getServer());
        if (level.getBlockState(pos).is(MyriadCalamity.ZOMBOSS_TOMBSTONE_BASE.get())) level.removeBlock(pos, false);
        if (data.tombstoneBases.remove(pos)) data.setDirty();
    }

    private static void clearTombstoneBases(ServerLevel level, ZombossArenaData data) {
        for (BlockPos pos : new ArrayList<>(data.tombstoneBases)) removeTombstoneBase(level, pos);
    }

    public static void useLetter(ServerPlayer player) {
        ItemStack letter = MyriadCalamity.CHALLENGE_LETTER.get().getDefaultInstance();
        var server = player.level().getServer();
        var data = ZombossArenaData.get(server);
        if (inRealm(player.level()) && isChallenger(player, data) && data.boss.isDying()) {
            finish(player.level(), data, "victory");
            player.getCooldowns().addCooldown(letter, 20);
            data.clearVictoryExit();
            returnHome(player, data);
            return;
        }
        if (inRealm(player.level()) && data.inVictoryExit(player.getUUID())) {
            player.getCooldowns().addCooldown(letter, 20);
            data.clearVictoryExit();
            returnHome(player, data);
            return;
        }
        if (player.getCooldowns().isOnCooldown(letter)) return;
        player.getCooldowns().addCooldown(letter, 20);
        if (inRealm(player.level())) {
            if (isChallenger(player, data)) {
                if (!player.isShiftKeyDown()) {
                    message(player, "locked");
                    return;
                }
                finish(player.level(), data, "retreated");
            } else returnHome(player, data);
            return;
        }
        if (data.boss != null || data.victoryPlayer != null) {
            message(player, "occupied");
            return;
        }
        if (CloudArena.inCloudRealm(player.level()) || DivineArena.inDivineRealm(player.level())
                || !player.onGround() || player.isPassenger() || player.isSleeping() || player.isSpectator()) {
            message(player, "stand_safely");
            return;
        }
        ServerLevel arena = server.getLevel(LEVEL);
        if (arena == null) {
            message(player, "unavailable");
            return;
        }
        if (arena.getDifficulty() == Difficulty.PEACEFUL) {
            message(player, "peaceful");
            return;
        }

        ensureArenaIntact(arena, data);
        clearTombstoneBases(arena, data);
        Zomboss boss = MyriadCalamity.ZOMBOSS.get().create(arena, EntitySpawnReason.EVENT);
        if (boss == null) {
            message(player, "unavailable");
            return;
        }
        refreshTicket(arena);
        boss.snapTo(.5, FLOOR, -4, 0, 0);
        boss.startEncounter(player.getUUID(), MyriadConfig.ZOMBOSS_SUMMON_LIMIT.get(), MyriadConfig.ZOMBOSS_TOMBSTONE_LIMIT.get());
        data.boss = boss;
        boolean started = arena.addFreshEntity(boss);
        if (started) {
            data.returns.put(player.getUUID(), new ZombossArenaData.ReturnPoint(
                player.level().dimension().identifier().toString(), player.position(), player.getYRot(), player.getXRot()));
            data.setDirty();
            teleport(player, arena, ENTRY, 180, 0);
            started = inRealm(player.level());
        }
        if (!started) {
            data.returns.remove(player.getUUID());
            data.setDirty();
            finish(arena, data, "unavailable");
        }
    }

    /** Ensures the Zomboss void room shell, floor, and interior air are intact (heals prior damage too). */
    private static void ensureArenaIntact(ServerLevel level, ZombossArenaData data) {
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = MIN_X - 1; x <= MAX_X; x++) {
            for (int z = MIN_Z - 1; z <= MAX_Z; z++) {
                boolean wall = x < MIN_X || x == MAX_X || z < MIN_Z || z == MAX_Z;
                setIfDifferent(level, cursor.set(x, CEILING, z), barrier);
                setIfDifferent(level, cursor.set(x, FLOOR - 2, z), barrier);
                if (wall) {
                    for (int y = FLOOR - 1; y < CEILING; y++) {
                        setIfDifferent(level, cursor.set(x, y, z), barrier);
                    }
                    continue;
                }
                setIfDifferent(level, cursor.set(x, FLOOR - 1, z), floorStateFor(x, z));
                for (int y = FLOOR; y < CEILING; y++) {
                    setIfDifferent(level, cursor.set(x, y, z), air);
                }
            }
        }
        if (!data.built) {
            data.built = true;
            data.setDirty();
        }
    }

    private static void setIfDifferent(ServerLevel level, BlockPos pos, BlockState expected) {
        if (!level.getBlockState(pos).equals(expected)) {
            level.setBlock(pos, expected, 2);
        }
    }

    private static void refreshTicket(ServerLevel level) {
        // The room stays entity-ticking, including summons at its corners. The ticket expires on shutdown.
        level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(TICKET), TICKET_DISTANCE);
    }

    private static boolean isChallenger(ServerPlayer player, ZombossArenaData data) {
        return data.boss != null && player.getUUID().equals(data.boss.challenger());
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        ServerLevel arena = server.getLevel(LEVEL);
        if (arena == null) return;
        var data = ZombossArenaData.get(server);
        if (data.victoryPlayer != null) {
            ServerPlayer victor = server.getPlayerList().getPlayer(data.victoryPlayer);
            if (victor == null || !victor.isAlive() || !inRealm(victor.level())) {
                data.clearVictoryExit();
            } else {
                confine(victor);
                if (data.tickVictoryExit()) {
                    data.clearVictoryExit();
                    returnHome(victor, data);
                } else if (data.victoryExitTicks % 20 == 0) {
                    showVictoryCountdown(victor, data.victoryExitTicks);
                }
            }
        }
        Zomboss boss = data.boss;
        if (boss == null && !data.tombstoneBases.isEmpty()) clearTombstoneBases(arena, data);
        if (boss != null) {
            ServerPlayer owner = server.getPlayerList().getPlayer(boss.challenger());
            boolean ownerPresent = owner != null && inRealm(owner.level()) && owner.isAlive() && !owner.isSpectator();
            boolean invalid = !ownerPresent || arena.getDifficulty() == Difficulty.PEACEFUL || boss.tickCount >= TIME_LIMIT;
            String result = resolveBossState(boss.isDeathSequenceDone(), boss.isDying(), boss.isDeadOrDying(), boss.isRemoved(), invalid);
            if (result != null) {
                finish(arena, data, result);
            } else {
                if (ownerPresent) confine(owner);
                if (server.overworld().getGameTime() % 100 == 0) refreshTicket(arena);
            }
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isAlive() && !isChallenger(player, data) && !data.inVictoryExit(player.getUUID())
                    && (inRealm(player.level()) || data.returns.containsKey(player.getUUID()))) returnHome(player, data);
        }
    }

    static String resolveBossState(boolean deathDone, boolean dying, boolean deadOrDying, boolean removed, boolean invalidState) {
        if (deathDone || (dying ? removed : deadOrDying)) return "victory";
        if (!dying && (removed || invalidState)) return "interrupted";
        return null;
    }

    private static void finish(ServerLevel level, ZombossArenaData data, String result) {
        Zomboss boss = data.boss;
        if (boss == null) return;
        data.boss = null;
        boss.clearParts();
        clearTombstoneBases(level, data);
        boss.discard();
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(boss.challenger());
        var cleanup = new ArrayList<Entity>();
        for (Entity entity : level.getAllEntities()) {
            if (boss.ownsEncounterEntity(entity) || entity instanceof ZombossProjectile || entity instanceof Projectile) cleanup.add(entity);
        }
        for (Entity entity : cleanup) {
            if (player != null && entity instanceof ThrownTrident trident && trident.getOwner() == player
                    && trident.pickup == AbstractArrow.Pickup.ALLOWED) {
                player.getInventory().placeItemBackInInventory(trident.getPickupItemStackOrigin().copy());
            }
            entity.discard();
        }
        level.getChunkSource().removeTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(TICKET), TICKET_DISTANCE);
        data.clearVictoryExit();
        if (player == null) return;
        if ("victory".equals(result)) {
            if (player.isAlive() && inRealm(player.level())) data.startVictoryExit(player.getUUID(), VICTORY_EXIT_TICKS);
            ItemStack letter = MyriadCalamity.CHALLENGE_LETTER.get().getDefaultInstance();
            player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(letter));
            player.sendSystemMessage(Component.translatable("message.myriad_calamity.zomboss_victory"));
            showVictoryCountdown(player, VICTORY_EXIT_TICKS);
        } else {
            message(player, result);
        }
    }

    private static void returnHome(ServerPlayer player, ZombossArenaData data) {
        var point = data.returns.get(player.getUUID());
        ServerLevel target = player.level().getServer().overworld();
        Vec3 destination = null;
        float yaw = player.getYRot(), pitch = player.getXRot();
        if (point != null) {
            var id = Identifier.tryParse(point.dimension());
            ServerLevel saved = id == null ? null : player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
            if (saved != null && !inRealm(saved)) {
                target = saved;
                destination = findSafe(saved, player, point.position());
                yaw = point.yaw();
                pitch = point.pitch();
            }
        }
        if (destination == null) {
            target = player.level().getServer().overworld();
            destination = player.adjustSpawnLocation(target, target.getRespawnData().pos()).getBottomCenter();
        }
        teleport(player, target, destination, yaw, pitch);
        if (player.level() == target) {
            data.returns.remove(player.getUUID());
            data.setDirty();
        }
    }

    private static Vec3 findSafe(ServerLevel level, ServerPlayer player, Vec3 origin) {
        for (int radius = 0; radius <= 4; radius++) {
            for (int y = 0; y <= 12; y++) {
                for (int sign : new int[]{1, -1}) {
                    if (y == 0 && sign == -1) continue;
                    for (int x = -radius; x <= radius; x++) {
                        for (int z = -radius; z <= radius; z++) {
                            if (radius > 0 && Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                            Vec3 pos = origin.add(x, y * sign, z);
                            BlockPos block = BlockPos.containing(pos);
                            if (!level.isInWorldBounds(block) || !level.getWorldBorder().isWithinBounds(block)) continue;
                            level.getChunkAt(block);
                            if (!level.getFluidState(block).isEmpty() || !level.getFluidState(block.above()).isEmpty()) continue;
                            if (!level.getBlockState(block.below()).isFaceSturdy(level, block.below(), Direction.UP)) continue;
                            if (level.noCollision(player, player.getBoundingBox().move(pos.subtract(player.position())))) return pos;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static void teleport(ServerPlayer player, ServerLevel level, Vec3 pos, float yaw, float pitch) {
        TRANSFERRING.add(player.getUUID());
        try {
            player.stopRiding();
            player.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), yaw, pitch, true);
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
        } finally {
            TRANSFERRING.remove(player.getUUID());
        }
    }

    static int victoryCountdownSeconds(int remainingTicks) {
        return (remainingTicks + 19) / 20;
    }

    private static void showVictoryCountdown(ServerPlayer player, int ticks) {
        player.sendOverlayMessage(Component.translatable("message.myriad_calamity.zomboss_victory_countdown",
            victoryCountdownSeconds(ticks)));
    }

    private static void message(ServerPlayer player, String key) {
        player.sendOverlayMessage(Component.translatable("message.myriad_calamity.zomboss_" + key));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDefeat(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !inRealm(player.level())) return;
        var data = ZombossArenaData.get(player.level().getServer());
        boolean challenger = isChallenger(player, data);
        boolean dying = challenger && data.boss.isDying();
        if (data.inVictoryExit(player.getUUID())) data.clearVictoryExit();
        if (!dying && !data.returns.containsKey(player.getUUID())) return;
        event.setCanceled(true);
        player.setHealth(1);
        player.clearFire();
        player.invulnerableTime = 60;
        if (challenger && !dying) finish(player.level(), data, "defeated");
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = ZombossArenaData.get(player.level().getServer());
        if (data.inVictoryExit(player.getUUID())) data.clearVictoryExit();
        if (inRealm(player.level()) && isChallenger(player, data) && !data.boss.isDying()) {
            finish(player.level(), data, "interrupted");
        }
    }

    @SubscribeEvent
    public static void travel(EntityTravelToDimensionEvent event) {
        if (TRANSFERRING.contains(event.getEntity().getUUID())) return;
        if (inRealm(event.getEntity().level()) || LEVEL.equals(event.getDimension())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void cleanOrphans(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !inRealm(level)) return;
        Entity entity = event.getEntity();
        if (!(entity instanceof Zomboss) && !Zomboss.hasEncounterOwner(entity)) return;
        Zomboss boss = ZombossArenaData.get(level.getServer()).boss;
        if (boss == null || entity != boss && !boss.ownsEncounterEntity(entity)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void enforceBounds(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !inRealm(level)
                || entity instanceof ServerPlayer || entity instanceof Zomboss.Part) return;
        confine(entity);
    }

    private static void confine(Entity entity) {
        // The RV owns its wall collisions and flies partly outside during its entrance.
        if (entity instanceof ZombossProjectile projectile && projectile.isRv()) return;
        AABB box = entity.getBoundingBox();
        if (entity.isRemoved() || encloses(box)) return;
        if (entity instanceof Projectile || entity instanceof ZombossProjectile) {
            entity.discard();
            return;
        }
        double halfWidth = Math.max(box.getXsize(), box.getZsize()) * .5;
        if (halfWidth * 2 >= MAX_Z - MIN_Z || box.getYsize() > CEILING - FLOOR) {
            if (entity instanceof ServerPlayer player) teleport(player, player.level(), ENTRY, player.getYRot(), player.getXRot());
            else entity.discard();
            return;
        }
        Vec3 safe = clamp(entity.position(), halfWidth, entity.getY() - box.minY, box.maxY - entity.getY());
        entity.stopRiding();
        entity.teleportTo(safe.x, safe.y, safe.z);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.resetFallDistance();
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (!inRealm(event.getLevel())) return;
        if (event.getItemStack().is(MyriadCalamity.CELESTIAL_ORB.get())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            event.getEntity().sendOverlayMessage(Component.translatable("message.myriad_calamity.celestial_orb_zomboss_arena")
                .withStyle(ChatFormatting.RED));
            return;
        }
        if (event.getItemStack().is(MyriadCalamity.HULK_HAMMER.get())
                || event.getItemStack().is(MyriadCalamity.DEBUG_PROJECTILE_STICK.get())) return;
        event.setCanceled(true);
        if (event.getItemStack().is(MyriadCalamity.CHALLENGE_LETTER.get())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (event.getEntity() instanceof ServerPlayer player) useLetter(player);
        } else event.setCancellationResult(InteractionResult.PASS);
    }

    @SubscribeEvent
    public static void protectBuckets(PlayerInteractEvent.RightClickItem event) {
        if (!inRealm(event.getLevel())) return;
        if (event.getItemStack().is(MyriadCalamity.CELESTIAL_ORB.get())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            event.getEntity().sendOverlayMessage(Component.translatable("message.myriad_calamity.celestial_orb_zomboss_arena")
                .withStyle(ChatFormatting.RED));
            return;
        }
        if (event.getItemStack().getItem() instanceof BucketItem) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void protectBreak(BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !inRealm(level)) return;
        var data = ZombossArenaData.get(level.getServer());
        if (!canMineTombstone(event.getPlayer() instanceof ServerPlayer player && isChallenger(player, data),
                data.tombstoneBases.contains(event.getPos()), event.getState().is(MyriadCalamity.ZOMBOSS_TOMBSTONE_BASE.get()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tombstoneDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || !inRealm(level)) return;
        var data = ZombossArenaData.get(level.getServer());
        Zomboss boss = data.boss;
        if (boss == null) return;
        if (boss.isDying() && event.getEntity() instanceof ServerPlayer player && isChallenger(player, data)) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float scale = 1;
        Entity attacker = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        if (Zomboss.friendlySummonDamage(attacker, event.getEntity()) || Zomboss.friendlySummonDamage(direct, event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        Entity summonSource = attacker != null && boss.ownsSummon(attacker) ? attacker : direct;
        if (summonSource != null && boss.ownsEncounterEntity(summonSource)) {
            scale *= boss.tombstoneEffects(summonSource.position()).outgoing() * MyriadConfig.zombossSummonDamageMultiplier();
        }
        if (boss.ownsSummon(event.getEntity())) scale *= boss.tombstoneEffects(event.getEntity().position()).incoming();
        if (scale != 1) event.setAmount(event.getAmount() * scale);
    }

    @SubscribeEvent
    public static void protectPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level level && inRealm(level)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void protectFluid(BlockEvent.FluidPlaceBlockEvent event) {
        if (event.getLevel() instanceof Level level && inRealm(level)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void protectExplosion(ExplosionEvent.Detonate event) {
        if (inRealm(event.getLevel())) event.getAffectedBlocks().clear();
    }
}
