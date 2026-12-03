package net.xuwu.myriadcalamity.entity;

import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class SteveJoinAnnouncementTest {
    public static void verify() {
        var announcement = new SteveBoss.JoinAnnouncement();
        var broadcasts = new ArrayList<Component>();
        var tag = new CompoundTag();
        announcement.save(tag);
        check(tag.contains("JoinAnnounced") && !tag.getBoolean("JoinAnnounced"), "A fresh Steve saves an unset announcement flag");

        announcement.load(new CompoundTag());
        announcement.broadcastOnce(broadcasts::add);
        announcement.broadcastOnce(broadcasts::add);
        check(broadcasts.size() == 1, "Repeated appearance hooks broadcast once");
        Component message = broadcasts.get(0);
        check(message.getContents() instanceof TranslatableContents joined
                && joined.getKey().equals("multiplayer.player.joined") && joined.getArgs().length == 1
                && joined.getArgs()[0] instanceof Component name
                && name.getContents() instanceof TranslatableContents translatedName
                && translatedName.getKey().equals("entity.myriad_calamity.steve"),
            "The announcement uses vanilla's player join translation with Steve's localized name");
        check(TextColor.fromLegacyFormat(ChatFormatting.YELLOW).equals(message.getStyle().getColor()), "Vanilla join text is yellow");

        announcement.save(tag);
        check(tag.getBoolean("JoinAnnounced"), "Broadcasting persists JoinAnnounced as true");
        var reloaded = new SteveBoss.JoinAnnouncement();
        reloaded.load(tag.copy());
        reloaded.broadcastOnce(broadcasts::add);
        check(broadcasts.size() == 1, "Reloading the saved boss cannot repeat the announcement");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
