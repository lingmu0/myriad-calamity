package net.xuwu.myriadcalamity.entity;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class SteveJoinAnnouncementTest {
    public static void run() throws IOException {
        var state = new SteveBoss.JoinAnnouncement();
        state.load(new CompoundTag());
        var messages = new ArrayList<Component>();
        state.broadcastOnce(messages::add);
        state.broadcastOnce(messages::add);
        check(messages.size() == 1, "A new Steve instance broadcasts exactly once");
        Component message = messages.get(0);
        check(message.getStyle().getColor().equals(TextColor.fromLegacyFormat(ChatFormatting.YELLOW)), "The join message is yellow");
        check(message.getContents() instanceof TranslatableContents joined && joined.getKey().equals("multiplayer.player.joined")
                && joined.getArgs().length == 1 && joined.getArgs()[0] instanceof Component name
                && name.getContents() instanceof TranslatableContents translatedName
                && translatedName.getKey().equals("entity.myriad_calamity.steve"),
                "The message uses Minecraft's player-join template and the localized Steve entity name");

        var tag = new CompoundTag();
        state.save(tag);
        check(tag.getBoolean("JoinAnnounced"), "The join flag is saved as JoinAnnounced");
        var bytes = new ByteArrayOutputStream();
        NbtIo.write(tag, new DataOutputStream(bytes));
        var loaded = new SteveBoss.JoinAnnouncement();
        loaded.load(NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()))));
        loaded.broadcastOnce(messages::add);
        check(messages.size() == 1, "A Steve instance restored from NBT never repeats its announcement");
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
