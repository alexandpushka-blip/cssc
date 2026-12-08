package tech.templar.ui;
import tech.templar.base.module.Category;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.Size;
import tech.templar.base.setting.Targets;
import tech.templar.base.setting.Value;
import tech.templar.render.BlurAware;
import tech.templar.render.CustomColor;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.util.render.Animation;
import tech.templar.util.combat.Arrow;
import tech.templar.util.ui.Entry;
import tech.templar.util.ui.Expansion;
import tech.templar.util.ui.Message;
import tech.templar.util.io.OpenLoader;
import tech.templar.util.math.PositionDelta;
import tech.templar.util.text.RankSymbols;
import tech.templar.util.ui.SharedState;
import tech.templar.util.player.SwapKey;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.IdentityHashMap;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import tech.templar.Templar;

public final class ComponentInput implements BlurAware {
   public final ClickGui gui;

   public ComponentInput(ClickGui gui) {
      this.gui = gui;
   }

   public boolean mouseScrolled(double hui, double hui2, double hui3, double hui4) {
      if (this.gui.randomizerWindowAnimation.getValue() > 0.001F) {
         return true;
      }

      if (this.gui.currCategory == Category.Macros && this.gui.macroPanel.mouseScrolled(hui4)) {
         return true;
      }

      if (this.gui.currCategory == Category.Accounts && this.gui.accountsPanel.mouseScrolled(hui4, mc.mouseHandler.xpos(), mc.mouseHandler.ypos())) {
         return true;
      }

      this.gui.setActiveScroll(this.gui.activeScroll() + (float)(hui4 * 50.0));
      return this.gui.baseMouseScrolled(hui, hui2, hui3, hui4);
   }

   public boolean charTyped(CharacterEvent event) {
      if (this.gui.randomizerWindowAnimation.getValue() > 0.001F) {
         return true;
      }

      if (this.gui.sliderBindField.focused) {
         this.gui.sliderBindField.typeText(event.codepointAsString());
         return true;
      }

      if (this.gui.currCategory == Category.Macros
         && event.codepointAsString().length() == 1
         && this.gui.macroPanel.charTyped(event.codepointAsString().charAt(0))) {
         return true;
      }

      if (this.gui.currCategory == Category.Accounts && this.gui.accountsPanel.charTyped(event.codepointAsString())) {
         return true;
      }

      if (this.gui.editingString != null) {
         this.gui.editingString.append(event.codepointAsString());
         return true;
      }

      if (this.gui.editingSlider != null) {
         String input = event.codepointAsString();

         for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= '0' && c <= '9' || c == '.' || c == '-') {
               this.gui.sliderInput.append(c);
            }
         }

         return true;
      } else if ((this.gui.bindWindowModule == null && this.gui.bindWindowTarget == null || !(this.gui.bindWindowAnimation.getValue() > 0.0))
         && !(this.gui.swapWindowAnimation.getValue() > 0.0)
         && this.gui.bindingModule == null
         && this.gui.bindingTarget == null
         && this.gui.binding == null) {
         if (this.gui.searching && this.gui.searchField.focused) {
            this.gui.searchField.typeText(RankSymbols.toQwerty(event.codepointAsString()));
            SharedState.guiScroll = 0.0F;
            return true;
         } else {
            return this.gui.baseCharTyped(event);
         }
      } else {
         return this.gui.baseCharTyped(event);
      }
   }

   public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
      double mouseX = mc.mouseHandler.xpos();
      double mouseY = mc.mouseHandler.ypos();
      if (this.gui.randomizerWindowAnimation.getValue() <= 0.001F
         && this.gui.swapWindowAnimation.getValue() <= 0.001F
         && this.gui.currCategory == Category.Macros
         && event.button() == 0
         && this.gui.macroPanel.mouseClicked(mouseX, mouseY, event.button())) {
         return true;
      }

      if (this.gui.randomizerWindowAnimation.getValue() <= 0.001F
         && this.gui.swapWindowAnimation.getValue() <= 0.001F
         && this.gui.currCategory == Category.Accounts
         && event.button() == 0
         && this.gui.accountsPanel.mouseClicked(mouseX, mouseY, event.button())) {
         return true;
      }

      if (this.gui.bindingTarget != null) {
         this.gui.bindingTarget.bind().setKey(event.button());
         this.gui.bindingTarget = null;
         return this.gui.baseMouseClicked(event, doubleClick);
      }

      if (this.gui.bindingModule != null) {
         this.gui.bindingModule.getBind().setKey(event.button());
         this.gui.bindingModule = null;
         return this.gui.baseMouseClicked(event, doubleClick);
      }

      this.gui.editingSlider = null;
      this.gui.editingString = null;
      if (this.gui.componentUtilityWindows.clickRandomizer(event, mouseX, mouseY)) {
         return true;
      }

      if (this.gui.componentUtilityWindows.clickSwap(event, mouseX, mouseY)) {
         return true;
      }

      if (this.gui.componentBindWindows.clickSettingBind(event, mouseX, mouseY)) {
         return true;
      }

      if (this.gui.componentBindWindows.clickModuleBind(event, mouseX, mouseY)) {
         return true;
      }

      if (this.gui.componentColorPicker.mouseClicked(event, mouseX, mouseY)) {
         return true;
      }

      if (this.gui.binding != null) {
         this.gui.binding.getValue().setKey(event.button());
         this.gui.binding = null;
         return this.gui.baseMouseClicked(event, doubleClick);
      }

      float width = 742.0F;
      float height = 445.0F;
      float screenWidth = this.gui.guiScreenWidth();
      float screenHeight = this.gui.guiScreenHeight();
      float x = screenWidth / 2.0F - width / 2.0F + 20.0F;
      float y = screenHeight / 2.0F - height / 2.0F;
      float categoryWidth = 170.0F;
      Font sfbold13 = FontRegistry.sfbold(13);
      Font sfbold14 = FontRegistry.sfbold(14);
      Font icons20 = FontRegistry.icons(20);
      float searchIconWidth = icons20.getTextWidth("\ue8b6");
      double searchProgress = this.gui.searchAnimation.getValue();
      boolean searchFieldHovered = PositionDelta.isHovered(
         mouseX, mouseY, ClickGui.searchFieldX(x, width, searchIconWidth, searchProgress), y + 9.0F, ClickGui.searchFieldWidth(searchProgress), 24.0F
      );
      boolean searchCloseHovered = PositionDelta.isHovered(
         mouseX, mouseY, ClickGui.searchCloseX(x, width, searchIconWidth, searchProgress), y + 10.0F, 22.0F, 20.0F
      );
      float gearX = ClickGui.gearButtonX(x, width, searchProgress);
      if (event.button() == 0 && PositionDelta.isHovered(mouseX, mouseY, gearX, y + 9.0F, 24.0F, 24.0F)) {
         this.gui.openSwapWindow();
         return true;
      }

      if (!this.gui.searching && event.button() == 0) {
         if (PositionDelta.isHovered(mouseX, mouseY, ClickGui.searchTriggerX(x, width, searchIconWidth), y + 5.0F, 28.0F, 30.0F)) {
            this.gui.searching = true;
            this.gui.clicked = true;
            this.gui.searchField.focus();
         }
      } else if (event.button() == 0) {
         if (searchCloseHovered) {
            this.gui.searching = false;
            this.gui.clicked = false;
            this.gui.searchField.clearAnimated();
            this.gui.searchField.unfocus();
         } else if (searchFieldHovered) {
            this.gui.clicked = true;
            this.gui.searchField.focus();
         } else {
            this.gui.clicked = false;
            this.gui.searchField.unfocus();
         }
      }

      if (event.button() == 0 && this.gui.startScrollDrag(mouseX, mouseY)) {
         this.gui.clicked = false;
         this.gui.searchField.unfocus();
         return true;
      }

      for (Category category : this.gui.categoryes.keySet()) {
         if (category != this.gui.categoryToChange
            && event.button() == 0
            && PositionDelta.isHovered(mouseX, mouseY, x + 10.0F, ClickGui.categoryEntryTop(category, y, height), categoryWidth, 30.0F)) {
            this.gui.prevCategoryChangeAnimation.setValue(1.0);
            this.gui.prevCategoryChangeAnimation.setStartValue(1.0);
            this.gui.prevCategoryChangeAnimation.animate(0.0);
            this.gui.categoryChangeAnimation.setValue(0.0);
            this.gui.categoryChangeAnimation.setStartValue(0.0);
            if (category == Category.Accounts) {
               this.gui.accountsPanel.reset();
            }

            this.gui.categoryToChange = category;
         }
      }

      if (PositionDelta.isHovered(mouseX, mouseY, x + categoryWidth + 25.0F, y + 45.0F, width - 20.0F - (categoryWidth + 27.0F), height - 45.0F)) {
         if (this.gui.currCategory == Category.Macros || this.gui.currCategory == Category.Accounts) {
            return this.gui.baseMouseClicked(event, doubleClick);
         }

         y += (float)this.gui.scroll.getValue();
         float leftColumnY = y;
         float rightColumnY = y;
         String clickSearchQuery = this.gui.searchField.text();
         String clickSearchQueryLower = clickSearchQuery.isEmpty() ? "" : clickSearchQuery.toLowerCase();
         int visibleModuleIndex = 0;

         for (java.util.Map.Entry<Module, Animation> module : this.gui.orderedModules()) {
            boolean bool = !clickSearchQuery.isEmpty() && !module.getKey().getInfo().displayName().toLowerCase().contains(clickSearchQueryLower);
            if (this.gui.currCategory != Category.Macros
               && this.gui.currCategory != Category.Accounts
               && (!this.gui.searching || !bool)
               && (module.getKey().getInfo().category() == this.gui.currCategory || !clickSearchQuery.isEmpty() && !bool)) {
               boolean placeLeft = ClickGui.placeModuleLeft(visibleModuleIndex++);
               x = this.gui.guiScreenWidth() / 2.0F - width / 2.0F + (placeLeft ? 0.0F : categoryWidth * 1.5F) + 20.0F;
               y = placeLeft ? leftColumnY : rightColumnY;
               boolean moduleHeaderHovered = PositionDelta.isHovered(
                  mouseX, mouseY, x + categoryWidth + 39.0F, y + 59.0F, width / 2.0F - categoryWidth + 42.0F, 35.5F
               );
               if (event.button() == 2 && moduleHeaderHovered) {
                  this.gui.openBindWindow(module.getKey());
                  this.gui.bindWindowAnimation.animate(1.0);
                  return true;
               }

               float favoriteX = ClickGui.favoriteButtonX(x, categoryWidth, width);
               float favoriteY = ClickGui.favoriteButtonY(y);
               if (event.button() == 0 && PositionDelta.isHovered(mouseX, mouseY, favoriteX, favoriteY, 18.0F, 18.0F)) {
                  module.getKey().setFavorite(!module.getKey().isFavorite());
                  Templar.getInstance().getConfigManager().save("autocfg");
                  return true;
               }

               if (event.button() == 1 && moduleHeaderHovered && ClickGui.hasVisibleSettings(module.getKey())) {
                  Expansion expansion = this.gui.expansion(module.getKey());
                  expansion.toggle();
                  if (!expansion.expanded) {
                     this.gui.dragging = null;
                     this.gui.editingSlider = null;
                     this.gui.editingString = null;
                     this.gui.binding = null;
                     this.gui.pickerSetting = null;
                     this.gui.pickerAnimation.animate(0.0);
                  }

                  return true;
               }

               if (event.button() == 0 && moduleHeaderHovered) {
                  module.getKey().setEnabled(!module.getKey().isEnabled());
                  return true;
               }

               float settingHeight = !module.getKey().getSettings().isEmpty() ? 8.0F : 0.0F;

               for (Setting<?> setting : module.getKey().getSettings()) {
                  if (setting.isVisible()) {
                     Setting expansionProgress = setting;
                     switch (expansionProgress) {
                        case Glow ignored:
                           settingHeight += 26.0F;
                           break;
                        case Size ignored:
                           settingHeight += 39.0F;
                           break;
                        case Message ignored:
                           settingHeight += 50.0F;
                           break;
                        case ColorMode mode:
                           float xMode = x;
                           settingHeight += 52.0F;

                           for (Value modik : mode.getValues()) {
                              float valueWidth = sfbold13.getTextWidth(modik.getDisplayName());
                              if (xMode + categoryWidth + 50.0F + valueWidth > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F) {
                                 xMode = x;
                                 settingHeight += 23.0F;
                              }

                              xMode += valueWidth + 13.0F;
                           }
                           break;
                        case Targets multiMode:
                           float xMode2 = x;
                           settingHeight += 52.0F;

                           for (Glow modik : multiMode.getValues()) {
                              float valueWidth = sfbold13.getTextWidth(modik.getDisplayName());
                              if (xMode2 + categoryWidth + 50.0F + valueWidth > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F) {
                                 xMode2 = x;
                                 settingHeight += 23.0F;
                              }

                              xMode2 += valueWidth + 13.0F;
                           }
                           break;
                        case SwapKey ignored:
                           settingHeight += 31.0F;
                           break;
                        case OpenLoader ignored:
                           settingHeight += 34.0F;
                           break;
                        case CustomColor ignored:
                           settingHeight += 28.0F;
                           break;
                        case Arrow arrow:
                           Arrow stacks = (Arrow)expansionProgress;
                           float stackAdderX = x + categoryWidth + 80.0F;
                           if (!stacks.getStacks().isEmpty()) {
                              for (ItemStack localStack : stacks.getStacks()) {
                                 stackAdderX += 30.0F;
                                 if (stackAdderX > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 5.0F) {
                                    settingHeight += 30.0F;
                                    stackAdderX = x + categoryWidth + 50.0F;
                                 }
                              }
                           }

                           settingHeight += 60.0F;
                           break;
                        default:
                           "пр".length();
                     }
                  }
               }

               Expansion expansion = this.gui.expansion(module.getKey());
               boolean hasSettings = ClickGui.hasVisibleSettings(module.getKey());
               float expansionProgress = hasSettings ? (float)expansion.animation.getValue() : 0.0F;
               settingHeight = hasSettings ? settingHeight * expansionProgress : 0.0F;
               if (expansion.expanded && expansionProgress > 0.98F) {
                  float ySettings = 33.0F;

                  for (Setting<?> setting : module.getKey().getSettings()) {
                     if (setting.isVisible()) {
                        if (setting instanceof Glow checkbox) {
                           if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                              ySettings += 26.0F;
                              continue;
                           }

                           boolean checkboxHovered = PositionDelta.isHovered(
                              mouseX, mouseY, x + categoryWidth + 39.0F, y + 69.0F + ySettings, width / 2.0F - categoryWidth + 42.0F, 16.0F
                           );
                           if (event.button() == 2 && checkboxHovered) {
                              this.gui.openSettingBindWindow(module.getKey(), checkbox);
                              return true;
                           }

                           if (event.button() == 0 && checkboxHovered) {
                              checkbox.setValue(!checkbox.getValue());
                           }

                           ySettings += 26.0F;
                        }

                        if (setting instanceof CustomColor colorSetting) {
                           float swatchX = x + categoryWidth + 37.0F + width / 2.0F - categoryWidth + 42.0F - 25.0F;
                           if (event.button() == 0 && PositionDelta.isHovered(mouseX, mouseY, swatchX - 2.0F, y + 67.0F + ySettings, 20.0F, 20.0F)) {
                              this.gui.openColorPicker(colorSetting, (float)mouseX, (float)mouseY);
                           }

                           ySettings += 28.0F;
                        }

                        if (setting instanceof Message stringSetting) {
                           if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                              ySettings += 50.0F;
                              continue;
                           }

                           float fieldX = x + categoryWidth + 50.0F;
                           float fieldY = y + 88.0F + ySettings;
                           float fieldWidth = width / 2.0F - categoryWidth + 20.0F;
                           if (event.button() == 0 && PositionDelta.isHovered(mouseX, mouseY, fieldX, fieldY, fieldWidth, 22.0F)) {
                              this.gui.editingString = stringSetting;
                           }

                           ySettings += 50.0F;
                        }

                        if (setting instanceof Size slider) {
                           if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                              ySettings += 39.0F;
                              continue;
                           }

                           float valueRight = x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F;
                           boolean sliderValueHovered = PositionDelta.isHovered(mouseX, mouseY, valueRight - 55.0F, y + 66.0F + ySettings, 57.0F, 16.0F);
                           boolean sliderTrackHovered = PositionDelta.isHovered(
                              mouseX, mouseY, x + categoryWidth + 50.0F, y + 84.0F + ySettings, width / 2.0F - categoryWidth + 20.0F, 22.0F
                           );
                           if (event.button() == 2 && sliderValueHovered) {
                              slider.handleValueMiddleClick(System.currentTimeMillis());
                              return true;
                           }

                           if (event.button() == 2 && sliderTrackHovered) {
                              this.gui.openSettingBindWindow(module.getKey(), slider);
                              return true;
                           }

                           if (event.button() == 0 && sliderValueHovered) {
                              this.gui.startSliderEdit(slider);
                           } else if (event.button() == 0 && sliderTrackHovered) {
                              this.gui.dragging = slider;
                           }

                           ySettings += 39.0F;
                        }

                        if (setting instanceof ColorMode mode) {
                           float checkX = x;
                           float checkY = y;
                           float settHeight = 0.0F;

                           for (Value modik : mode.getValues()) {
                              float valueWidth = sfbold13.getTextWidth(modik.getDisplayName());
                              if (checkX + categoryWidth + 50.0F + valueWidth > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F) {
                                 checkX = x;
                                 checkY += 23.0F;
                              }

                              checkX += valueWidth + 13.0F;
                           }

                           settHeight += checkY - y + 52.0F;
                           if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F
                              || y + ySettings + settHeight < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                              ySettings += checkY - y + 52.0F;
                              continue;
                           }

                           float xMode2 = x;
                           float yMode = y;

                           for (Value modik : mode.getValues()) {
                              float valueWidth = sfbold13.getTextWidth(modik.getDisplayName());
                              if (xMode2 + categoryWidth + 50.0F + valueWidth > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F) {
                                 xMode2 = x;
                                 yMode += 23.0F;
                              }

                              if (PositionDelta.isHovered(mouseX, mouseY, xMode2 + categoryWidth + 50.0F, yMode + 92.0F + ySettings, 8.0F + valueWidth, 18.0F)
                                 )
                               {
                                 if (event.button() == 2) {
                                    this.gui.openSettingBindWindow(module.getKey(), mode, modik);
                                    return true;
                                 }

                                 if (event.button() == 0) {
                                    mode.setValue(modik.getValue());
                                    this.gui.modeClickPops.put(modik, System.currentTimeMillis());
                                 }
                              }

                              xMode2 += valueWidth + 13.0F;
                           }

                           ySettings += yMode - y + 52.0F;
                        }

                        if (setting instanceof Targets mode) {
                           float checkX = x;
                           float checkY = y;
                           float settHeight = 0.0F;

                           for (Glow modik : mode.getValues()) {
                              float valueWidth = sfbold13.getTextWidth(modik.getDisplayName());
                              if (checkX + categoryWidth + 50.0F + valueWidth > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F) {
                                 checkX = x;
                                 checkY += 23.0F;
                              }

                              checkX += valueWidth + 13.0F;
                           }

                           settHeight += checkY - y + 52.0F;
                           if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F
                              || y + ySettings + settHeight < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                              ySettings += checkY - y + 52.0F;
                              continue;
                           }

                           float xMode2 = x;
                           float yMode = y;

                           for (Glow modik : mode.getValues()) {
                              float valueWidth = sfbold13.getTextWidth(modik.getDisplayName());
                              if (xMode2 + categoryWidth + 50.0F + valueWidth > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F) {
                                 xMode2 = x;
                                 yMode += 23.0F;
                              }

                              if (PositionDelta.isHovered(mouseX, mouseY, xMode2 + categoryWidth + 50.0F, yMode + 92.0F + ySettings, 8.0F + valueWidth, 18.0F)
                                 )
                               {
                                 if (event.button() == 2) {
                                    this.gui.openSettingBindWindow(module.getKey(), mode, modik);
                                    return true;
                                 }

                                 if (event.button() == 0) {
                                    modik.setValue(!modik.getValue());
                                    this.gui.modeClickPops.put(modik, System.currentTimeMillis());
                                 }
                              }

                              xMode2 += valueWidth + 13.0F;
                           }

                           ySettings += yMode - y + 52.0F;
                        }

                        if (setting instanceof SwapKey bind) {
                           if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                              ySettings += 31.0F;
                              continue;
                           }

                            String key = tech.templar.util.render.GetKeyUtil.formatKeyName(
                               this.gui.binding != null && this.gui.binding == bind ? "..." : bind.getValue().stringKey());
                           if (key.isBlank()) {
                              key = "UNKNOWN";
                           }

                           float keyWidth = sfbold14.getTextWidth(key);
                           if (this.gui.binding == null
                              && PositionDelta.isHovered(
                                 mouseX,
                                 mouseY,
                                 x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 42.0F - 20.0F - keyWidth,
                                 y + 69.0F + ySettings,
                                 8.0F + keyWidth,
                                 19.0F
                              )) {
                              this.gui.binding = bind;
                           }

                           ySettings += 31.0F;
                        }

                        if (setting instanceof Arrow stacks) {
                           if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                              ySettings += 60.0F;
                              continue;
                           }

                           if (PositionDelta.isHovered(mouseX, mouseY, x + categoryWidth + 50.0F, y + 92.0F + ySettings, 25.0F, 25.0F)) {
                              stacks.setValue(null);
                           }

                           float stackAdderX = x + categoryWidth + 80.0F;
                           if (!stacks.getStacks().isEmpty()) {
                              for (ItemStack stack : stacks.getStacks()) {
                                 float stackY = y + 92.0F + ySettings;
                                 if (event.button() == 0 && PositionDelta.isHovered(mouseX, mouseY, stackAdderX + 18.0F, stackY + 18.0F, 8.0F, 8.0F)) {
                                    stacks.removeStack(stack);
                                    IdentityHashMap<ItemStack, Animation> removeAnimations = this.gui.stackRemoveAnimations.get(stacks);
                                    if (removeAnimations != null) {
                                       removeAnimations.remove(stack);
                                    }

                                    return true;
                                 }

                                 if (PositionDelta.isHovered(mouseX, mouseY, stackAdderX, stackY, 25.0F, 25.0F)) {
                                    stacks.setValue(stack);
                                 }

                                 stackAdderX += 30.0F;
                                 if (stackAdderX > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 5.0F) {
                                    ySettings += 30.0F;
                                    stackAdderX = x + categoryWidth + 50.0F;
                                 }
                              }
                           }

                           if (PositionDelta.isHovered(mouseX, mouseY, stackAdderX, y + 92.0F + ySettings, 25.0F, 25.0F) && mc.player != null) {
                              mc.gui.setScreen(new InventoryScreen(mc.player));
                              this.gui.stackWaiting = stacks;
                           }

                           ySettings += 60.0F;
                        }

                        if (setting instanceof OpenLoader button) {
                           if (!(y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F) && !(y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F)
                              )
                            {
                              if (event.button() == 0
                                 && PositionDelta.isHovered(
                                    mouseX, mouseY, x + categoryWidth + 50.0F, y + 71.0F + ySettings, width / 2.0F - categoryWidth + 20.0F, 24.0F
                                 )) {
                                 button.press();
                              }

                              ySettings += 34.0F;
                           } else {
                              ySettings += 34.0F;
                           }
                        }
                     }
                  }
               }

               if (placeLeft) {
                  leftColumnY += settingHeight + 45.0F;
               } else {
                  rightColumnY += settingHeight + 45.0F;
               }
            }
         }
      }

      return this.gui.baseMouseClicked(event, doubleClick);
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.gui.randomizerWindowAnimation.getValue() > 0.001F) {
         if (event.key() == 256) {
            this.gui.closeRandomizerWindow();
         }

         return true;
      } else {
         if (this.gui.currCategory == Category.Macros && this.gui.macroPanel.keyPressed(event.key())) {
            return true;
         }

         if (this.gui.currCategory == Category.Accounts && this.gui.accountsPanel.keyPressed(event.key())) {
            return true;
         }

         if (this.gui.editingString != null) {
            boolean ctrl = InputConstants.isKeyDown(mc.getWindow(), 341) || InputConstants.isKeyDown(mc.getWindow(), 345);
            if (ctrl && event.key() == 86) {
               this.gui.editingString.append(mc.keyboardHandler.getClipboard());
            } else if (ctrl && event.key() == 67) {
               mc.keyboardHandler.setClipboard(this.gui.editingString.getValue());
            } else if (ctrl && event.key() == 88) {
               mc.keyboardHandler.setClipboard(this.gui.editingString.getValue());
               this.gui.editingString.clear();
            } else {
               switch (event.key()) {
                  case 256:
                  case 257:
                  case 335:
                     this.gui.editingString = null;
                     break;
                  case 259:
                     this.gui.editingString.backspace();
                     break;
                  case 261:
                     this.gui.editingString.clear();
               }
            }

            return true;
         } else if (this.gui.editingSlider != null) {
            switch (event.key()) {
               case 256:
                  this.gui.editingSlider = null;
                  break;
               case 257:
               case 335:
                  this.gui.commitSliderEdit();
                  break;
               case 259:
                  if (this.gui.sliderInput.length() > 0) {
                     this.gui.sliderInput.setLength(this.gui.sliderInput.length() - 1);
                  }
            }

            return true;
         } else if (this.gui.bindingTarget != null) {
            if (event.key() == 256) {
               this.gui.bindingTarget = null;
               return this.gui.baseKeyPressed(event);
            } else {
               int finalKey = event.key() == 261 ? -1 : event.key();
               this.gui.bindingTarget.bind().setKey(finalKey);
               this.gui.bindingTarget = null;
               return this.gui.baseKeyPressed(event);
            }
         } else if (!this.gui.sliderBindField.focused) {
            if (this.gui.bindingModule != null) {
               if (event.key() == 256) {
                  this.gui.bindingModule = null;
                  return this.gui.baseKeyPressed(event);
               }

               int finalKey = -1;
               if (event.key() != 261) {
                  finalKey = event.key();
               }

               this.gui.bindingModule.getBind().setKey(finalKey);
               this.gui.bindingModule = null;
               return this.gui.baseKeyPressed(event);
            } else if (this.gui.bindWindowModule != null && this.gui.bindWindowAnimation.getValue() > 0.0) {
               if (event.key() == 256) {
                  this.gui.closeBindWindow();
               }

               return this.gui.baseKeyPressed(event);
            } else if (this.gui.bindWindowTarget != null && this.gui.bindWindowAnimation.getValue() > 0.0) {
               if (event.key() == 256) {
                  this.gui.closeBindWindow();
               }

               return this.gui.baseKeyPressed(event);
            } else if (this.gui.swapWindowAnimation.getValue() > 0.001F) {
               if (event.key() == 256) {
                  this.gui.closeSwapWindow();
               }

               return true;
            } else {
               if (this.gui.pickerSetting != null && this.gui.pickerAnimation.getTarget() == 1.0 && event.key() == 256) {
                  this.gui.closeColorPicker();
                  return true;
               }

               if (event.key() == 257) {
                  this.gui.clicked = false;
                  this.gui.searchField.unfocus();
                  return this.gui.baseKeyPressed(event);
               }

               if (event.key() == 256) {
                  this.gui.clicked = false;
                  this.gui.searchField.unfocus();
                  this.gui.binding = null;
                  this.gui.pickerSetting = null;
                  this.gui.pickerAnimation.setValue(0.0);
                  return this.gui.baseKeyPressed(event);
               }

               if (this.gui.binding != null) {
                  int finalKey = -1;
                  if (event.key() != 261) {
                     finalKey = event.key();
                  }

                  this.gui.binding.getValue().setKey(finalKey);
                  this.gui.binding = null;
               }

               if (this.gui.searching && this.gui.searchField.focused) {
                  if (event.key() == 258) {
                     String suggestion = this.gui.searchSuggestion();
                     if (suggestion != null) {
                        this.gui.searchField.complete(suggestion);
                        SharedState.guiScroll = 0.0F;
                     }

                     return true;
                  } else {
                     if (this.gui.searchField.keyPressed(event.key())) {
                        SharedState.guiScroll = 0.0F;
                     }

                     return true;
                  }
               } else {
                  return this.gui.baseKeyPressed(event);
               }
            }
         } else {
            if (event.key() == 257 || event.key() == 335) {
               this.gui.commitSliderBindValue();
            } else if (event.key() == 256) {
               this.gui.cancelSliderBindValue();
            } else {
               this.gui.sliderBindField.keyPressed(event.key());
            }

            return true;
         }
      }
   }

   public boolean mouseDragged(@NonNull MouseButtonEvent event, double dx, double dy) {
      if (this.gui.randomizerWindowAnimation.getValue() > 0.001F) {
         return true;
      }

      if (event.button() == 0 && this.gui.scrollDragging) {
         double mouseY = event.y() * mc.getWindow().getGuiScale();
         this.gui.updateScrollFromMouse(mouseY);
         return true;
      }

      if (this.gui.currCategory == Category.Macros) {
         this.gui.macroPanel.mouseDragged(event.x() * mc.getWindow().getGuiScale(), event.y() * mc.getWindow().getGuiScale());
      }

      return this.gui.currCategory == Category.Accounts
            && this.gui.accountsPanel.mouseDragged(event.x() * mc.getWindow().getGuiScale(), event.y() * mc.getWindow().getGuiScale(), event.button())
         ? true
         : this.gui.baseMouseDragged(event, dx, dy);
   }

   public boolean mouseReleased(@NonNull MouseButtonEvent event) {
      if (this.gui.randomizerWindowAnimation.getValue() > 0.001F) {
         this.gui.dragging = null;
         if (event.button() == 0) {
            this.gui.scrollDragging = false;
         }

         return true;
      } else {
         if (this.gui.currCategory == Category.Macros
            && event.button() == 0
            && this.gui.macroPanel.mouseReleased(event.x() * mc.getWindow().getGuiScale(), event.y() * mc.getWindow().getGuiScale())) {
            this.gui.dragging = null;
            return true;
         }

         if (this.gui.currCategory == Category.Accounts && this.gui.accountsPanel.mouseReleased(event.button())) {
            this.gui.dragging = null;
            return true;
         }

         this.gui.dragging = null;
         if (event.button() == 0) {
            this.gui.scrollDragging = false;
         }

         if (this.gui.pickerDragSv || this.gui.pickerDragHue) {
         }

         this.gui.pickerDragWindow = false;
         this.gui.pickerDragSv = false;
         this.gui.pickerDragHue = false;
         return this.gui.baseMouseReleased(event);
      }
   }
}
