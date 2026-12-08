package tech.templar.render;
import tech.templar.util.math.Region;
import tech.templar.util.render.Passe;

import com.ferra13671.cometrenderer.scissor.ScissorRect;
import java.util.ArrayList;
import java.util.List;

public final class BlurPassRegions {
   public static List<ScissorRect> forPass(List<Region> requests, int width, int height, BlurConfig config, int passIndex) {
      if (requests.isEmpty()) {
         return List.of();
      }

      int padX = 8;
      int padY = 8;

      for (int i = passIndex + 1; i < config.passes.length; i++) {
         Passe pass = config.passes[i];
         padX += (int)Math.ceil(Math.abs(pass.getOffset().x()) * pass.getRadius());
         padY += (int)Math.ceil(Math.abs(pass.getOffset().y()) * pass.getRadius());
      }

      List<Region> merged = new ArrayList<>(requests.size());

      for (Region request : requests) {
         Region next = new Region(
            Math.max(0, request.x0() - padX), Math.max(0, request.y0() - padY), Math.min(width, request.x1() + padX), Math.min(height, request.y1() + padY)
         );
         if (next.x0() < next.x1() && next.y0() < next.y1()) {
            boolean joined;
            do {
               joined = false;

               for (int i = 0; i < merged.size(); i++) {
                  Region current = merged.get(i);
                  if (next.overlaps(current)) {
                     next = next.union(current);
                     merged.remove(i);
                     joined = true;
                     break;
                  }
               }
            } while (joined);

            merged.add(next);
         }
      }

      if (merged.size() == 1) {
         Region only = merged.getFirst();
         if (only.x0() == 0 && only.y0() == 0 && only.x1() == width && only.y1() == height) {
            return List.of();
         }
      }

      List<ScissorRect> scissors = new ArrayList<>(merged.size());

      for (Region region : merged) {
         scissors.add(new ScissorRect(region.x0(), height - region.y1(), region.x1() - region.x0(), region.y1() - region.y0()));
      }

      return scissors;
   }
}
