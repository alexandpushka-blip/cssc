package tech.templar.util.ui;
import tech.templar.util.misc.Choice;
import tech.templar.util.render.More;
import tech.templar.util.render.Painter;
import tech.templar.base.setting.PagedSettingsScreen;
import tech.templar.ui.Screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import tech.templar.base.mixins.SettingsCycleAccessor;

public final class Interactions {
   public final Controller controller;
   public final net.minecraft.client.gui.screens.Screen screen;
   public List<Choice> choices = List.of();
   public int selected;
   public int first;
   public int count;
   public int px;
   public int py;
   public int pw;
   public int ph;
   public boolean dragging;
   public double grab;
   public More anchor;
   public EditBox input;
   public boolean invalid;

   public Interactions(Controller controller, net.minecraft.client.gui.screens.Screen screen) {
      this.controller = controller;
      this.screen = screen;
   }

   public boolean click(MouseButtonEvent event, boolean doubleClick) {
      if (this.input != null) {
         if (this.input.isMouseOver(event.x(), event.y())) {
            this.input.mouseClicked(event, doubleClick);
         } else {
            this.commit();
         }

         return true;
      } else if (!this.choices.isEmpty()) {
         if (event.button() == 0
            && event.x() >= this.px + 4
            && event.x() < this.px + this.pw - 4
            && event.y() >= this.py + 4
            && event.y() < this.py + this.ph - 4) {
            int index = this.first + (int)(event.y() - this.py - 4.0) / 18;
            if (event.y() >= this.py + 4 && index >= this.first && index < Math.min(this.first + this.count, this.choices.size())) {
               Runnable action = this.choices.get(index).action();
               this.close();
               action.run();
            }
         } else {
            this.close();
         }

         return true;
      } else {
         if (event.button() == 0 && this.controller.scrollMaximum() > 0.0) {
            ScrollbarThumb bar = this.controller.scrollbar();
            if (bar.hit(event.x(), event.y())) {
               this.dragging = true;
               this.screen.setFocused(null);
               this.grab = event.y() >= bar.thumbTop() && event.y() <= bar.thumbTop() + bar.thumbHeight()
                  ? event.y() - bar.thumbTop()
                  : bar.thumbHeight() / 2.0F;
               this.dragTo(event.y());
               return true;
            }
         }

         for (More row : this.controller.interactiveRows()) {
            if (row.visible && row.active && row.isMouseOver(event.x(), event.y())) {
               if (row.entry.editableNumber()
                  && (event.button() == 1 || doubleClick || event.button() == 0 && event.x() > row.entry.delegate.getX() + row.entry.delegate.getWidth())) {
                  this.edit(row);
                  return true;
               }

               if (event.button() == 1 && row.entry.cycling() && !row.entry.toggle()) {
                  this.cycle(row);
                  return true;
               }
            }
         }

         if (event.button() == 1) {
            for (More tab : this.controller.tabRows()) {
               if (tab.visible && tab.isMouseOver(event.x(), event.y())) {
                  List<Choice> options = new ArrayList<>();

                  for (Page page : PagedSettingsScreen.availablePages(this.controller.graphicsParent())) {
                     options.add(new Choice(page.label(), () -> {
                        net.minecraft.client.gui.screens.Screen next = page.factory().apply(this.screen);
                        if (next != null) {
                           Minecraft.getInstance().gui.setScreen(next);
                        }
                     }));
                  }

                  if (!options.isEmpty()) {
                     this.open(tab, options, 0);
                  }

                  return true;
               }
            }
         }

         return false;
      }
   }

   public void cycle(More row) {
      CycleButton<Object> cycle = (CycleButton<Object>)row.entry.delegate;
      SettingsCycleAccessor access = (SettingsCycleAccessor)cycle;
      List<Object> values = List.copyOf(access.templar$values().getSelectedList());
      List<Choice> options = new ArrayList<>();

      for (Object value : values) {
         options.add(new Choice(access.templar$stringifier().apply(value), () -> {
            if (!value.equals(cycle.getValue())) {
               cycle.setValue(value);
               access.templar$onValueChange().onValueChange(cycle, value);
            }
         }));
      }

      this.open(row, options, Math.max(0, values.indexOf(cycle.getValue())));
   }

   public void open(More row, List<Choice> options, int selected) {
      this.anchor = row;
      this.choices = options;
      this.selected = selected;
      this.count = Math.min(options.size(), Math.max(1, Math.min(10, (this.screen.height - 24) / 18)));
      this.first = Math.max(0, Math.min(selected - this.count / 2, options.size() - this.count));
      float labelWidth = 0.0F;

      for (Choice choice : options) {
         labelWidth = Math.max(labelWidth, Painter.measureText(this.screen, choice.label().getString()));
      }

      int width = Math.clamp((int)Math.ceil(labelWidth) + 30 + (options.size() > this.count ? 5 : 0), 72, 148);
      this.position(row, width, this.count * 18 + 8);
   }

   public void position(More row, int width, int height) {
      this.pw = Math.min(width, Math.max(40, this.screen.width - 16));
      this.ph = height;
      this.px = Math.clamp(row.getX() + row.getWidth() - this.pw, 8, Math.max(8, this.screen.width - this.pw - 8));
      int below = row.getY() + row.getHeight() + 4;
      int above = row.getY() - this.ph - 4;
      this.py = Math.clamp(below + this.ph > this.screen.height - 8 && above >= 8 ? above : below, 8, Math.max(8, this.screen.height - this.ph - 8));
   }

   public void edit(More row) {
      this.anchor = row;
      this.invalid = false;
      this.position(row, 150, 58);
      this.input = new EditBox(this.screen.getFont(), this.px + 7, this.py + 21, this.pw - 14, 16, row.entry.label);
      this.input.setBordered(false);
      this.input.setMaxLength(24);
      this.input.setValue(row.entry.numberText());
      this.input.setHighlightPos(0);
      this.screen.setFocused(this.input);
   }

   public void commit() {
      try {
         double value = Double.parseDouble(this.input.getValue().strip().replace(',', '.'));
         this.anchor.entry.setNumber(value);
         this.anchor.flush();
         this.close();
      } catch (IllegalArgumentException exception) {
         this.invalid = true;
      }
   }

   public void close() {
      if (this.input != null) {
         this.input.setFocused(false);
      }

      this.input = null;
      this.choices = List.of();
      this.invalid = false;
      if (this.anchor != null && this.screen.children().contains(this.anchor)) {
         this.screen.setFocused(this.anchor);
      } else {
         this.screen.setFocused(null);
      }

      this.anchor = null;
   }

   public boolean drag(MouseButtonEvent event) {
      if (this.dragging && event.button() == 0) {
         this.dragTo(event.y());
         return true;
      } else {
         return false;
      }
   }

   public void dragTo(double y) {
      ScrollbarThumb bar = this.controller.scrollbar();
      this.controller.scrollTo((y - bar.top() - this.grab) / Math.max(1.0F, bar.trackHeight() - bar.thumbHeight()) * this.controller.scrollMaximum());
   }

   public boolean release(MouseButtonEvent event) {
      if (this.dragging && event.button() == 0) {
         this.dragging = false;
         return true;
      } else {
         return false;
      }
   }

   public boolean scroll(double amount) {
      if (this.input != null) {
         return true;
      }

      if (this.choices.isEmpty()) {
         return false;
      }

      this.first = Math.clamp(this.first - (int)Math.signum(amount), 0, Math.max(0, this.choices.size() - this.count));
      return true;
   }

   public boolean key(KeyEvent event) {
      if (this.input != null) {
         if (event.isEscape()) {
            this.close();
         } else if (event.key() != 257 && event.key() != 335 && event.key() != 258) {
            this.input.keyPressed(event);
            this.invalid = false;
         } else {
            this.commit();
         }

         return true;
      } else {
         if (this.choices.isEmpty()) {
            return false;
         }

         if (event.isEscape()) {
            this.close();
         } else if (event.key() == 257 || event.key() == 335) {
            Runnable action = this.choices.get(this.selected).action();
            this.close();
            action.run();
         } else if (event.key() == 264 || event.key() == 265) {
            this.selected = Math.clamp(this.selected + (event.key() == 264 ? 1 : -1), 0, this.choices.size() - 1);
            this.first = Math.clamp(this.first, Math.max(0, this.selected - this.count + 1), this.selected);
         }

         return true;
      }
   }

   public boolean character(CharacterEvent event) {
      if (this.input == null) {
         return !this.choices.isEmpty();
      }

      this.input.charTyped(event);
      this.invalid = false;
      return true;
   }

   public void render(Painter painter, float mx, float my) {
      if (this.input != null || !this.choices.isEmpty()) {
         painter.rect(this.px, this.py, this.pw, this.ph, 3.0F, -602926825);
         painter.outline(this.px, this.py, this.pw, this.ph, 3.0F, 0.5F, 809452372);
         if (this.input != null) {
            painter.text(this.anchor.entry.label.getString(), this.px + 7, this.py + 7, 7.0F, -1184269, this.pw - 14);
            painter.rect(this.input.getX() - 2, this.input.getY() - 1, this.input.getWidth() + 4, 18.0F, 2.0F, -16053230);
            painter.outline(this.input.getX() - 2, this.input.getY() - 1, this.input.getWidth() + 4, 18.0F, 2.0F, 0.5F, this.invalid ? -1083519 : -11371526);
            painter.input(this.input);
            painter.text(
               Component.translatable(this.invalid ? "templar.settings.invalid_number" : "templar.settings.number_hint").getString(),
               this.px + 7,
               this.py + 44,
               6.0F,
               this.invalid ? -1083519 : -6052940,
               this.pw - 14
            );
         } else {
            for (int i = 0; i < this.count; i++) {
               int index = this.first + i;
               int y = this.py + 4 + i * 18;
               boolean hover = mx >= this.px + 4 && mx < this.px + this.pw - 4 && my >= y && my < y + 18;
               if (hover || index == this.selected) {
                  painter.rect(this.px + 4, y, this.pw - 8, 17.0F, 2.0F, index == this.selected ? 626162682 : 419430399);
               }

               painter.text(this.choices.get(index).label().getString(), this.px + 9, y + 5, 7.0F, -1184269, this.pw - 30);
               if (index == this.selected) {
                  float checkX = this.px + this.pw - 16;
                  float checkY = y + 8;
                  painter.line(checkX, checkY, checkX + 2.0F, checkY + 2.0F, 0.8F, -11371526);
                  painter.line(checkX + 2.0F, checkY + 2.0F, checkX + 6.0F, checkY - 2.0F, 0.8F, -11371526);
               }
            }

            if (this.choices.size() > this.count) {
               float height = Math.max(8.0F, (float)((this.ph - 8) * this.count) / this.choices.size());
               float y = this.py + 4 + (this.ph - 8 - height) * this.first / Math.max(1.0F, this.choices.size() - this.count);
               painter.rect(this.px + this.pw - 4, y, 1.0F, height, 0.5F, -6052940);
            }
         }
      }
   }
}
