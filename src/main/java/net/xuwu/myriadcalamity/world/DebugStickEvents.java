package net.xuwu.myriadcalamity.world;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.item.DebugProjectileStickItem;

@Mod.EventBusSubscriber(modid = MyriadCalamity.ID)
public final class DebugStickEvents {
    private static final SimpleCommandExceptionType NO_STICK = new SimpleCommandExceptionType(
        Component.translatable("message.myriad_calamity.debug_stick.no_stick"));

    private DebugStickEvents() {}

    @SubscribeEvent
    public static void leftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getEntity().isShiftKeyDown() || !(event.getItemStack().getItem() instanceof DebugProjectileStickItem)) return;
        event.setCanceled(true);
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START
                && event.getEntity() instanceof ServerPlayer player) adjustSpeed(player);
    }

    public static void adjustSpeed(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (player.isAlive() && !player.isSpectator() && player.isShiftKeyDown()
                && stack.getItem() instanceof DebugProjectileStickItem) {
            DebugProjectileStickItem.cycleSpeed(player, stack);
        }
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("myriad_debug_stick")
            .then(Commands.literal("speed")
                .then(speedArgument().executes(context -> set(context.getSource(),
                    FloatArgumentType.getFloat(context, "speed"), null))))
            .then(Commands.literal("damage")
                .then(damageArgument().executes(context -> set(context.getSource(),
                    null, FloatArgumentType.getFloat(context, "damage")))))
            .then(Commands.literal("set")
                .then(speedArgument().then(damageArgument().executes(context -> set(context.getSource(),
                    FloatArgumentType.getFloat(context, "speed"), FloatArgumentType.getFloat(context, "damage")))))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Float> speedArgument() {
        return Commands.argument("speed", FloatArgumentType.floatArg(DebugProjectileStickItem.MIN_SPEED, DebugProjectileStickItem.MAX_SPEED));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Float> damageArgument() {
        return Commands.argument("damage", FloatArgumentType.floatArg(DebugProjectileStickItem.MIN_DAMAGE, DebugProjectileStickItem.MAX_DAMAGE));
    }

    private static int set(CommandSourceStack source, Float speed, Float damage) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof DebugProjectileStickItem)) stack = player.getOffhandItem();
        if (!(stack.getItem() instanceof DebugProjectileStickItem)) throw NO_STICK.create();
        if (speed != null) DebugProjectileStickItem.setSpeed(stack, speed);
        if (damage != null) DebugProjectileStickItem.setDamage(stack, damage);
        DebugProjectileStickItem.showSettings(player, stack);
        return 1;
    }
}
