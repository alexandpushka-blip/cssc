package tech.templar.render;
import tech.templar.util.io.AssetReader;
import tech.templar.util.io.Imported;
import tech.templar.util.render.Attachment;
import tech.templar.util.render.HeadAttachment;
import tech.templar.util.render.HeadAttachmentUtil;
import tech.templar.world.Path;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;

public final class RegisterRiggedModelUtil {
   public static final HeadAttachment VANILLA_HEAD = new HeadAttachment(-0.477F, 1.0F, 1.0F, 1.0F);
   public static final int MAX_ENTITY_INSTANCES = 128;
   public static final int MAX_RESIDENT_RIGS = 4;
   public static final Map<String, java.nio.file.Path> FILES = new LinkedHashMap<>();
   public static final Map<String, String> IMPORTED_KEYS = new LinkedHashMap<>();
   public static final Map<String, Int2ObjectOpenHashMap<Imported>> IMPORTED_INSTANCES = new LinkedHashMap<>();
   public static final Map<String, Int2ObjectOpenHashMap<RigTextureLoader>> INSTANCES = new LinkedHashMap<>();
   public static final LinkedHashMap<java.nio.file.Path, AssetReader> RIGS = new LinkedHashMap<>(8, 0.75F, true);
   public static String activeModel;
   public static int entityInstances;

   public static synchronized void registerRiggedModel(String name, java.nio.file.Path file) {
      if (name != null && !name.isBlank() && name.length() <= 48) {
         java.nio.file.Path path = file.toAbsolutePath().normalize();
         FILES.put(name, path);
         IMPORTED_KEYS.remove(name);
         IMPORTED_INSTANCES.remove(name);
         INSTANCES.computeIfAbsent(name, ignored -> new Int2ObjectOpenHashMap());
         clearEntityInstances();
      } else {
         throw new IllegalArgumentException("Invalid model name");
      }
   }

   public static boolean isImportedModel(String name) {
      return IMPORTED_KEYS.containsKey(name);
   }

   public static synchronized void registerImportedModel(String name, String resourceKey) {
      if (name != null && !name.isBlank() && resourceKey != null && resourceKey.matches("[a-z0-9_]+")) {
         IMPORTED_KEYS.put(name, resourceKey);
         IMPORTED_INSTANCES.computeIfAbsent(name, ignored -> new Int2ObjectOpenHashMap());
         clearEntityInstances();
      } else {
         throw new IllegalArgumentException("Invalid bundled model registration");
      }
   }

   public static boolean isRegistered(String name) {
      return name != null && (HeadAttachmentUtil.supports(name) || FILES.containsKey(name) || IMPORTED_KEYS.containsKey(name));
   }

   public static boolean render(
      String name, PlayerModel vanilla, int entityId, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int color, int outline
   ) {
      return render(name, vanilla, entityId, pose, collector, light, overlay, color, outline, 0);
   }

   public static boolean renderFilled(
      String name, PlayerModel vanilla, int entityId, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int color, int outline
   ) {
      return render(name, vanilla, entityId, pose, collector, light, overlay, color, outline, 1);
   }

   public static void renderGlow(String name, PlayerModel vanilla, int entityId, PoseStack pose, SubmitNodeCollector collector, int color) {
      render(name, vanilla, entityId, pose, collector, 15728880, OverlayTexture.NO_OVERLAY, color, 0, 2);
   }

   public static boolean render(
      String name, PlayerModel vanilla, int entityId, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int color, int outline, int pass
   ) {
      if (HeadAttachmentUtil.supports(name)) {
         if (pass == 1) {
            return HeadAttachmentUtil.renderFilled(name, vanilla, entityId, pose, collector, light, overlay, color, outline);
         } else if (pass == 2) {
            HeadAttachmentUtil.renderGlow(name, vanilla, entityId, pose, collector, color);
            return true;
         } else {
            return HeadAttachmentUtil.render(name, vanilla, entityId, pose, collector, light, overlay, color, outline);
         }
      } else {
         Imported imported = imported(name, entityId);
         if (imported != null) {
            imported.copyAngles(vanilla);
            RenderType layer = pass == 1
               ? ModelRenderTargets.surfaceType(imported.texture)
               : (pass == 2 ? ModelRenderTargets.modelType(imported.texture) : RenderTypes.entityTranslucent(imported.texture));
            imported.submit(pose, collector, layer, light, overlay, color, pass == 2 ? 0 : outline);
            return true;
         }

         RigTextureLoader model = model(name, entityId);
         if (model == null) {
            return false;
         }

         model.copyAngles(vanilla, entityId);
         model.submit(pose, collector, light, overlay, color, outline, pass);
         return true;
      }
   }

   public static boolean renderFirstPersonArm(
      String name, PlayerModel vanilla, int entityId, HumanoidArm side, PoseStack pose, SubmitNodeCollector collector, int light
   ) {
      Imported imported = imported(name, entityId);
      if (imported != null) {
         imported.copyAngles(vanilla);
         return imported.renderFirstPersonArm(vanilla, side, pose, collector, light);
      }

      if (HeadAttachmentUtil.supports(name)) {
         return false;
      }

      RigTextureLoader model = model(name, entityId);
      if (model == null) {
         return false;
      }

      model.copyAngles(vanilla, entityId);
      return model.renderFirstPersonArm(vanilla, side, pose, collector, light);
   }

   public static boolean applyHeadBone(String name, int entityId, PoseStack pose) {
      if (HeadAttachmentUtil.supports(name)) {
         return HeadAttachmentUtil.applyHeadBone(name, entityId, pose);
      } else {
         Imported imported = cachedImported(name, entityId);
         if (imported != null) {
            imported.applyHeadAttachment(pose);
            return true;
         } else {
            RigTextureLoader model = cached(name, entityId);
            return model != null && model.applyHeadAttachment(pose);
         }
      }
   }

   public static HeadAttachment headAttachment(String name) {
      if (HeadAttachmentUtil.supports(name)) {
         Attachment attachment = HeadAttachmentUtil.headAttachment(name);
         return new HeadAttachment(attachment.rimY(), attachment.inverseScaleX(), attachment.inverseScaleY(), attachment.inverseScaleZ());
      } else {
         String key = IMPORTED_KEYS.get(name);
         return key == null ? VANILLA_HEAD : new HeadAttachment(Imported.headRim(key), 1.0F, 1.0F, 1.0F);
      }
   }

   public static boolean applyHandBone(String name, int entityId, HumanoidArm side, PoseStack pose) {
      if (HeadAttachmentUtil.supports(name)) {
         return HeadAttachmentUtil.applyHandBone(name, entityId, side, pose);
      } else {
         Imported imported = cachedImported(name, entityId);
         if (imported != null) {
            imported.applyHeldItem(side, pose);
            return true;
         } else {
            RigTextureLoader model = cached(name, entityId);
            return model != null && model.applyHandAttachment(side, pose);
         }
      }
   }

   public static boolean applyCapeBone(String name, int entityId, PoseStack pose) {
      if (!HeadAttachmentUtil.supports(name) && !IMPORTED_KEYS.containsKey(name)) {
         RigTextureLoader model = cached(name, entityId);
         return model != null && model.applyCapeAttachment(pose);
      } else {
         return false;
      }
   }

   public static synchronized void clearCache() {
      clearEntityInstances();
      RIGS.clear();
      HeadAttachmentUtil.clearCache();
      RigTextureLoader.clearTextures();
   }

   public static tech.templar.render.CustomModel newGhostModel(String name) {
      if (HeadAttachmentUtil.supports(name)) {
         return new tech.templar.render.CustomModel(HeadAttachmentUtil.newGhostModel(name));
      }

      String key = IMPORTED_KEYS.get(name);
      if (key != null) {
         return new tech.templar.render.CustomModel(Imported.create(name, key));
      }

      java.nio.file.Path file = FILES.get(name);
      return file == null ? null : new tech.templar.render.CustomModel(create(name, file));
   }

   public static synchronized RigTextureLoader model(String name, int entityId) {
      if (!FILES.containsKey(name)) {
         return null;
      }

      if (!name.equals(activeModel)) {
         clearEntityInstances();
         activeModel = name;
      }

      Int2ObjectOpenHashMap<RigTextureLoader> models = INSTANCES.get(name);
      RigTextureLoader result = (RigTextureLoader)models.get(entityId);
      if (result == null) {
         result = create(name, FILES.get(name));
         models.put(entityId, result);
         if (++entityInstances > 128) {
            clearEntityInstances();
            activeModel = name;
            INSTANCES.get(name).put(entityId, result);
            entityInstances = 1;
         }
      }

      return result;
   }

   public static synchronized RigTextureLoader cached(String name, int entityId) {
      return name != null && name.equals(activeModel) && INSTANCES.containsKey(name) ? (RigTextureLoader)INSTANCES.get(name).get(entityId) : null;
   }

   public static synchronized Imported imported(String name, int entityId) {
      String key = IMPORTED_KEYS.get(name);
      if (key == null) {
         return null;
      }

      if (!name.equals(activeModel)) {
         clearEntityInstances();
         activeModel = name;
      }

      Int2ObjectOpenHashMap<Imported> models = IMPORTED_INSTANCES.get(name);
      Imported result = (Imported)models.get(entityId);
      if (result == null) {
         result = Imported.create(name, key);
         models.put(entityId, result);
         if (++entityInstances > 128) {
            clearEntityInstances();
            activeModel = name;
            IMPORTED_INSTANCES.get(name).put(entityId, result);
            entityInstances = 1;
         }
      }

      return result;
   }

   public static synchronized Imported cachedImported(String name, int entityId) {
      return name != null && name.equals(activeModel) && IMPORTED_INSTANCES.containsKey(name) ? (Imported)IMPORTED_INSTANCES.get(name).get(entityId) : null;
   }

   public static RigTextureLoader create(String name, java.nio.file.Path file) {
      java.nio.file.Path path = file.toAbsolutePath().normalize();
      AssetReader rig;
      synchronized (RIGS) {
         rig = RIGS.get(path);
         if (rig == null) {
            rig = RigTextureLoader.loadRig(path);
            RIGS.put(path, rig);

            while (RIGS.size() > 4) {
               RIGS.remove(RIGS.keySet().iterator().next());
            }
         }
      }

      return RigTextureLoader.create(name, rig);
   }

   public static void clearEntityInstances() {
      INSTANCES.values().forEach(Int2ObjectOpenHashMap::clear);
      IMPORTED_INSTANCES.values().forEach(Int2ObjectOpenHashMap::clear);
      entityInstances = 0;
      activeModel = null;
   }
}
