package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.shaders.ShaderType;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.features.module.visuals.CustomWorld;

@Mixin(ShaderManager.class)
public class SodiumChunkShaderMixin {
    @ModifyReturnValue(method = "getShader", at = @At("RETURN"))
    private String templar$patchTerrainShader(String original, Identifier id, ShaderType type) {
        if (type == ShaderType.VERTEX && id.getNamespace().equals("sodium")) {
            String path = id.getPath().endsWith(".vsh") ? id.getPath() : id.getPath() + ".vsh";
            String current = CustomWorld.patchSodiumWindShader(path, original);
            return current == null ? original : current;
        }
        return original;
    }
}
