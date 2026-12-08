import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import tech.templar.render.ambience.SnowCover;
import tech.templar.render.ambience.SnowDriftMesh;
import tech.templar.render.ambience.SnowGeometry;
import tech.templar.render.ambience.SnowGeometry.Rect;

/** Geometry invariants, including negative/far coordinates, detail seams and compressed snow. */
public final class WinterVerification {
   private static int checks;
   public static void main(String[] args) throws Exception {
      Rect unit = new Rect(0, 0, 1, 1);
      for (int x : new int[]{-29999999, -2049, -17, -1, 0, 15, 16, 2047, 29999999}) {
         for (int z : new int[]{-2049, -16, -1, 0, 16, 2047}) {
            List<double[]> fine = mesh(unit, x, z, 0, true, 0);
            List<double[]> coarse = mesh(unit, x, z, 0, false, 0);
            for (double[] p : coarse) {
               require(contains(fine, p), "LOD seam");
            }
            List<double[]> neighbor = mesh(unit, x + 1, z, 0, false, 0);
            for (double[] p : fine) if (close(p[0], 1.0) && p[1] > 64.001) {
               require(boundaryContains(neighbor, p[1], p[2]), "Chunk/block seam");
            }
            for (int depth = 0; depth < 3; depth++) {
               require(SnowDriftMesh.thickness(x + .4, z + .6, depth, 1.0)
                  > SnowDriftMesh.thickness(x + .4, z + .6, depth + 1, 1.0), "Compaction depth");
            }
            for (double[] p : fine) require(p[1] >= 64.0 && p[1] <= 64.25, "Bounded relief");
            require(fine.size() % 3 == 0, "Complete triangles");
         }
      }
      require(mesh(unit, 0, 0, 4, true, 0).isEmpty(), "Fully trampled snow exposes ground");
      require(mesh(unit, 0, 0, 0, false, 15).size() == 6, "Far continuous cover needs only two triangles");
      List<double[]> rounded = new ArrayList<>();
      SnowDriftMesh.emitRounded(unit.polygon(), unit, 64, 19, -23, 0, 1.0, true, 0,
         (x,y,z,nx,ny,nz) -> rounded.add(new double[]{x,y,z,nx,ny,nz}));
      for (double[] p : rounded) {
         require(Double.isFinite(p[3]) && Double.isFinite(p[4]) && Double.isFinite(p[5]), "Finite smooth normal");
         require(Math.abs(p[3]*p[3]+p[4]*p[4]+p[5]*p[5]-1.0)<1.0E-6,"Normalized smooth normal");
      }
      require(rounded.stream().anyMatch(p -> p[0] > 0 && p[0] < .16 && p[1] > 64.01 && p[4] > 0 && p[4] < .95), "Rounded shoulder has sloping geometry");
      require(rounded.stream().filter(p -> p[4] > .9).map(p -> Math.round(p[1]*10000)).distinct().count() > 8,"Uneven hummocks have real height detail");
      watertight(rounded);
      Rect narrow = new Rect(.25,.25,.375,.75);
      SnowDriftMesh.emitRounded(narrow.polygon(), narrow, 64, -7, 41, 0, 1.0, true, 0,
         (x,y,z,nx,ny,nz) -> require(x>=narrow.minX()-1.0E-8 && x<=narrow.maxX()+1.0E-8
            && z>=narrow.minZ()-1.0E-8 && z<=narrow.maxZ()+1.0E-8,"Rounded narrow cap remains supported"));
      SnowCover cover = new SnowCover(unit, -80);
      var foot = SnowGeometry.footprint(.5, .5, 0, 1, .16, .30);
      require(!cover.needsUpdates(0), "Stable cover does not tick");
      for (int i = 0; i < 4; i++) require(cover.stamp(foot, 10 + i), "Footprint contact");
      double area = 0;
      for (var part : cover.regions()) area += SnowGeometry.area(part.polygon());
      require(close(area, 1.0), "Footprints retain disjoint cover area");
      require(cover.regions().stream().anyMatch(r -> r.compaction() == 4), "Deep footprint preserved");
      require(cover.needsUpdates(20), "Footprint schedules recovery");
      cover.recover(1400);
      require(cover.regions().size() == 1 && cover.regions().getFirst().compaction() == 0, "Snow recovers");
      require(!cover.needsUpdates(1400), "Recovered snow stops updating");
      String surfaces = Files.readString(Path.of("src/client/java/tech/templar/render/ambience/AmbienceSurfaces.java"));
      require(!surfaces.contains("RADIUS = 28"), "No old 28-block clipping");
      require(surfaces.contains("getEffectiveRenderDistance"), "Cover follows world view distance");
      System.out.println("Winter geometry: " + checks + " checks passed.");
   }
   private static List<double[]> mesh(Rect rect, int x, int z, int depth, boolean detail, int hidden) {
      List<double[]> out = new ArrayList<>();
      SnowDriftMesh.emit(rect.polygon(), 64, x, z, depth, 1.0, detail, hidden, (a,b,c) -> out.add(new double[]{a,b,c}));
      return out;
   }
   private static boolean close(double a, double b) { return Math.abs(a-b) < 1.0E-8; }
   private static void watertight(List<double[]> mesh) {
      java.util.Map<String,Integer> edges = new java.util.HashMap<>();
      java.util.Map<String,Boolean> bottom = new java.util.HashMap<>();
      for(int i=0;i<mesh.size();i+=3)for(int j=0;j<3;j++) {
         double[] a=mesh.get(i+j),b=mesh.get(i+(j+1)%3);
         String ak=pointKey(a),bk=pointKey(b);
         if(ak.equals(bk))continue;
         String edge=ak.compareTo(bk)<0?ak+"/"+bk:bk+"/"+ak;
         edges.merge(edge,1,Integer::sum);
         bottom.put(edge,a[1]<64.00011&&b[1]<64.00011);
      }
      for(var edge:edges.entrySet())require(edge.getValue()==2 || edge.getValue()==1&&bottom.get(edge.getKey()),"Watertight rounded mesh: "+edge.getKey());
   }
   private static String pointKey(double[] p) { return Math.round(p[0]*1.0E8)+","+Math.round(p[1]*1.0E8)+","+Math.round(p[2]*1.0E8); }
   private static boolean contains(List<double[]> mesh, double[] p) {
      for(int i=0;i<mesh.size();i+=3) {
         double[] a=mesh.get(i), b=mesh.get(i+1), c=mesh.get(i+2);
         double ux=b[0]-a[0],uy=b[1]-a[1],uz=b[2]-a[2];
         double vx=c[0]-a[0],vy=c[1]-a[1],vz=c[2]-a[2];
         double px=p[0]-a[0],py=p[1]-a[1],pz=p[2]-a[2];
         double nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx;
         double area=nx*nx+ny*ny+nz*nz;
         if(area<1.0E-20 || Math.abs(px*nx+py*ny+pz*nz)>Math.sqrt(area)*1.0E-8)continue;
         double uu=ux*ux+uy*uy+uz*uz,uv=ux*vx+uy*vy+uz*vz,vv=vx*vx+vy*vy+vz*vz;
         double pu=px*ux+py*uy+pz*uz,pv=px*vx+py*vy+pz*vz;
         double s=(pu*vv-pv*uv)/(uu*vv-uv*uv),t=(pv*uu-pu*uv)/(uu*vv-uv*uv);
         if(s>=-1.0E-7&&t>=-1.0E-7&&s+t<=1.0+1.0E-7)return true;
      }
      return false;
   }
   private static boolean boundaryContains(List<double[]> mesh, double y, double z) {
      for (int i=0;i<mesh.size();i+=3) for(int a=0;a<3;a++) {
         double[] p=mesh.get(i+a),q=mesh.get(i+(a+1)%3);
         if(!close(p[0],0)||!close(q[0],0)||z<Math.min(p[2],q[2])-1.0E-8||z>Math.max(p[2],q[2])+1.0E-8)continue;
         if(close(p[2],q[2])) { if(close(y,p[1])||close(y,q[1])) return true; }
         else if(close(y,p[1]+(q[1]-p[1])*(z-p[2])/(q[2]-p[2]))) return true;
      }
      return false;
   }
   private static void require(boolean pass, String message) {
      checks++;
      if (!pass) throw new AssertionError(message);
   }
}
