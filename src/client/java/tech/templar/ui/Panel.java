package tech.templar.ui;

import java.util.ArrayList;
import java.util.List;

public final class Panel {
   public float x;
   public float y;
   public float width;
   public float height;
   public float scale;
   public String input = "";
   public int cursor;
   public int found;
   public boolean focused;
   public boolean addHovered;
   public int hoveredRow = -1;
   public int removeHoveredRow = -1;
   public int draggedRow = -1;
   public final List<String> rows = new ArrayList<>();
   public boolean presetsOpen;
   public boolean presetToggleHovered;
   public int presetCount;
   public String presetInput = "";
   public int presetCursor;
   public boolean presetFocused;
   public boolean presetSaveHovered;
   public int hoveredPreset = -1;
   public int removeHoveredPreset = -1;
   public final List<String> presetRows = new ArrayList<>();
}
