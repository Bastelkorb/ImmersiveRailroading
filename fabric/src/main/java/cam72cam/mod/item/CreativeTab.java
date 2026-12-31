package cam72cam.mod.item;

import cam72cam.mod.ModCore;
//? if >=1.19.3 {
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
//?}
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
//? if >=1.19.3 {
import cam72cam.mod.mixin.accessor.ACreativeModeTab;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Creates/Registers a creative tab for custom items */
public class CreativeTab {
    public CreativeModeTab internal;

    // TODO expose existing creative tabs as constants to be used by mods

    public List<CustomItem> inject = new ArrayList<>();

    /** */
    public CreativeTab(String label, Supplier<ItemStack> stack) {
        ResourceLocation id = label.contains(":") ? ResourceLocation.tryParse(label) : ResourceLocation.fromNamespaceAndPath(ModCore.MODID, label);
        //? if >=1.19.3 {
        internal = FabricItemGroup.builder(/*? if <1.20 {*//*id*//*?}*/)
                                  .title(Component.translatable("itemGroup." + label))
                                  .icon(() -> stack.get().internal())
                                  .displayItems((params, output) -> {
                                      for (CustomItem customItem : inject) {
                                          for (ItemStack itemVariant : customItem.getItemVariants(CreativeTab.this)) {
                                              output.accept(itemVariant.internal(), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                                          }
                                          for (ItemStack itemVariant : customItem.getItemVariants(null)) {
                                              output.accept(itemVariant.internal(), CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
                                          }
                                      }
                                  })
                                  .build();
        ACreativeModeTab.from(internal).setUMCTab();
        //?} else {
        /*internal = net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder.create(id)
                .icon(() -> stack.get().internal())
                .appendItems(items -> {
                    for (CustomItem customItem : inject) {
                        for (ItemStack itemVariant : customItem.getItemVariants(CreativeTab.this)) {
                            items.add(itemVariant.internal());
                        }
                    }
                })
                .build();
        internal./^? if >=1.16 {^/displayName = Component.translatable("itemGroup." + label)/^?} else {^//^langId = label^//^?}^/;
        *///?}
        //? if >=1.20
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, internal);
    }

    /** Wraps minecraft's tabs, don't use directly */
    public CreativeTab(CreativeModeTab tab) {
        this.internal = tab;
    }

    /*
    @Override
    public boolean equals(Object o) {
        return o instanceof CreativeTab && ((CreativeTab)o).internal == this.internal;
    }*/
}
