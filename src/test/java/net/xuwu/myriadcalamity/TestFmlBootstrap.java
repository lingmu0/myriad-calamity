package net.xuwu.myriadcalamity;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import sun.misc.Unsafe;

/** Installs a minimal headless FMLLoader instance so standalone unit tests can bootstrap registries. */
public final class TestFmlBootstrap {
    private TestFmlBootstrap() {}

    @SuppressWarnings("unchecked")
    public static void init() {
        try {
            if (FMLLoader.getCurrentOrNull() == null) {
                Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
                theUnsafe.setAccessible(true);
                Unsafe unsafe = (Unsafe) theUnsafe.get(null);
                FMLLoader loader = (FMLLoader) unsafe.allocateInstance(FMLLoader.class);
                Field dist = FMLLoader.class.getDeclaredField("dist");
                dist.setAccessible(true);
                dist.set(loader, Dist.DEDICATED_SERVER);
                Field modList = FMLLoader.class.getDeclaredField("loadingModList");
                modList.setAccessible(true);
                modList.set(loader, LoadingModList.of(List.of(), List.of(), List.of(), List.of(), List.of(), Map.of()));
                Field current = FMLLoader.class.getDeclaredField("current");
                current.setAccessible(true);
                ((AtomicReference<FMLLoader>) current.get(null)).compareAndSet(null, loader);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to initialize headless FMLLoader for test", e);
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }
}
