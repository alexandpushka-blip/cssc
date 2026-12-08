package tech.templar.base.mixins;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EntityRenderDispatcher.class)
public interface IEntityRenderDispatcherEquipment {
   @Accessor("equipmentAssets")
   EquipmentAssetManager templar$getEquipmentAssets();

   @Accessor("atlasManager")
   AtlasManager templar$getAtlasManager();
}
