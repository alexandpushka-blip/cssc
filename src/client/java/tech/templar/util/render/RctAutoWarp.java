package tech.templar.util.render;
import tech.templar.util.text.ClientText;
import tech.templar.util.player.ServerNameNormalizer;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.Packet;
import tech.templar.base.event.PacketDirection;
import tech.templar.base.event.SkipEvent;
import tech.templar.render.BlurAware;
import tech.templar.world.IsHolyWorldUtil;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class RctAutoWarp implements Listener, BlurAware {
   public static final int ANARCHY_GRID_START = 9;
   public static final int PAGE_SIZE = 19;
   public static RctAutoWarp instance;
   public static final long WARP_TIMEOUT_MS = 20000L;
   public final Timer timer = new Timer();
   public final Timer overall = new Timer();
   public int target;
   public boolean pending;
   public boolean awaitingJoin;
   public long joinStartedAt;
   public long menuReadyAt;
   public long pageClickedAt;
   public int observedMenu = -1;
   public int lastPageSignature;
   public int pageAttempts;

   public RctAutoWarp() {
      EventBus.register(this);
   }

   public static RctAutoWarp get() {
      if (instance == null) {
         instance = new RctAutoWarp();
      }

      return instance;
   }

   public void start(int n) {
      this.stop();
      this.target = n;
      this.pending = true;
      this.timer.setTime(0L);
      this.overall.reset();
   }

   public void stop() {
      this.target = 0;
      this.pending = false;
      this.awaitingJoin = false;
      this.observedMenu = -1;
      this.pageAttempts = 0;
   }

   public boolean isActive() {
      return this.target != 0;
   }

   @Override
   public void onEvent(Event event) {
      if (this.target != 0 && mc.player != null && mc.level != null) {
         if (event instanceof SkipEvent) {
            this.tick();
         } else if (event instanceof Packet e) {
            this.packet(e);
         }
      }
   }

   public void tick() {
      if (!IsHolyWorldUtil.isHolyWorld() || IsHolyWorldUtil.isPvp()) {
         this.stop();
      } else if (this.overall.isReached(20000L)) {
         CreatePrefixUtil.send(ClientText.label("§7[RCT] §cтаймаут§7 — прервано"));
         this.stop();
      } else {
         int current = IsHolyWorldUtil.currentAnarchy();
         if (this.pending) {
            if (current == -1) {
               this.pending = false;
            } else if (this.timer.every(600.0)) {
               mc.getConnection().sendCommand("hub");
            }
         } else if (current == this.target) {
            CreatePrefixUtil.send(ClientText.label("§7[RCT] На лайт-анархии §c#") + this.target);
            this.stop();
         } else if (this.awaitingJoin) {
            if (System.currentTimeMillis() - this.joinStartedAt >= 10000L) {
               this.fail(ClientText.label("Сервер не подтвердил переход на #") + this.target + ClientText.label(". Повтори .rct вручную"));
            }
         } else if (mc.gui.screen() instanceof AbstractContainerScreen<?> screen && isMenu(screen)) {
            AbstractContainerMenu menu = screen.getMenu();
            long now = System.currentTimeMillis();
            if (this.observedMenu != menu.containerId) {
               this.observedMenu = menu.containerId;
               this.menuReadyAt = now;
            } else if (now - this.menuReadyAt >= 300L && this.timer.every(250.0)) {
               int size = this.containerSlots(menu);

               for (int i = 9; i < size; i++) {
                  ItemStack stack = menu.getSlot(i).getItem();
                  if (!stack.isEmpty() && stack.is(Items.PLAYER_HEAD) && numberOf(stack) == this.target) {
                     this.click(menu.containerId, menu.getSlot(i).index);
                     this.awaitingJoin = true;
                     this.joinStartedAt = now;
                     return;
                  }
               }

               if (now - this.menuReadyAt >= 1000L) {
                  int signature = 1;

                  for (int i = 9; i < size; i++) {
                     ItemStack stack = menu.getSlot(i).getItem();
                     if (stack.is(Items.PLAYER_HEAD)) {
                        signature = 31 * signature + numberOf(stack);
                     }
                  }

                  if (this.pageAttempts > 0 && signature == this.lastPageSignature) {
                     if (now - this.pageClickedAt >= 2500L) {
                        this.fail(ClientText.label("Меню не обновилось после выбора страницы"));
                     }
                  } else if (this.pageAttempts >= 3) {
                     this.fail(ClientText.label("Не удалось найти лайт-анархию #") + this.target + ClientText.label(" в меню"));
                  } else {
                     int page = (this.target - 1) / 19;

                     for (int i = 0; i < 9 && i < size; i++) {
                        ItemStack stack = menu.getSlot(i).getItem();
                        String name = ServerNameNormalizer.normalize(stack.getHoverName().getString());
                        if (!stack.isEmpty()
                           && !stack.is(Items.PLAYER_HEAD)
                           && (stack.is(Items.ARMOR_STAND) || name.contains("страниц"))
                           && numberOf(stack) == page + 1) {
                           this.click(menu.containerId, menu.getSlot(i).index);
                           this.pageAttempts++;
                           this.lastPageSignature = signature;
                           this.pageClickedAt = this.menuReadyAt = now;
                           return;
                        }
                     }

                     this.fail(ClientText.label("Не найдена кнопка страницы для лайт-анархии #") + this.target);
                  }
               }
            }
         } else {
            this.observedMenu = -1;
            if (mc.gui.screen() == null && this.timer.every(1200.0)) {
               mc.getConnection().sendCommand("lite");
            }
         }
      }
   }

   public static boolean isMenu(AbstractContainerScreen<?> screen) {
      return ServerNameNormalizer.isMenu(screen.getTitle().getString());
   }

   public int containerSlots(AbstractContainerMenu menu) {
      int n = 0;

      for (Slot slot : menu.slots) {
         if (mc.player != null && slot.container == mc.player.getInventory()) {
            break;
         }

         n++;
      }

      return n;
   }

   public static int numberOf(ItemStack stack) {
      return stack.isEmpty() ? -1 : ServerNameNormalizer.number(stack.getCount(), stack.getHoverName().getString());
   }

   public void fail(String message) {
      CreatePrefixUtil.send("§7[RCT] §c" + message);
      this.stop();
   }

   public void dumpMenu() {
      if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
         CreatePrefixUtil.send(ClientText.label("§7[RCT] меню не открыто"));
      } else {
         AbstractContainerMenu abstractContainerMenu = screen.getMenu();
         CreatePrefixUtil.send("§7[RCT] «" + screen.getTitle().getString() + ClientText.label("» слотов контейнера: ") + this.containerSlots(abstractContainerMenu));
         int shown = 0;

         for (int i = 0; i < this.containerSlots(abstractContainerMenu) && shown < 30; i++) {
            ItemStack stack = abstractContainerMenu.getSlot(i).getItem();
            if (!stack.isEmpty()) {
               CreatePrefixUtil.send(
                  "§8· §f" + i + " §7count=§f" + stack.getCount() + ClientText.label(" §7номер=§f") + numberOf(stack) + " §7«" + stack.getHoverName().getString() + "§7»"
               );
               shown++;
            }
         }
      }
   }

   public void click(int containerId, int slot) {
      mc.gameMode.handleContainerInput(containerId, slot, 0, ContainerInput.PICKUP, mc.player);
   }

   public void packet(Packet event) {
      if (event.getType() == PacketDirection.RECEIVE && event.getPacket() instanceof ClientboundSystemChatPacket chat) {
         String msg = chat.content().getString().toLowerCase();
         if (msg.contains("не удалось") && !msg.contains("хаб")) {
            CreatePrefixUtil.send(ClientText.label("§7[RCT] На данную анархию §cнельзя§7 зайти"));
            this.stop();
         }
      }
   }
}
