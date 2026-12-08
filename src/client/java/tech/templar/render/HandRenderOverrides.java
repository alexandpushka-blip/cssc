package tech.templar.render;
import tech.templar.util.render.Ticker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public class HandRenderOverrides {
   public static HashMap<String, Boolean> renderAsBlock = new HashMap<>();
   public static HashMap<String, Boolean> translateItem = new HashMap<>();
   public static HashMap<String, Boolean> applyBlockRotation = new HashMap<>();
   public static HashMap<String, Integer> itemSwingSpeed = new HashMap<>();
   public static HashMap<String, Object> useDuration = new HashMap<>();
   public static HashMap<String, Boolean> usingItem = new HashMap<>();
   public static final HashMap<String, Object> registry = new HashMap<>();
   public static final List<Ticker> particles = new ArrayList<>();
   public static final ModelPartAnimator modelPartAnimator = new ModelPartAnimator();
   public static final DebugTextRenderer debugTextRenderer = new DebugTextRenderer();
   public static ItemStack mainHandItem = ItemStack.EMPTY;
   public static ItemStack offHandItem = ItemStack.EMPTY;
   public static ItemStack renderedStack = ItemStack.EMPTY;
}
