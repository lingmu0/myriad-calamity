package net.xuwu.myriadcalamity.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.xuwu.myriadcalamity.MyriadCalamity;

public record PixelFxPayload(byte kind, byte mode, float x, float y, float z, float vx, float vy, float vz,
                             float startScale, float endScale, int durationTicks, int rgb, boolean additiveGlow)
        implements CustomPacketPayload {
    public static final Type<PixelFxPayload> TYPE = new Type<>(MyriadCalamity.id("pixel_fx"));
    public static final StreamCodec<FriendlyByteBuf, PixelFxPayload> STREAM_CODEC =
        StreamCodec.ofMember(PixelFxPayload::write, PixelFxPayload::read);

    private static PixelFxPayload read(FriendlyByteBuf buf) {
        return new PixelFxPayload(buf.readByte(), buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
            buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
            buf.readVarInt(), buf.readUnsignedMedium(), buf.readBoolean());
    }

    private void write(FriendlyByteBuf buf) {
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

    @Override
    public Type<PixelFxPayload> type() { return TYPE; }
}
