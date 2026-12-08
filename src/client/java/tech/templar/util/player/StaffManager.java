package tech.templar.util.player;

import java.util.ArrayList;
import java.util.List;
import lombok.Generated;

public class StaffManager {
   public final List<Staff> staffList = new ArrayList<>();

   public void addStaff(String name) {
      if (!this.isStaff(name)) {
         this.staffList.add(new Staff(name));
      }
   }

   public boolean removeStaff(String name) {
      return this.staffList.removeIf(staff -> staff.name().equalsIgnoreCase(name));
   }

   public boolean isStaff(String name) {
      for (Staff staff : this.staffList) {
         if (staff.name().equalsIgnoreCase(name)) {
            return true;
         }
      }

      return false;
   }

   public void clearStaff() {
      this.staffList.clear();
   }

   @Generated
   public List<Staff> getStaffList() {
      return this.staffList;
   }
}
