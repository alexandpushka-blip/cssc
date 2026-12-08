package tech.templar.render;
import tech.templar.util.render.ByIndex;
import tech.templar.util.script.LuaSafe;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;

public class ModelPartAnimator {
   public final ArrayList<ByIndex> poseStack = new ArrayList<>();
   public final Int2ObjectOpenHashMap<ArrayList<ByIndex>> byIndex = new Int2ObjectOpenHashMap();
   public final ArrayList<ArrayList<ByIndex>> usedBuckets = new ArrayList<>();

   public List<ByIndex> snapshot() {
      return List.copyOf(this.poseStack);
   }

   public void restore(List<ByIndex> poses) {
      this.clear();
      if (poses != null) {
         for (ByIndex pose : poses) {
            this.poseStack.add(pose);
            this.indexPose(pose);
         }
      }
   }

   public void addPose(int index, int endIndex, ByIndex pose) {
      if (endIndex >= index) {
         pose.index = index;
         pose.endIndex = endIndex;
         this.poseStack.add(pose);
         this.indexPose(pose);
      }
   }

   public void indexPose(ByIndex pose) {
      int index = pose.index;

      while (true) {
         ArrayList<ByIndex> bucket = (ArrayList<ByIndex>)this.byIndex.get(index);
         if (bucket == null) {
            bucket = new ArrayList<>();
            this.byIndex.put(index, bucket);
         }

         if (bucket.isEmpty()) {
            this.usedBuckets.add(bucket);
         }

         bucket.add(pose);
         if (index == pose.endIndex) {
            return;
         }

         index++;
      }
   }

   @LuaSafe
   public void moveX(int indexStart, int indexEnd, float amount) {
      if (amount != 0.0F) {
         this.addPose(indexStart, indexEnd, new TranslateXPose(amount));
      }
   }

   @LuaSafe
   public void moveY(int indexStart, int indexEnd, float amount) {
      if (amount != 0.0F) {
         this.addPose(indexStart, indexEnd, new TranslateYPose(amount));
      }
   }

   @LuaSafe
   public void moveZ(int indexStart, int indexEnd, float amount) {
      if (amount != 0.0F) {
         this.addPose(indexStart, indexEnd, new TranslateZPose(amount));
      }
   }

   @LuaSafe
   public void rotateX(int indexStart, int indexEnd, float amount) {
      if (amount != 0.0F) {
         this.addPose(indexStart, indexEnd, new PitchPose(amount, 0.0F, 0.0F, 0.0F));
      }
   }

   @LuaSafe
   public void rotateY(int indexStart, int indexEnd, float amount) {
      if (amount != 0.0F) {
         this.addPose(indexStart, indexEnd, new YawPose(amount, 0.0F, 0.0F, 0.0F));
      }
   }

   @LuaSafe
   public void rotateZ(int indexStart, int indexEnd, float amount) {
      if (amount != 0.0F) {
         this.addPose(indexStart, indexEnd, new RollPose(amount, 0.0F, 0.0F, 0.0F));
      }
   }

   @LuaSafe
   public void rotateX(int indexStart, int indexEnd, float amount, float x, float y, float z) {
      if (amount != 0.0F) {
         this.addPose(indexStart, indexEnd, new PitchPose(amount, x, y, z));
      }
   }

   @LuaSafe
   public void rotateY(int indexStart, int indexEnd, float amount, float x, float y, float z) {
      if (amount != 0.0F) {
         this.addPose(indexStart, indexEnd, new YawPose(amount, x, y, z));
      }
   }

   @LuaSafe
   public void rotateZ(int indexStart, int indexEnd, float amount, float x, float y, float z) {
      if (amount != 0.0F) {
         this.addPose(indexStart, indexEnd, new RollPose(amount, x, y, z));
      }
   }

   @LuaSafe
   public void scale(int indexStart, int indexEnd, float x, float y, float z) {
      if (x != 1.0F || y != 1.0F || z != 1.0F) {
         this.addPose(indexStart, indexEnd, new ScalePose(x, y, z));
      }
   }

   public void applyPoses(int index, PoseStack matrixStack) {
      ArrayList<ByIndex> poses = (ArrayList<ByIndex>)this.byIndex.get(index);
      if (poses != null) {
         for (int i = poses.size() - 1; i >= 0; i--) {
            poses.get(i).applyPose(matrixStack);
         }
      }
   }

   public void clear() {
      this.poseStack.clear();

      for (ArrayList<ByIndex> bucket : this.usedBuckets) {
         bucket.clear();
      }

      this.usedBuckets.clear();
      if (this.byIndex.size() > 4096) {
         this.byIndex.clear();
      }
   }
}
