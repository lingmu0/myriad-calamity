package net.xuwu.myriadcalamity.item;

import net.minecraft.nbt.CompoundTag;
import net.xuwu.myriadcalamity.item.DebugProjectileStickItem.Settings;

public final class DebugProjectileStickTest {
    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    public static void main(String[] args) {
        var tag = new CompoundTag();
        var defaults = new Settings(2F, 20F);
        check(Settings.read(tag).equals(defaults), "An unconfigured stack uses both defaults");
        tag.putString("Unrelated", "preserved");
        Settings.writeSpeed(tag, 4.75F);
        Settings.writeDamage(tag, 120.5F);
        check(Settings.read(tag.copy()).equals(new Settings(4.75F, 120.5F)),
            "Both exact values round-trip through custom NBT");
        check(tag.getStringOr("Unrelated", "").equals("preserved"), "Setting either property preserves unrelated custom data");

        Settings.writeSpeed(tag, 100F);
        Settings.writeDamage(tag, -50F);
        check(tag.getFloatOr("DebugSpeed", 0F) == 10F && tag.getFloatOr("DebugDamage", 0F) == 1F, "Writers enforce the allowed limits");
        tag.putFloat("DebugSpeed", -12F);
        tag.putDouble("DebugDamage", 1_000_000D);
        check(Settings.read(tag).equals(new Settings(.25F, 100_000F)), "Readers clamp settings written by other tools");
        tag.putFloat("DebugSpeed", Float.NaN);
        tag.putString("DebugDamage", "invalid");
        check(Settings.read(tag).equals(defaults), "Malformed settings recover to their defaults");

        check(defaults.nextSpeed() == 3F && defaults.nextDamage() == 50F, "Each default advances to its successor");
        Settings custom = new Settings(4.75F, 120.5F);
        check(custom.nextSpeed() == 6F && custom.nextDamage() == 250F, "Exact custom values advance to the next larger presets");
        Settings highest = new Settings(8F, 5000F);
        check(highest.nextSpeed() == .5F && highest.nextDamage() == 1F, "Both highest presets wrap to their first presets");
        check(new Settings(10F, 100_000F).nextSpeed() == .5F && new Settings(10F, 100_000F).nextDamage() == 1F,
            "Custom values beyond the highest presets also wrap");
        System.out.println("DebugProjectileStickTest passed");
    }
}
