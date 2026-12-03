package net.xuwu.myriadcalamity.world;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.item.DebugProjectileStickItem;

@EventBusSubscriber(modid = MyriadCalamity.ID)
public final class DebugStickEvents {
    private static final SimpleCommandExceptionType HOLD_STICK = new SimpleCommandExceptionType(
        Component.translatable("message.myriad_calamity.debug_projectile_stick.hold"));

    @SubscribeEvent
    public static void leftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getEntity().isShiftKeyDown() || !(event.getItemStack().getItem() instanceof DebugProjectileStickItem)) return;
        event.setCanceled(true);
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START && event.getEntity() instanceof ServerPlayer player) {
            DebugProjectileStickItem.cycleSpeed(player);
        }
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        var speed = FloatArgumentType.floatArg(DebugProjectileStickItem.MIN_SPEED, DebugProjectileStickItem.MAX_SPEED);
        var damage = FloatArgumentType.floatArg(DebugProjectileStickItem.MIN_DAMAGE, DebugProjectileStickItem.MAX_DAMAGE);
        event.getDispatcher().register(Commands.literal("myriad_debug_stick")
            .then(Commands.literal("speed").then(Commands.argument("speed", speed)
                .executes(context -> set(context, true, false))))
            .then(Commands.literal("damage").then(Commands.argument("damage", damage)
                .executes(context -> set(context, false, true))))
            .then(Commands.literal("set").then(Commands.argument("speed", speed).then(Commands.argument("damage", damage)
                .executes(context -> set(context, true, true))))));
    }

    private static int set(CommandContext<CommandSourceStack> context, boolean speed, boolean damage) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof DebugProjectileStickItem)) stack = player.getOffhandItem();
        if (!(stack.getItem() instanceof DebugProjectileStickItem)) throw HOLD_STICK.create();
        if (speed) DebugProjectileStickItem.setSpeed(stack, FloatArgumentType.getFloat(context, "speed"));
        if (damage) DebugProjectileStickItem.setDamage(stack, FloatArgumentType.getFloat(context, "damage"));
        DebugProjectileStickItem.showSettings(player, stack);
        return 1;
    }
}
