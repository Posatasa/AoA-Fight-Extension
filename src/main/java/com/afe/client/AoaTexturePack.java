package com.afe.client;

import com.afe.Afe;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.IPackFinder;

import net.minecraft.resources.IResourcePack;
import net.minecraft.resources.ResourcePackInfo;
import net.minecraft.resources.ResourcePackType;
import net.minecraft.resources.data.IMetadataSectionSerializer;
import net.minecraft.resources.data.PackMetadataSection;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.FileNotFoundException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Auto-enables the {@code resourcepacks/afe_aoa_tools} pack shipped inside this mod jar, replacing
 * AoA3's own tool textures without touching AoA3's jar and without the player installing anything.
 *
 * <p>1.16.5 has no {@code AddPackFindersEvent} (that arrived in 1.17). The supported hook is
 * {@link net.minecraft.resources.ResourcePackList#addPackFinder}, which accepts an
 * {@link IPackFinder} whose {@code loadPacks} publishes a {@link ResourcePackInfo}.</p>
 */
public final class AoaTexturePack {
    private AoaTexturePack() {
    }

    @Mod.EventBusSubscriber(modid = Afe.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> Minecraft.getInstance().getResourcePackRepository()
                    .addPackFinder(new AoaPackFinder()));
        }
    }

    private static final class AoaPackFinder implements IPackFinder {
        @Override
        public void loadPacks(Consumer<ResourcePackInfo> consumer, ResourcePackInfo.IFactory factory) {
            IResourcePack pack = new BundledPack();
            consumer.accept(factory.create(
                    "afe_aoa_tools",
                    true,
                    () -> pack,
                    pack,
                    new PackMetadataSection(new StringTextComponent(
                            "AoA Fight Extension - AoA3 tool retexture"), 6),
                    ResourcePackInfo.Priority.TOP,
                    null));
        }
    }

    /** Serves the bundled directory using the mod jar's own class loader. */
    private static final class BundledPack implements IResourcePack {
        private static final String ROOT = "resourcepacks/afe_aoa_tools/";

        private static InputStream open(ResourcePackType type, String namespace, String path)
                throws IOException {
            String full = ROOT + type.getDirectory() + "/" + namespace + "/" + path;
            InputStream in = AoaTexturePack.class.getClassLoader().getResourceAsStream(full);
            if (in == null) {
                throw new FileNotFoundException(full);
            }
            return in;
        }

        @Override
        public InputStream getResource(ResourcePackType type, ResourceLocation location)
                throws IOException {
            return open(type, location.getNamespace(), location.getPath());
        }

        @Override
        public InputStream getRootResource(String fileName) throws IOException {
            InputStream in = AoaTexturePack.class.getClassLoader().getResourceAsStream(ROOT + fileName);
            if (in == null) {
                throw new FileNotFoundException(fileName);
            }
            return in;
        }

        @Override
        public Collection<ResourceLocation> getResources(ResourcePackType type, String namespace,
                                                        String pathIn, int maxDepth, Predicate<String> filter) {
            return Collections.emptyList();
        }

        @Override
        public boolean hasResource(ResourcePackType type, ResourceLocation location) {
            try (InputStream in = open(type, location.getNamespace(), location.getPath())) {
                return true;
            } catch (IOException e) {
                return false;
            }
        }

        @Override
        public Set<String> getNamespaces(ResourcePackType type) {
            Set<String> namespaces = new HashSet<>();
            namespaces.add("aoa3");
            return namespaces;
        }

        @Nullable
        @Override
        public <T> T getMetadataSection(IMetadataSectionSerializer<T> deserializer) {
            return null;
        }

        @Override
        public String getName() {
            return "AoA Fight Extension - AoA3 tool retexture";
        }

        @Override
        public void close() {
        }
    }
}
