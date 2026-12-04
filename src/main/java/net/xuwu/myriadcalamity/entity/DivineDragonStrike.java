package net.xuwu.myriadcalamity.entity;

/** Attack sound and release frames, measured against the baked sword anchor at 20 game ticks per second. */
public enum DivineDragonStrike {
    SWEEP("slash_sweep", 29, 31, 7.6F),
    VERTICAL("slash_vertical", 33, 37, 7.6F),
    FAN("slash_fan", 23, 25, 7.6F),
    SLAM("slash_slam", 28, 38, 7.8F),
    WIDE_ARC("slash_wide_arc", 41, 43, 7.8F),
    COMBO_FIRST("slash_combo", 27, 29, 7.6F),
    COMBO_SECOND("slash_combo", 46, 48, 7.6F),
    COMBO_THIRD("slash_combo", 69, 71, 7.6F, 1.04F),
    TEMPEST_FIRST("tempest_barrage", 23, 25, 7.6F),
    TEMPEST_SECOND("tempest_barrage", 46, 49, 7.6F),
    TEMPEST_THIRD("tempest_barrage", 65, 67, 7.6F, 1.04F),
    TEMPEST_FOURTH("tempest_barrage", 89, 91, 7.8F),
    TEMPEST_FIFTH("tempest_barrage", 111, 113, 8.0F, 0.94F),
    CATACLYSM("thunder_cataclysm", 79, 82, 7.8F),
    CROSS_GALE_FIRST("cross_gale_cleave", 19, 21, 7.8F),
    CROSS_GALE_SECOND("cross_gale_cleave", 39, 41, 7.8F, 1.05F),
    RING_FIRST("shockwave_ring", 25, 27, 7.8F),
    RING_SECOND("shockwave_ring", 42, 44, 7.8F, 1.05F),
    TWIN_MOON_LOW("twin_moon_slash", 30, 32, 7.8F),
    TWIN_MOON_HIGH("twin_moon_slash", 53, 55, 7.8F, 1.08F),
    FINALE_RING_FIRST("finale_judgment", 48, 50, 7.8F),
    FINALE_RING_SECOND("finale_judgment", 72, 74, 7.8F),
    FINALE_CROSS_FIRST("finale_judgment", 92, 94, 8.0F),
    FINALE_CROSS_SECOND("finale_judgment", 116, 118, 8.0F),
    FINALE_CLEAVE("finale_judgment", 171, 173, 8.0F);

    private final String clip;
    private final int swingTick;
    private final int impactTick;
    private final float volume;
    private final float pitch;

    DivineDragonStrike(String clip, int swingTick, int impactTick, float volume) {
        this(clip, swingTick, impactTick, volume, 0.0F);
    }

    DivineDragonStrike(String clip, int swingTick, int impactTick, float volume, float pitch) {
        this.clip = clip;
        this.swingTick = swingTick;
        this.impactTick = impactTick;
        this.volume = volume;
        this.pitch = pitch;
    }

    public String clip() { return clip; }
    public int swingTick() { return swingTick; }
    public int impactTick() { return impactTick; }
    float volume() { return volume; }
    float pitch() { return pitch; }
}
