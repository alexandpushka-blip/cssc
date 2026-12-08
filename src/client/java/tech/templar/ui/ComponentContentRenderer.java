package tech.templar.ui;
import tech.templar.base.module.Category;
import tech.templar.render.core.Color;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.Size;
import tech.templar.base.setting.Targets;
import tech.templar.ui.Theme;
import tech.templar.base.setting.Value;
import tech.templar.render.BlurAware;
import tech.templar.render.BlurBatch;
import tech.templar.render.CustomColor;
import tech.templar.render.Font;
import tech.templar.render.BrandLogo;
import tech.templar.render.FontRegistry;
import tech.templar.base.setting.CategoryAnimations;
import tech.templar.base.setting.SettingsRenderer;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Animation;
import tech.templar.util.combat.Arrow;
import tech.templar.util.ui.Entry;
import tech.templar.util.ui.Expansion;
import tech.templar.util.ui.Message;
import tech.templar.util.io.OpenLoader;
import tech.templar.util.math.PositionDelta;
import tech.templar.util.render.Rects;
import tech.templar.util.player.SwapKey;
import tech.templar.util.text.Texts;

import com.ferra13671.cometrenderer.CometRenderer;
import templar.offline.GuiIdentity;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;

public final class ComponentContentRenderer implements BlurAware {
   public final ClickGui gui;
   public final SettingsRenderer settingsRenderer;

   public ComponentContentRenderer(ClickGui gui) {
      this.gui = gui;
      this.settingsRenderer = new SettingsRenderer(gui);
   }

   public void renderGuiContent() {
      long now = System.currentTimeMillis();
      this.gui.searchAnimation.animate(this.gui.searching);
      this.gui.searchAnimation.update();
      this.gui.bindingAnimation.animate(this.gui.bindingModule != null || this.gui.bindingTarget != null);
      this.gui.bindingAnimation.update();
      this.gui.bindWindowAnimation.update();
      this.gui.swapWindowAnimation.animate(this.gui.swapWindowOpen);
      this.gui.swapWindowAnimation.update();
      this.gui.randomizerWindowAnimation.animate(this.gui.randomizerWindowOpen);
      this.gui.randomizerWindowAnimation.update();
      this.gui.prevCategoryChangeAnimation.update();
      if (this.gui.prevCategoryChangeAnimation.getValue() == 0.0) {
         this.gui.currCategory = this.gui.categoryToChange;
      }

      Color.globalAlpha((float)this.gui.animation.getValue());
      float width = 742.0F;
      float height = 445.0F;
      float screenWidth = this.gui.guiScreenWidth();
      float screenHeight = this.gui.guiScreenHeight();
      float x = screenWidth / 2.0F - width / 2.0F + 20.0F;
      float y = screenHeight / 2.0F - height / 2.0F;
      float categoryWidth = 170.0F;
      Font sfbold12 = FontRegistry.sfbold(12);
      Font sfbold13 = FontRegistry.sfbold(13);
      Font sfbold14 = FontRegistry.sfbold(14);
      Font sfbold15 = FontRegistry.sfbold(15);
      Font icons13 = FontRegistry.icons(13);
      Font icons15 = FontRegistry.icons(15);
      Font icons19 = FontRegistry.icons(19);
      Font icons20 = FontRegistry.icons(20);
      Font icons16 = FontRegistry.icons(16);
      float searchIconWidth = icons20.getTextWidth("\ue8b6");
      double mouseX = mc.mouseHandler.xpos();
      double mouseY = mc.mouseHandler.ypos();
      double searchProgress = this.gui.searchAnimation.getValue();
      float searchBoxX = ClickGui.searchFieldX(x, width, searchIconWidth, searchProgress);
      float searchBoxWidth = ClickGui.searchFieldWidth(searchProgress);
      boolean searchTriggerHovered = !this.gui.searching
         && PositionDelta.isHovered(mouseX, mouseY, ClickGui.searchTriggerX(x, width, searchIconWidth), y + 5.0F, 28.0F, 30.0F);
      boolean searchBoxHovered = this.gui.searching
         && searchBoxWidth > 0.0F
         && PositionDelta.isHovered(mouseX, mouseY, searchBoxX, y + 9.0F, searchBoxWidth, 24.0F);
      boolean searchCloseHovered = this.gui.searching
         && searchProgress > 0.0
         && PositionDelta.isHovered(mouseX, mouseY, ClickGui.searchCloseX(x, width, searchIconWidth, searchProgress), y + 10.0F, 22.0F, 20.0F);
      float gearX = ClickGui.gearButtonX(x, width, searchProgress);
      boolean headerActionsEnabled = !this.gui.swapWindowOpen && !this.gui.randomizerWindowOpen;
      boolean gearHovered = headerActionsEnabled && PositionDelta.isHovered(mouseX, mouseY, gearX, y + 9.0F, 24.0F, 24.0F);
      this.gui.searchHoveredAnimation.animate(searchTriggerHovered);
      if (searchTriggerHovered) {
         this.gui.wantCursor(221188, 1);
      }

      this.gui.searchHoveredAnimation.update();
      this.gui.gearHoveredAnimation.animate(gearHovered);
      this.gui.gearHoveredAnimation.update();
      if (gearHovered) {
         this.gui.wantCursor(221188, 1);
      }

      if (this.gui.columns != null) {
         float maxScroll = -(Math.max(this.gui.columns.x, this.gui.columns.y) - (y + height - this.gui.scrollBottomInset()));
         float targetScroll = Math.clamp(this.gui.activeScroll(), Math.min(maxScroll, 0.0F), 0.0F);
         this.gui.setActiveScroll(targetScroll);
         this.gui.scroll.animate(targetScroll);
         this.gui.scroll.update();
      }

      if (this.gui.animation.getTarget() != 0.0 || !(this.gui.animation.getValue() < 0.4F)) {
         new BlurBatch(BlurAware.blurProvider()).rectSized(x, y, width - 20.0F, height, 12.0F).build().tryDraw().close();
      }

      new Rects()
         .rectSizedColor(x, y, width - 20.0F, height, 12.0F, AccentUtil.bg(240.0))
         .rectSizedColor(x + 1.0F, y + 43.0F, width - 22.0F, 0.1F, 0.0F, AccentUtil.surface2(255.0))
         .rectSizedColor(x + categoryWidth + 23.0F, y + 44.0F, 0.1F, height - 44.0F, 0.0F, AccentUtil.surface2(255.0))
         .rectSizedColor(
            x + categoryWidth + 25.0F, y + 45.0F, width - 20.0F - (categoryWidth + 27.0F), height - 45.0F, ClickGui.CONTENT_CORNERS, AccentUtil.bgDeep(35.0)
         )
         .rectSizedColor(
            (float)(x + width / 2.0F + -20.0F - searchIconWidth / 2.0F + 10.0F - 70.0 * this.gui.searchAnimation.getValue()),
            y + 9.0F,
            (float)(140.0 * this.gui.searchAnimation.getValue()),
            24.0F,
            8.0F,
            Color.of(255.0F, 255.0F, 255.0F, 7.0 * this.gui.searchAnimation.getValue())
         )
         .build()
         .tryDraw()
         .close();
      String build = GuiIdentity.number();
      Color colorGlass = Color.interpolateColors(
         AccentUtil.textMuted(255.0 * (1.0 - this.gui.searchAnimation.getValue())),
         AccentUtil.accent(255.0 * (1.0 - this.gui.searchAnimation.getValue())),
         this.gui.searchHoveredAnimation.getValue()
      );

      float logoHeight = 22.0F;
      float logoWidth = BrandLogo.draw(x + 6.0F, y + 3.0F, logoHeight, AccentUtil.accent(255.0));
      try (Texts headerText = new Texts(FontRegistry.sfbold(17))) {
         String brandMain = "Templar";
         String brandSuffix = " Exploit";
         Font brandFont = FontRegistry.sfbold(17);
         float brandX = x + 6.0F + logoWidth + 5.0F;
         headerText.text(new PickerTitle(brandMain, brandX, y + 10.0F).withFont(brandFont).withColor(AccentUtil.textPrimary(255.0)));
         float suffixX = brandX + brandFont.getTextWidth(brandMain);
         headerText.text(new PickerTitle(brandSuffix, suffixX, y + 10.0F).withFont(brandFont).withColor(AccentUtil.accent(255.0)));
         headerText.text(new PickerTitle("26.2", x + categoryWidth, y + 12.0F).withFont(sfbold15).withColor(AccentUtil.accentDim(255.0)))
            .text(
               new PickerTitle(build, x + width - 15.0F - 20.0F - sfbold15.getTextWidth(build), y + 12.0F)
                  .withFont(sfbold15)
                  .withColor(AccentUtil.accentDim(255.0))
            )
            .text(new PickerTitle("\ue8b6", x + width / 2.0F + -20.0F, y + 9.0F).withFont(icons20).withColor(colorGlass).centered())
            .text(
               new PickerTitle("\ue8b8", gearX + 12.0F, y + 11.0F)
                  .withFont(icons16)
                  .withColor(Color.interpolateColors(AccentUtil.textMuted(255.0), AccentUtil.accent(255.0), this.gui.gearHoveredAnimation.getValue()))
                  .centered()
            )
            .build()
            .tryDraw()
            .close();
         String searchQuery = this.gui.searchField.text();
         String searchQueryLower = searchQuery.isEmpty() ? "" : searchQuery.toLowerCase();
         if (this.gui.searchAnimation.getValue() > 0.0) {
            this.gui.closeHoveredAnimation.animate(searchCloseHovered);
            this.gui.closeHoveredAnimation.update();
            Color colorClose = Color.interpolateColors(
               AccentUtil.textMuted(255.0 * this.gui.searchAnimation.getValue()),
               AccentUtil.accent(255.0 * this.gui.searchAnimation.getValue()),
               this.gui.closeHoveredAnimation.getValue()
            );
            float fieldX = (float)(x + 6.0F + width / 2.0F + -20.0F - searchIconWidth / 2.0F + 10.0F - 70.0 * this.gui.searchAnimation.getValue());
            float searchClipRight = (float)(fieldX - 25.0F + 133.0 * this.gui.searchAnimation.getValue());
            float searchFadeEnd = searchClipRight - 3.0F;
            float searchFadeStart = searchFadeEnd - 14.0F;

            try (
               Rects searchRects = new Rects();
               Texts searchText = new Texts(sfbold14);
            ) {
               CometRenderer.getScissorStack()
                  .push(this.gui.guiScissor((int)(fieldX - 25.0F), (int)y, (int)(133.0 * this.gui.searchAnimation.getValue()), 999));
               float typedWidth = this.gui
                  .searchField
                  .render(
                     searchRects,
                     searchText,
                     sfbold14,
                     fieldX,
                     y + 9.0F,
                     24.0F,
                     "",
                     (float)this.gui.searchAnimation.getValue(),
                     now,
                     searchFadeStart,
                     searchFadeEnd
                  );
               String suggestion = this.gui.searchSuggestion(searchQuery);
               if (this.gui.searchField.focused && suggestion != null) {
                  String tail = suggestion.substring(searchQuery.length());
                  searchText.text(
                     new PickerTitle(tail, fieldX + typedWidth + 1.0F, y + 12.0F)
                        .withColor(AccentUtil.textSecondary(95.0 * this.gui.searchAnimation.getValue()))
                        .withRightFade(searchFadeStart, searchFadeEnd)
                  );
               }

               searchRects.build().tryDraw().close();
               searchText.build().tryDraw().close();
               CometRenderer.getScissorStack().pop();
               new Texts(icons15)
                  .text(
                     new PickerTitle(
                           "\ue5cd", (float)(x + width / 2.0F + -20.0F - searchIconWidth / 2.0F + 60.0 * this.gui.searchAnimation.getValue()), y + 12.0F
                        )
                        .withColor(colorClose)
                  )
                  .build()
                  .tryDraw()
                  .close();
            }
         }

         try (
            Rects categoryRects = new Rects();
            Texts categoryText = new Texts(FontRegistry.wicon(14));
         ) {
            for (java.util.Map.Entry<Category, CategoryAnimations> category : this.gui.categoryes.entrySet()) {
               float entryTop = ClickGui.categoryEntryTop(category.getKey(), y, height);
               category.getValue().categoryAnimation.animate(this.gui.categoryToChange == category.getKey());
               category.getValue()
                  .hoveredAnimation
                  .animate(PositionDelta.isHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), x + 10.0F, entryTop + 1.0F, categoryWidth, 28.0F));
               category.getValue().hoveredAnimation.update();
               if (PositionDelta.isHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), x + 10.0F, entryTop + 1.0F, categoryWidth, 28.0F)) {
                  this.gui.wantCursor(221188, 1);
               }

               category.getValue().categoryAnimation.update();
               Color hoveredColor = AccentUtil.highlight(
                  Math.min(10.0 * (category.getValue().categoryAnimation.getValue() + category.getValue().hoveredAnimation.getValue()), 10.0)
               );
               String icon = "";
               switch ((Category)category.getKey()) {
                  case Combat:
                     icon = "b";
                     break;
                  case Movement:
                     icon = "c";
                     break;
                  case Visuals:
                     icon = "d";
                     break;
                  case Player:
                     icon = "e";
                     break;
                  case Misc:
                     icon = "h";
                     break;
                  case Macros:
                     icon = "G";
                     break;
                  case Accounts:
                     icon = "y";
               }

               String categoryLabel = category.getKey().name();
               Color colorIcon = Color.interpolateColors(
                  AccentUtil.textSecondary(255.0), AccentUtil.accent(255.0), category.getValue().categoryAnimation.getValue()
               );
               Color colorText = Color.interpolateColors(
                  AccentUtil.textSecondary(255.0), AccentUtil.textPrimary(255.0), category.getValue().categoryAnimation.getValue()
               );
               categoryRects.rectSizedColor(x + 10.0F, entryTop, categoryWidth, 30.0F, 8.0F, hoveredColor);
               categoryText.text(new PickerTitle(icon, x + 22.0F, entryTop + 7.0F).withColor(colorIcon))
                  .text(new PickerTitle(categoryLabel, x + 40.0F, entryTop + 6.0F).withFont(sfbold14).withColor(colorText));
               if (category.getKey() != Category.Macros && category.getKey() != Category.Accounts) {
                  categoryText.text(
                     new PickerTitle(String.valueOf(category.getKey().ordinal() + 1), x + categoryWidth - 8.0F, entryTop + 7.0F)
                        .withFont(sfbold12)
                        .withColor(AccentUtil.accentDim(255.0))
                  );
               }
            }

            categoryRects.build().tryDraw().close();
            categoryText.build().tryDraw().close();
            y += (float)this.gui.scroll.getValue();
            float leftColumnY = y;
            float leftColumnY2 = screenHeight / 2.0F - height / 2.0F + 40.0F;
            float rightColumnY = y;
            float rightColumnY2 = screenHeight / 2.0F - height / 2.0F + 40.0F;
            CometRenderer.getScissorStack()
               .push(
                  this.gui
                     .guiScissor(
                        (int)(x + categoryWidth + 25.0F),
                        (int)(screenHeight / 2.0F - height / 2.0F + 45.0F),
                        (int)(width - 20.0F - (categoryWidth + 27.0F)),
                        (int)(height - 45.0F)
                     )
               );
            if (this.gui.prevCategoryChangeAnimation.getValue() == 0.0) {
               this.gui.categoryChangeAnimation.animate(1.0);
            }

            this.gui.categoryChangeAnimation.update();
            Color.globalAlpha(
               (float)(
                     this.gui.prevCategoryChangeAnimation.getValue() > 0.0
                        ? this.gui.prevCategoryChangeAnimation.getValue()
                        : this.gui.categoryChangeAnimation.getValue()
                  )
                  * (float)this.gui.animation.getValue()
            );
            this.gui.bindText.update();
            int visibleModuleIndex = 0;

            for (java.util.Map.Entry<Module, Animation> module : this.gui.orderedModules()) {
               boolean bool = !searchQuery.isEmpty() && !module.getKey().getInfo().displayName().toLowerCase().contains(searchQueryLower);
               if (this.gui.currCategory != Category.Macros
                  && this.gui.currCategory != Category.Accounts
                  && (!this.gui.searching || !bool)
                  && (module.getKey().getInfo().category() == this.gui.currCategory || !searchQuery.isEmpty() && !bool)) {
                  boolean placeLeft = ClickGui.placeModuleLeft(visibleModuleIndex++);
                  x = screenWidth / 2.0F - width / 2.0F + (placeLeft ? 0.0F : categoryWidth * 1.5F) + 20.0F;
                  y = placeLeft ? leftColumnY : rightColumnY;
                  module.getValue()
                     .animate(
                        PositionDelta.isHovered(
                           mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), x + categoryWidth + 40.0F, y + 60.0F, width / 2.0F - categoryWidth + 40.0F, 33.5F
                        )
                     );
                  module.getValue().update();
                  float settingHeight = !module.getKey().getSettings().isEmpty() ? 8.0F : 0.0F;

                  for (Setting<?> setting : module.getKey().getSettings()) {
                     if (setting.isVisible()) {
                        Setting baseExpansionProgress = setting;
                        switch (baseExpansionProgress) {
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
                              Arrow stacks = (Arrow)baseExpansionProgress;
                              float stackAdderX = x + categoryWidth + 80.0F;
                              if (!stacks.getStacks().isEmpty()) {
                                 for (ItemStack stack : stacks.getStacks()) {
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
                  expansion.update();
                  boolean hasSettings = ClickGui.hasVisibleSettings(module.getKey());
                  float baseExpansionProgress = hasSettings ? (float)expansion.animation.getValue() : 0.0F;
                  float fullSettingHeight = hasSettings ? settingHeight : 0.0F;
                  float layoutSettingHeight = fullSettingHeight * baseExpansionProgress;
                  float expansionProgress = baseExpansionProgress * this.gui.guiCloseDetailsProgress;
                  settingHeight = fullSettingHeight * expansionProgress;
                  if (!(y > screenHeight / 2.0F + height / 2.0F - 60.0F) && !(y + layoutSettingHeight < screenHeight / 2.0F - height / 2.0F - 60.0F)) {
                     try (
                        Rects moduleRects = new Rects();
                        Texts moduleText = new Texts(sfbold14);
                     ) {
                        float moduleClipX = x + categoryWidth + 39.0F;
                        float moduleClipY = y + 59.0F;
                        float moduleClipWidth = width / 2.0F - categoryWidth + 42.0F;
                        float moduleClipHeight = 35.5F + settingHeight;
                        int moduleClipLeft = Mth.floor(moduleClipX - 2.0F);
                        int moduleClipTop = Mth.floor(moduleClipY - 2.0F);
                        int moduleClipRight = Mth.ceil(moduleClipX + moduleClipWidth + 2.0F);
                        int moduleClipBottom = Mth.ceil(moduleClipY + moduleClipHeight);
                        CometRenderer.getScissorStack()
                           .push(this.gui.guiScissor(moduleClipLeft, moduleClipTop, moduleClipRight - moduleClipLeft, moduleClipBottom - moduleClipTop + 2));
                        Color color = Color.interpolateColors(
                           AccentUtil.surface(255.0), AccentUtil.accentSurface(255.0), module.getKey().getAnimation().getValue()
                        );
                        Color colorCircle = Color.interpolateColors(
                           AccentUtil.textMuted(255.0), AccentUtil.accent(255.0), module.getKey().getAnimation().getValue()
                        );
                        Color colorLine = Color.interpolateColors(AccentUtil.surfaceLine(255.0), AccentUtil.accent(255.0), module.getValue().getValue());
                        module.getKey().getFavoriteAnimation().animate(module.getKey().isFavorite());
                        module.getKey().getFavoriteAnimation().update();
                        float favoriteX = ClickGui.favoriteButtonX(x, categoryWidth, width);
                        float favoriteY = ClickGui.favoriteButtonY(y);
                        boolean favoriteHovered = PositionDelta.isHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), favoriteX, favoriteY, 18.0F, 18.0F);
                        if (PositionDelta.isHovered(
                           mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), x + categoryWidth + 39.0F, y + 59.0F, width / 2.0F - categoryWidth + 42.0F, 35.5F
                        )) {
                           this.gui.wantCursor(221188, 1);
                        }

                        if (favoriteHovered) {
                           this.gui.wantCursor(221188, 3);
                        }

                        String keyDisplay = "";
                        if (module.getKey().getBind().getKey() != -1) {
                            keyDisplay = tech.templar.util.render.GetKeyUtil.formatKeyName(module.getKey().getBind().stringKey());
                        }

                        if (module.getKey().getBind().getKey() != -1 && keyDisplay.isBlank()) {
                           keyDisplay = "UNKNOWN";
                        }

                        boolean blank = keyDisplay.isBlank();
                        if (this.gui.isBindingModule(module.getKey()) && this.gui.bindingAnimation.getValue() > 0.0) {
                            keyDisplay = tech.templar.util.render.GetKeyUtil.formatKeyName(this.gui.bindText.getOutput().toString());
                        }

                        boolean showEmptyBind = keyDisplay.isBlank()
                           && (this.gui.bindingAnimation.getValue() == 0.0 || !this.gui.isBindingModule(module.getKey()));
                        float keyDisplayWidth = sfbold14.getTextWidth(keyDisplay);
                        float keyDisplayHeight = blank ? icons16.getTextHeight() : sfbold14.getTextHeight();
                        moduleRects.rectSizedColor(
                              x + categoryWidth + 39.0F, y + 59.0F, width / 2.0F - categoryWidth + 42.0F, 35.5F + settingHeight, 9.0F, colorLine
                           )
                           .rectSizedColor(
                              x + categoryWidth + 40.0F, y + 60.0F, width / 2.0F - categoryWidth + 40.0F, 33.5F + settingHeight, 8.0F, AccentUtil.bg(255.0)
                           )
                           .rectSizedColor(
                              x + categoryWidth + 42.0F + (width / 2.0F - categoryWidth + 40.0F) - 34.0F, y + 60.0F + 16.75F - 6.75F, 23.0F, 13.5F, 7.0F, color
                           )
                           .rectSizedColor(
                              (float)(
                                 x + categoryWidth + 42.0F + (width / 2.0F - categoryWidth + 40.0F) - 32.0F + module.getKey().getAnimation().getValue() * 9.0
                              ),
                              y + 62.0F + 16.75F - 6.75F,
                              9.5F,
                              9.5F,
                              5.0F,
                              colorCircle
                           )
                           .rectSizedColor(
                              x + categoryWidth + 49.0F,
                              y + 61.0F + 16.75F - keyDisplayHeight / 2.0F,
                              (showEmptyBind ? 16 : 6) + keyDisplayWidth,
                              16.0F,
                              3.0F,
                              AccentUtil.accentDim(255.0)
                           );
                        if (showEmptyBind) {
                           moduleText.text(
                              new PickerTitle("\ue5cd", x + categoryWidth + 49.0F, y + 59.0F + 16.75F - icons16.getTextHeight() / 2.0F)
                                 .withFont(icons16)
                                 .withColor(AccentUtil.accent(255.0))
                           );
                        } else {
                           moduleText.text(
                              new PickerTitle(keyDisplay, x + categoryWidth + 52.0F, y + 60.0F + 16.75F - sfbold14.getTextHeight() / 2.0F)
                                 .withColor(AccentUtil.accent(255.0))
                           );
                        }

                        float disclosureX = favoriteX - 17.0F;
                        float moduleNameFadeEnd = (hasSettings ? disclosureX : favoriteX) - 3.0F;
                        moduleText.text(
                           new PickerTitle(
                                 module.getKey().getInfo().displayName(),
                                 x + (showEmptyBind ? 10 : 0) + categoryWidth + 60.0F + keyDisplayWidth,
                                 y + 60.0F + 16.75F - sfbold14.getTextHeight() / 2.0F
                              )
                              .withColor(AccentUtil.textSecondary(255.0))
                              .withRightFade(moduleNameFadeEnd - 14.0F, moduleNameFadeEnd)
                        );
                        if (hasSettings) {
                           String disclosureGlyph = expansion.expanded ? "\ue5ce" : "\ue5cf";
                           moduleText.text(
                              new PickerTitle(
                                    disclosureGlyph,
                                    disclosureX + (16.0F - icons16.getTextWidth(disclosureGlyph)) / 2.0F,
                                    favoriteY + (18.0F - icons16.getTextHeight()) / 2.0F + (expansion.expanded ? 0.0F : 1.0F)
                                 )
                                 .withFont(icons16)
                                 .withColor(Color.interpolateColors(AccentUtil.textMuted(255.0), AccentUtil.accent(255.0), expansionProgress))
                           );
                        }

                        String favoriteGlyph = "\uf09a";
                        moduleText.text(
                           new PickerTitle(
                                 favoriteGlyph,
                                 favoriteX + (18.0F - icons16.getTextWidth(favoriteGlyph)) / 2.0F,
                                 favoriteY + (18.0F - icons16.getTextHeight()) / 2.0F
                              )
                              .withFont(icons16)
                              .withColor(
                                 Color.interpolateColors(
                                    favoriteHovered ? AccentUtil.textSecondary(255.0) : AccentUtil.textMuted(255.0),
                                    Color.of(255, 199, 46, 255),
                                    module.getKey().getFavoriteAnimation().getValue()
                                 )
                              )
                        );
                        float modulesAlpha = (float)(
                              this.gui.prevCategoryChangeAnimation.getValue() > 0.0
                                 ? this.gui.prevCategoryChangeAnimation.getValue()
                                 : this.gui.categoryChangeAnimation.getValue()
                           )
                           * (float)this.gui.animation.getValue();
                        if (hasSettings && expansionProgress > 0.001F && expansionProgress < 0.999F) {
                           float bloom = (float)Math.sin(expansionProgress * Math.PI);
                           float bloomHeight = Math.max(0.0F, settingHeight - 2.0F);
                           if (bloomHeight > 0.5F) {
                              moduleRects.rectSizedColor(
                                 x + categoryWidth + 45.0F,
                                 y + 94.0F,
                                 width / 2.0F - categoryWidth + 30.0F,
                                 bloomHeight,
                                 7.0F,
                                 AccentUtil.accentDim(16.0F * bloom)
                              );
                           }
                        }

                        float settingsReveal = expansionProgress;
                        if (settingsReveal > 0.001F) {
                           this.settingsRenderer
                              .render(
                                 module,
                                 expansionProgress,
                                 fullSettingHeight,
                                 y,
                                 modulesAlpha,
                                 screenHeight,
                                 height,
                                 x,
                                 categoryWidth,
                                 width,
                                 sfbold14,
                                 sfbold13,
                                 icons19,
                                 screenWidth,
                                 moduleRects,
                                 moduleText
                              );
                        }

                        moduleRects.build().tryDraw().close();
                        moduleText.build().tryDraw().close();
                        CometRenderer.getScissorStack().pop();
                        if (placeLeft) {
                           leftColumnY2 += layoutSettingHeight + 45.0F;
                           leftColumnY += layoutSettingHeight + 45.0F;
                        } else {
                           rightColumnY2 += layoutSettingHeight + 45.0F;
                           rightColumnY += layoutSettingHeight + 45.0F;
                        }
                     }
                  } else if (placeLeft) {
                     leftColumnY2 += layoutSettingHeight + 45.0F;
                     leftColumnY += layoutSettingHeight + 45.0F;
                  } else {
                     rightColumnY2 += layoutSettingHeight + 45.0F;
                     rightColumnY += layoutSettingHeight + 45.0F;
                  }
               }
            }

            this.gui.columns = new Vec2(leftColumnY2, rightColumnY2);
            if (this.gui.currCategory == Category.Macros) {
               this.gui.renderMacros(screenWidth, screenHeight, now);
            }

            if (this.gui.currCategory == Category.Accounts) {
               this.gui.renderAccounts(screenWidth, screenHeight, now);
            }

            CometRenderer.getScissorStack().pop();
            this.gui.renderScrollBar(screenWidth, screenHeight);
            this.gui.renderColorPicker(screenWidth, screenHeight);
            this.gui.renderBindWindow(screenWidth, screenHeight);
            this.gui.renderSwapWindow(screenWidth, screenHeight);
            if (searchCloseHovered) {
               this.gui.wantCursor(221188, 4);
            } else if (searchBoxHovered) {
               this.gui.wantCursor(this.gui.searchField.focused ? 221186 : 221188, 3);
            }

            if (this.gui.editingSlider != null) {
               this.gui.wantCursor(221186, 3);
            }

            if (this.gui.dragging != null) {
               this.gui.wantCursor(221189, 4);
            }

            this.gui.applyCursor();
            Color.globalAlpha(1.0F);
         }
      }
   }

}
