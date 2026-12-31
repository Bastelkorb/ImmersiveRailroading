package cam72cam.mod.render.opengl;

import cam72cam.mod.resource.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Stream;

public class MinecraftTexture implements Texture {
    private final Identifier id;

    public MinecraftTexture(Identifier id) {
        this.id = id;
    }

    @Override
    public int getId() {
        TextureManager texManager = Minecraft.getInstance().getTextureManager();

        // It would load the texture on its own since 1.21.4, and show a missing one instead of asking us
        var tex = texManager./*? if >=1.21.4 {*//*byPath.get*//*?} else {*/getTexture/*?}*/(id.internal);
        //noinspection ConstantConditions
        if (tex == null) {
            try {
                if (/*? if >=1.19 {*/Minecraft.getInstance().getResourceManager().getResource(id.internal).isPresent()/*?} else {*//*Minecraft.getInstance().getResourceManager().hasResource(id.internal)*//*?}*/) {
                    texManager./*? if >=1.21.4 {*//*registerAndLoad*//*?} else {*/register/*?}*/(id.internal, new SimpleTexture(id.internal));
                    tex = texManager.getTexture(id.internal);
                }
            } catch (Exception ex) {
                // Pass
            }

            if (tex == null) {
                // Fallback to zips
                texManager./*? if >=1.21.4 {*//*registerAndLoad*//*?} else {*/register/*?}*/(id.internal, new SimpleTexture(id.internal) {
                    @Override
                    //? if >=1.21.4 {
                    /*public net.minecraft.client.renderer.texture.TextureContents loadContents(ResourceManager p_118140_) throws IOException {
                        return net.minecraft.client.renderer.texture.TextureContents.load(
                    *///?} else {
                    protected SimpleTexture.TextureImage getTextureImage(ResourceManager p_118140_) {
                        return SimpleTexture.TextureImage.load(
                    //?}
                            new ResourceManager() {
                            @Override
                            public Set<String> getNamespaces() {
                                throw new RuntimeException("INVALID");
                            }

                            //? if >=1.19 {
                            @Override
                            public List<Resource> getResourceStack(ResourceLocation p_10730_) {
                                throw new RuntimeException("INVALID");
                            }

                            @Override
                            public Map<ResourceLocation, Resource> listResources(String p_215563_, Predicate<ResourceLocation> p_215564_) {
                                throw new RuntimeException("INVALID");
                            }

                            @Override
                            public Map<ResourceLocation, List<Resource>> listResourceStacks(String p_215565_, Predicate<ResourceLocation> p_215566_) {
                                throw new RuntimeException("INVALID");
                            }
                            //?} else {
                            /*@Override
                            public boolean hasResource(ResourceLocation location) {
                                throw new RuntimeException("INVALID");
                            }

                            @Override
                            public List<Resource> getResources(ResourceLocation location) {
                                throw new RuntimeException("INVALID");
                            }

                            @Override
                            public Collection<ResourceLocation> listResources(String path, Predicate<String> filter) {
                                throw new RuntimeException("INVALID");
                            }
                            *///?}

                            //? if <1.15 {
                            /*@Override
                            public void add(PackResources pack) {
                                throw new RuntimeException("INVALID");
                            }
                            *///?}

                            //? if >=1.16 {
                            @Override
                            public Stream<PackResources> listPacks() {
                                throw new RuntimeException("INVALID");
                            }
                            //?}

                            //? if >=1.19 {
                            @Override
                            public Optional<Resource> getResource(ResourceLocation resourceLocationIn) {
                                return Optional.of(new Resource(null, MinecraftTexture.this.id::getResourceStream));
                            }
                            //?} else {
                            /*@Override
                            public Resource getResource(ResourceLocation location) throws IOException {
                                return new net.minecraft.server.packs.resources.SimpleResource("internal", MinecraftTexture.this.id.internal, MinecraftTexture.this.id.getResourceStream(), null);
                            }
                            *///?}
                        }, this./*? if >=1.21.4 {*//*resourceId()*//*?} else {*/location/*?}*/);
                    }
                });
                tex = texManager.getTexture(id.internal);
            }
        }
        return tex.getId();
    }
}
