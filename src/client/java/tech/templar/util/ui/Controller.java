package tech.templar.util.ui;
import tech.templar.util.math.Geometry;
import tech.templar.util.render.Iterator;
import tech.templar.util.render.More;
import tech.templar.util.render.Painter;
import tech.templar.util.system.Access;
import tech.templar.util.world.Options;
import tech.templar.config.ConfigUtil;
import tech.templar.render.BlockTextureCache;
import tech.templar.base.setting.PagedSettingsScreen;
import tech.templar.base.setting.SettingsTabScreen;
import tech.templar.base.setting.SettingsText;
import tech.templar.ui.ChoiceListScreen;
import tech.templar.ui.RegisterNativeScreenUtil;
import tech.templar.ui.Screen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.OptionsList.OptionInstanceWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.WorldOptionsScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import tech.templar.base.mixins.SettingsListEntryAccessor;
import tech.templar.base.mixins.SettingsSubScreenAccessor;

public final class Controller {
   public final net.minecraft.client.gui.screens.Screen screen;
   public final Interactions interactions;
   public boolean custom;
   public final boolean video;
   public final OptionsList nativeList;
   public final List<?> nativeListEntries;
   public final List<AbstractWidget> nativeListWidgets = new ArrayList<>();
   public final List<StringWidget> hiddenPauseTitles = new ArrayList<>();
   public final List<Entry> entries = new ArrayList<>();
   public final List<Entry> additional = new ArrayList<>();
   public final List<More> rows = new ArrayList<>();
   public final List<AbstractWidget> installed = new ArrayList<>();
   public final List<More> tabs = new ArrayList<>();
   public final List<More> footerActions = new ArrayList<>();
   public final Map<More, String> tabIds = new IdentityHashMap<>();
   public final SearchIndex searchIndex;
   public final More back;
   public final More done;
   public final More more;
   public final EditBox search;
   public final More clear;
   public Geometry geometry;
   public String query = "";
   public double scroll;
   public int contentHeight;
   public int footerY;
   public long lastFrame;
   public boolean extracting;

   public Controller(net.minecraft.client.gui.screens.Screen screen) {
      this.screen = screen;
      this.interactions = new Interactions(this, screen);
      OptionsList list = screen instanceof OptionsSubScreen ? ((SettingsSubScreenAccessor)screen).templar$optionsList() : null;
      this.nativeList = list;
      this.nativeListEntries = list == null ? List.of() : List.copyOf(list.children());
      if (list != null) {
         for (Object item : list.children()) {
            if (item instanceof SettingsListEntryAccessor entry) {
               for (OptionInstanceWidget option : entry.templar$options()) {
                  this.nativeListWidgets.add(option.widget());
               }
            }
         }
      }

      List<Entry> integrated = RegisterNativeScreenUtil.entries(screen);
      this.custom = integrated != null || screen instanceof SettingsTabScreen || RegisterNativeScreenUtil.automaticLayout(screen, list);
      this.video = screen instanceof VideoSettingsScreen || screen instanceof SettingsTabScreen;
      this.searchIndex = new SearchIndex(screen, screen instanceof OptionsScreen);
      if (integrated != null) {
         this.entries.addAll(integrated);
      } else if (this.custom && screen instanceof OptionsScreen) {
         this.readRoot();
      } else if (this.custom && list != null) {
         this.readList(list);
      } else if (screen instanceof SettingsTabScreen mod) {
         this.entries.addAll(mod.entries());
      }

      if (this.custom && screen instanceof VideoSettingsScreen) {
         this.orderVideo();
      }

      this.entries.forEach(this.searchIndex::annotate);
      this.back = this.action(SettingsText.back(), screen::onClose);
      this.back.entry.icon = "\ue5c4";
      net.minecraft.client.gui.components.Button nativeDone = screen.children()
         .stream()
         .filter(child -> child instanceof net.minecraft.client.gui.components.Button buttonx && done(buttonx))
         .map(child -> (net.minecraft.client.gui.components.Button)child)
         .findFirst()
         .orElse(null);
      this.done = nativeDone == null ? this.action(Component.translatable("gui.done"), screen::onClose) : new More(Entry.from(nativeDone, null, ""));
      this.done.entry.icon = "\ue5ca";
      if (screen instanceof LanguageSelectScreen) {
         for (GuiEventListener child : screen.children()) {
            if (child instanceof net.minecraft.client.gui.components.Button button && key(button.getMessage()).equals("options.font")) {
               this.footerActions.add(new More(Entry.from(button, null, "")));
            }
         }
      }

      this.more = this.action(
         Component.translatable("templar.settings.additional"), () -> Minecraft.getInstance().gui.setScreen(new ChoiceListScreen(screen, this.additional))
      );
      this.search = new EditBox(screen.getFont(), 0, 0, 100, 16, SettingsText.search()) {
         public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
         }
      };
      this.search.setMaxLength(128);
      this.search.setBordered(false);
      this.search.setResponder(value -> {
         this.query = value.strip().toLowerCase(Locale.ROOT);
         this.scroll = 0.0;
         this.rebuildRows();
         this.layout();
      });
      this.clear = this.action(Component.translatable("templar.settings.clear"), () -> {
         this.search.setValue("");
         screen.setFocused(this.search);
      });
      this.clear.entry.icon = "\ue5cd";
      if (this.video) {
         this.buildTabs();
      }

      this.rebuildRows();
   }

   public More action(Component label, Runnable action) {
      net.minecraft.client.gui.components.Button nativeButton = net.minecraft.client.gui.components.Button.builder(label, button -> action.run()).build();
      return new More(new Entry(label, nativeButton, null, ""));
   }

   public void readRoot() {
      Minecraft mc = Minecraft.getInstance();

      for (GuiEventListener child : this.screen.children()) {
         if (child instanceof AbstractWidget widget && !(widget instanceof StringWidget) && !done(widget)) {
            OptionInstance<?> option = widget instanceof AbstractSliderButton ? mc.options.fov() : null;
            Entry entry = Entry.from(widget, option, "");
            entry.icon = iconFor(entry.key());
            this.entries.add(entry);
         }
      }

      net.minecraft.client.gui.screens.Screen vanilla = new VideoSettingsScreen(this.screen, mc, mc.options);
      if (!PagedSettingsScreen.availablePages(vanilla).isEmpty()) {
         net.minecraft.client.gui.components.Button mods = net.minecraft.client.gui.components.Button.builder(
               Component.translatable("templar.settings.mods"), button -> mc.gui.setScreen(new PagedSettingsScreen(vanilla, this.screen))
            )
            .build();
         Entry entry = Entry.from(mods, null, "");
         entry.icon = "\ue8b8";
         this.additional.add(entry);
      }

      java.util.Iterator<Entry> iterator = this.entries.iterator();

      while (iterator.hasNext()) {
         Entry entry = iterator.next();
         if (entry.key().equals("options.telemetry") || entry.key().equals("options.credits_and_attribution")) {
            this.additional.add(entry);
            iterator.remove();
         }
      }
   }

   public void readList(OptionsList list) {
      String section = "";

      for (Object item : list.children()) {
         if (item instanceof SettingsListEntryAccessor entry) {
            for (OptionInstanceWidget option : entry.templar$options()) {
               this.entries.add(Entry.from(option.widget(), option.optionInstance(), section));
            }
         } else if (item instanceof ContainerEventHandler container) {
            for (GuiEventListener child : container.children()) {
               if (child instanceof StringWidget widget) {
                  section = widget.getMessage().getString();
                  this.entries.add(new Entry(widget.getMessage(), null, null, section));
               }
            }
         }
      }

      for (GuiEventListener child : this.screen.children()) {
         if (child instanceof net.minecraft.client.gui.components.Button button && !done(button)) {
            this.entries.add(Entry.from(button, null, ""));
         }
      }
   }

   public static boolean done(AbstractWidget widget) {
      return key(widget.getMessage()).equals("gui.done");
   }

   public static String key(Component component) {
      return component.getContents() instanceof TranslatableContents contents ? contents.getKey() : component.getString();
   }

   public static String iconFor(String key) {
      if (key.contains("fov")) {
         return "\ue8f4";
      } else if (key.contains("skin")) {
         return "\uf19e";
      } else if (key.contains("video")) {
         return "\ue30c";
      } else if (key.contains("language")) {
         return "\ue8e2";
      } else if (key.contains("resourcepack")) {
         return "\ue1a1";
      } else if (key.contains("online") || key.contains("worldOptions")) {
         return "\ue80b";
      } else if (key.contains("sounds")) {
         return "\ue050";
      } else if (key.contains("controls")) {
         return "\ue312";
      } else if (key.contains("chat")) {
         return "\ue0cb";
      } else {
         return key.contains("accessibility") ? "\ue92c" : "\ue88e";
      }
   }

   public void orderVideo() {
      net.minecraft.client.Options options = Minecraft.getInstance().options;
      List<Entry> available = new ArrayList<>(this.entries);
      this.entries.clear();
      this.entries.add(new Entry(Component.translatable("templar.settings.general"), null, null, ""));

      for (OptionInstance<?> option : List.of(options.renderDistance(), options.simulationDistance(), options.gamma(), options.guiScale(), options.fullscreen())) {
         this.moveOption(available, option);
      }

      available.stream().filter(entry -> entry.key().equals("options.fullscreen.resolution")).findFirst().ifPresent(entry -> {
         this.entries.add(entry);
         available.remove(entry);
      });

      for (OptionInstance<?> option : List.of(options.enableVsync(), options.framerateLimit(), options.attackIndicator(), options.showAutosaveIndicator())) {
         this.moveOption(available, option);
      }

      this.entries.add(new Entry(Component.translatable("templar.settings.quality"), null, null, ""));

      for (OptionInstance<?> option : List.of(
         options.improvedTransparency(),
         options.cloudStatus(),
         options.cloudRange(),
         options.weatherRadius(),
         options.cutoutLeaves(),
         options.particles(),
         options.ambientOcclusion(),
         options.biomeBlendRadius(),
         options.entityDistanceScaling(),
         options.entityShadows(),
         options.vignette(),
         options.chunkSectionFadeInTime(),
         options.mipmapLevels(),
         options.textureFiltering(),
         options.maxAnisotropyBit()
      )) {
         this.moveOption(available, option);
      }

      available.stream().filter(entry -> !entry.header).forEach(this.additional::add);
   }

   public void moveOption(List<Entry> available, OptionInstance<?> option) {
      available.stream().filter(entry -> entry.option == option).findFirst().ifPresent(entry -> {
         this.entries.add(entry);
         available.remove(entry);
      });
   }

   public void buildTabs() {
      net.minecraft.client.gui.screens.Screen vanilla = this.screen instanceof SettingsTabScreen mod ? mod.vanilla() : this.screen;
      More minecraft = this.action(Component.literal("Minecraft"), () -> Minecraft.getInstance().gui.setScreen(vanilla));
      minecraft.entry.icon = "\uf205";
      BlockTextureCache.prepare("minecraft");
      this.tabs.add(minecraft);
      List<String> available = ConfigUtil.availableTabs();

      for (String id : available.subList(0, Math.min(2, available.size()))) {
         BlockTextureCache.prepare(id);
         More row = this.action(Component.literal(ConfigUtil.tabName(id)), () -> Minecraft.getInstance().gui.setScreen(new SettingsTabScreen(vanilla, id)));
         row.entry.icon = "\ue8b8";
         this.tabs.add(row);
         this.tabIds.put(row, id);
      }

      if (available.size() > 2) {
         More more = this.action(
            Component.translatable("templar.settings.mods"), () -> Minecraft.getInstance().gui.setScreen(new PagedSettingsScreen(vanilla, this.screen))
         );
         this.tabs.add(more);
         this.tabIds.put(more, "*");
      }

      if (ConfigUtil.shadersAvailable()) {
         BlockTextureCache.prepare("iris");
         this.tabs.add(this.action(Component.translatable("templar.settings.shaders"), () -> ConfigUtil.openShaders(this.screen)));
      }
   }

   public void install() {
      if (this.screen instanceof PauseScreen) {
         for (GuiEventListener child : this.screen.children()) {
            if (child instanceof StringWidget title && title.getMessage().equals(this.screen.getTitle())) {
               title.visible = false;
               this.hiddenPauseTitles.add(title);
            }
         }
      }

      if (this.custom) {
         this.installChildren();
      }

      this.layout();
      if (this.screen instanceof LanguageSelectScreen) {
         this.rows
            .stream()
            .filter(rowx -> rowx.entry.selected.getAsBoolean())
            .findFirst()
            .ifPresent(rowx -> this.scrollTo(rowx.getY() - this.geometry.top() - this.geometry.viewHeight() / 2.0));
      }

      if (SearchIndex.revealKey != null) {
         String key = SearchIndex.revealKey;
         SearchIndex.revealKey = null;
         boolean found = false;

         for (More row : this.rows) {
            if (row.entry.key().equals(key)) {
               this.scroll = Math.max(0, row.getY() - this.geometry.top());
               this.layout();
               this.screen.setFocused(row);
               found = true;
               break;
            }
         }

         if (!found && this.additional.stream().anyMatch(entry -> entry.key().equals(key))) {
            SearchIndex.revealKey = key;
            Minecraft.getInstance().gui.setScreen(new ChoiceListScreen(this.screen, this.additional));
         }
      }
   }

   public boolean customLayout() {
      return this.custom;
   }

   public boolean widgetsStillInstalled() {
      return !this.custom || this.screen.children().contains(this.search);
   }

   public void reconcileWidgets() {
      if (this.custom) {
         if (!((Access)this.screen).templar$hasUnmanagedSettingsRenderables() && !this.nativeListChanged()) {
            List<? extends GuiEventListener> extra = this.screen.children().stream().filter(childx -> !this.installed.contains(childx)).toList();
            if (!extra.isEmpty()) {
               for (GuiEventListener child : extra) {
                  if (!(child instanceof AbstractWidget widget) || !RegisterNativeScreenUtil.standardControl(widget)) {
                     this.retainNativeLayout();
                     return;
                  }
               }

               for (GuiEventListener child : extra) {
                  Entry entry = Entry.from((AbstractWidget)child, null, "");
                  this.searchIndex.annotate(entry);
                  this.entries.add(entry);
               }

               this.rebuildRows();
               this.layout();
            }
         } else {
            this.retainNativeLayout();
         }
      }
   }

   public boolean nativeListChanged() {
      if (this.nativeList == null) {
         return false;
      }

      if (!this.nativeList.children().equals(this.nativeListEntries)) {
         return true;
      }

      int index = 0;

      for (Object item : this.nativeList.children()) {
         if (item instanceof SettingsListEntryAccessor entry) {
            for (OptionInstanceWidget option : entry.templar$options()) {
               if (index >= this.nativeListWidgets.size() || this.nativeListWidgets.get(index++) != option.widget()) {
                  return true;
               }
            }
         }
      }

      return index != this.nativeListWidgets.size();
   }

   public void retainNativeLayout() {
      this.flushPending();
      ((Access)this.screen).templar$restoreSettingsWidgets();
      this.custom = false;
   }

   public boolean manages(AbstractWidget widget) {
      return this.custom
         && (
            this.entries.stream().anyMatch(entry -> entry.delegate == widget)
               || this.installed.stream().anyMatch(child -> child instanceof More row && row.entry.delegate == widget)
         );
   }

   public void rebuildRows() {
      this.rows.clear();
      if (this.query.isEmpty()) {
         this.entries.forEach(entryx -> this.rows.add(new More(entryx)));
      } else {
         Set<String> seen = new HashSet<>();

         for (Entry entry : this.entries) {
            if (!entry.header && entry.matches(this.query)) {
               this.rows.add(new More(entry));
               seen.add(entry.key());
            }
         }

         if (this.screen instanceof OptionsScreen) {
            for (Entry entry : this.searchIndex.find(this.query)) {
               if (seen.add(entry.key())) {
                  this.rows.add(new More(entry));
               }
            }
         }
      }

      if (this.geometry != null && this.custom) {
         this.installChildren();
      }
   }

   public void installChildren() {
      this.installed.clear();
      this.installed.add(this.back);
      this.installed.add(this.search);
      this.installed.add(this.clear);
      this.installed.add(this.done);
      if (!this.additional.isEmpty()) {
         this.installed.add(this.more);
      }

      this.installed.addAll(this.tabs);
      this.installed.addAll(this.footerActions);
      this.rows.stream().filter(row -> !row.entry.header).forEach(this.installed::add);
      if (this.screen instanceof SettingsTabScreen mod) {
         this.installed.addAll(mod.actions());
      }

      ((Access)this.screen).templar$replaceSettingsWidgets(this.installed);
   }

   public void layout() {
      this.geometry = Geometry.of(this.screen.width, this.screen.height, this.video);
      if (!this.custom) {
         if (this.screen instanceof WorldOptionsScreen) {
            int contentBottom = this.screen
               .children()
               .stream()
               .filter(
                  child -> child instanceof AbstractWidget widget && !(widget instanceof StringWidget) && widget != this.done.entry.delegate && widget.visible
               )
               .mapToInt(child -> ((AbstractWidget)child).getY() + ((AbstractWidget)child).getHeight())
               .max()
               .orElse(this.geometry.top());
            this.done.entry.delegate.setY(Math.min(this.screen.height - 38, contentBottom + 12));
         }
      } else {
         int left = this.geometry.left();
         int width = this.geometry.width();
         if (this.screen instanceof LanguageSelectScreen) {
            this.geometry = new Geometry(
               left,
               width,
               this.geometry.top(),
               Math.max(this.geometry.top() + 22, this.screen.height - 64),
               1,
               this.geometry.gap(),
               this.geometry.rowHeight(),
               this.geometry.rowGap()
            );
         }

         boolean narrow = width < 300;
         int headerY = narrow ? 27 : (this.video ? 24 : 27);
         this.back.place(left + 4, headerY, 60, 16, true);
         this.search.setPosition(left + width - 100, headerY);
         this.search.setWidth(88);
         this.search.setHeight(16);
         this.clear.place(left + width - 12, headerY, 12, 16, !this.query.isEmpty());
         if (this.video) {
            int tabColumns = narrow ? Math.min(2, this.tabs.size()) : Math.max(4, this.tabs.size());
            int tabWidth = width / tabColumns;
            int tabY = 49;

            for (int i = 0; i < this.tabs.size(); i++) {
               this.tabs.get(i).place(left + i % tabColumns * tabWidth, tabY + i / tabColumns * 22, tabWidth - 2, 20, true);
            }

            int top = tabY + (this.tabs.size() + tabColumns - 1) / tabColumns * 22 + 7;
            this.geometry = new Geometry(
               left,
               width,
               top,
               Math.max(top + 22, this.screen.height - 46),
               this.geometry.columns(),
               this.geometry.gap(),
               this.geometry.rowHeight(),
               this.geometry.rowGap()
            );
         }

         int y = this.geometry.top();
         int column = 0;

         for (More row : this.rows) {
            if (row.entry.header) {
               if (column != 0) {
                  y += this.geometry.rowHeight();
                  column = 0;
               }

               if (y > this.geometry.top()) {
                  y += 8;
               }

               row.place(left, y - (int)this.scroll, width, 20, false);
               y += 19;
            } else {
               int x = left + column * (this.geometry.columnWidth() + this.geometry.gap());
               int rowY = y - (int)this.scroll;
               row.place(
                  x,
                  rowY,
                  this.geometry.columnWidth(),
                  this.geometry.buttonHeight(),
                  rowY >= this.geometry.top() && rowY + this.geometry.buttonHeight() <= this.geometry.bottom()
               );
               if (++column == this.geometry.columns()) {
                  y += this.geometry.rowHeight();
                  column = 0;
               }
            }
         }

         if (column != 0) {
            y += this.geometry.rowHeight();
         }

         this.contentHeight = y - this.geometry.top();
         double clamped = Math.clamp(this.scroll, 0.0, Math.max(0, this.contentHeight - this.geometry.viewHeight()));
         if (this.scroll != clamped) {
            this.scroll = clamped;
            this.layout();
         } else {
            int visibleHeight = Math.min(this.geometry.viewHeight(), this.rows.isEmpty() ? 44 : this.contentHeight);
            int footerGap = this.screen instanceof LanguageSelectScreen ? 26 : 8;
            this.footerY = Math.min(this.screen.height - 38, this.geometry.top() + visibleHeight + footerGap);
            this.done.place(left + width - 65, this.footerY, 60, 18, !(this.screen instanceof SettingsTabScreen));
            this.more.place(left + 4, this.footerY, Math.min(145, width / 2 - 8), 18, !this.additional.isEmpty());

            for (int i = 0; i < this.footerActions.size(); i++) {
               this.footerActions.get(i).place(left + i * 130, this.footerY, Math.min(125, width / 2), 18, true);
            }

            if (this.screen instanceof SettingsTabScreen mod) {
               List<More> actions = mod.actions();

               for (int i = 0; i < actions.size(); i++) {
                  actions.get(i).place(left + width - (actions.size() - i) * 70, this.footerY, 66, 18, true);
               }
            }
         }
      }
   }

   public boolean scroll(double x, double y, double amount) {
      if (this.interactions.scroll(amount)) {
         return true;
      }

      if (!(x < this.geometry.left())
         && !(x > this.geometry.left() + this.geometry.width() + 10)
         && !(y < this.geometry.top())
         && !(y > this.geometry.bottom())) {
         if (this.screen.getFocused() instanceof More) {
            this.screen.setFocused(null);
         }

         this.scroll = Math.clamp(this.scroll - amount * 22.0, 0.0, Math.max(0, this.contentHeight - this.geometry.viewHeight()));
         this.layout();
         return true;
      } else {
         return false;
      }
   }

   public ScrollbarThumb scrollbar() {
      return ScrollbarThumb.of(this.geometry, this.scroll, this.contentHeight);
   }

   public double scrollMaximum() {
      return Math.max(0, this.contentHeight - this.geometry.viewHeight());
   }

   public void scrollTo(double value) {
      this.scroll = Math.clamp(value, 0.0, this.scrollMaximum());
      this.layout();
   }

   public List<More> interactiveRows() {
      return this.rows;
   }

   public List<More> tabRows() {
      return this.tabs;
   }

   public net.minecraft.client.gui.screens.Screen graphicsParent() {
      return this.screen instanceof SettingsTabScreen mod ? mod.vanilla() : this.screen;
   }

   public boolean pointerClicked(MouseButtonEvent event, boolean doubleClick) {
      return this.custom && this.interactions.click(event, doubleClick);
   }

   public boolean pointerDragged(MouseButtonEvent event) {
      return this.custom && this.interactions.drag(event);
   }

   public boolean pointerReleased(MouseButtonEvent event) {
      return this.custom && this.interactions.release(event);
   }

   public boolean inputKey(KeyEvent event) {
      return this.custom && this.interactions.key(event);
   }

   public boolean inputCharacter(CharacterEvent event) {
      return this.custom && this.interactions.character(event);
   }

   public void extract(GuiGraphicsExtractor graphics, int x, int y, float delta) {
      this.extracting = true;

      try {
         for (More row : this.rows) {
            if (!row.entry.header) {
               row.extractDelegate(graphics, x, y, delta);
            }
         }

         for (More row : this.tabs) {
            row.extractDelegate(graphics, x, y, delta);
         }

         this.back.extractDelegate(graphics, x, y, delta);
         this.done.extractDelegate(graphics, x, y, delta);
         this.more.extractDelegate(graphics, x, y, delta);
         this.footerActions.forEach(rowx -> rowx.extractDelegate(graphics, x, y, delta));
      } finally {
         this.extracting = false;
      }

      if (Minecraft.getInstance().getLastInputType().isKeyboard() && this.screen.getFocused() instanceof More focused && !focused.visible) {
         this.scroll = Math.clamp(this.scroll + focused.getY() - this.geometry.top(), 0.0, Math.max(0, this.contentHeight - this.geometry.viewHeight()));
         this.layout();
      }
   }

   public void render(float rawMouseX, float rawMouseY) {
      if (!this.custom) {
         if (this.screen instanceof PauseScreen) {
            try (Painter painter = new Painter(this.screen)) {
               painter.title(this.screen.getTitle(), this.screen.width / 2.0F, 40.0F);
               painter.finish();
            }
         }
      } else {
         try (Painter painter = new Painter(this.screen)) {
            long now = System.nanoTime();
            float dt = this.lastFrame == 0L ? 1.0F : Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
            this.lastFrame = now;
            float mouseX = rawMouseX / painter.scale();
            float mouseY = rawMouseY / painter.scale();
            painter.row(this.back, mouseX, mouseY, dt, true);
            painter.title(
               (Component)(!(this.screen instanceof VideoSettingsScreen) && !(this.screen instanceof SettingsTabScreen)
                  ? this.screen.getTitle()
                  : Component.translatable("templar.settings.graphics")),
               this.screen.width / 2.0F,
               this.geometry.width() < 300 ? 9.0F : (this.video ? 25.0F : 28.0F)
            );
            painter.search(this.search, this.clear, mouseX, mouseY, dt);

            for (int i = 0; i < this.tabs.size(); i++) {
               More tab = this.tabs.get(i);
               boolean selected = this.screen instanceof SettingsTabScreen mod
                  ? mod.tabId().equals(this.tabIds.get(tab)) || "*".equals(this.tabIds.get(tab)) && !this.tabIds.containsValue(mod.tabId())
                  : i == 0;
               painter.tab(tab, i == 0 ? "minecraft" : this.tabIds.getOrDefault(tab, "iris"), selected, mouseX, mouseY, dt);
            }

            painter.clip(this.geometry);

            try {
               for (More row : this.rows) {
                  if (row.getY() + row.getHeight() >= this.geometry.top() && row.getY() <= this.geometry.bottom()) {
                     if (row.entry.header) {
                        painter.category(row.entry.label, row.getX() + 3, row.getY() + 6);
                     } else {
                        painter.row(row, mouseX, mouseY, dt, false);
                     }
                  }
               }

               if (this.rows.isEmpty()) {
                  painter.centered(
                     Component.translatable("templar.settings.no_results").getString(), this.screen.width / 2.0F, this.geometry.top() + 28, 7.0F, -6052940
                  );
               }
            } finally {
               painter.unclip();
            }

            painter.footer(this.done, mouseX, mouseY, dt);
            painter.footer(this.more, mouseX, mouseY, dt);
            this.footerActions.forEach(rowx -> painter.footer(rowx, mouseX, mouseY, dt));
            if (this.screen instanceof LanguageSelectScreen) {
               painter.centered(
                  Component.translatable("options.languageAccuracyWarning").getString(), this.screen.width / 2.0F, this.footerY - 18, 6.0F, -6052940
               );
            }

            if (this.contentHeight > this.geometry.viewHeight()) {
               painter.scrollbar(this.geometry, this.scroll, this.contentHeight);
            }

            if (this.screen instanceof SettingsTabScreen mod) {
               for (More action : mod.actions()) {
                  painter.footer(action, mouseX, mouseY, dt);
               }
            }

            painter.tooltip(this.rows, mouseX, mouseY);
            painter.flush();
            this.interactions.render(painter, mouseX, mouseY);
            painter.finish();
         }
      }
   }

   public void flushPending() {
      this.rows.forEach(More::flush);
   }

   public void restorePresentation() {
      this.hiddenPauseTitles.forEach(title -> title.visible = true);
      this.hiddenPauseTitles.clear();
   }

   public net.minecraft.client.gui.screens.Screen screen() {
      return this.screen;
   }

   public Geometry geometry() {
      return this.geometry;
   }
}
