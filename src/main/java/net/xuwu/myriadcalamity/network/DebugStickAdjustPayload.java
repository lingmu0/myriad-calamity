package net.xuwu.myriadcalamity.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.xuwu.myriadcalamity.MyriadCalamity;

public record DebugStickAdjustPayload() implements CustomPacketPayload {
    public static final DebugStickAdjustPayload INSTANCE = new DebugStickAdjustPayload();
    public static final Type<DebugStickAdjustPayload> TYPE = new Type<>(MyriadCalamity.id("debug_stick_adjust"));
    public static final StreamCodec<FriendlyByteBuf, DebugStickAdjustPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<DebugStickAdjustPayload> type() { return TYPE; }
}
