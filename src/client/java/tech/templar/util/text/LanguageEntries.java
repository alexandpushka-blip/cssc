package tech.templar.util.text;
import tech.templar.util.ui.Entry;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class LanguageEntries {
   public static List<Entry> entries(LanguageSelectScreen screen) {
      try {
         java.lang.reflect.Field listField = LanguageSelectScreen.class.getDeclaredField("languageSelectionList");
         listField.setAccessible(true);
         ObjectSelectionList list = (ObjectSelectionList)listField.get(screen);
         net.minecraft.client.gui.components.Button done = screen.children()
            .stream()
            .filter(
               child -> child instanceof net.minecraft.client.gui.components.Button buttonx
                  && buttonx.getMessage().getContents() instanceof TranslatableContents text
                  && text.getKey().equals("gui.done")
            )
            .map(child -> (net.minecraft.client.gui.components.Button)child)
            .findFirst()
            .orElseThrow();
         List<Entry> result = new ArrayList<>();

         for (Object item : list.children()) {
            java.lang.reflect.Field labelField = item.getClass().getDeclaredField("language");
            java.lang.reflect.Field codeField = item.getClass().getDeclaredField("code");
            labelField.setAccessible(true);
            codeField.setAccessible(true);
            Component label = (Component)labelField.get(item);
            net.minecraft.client.gui.components.Button button = net.minecraft.client.gui.components.Button.builder(
                  label, ignored -> list.setSelected((net.minecraft.client.gui.components.ObjectSelectionList.Entry)item)
               )
               .build();
            Entry entry = new Entry(label, button, null, "");
            entry.english = (String)codeField.get(item);
            entry.selected = () -> list.getSelected() == item;
            entry.doubleClick = () -> done.onPress(new KeyEvent(257, 0, 0));
            result.add(entry);
         }

         return result;
      } catch (ReflectiveOperationException exception) {
         throw new IllegalStateException("Cannot read native language selection", exception);
      }
   }
}
