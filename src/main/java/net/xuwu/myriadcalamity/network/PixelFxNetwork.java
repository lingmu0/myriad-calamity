package net.xuwu.myriadcalamity.network;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.world.DebugStickEvents;
import net.xuwu.myriadcalamity.world.PixelFx;

public final class PixelFxNetwork {
    private static final String PROTOCOL = "2";
    private static final SimpleChannel CHANNEL =
        NetworkRegistry.newSimpleChannel(MyriadCalamity.id("pixel_fx"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private PixelFxNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(0, PixelFxPacket.class, PixelFxPacket::encode, PixelFxPacket::decode,
            PixelFxPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, DebugStickAdjustPacket.class, DebugStickAdjustPacket::encode, DebugStickAdjustPacket::decode,
            DebugStickAdjustPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void send(ServerLevel level, PixelFxPacket packet) {
        CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), packet);
    }

    public static void sendDebugStickAdjust() {
        CHANNEL.sendToServer(new DebugStickAdjustPacket());
    }

    public record DebugStickAdjustPacket() {
        public void encode(FriendlyByteBuf buffer) {}

        public static DebugStickAdjustPacket decode(FriendlyByteBuf buffer) {
            return new DebugStickAdjustPacket();
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context ctx = context.get();
            ServerPlayer player = ctx.getSender();
            if (player != null) ctx.enqueueWork(() -> DebugStickEvents.adjustSpeed(player));
            ctx.setPacketHandled(true);
        }
    }

    public record PixelFxPacket(byte kind, byte mode, float x, float y, float z, float vx, float vy, float vz,
                                float startScale, float endScale, int durationTicks, int rgb, boolean additiveGlow) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeByte(kind);
            buf.writeByte(mode);
            buf.writeFloat(x);
            buf.writeFloat(y);
            buf.writeFloat(z);
            buf.writeFloat(vx);
            buf.writeFloat(vy);
            buf.writeFloat(vz);
            buf.writeFloat(startScale);
            buf.writeFloat(endScale);
            buf.writeVarInt(durationTicks);
            buf.writeMedium(rgb);
            buf.writeBoolean(additiveGlow);
        }

        public static PixelFxPacket decode(FriendlyByteBuf buf) {
            return new PixelFxPacket(buf.readByte(), buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readVarInt(), buf.readUnsignedMedium(), buf.readBoolean());
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context ctx = context.get();
            ctx.enqueueWork(() -> PixelFx.handleClient(this));
            ctx.setPacketHandled(true);
        }
    }
}
