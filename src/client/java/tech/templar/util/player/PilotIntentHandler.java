package tech.templar.util.player;
import tech.templar.util.text.ClientText;
import tech.templar.util.misc.Parsed;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.ui.Entry;
import tech.templar.util.world.BasicThrowUtil;
import tech.templar.util.world.Intent;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.TickEvent;
import tech.templar.render.BlurAware;
import tech.templar.world.Block;
import tech.templar.world.Entity;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.Settings;
import baritone.api.pathing.goals.GoalBlock;
import baritone.api.pathing.goals.GoalNear;
import baritone.api.pathing.goals.GoalXZ;
import baritone.api.pathing.goals.GoalYLevel;
import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class PilotIntentHandler implements Listener, BlurAware {
   public static final PilotIntentHandler INSTANCE = new PilotIntentHandler();
   public static final Pattern COORDS_3 = Pattern.compile("(?:^|\\s)(-?\\d{1,7})(?:\\s+|[,;])\\s*(-?\\d{1,7})(?:\\s+|[,;])\\s*(-?\\d{1,7})(?:\\s|$)");
   public static final Pattern COORDS_2 = Pattern.compile("(?:^|\\s)(-?\\d{1,7})(?:\\s+|[,;])\\s*(-?\\d{1,7})(?:\\s|$)");
   public static final Pattern NUMBER = Pattern.compile("(\\d{1,6})");
   public static final double KILL_REACH = 3.2;
   public static final double FIND_RANGE = 96.0;
   public static final Map<String, String> BLOCK_ALIASES = new LinkedHashMap<>();
   public static final Map<String, EntityType<?>> ENTITY_ALIASES = new LinkedHashMap<>();
   public PilotTask task;
   public int toolCooldown;
   public int statusCooldown;
   public int attackCooldown;
   public int killCount;

   public static void alias(String id, String... names) {
      for (String n : names) {
         String key = norm(n);
         BLOCK_ALIASES.put(key, id);
         String stem = stemRu(key);
         if (stem.length() >= 4) {
            BLOCK_ALIASES.putIfAbsent(stem, id);
         }
      }

      BLOCK_ALIASES.put(norm(id), id);
      BLOCK_ALIASES.put(norm(id.replace('_', ' ')), id);
   }

   public static void ent(EntityType<?> type, String... names) {
      for (String n : names) {
         String key = norm(n);
         ENTITY_ALIASES.put(key, type);
         String stem = stemRu(key);
         if (stem.length() >= 3) {
            ENTITY_ALIASES.putIfAbsent(stem, type);
         }
      }
   }

   public static String stemRu(String w) {
      if (w != null && w.length() >= 5) {
         String[] ends = new String[]{
            "иями",
            "ями",
            "ами",
            "ов",
            "ев",
            "ей",
            "ий",
            "ый",
            "ая",
            "ое",
            "ые",
            "ие",
            "ью",
            "ом",
            "ем",
            "ам",
            "ям",
            "ах",
            "ях",
            "ии",
            "ия",
            "ы",
            "и",
            "а",
            "я",
            "у",
            "ю",
            "о",
            "е",
            "ь"
         };

         for (String e : ends) {
            if (w.endsWith(e) && w.length() - e.length() >= 3) {
               return w.substring(0, w.length() - e.length());
            }
         }

         return w;
      } else {
         return w == null ? "" : w;
      }
   }

   public PilotIntentHandler() {
      EventBus.register(this);
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof TickEvent && mc.player != null && mc.level != null) {
         if (this.task != null) {
            if (this.toolCooldown > 0) {
               this.toolCooldown--;
            }

            if (this.statusCooldown > 0) {
               this.statusCooldown--;
            }

            if (this.attackCooldown > 0) {
               this.attackCooldown--;
            }

            switch (this.task.kind) {
               case MINE:
                  this.tickMine();
               case GOTO:
               case FARM:
               case EXPLORE:
               case BUILD:
               default:
                  break;
               case FOLLOW:
               case PICKUP:
                  this.tickSoftStatus();
                  break;
               case KILL:
                  this.tickKill();
            }
         }
      }
   }

   public void tickMine() {
      this.ensureBestTool(this.task.block);
      int gained = this.minedSinceStart(this.task);
      if (gained >= this.task.targetCount) {
         CreatePrefixUtil.send(
            ChatFormatting.GREEN + ClientText.label("Готово: +") + gained + " " + pretty(this.task.blockId) + ChatFormatting.GRAY + ClientText.label(" (цель ") + this.task.targetCount + ")"
         );
         this.stopInternal(false);
      } else {
         if (this.statusCooldown == 0) {
            this.statusCooldown = 100;
            CreatePrefixUtil.send(
               ChatFormatting.GRAY
                  + ClientText.label("Прогресс: ")
                  + ChatFormatting.WHITE
                  + gained
                  + ChatFormatting.GRAY
                  + "/"
                  + this.task.targetCount
                  + " "
                  + pretty(this.task.blockId)
            );
         }

         IBaritone b = baritone();
         if (b != null && !b.getPathingBehavior().isPathing() && !b.getMineProcess().isActive()) {
            int left = Math.max(1, this.task.targetCount - gained);
            b.getMineProcess().mine(left, new net.minecraft.world.level.block.Block[]{this.task.block});
         }
      }
   }

   public void tickKill() {
      if (this.task.entityFilter != null) {
         net.minecraft.world.entity.Entity target = this.findNearest(this.task.entityFilter);
         if (target != null && target.isAlive()) {
            double dist = mc.player.distanceTo(target);
            IBaritone b = baritone();
            if (dist > 3.2) {
               if (b != null && (this.statusCooldown == 0 || !b.getPathingBehavior().isPathing())) {
                  this.statusCooldown = 15;
                  BlockPos p = target.blockPosition();
                  b.getCustomGoalProcess().setGoalAndPath(new GoalNear(p, 1));
               }
            } else {
               if (b != null && b.getPathingBehavior().isPathing()) {
                  b.getPathingBehavior().cancelEverything();
               }

               if (this.attackCooldown == 0 && target instanceof LivingEntity living) {
                  this.face(target);
                  mc.gameMode.attack(mc.player, living);
                  mc.player.swing(InteractionHand.MAIN_HAND);
                  this.attackCooldown = 10;
                  if (!living.isAlive() || living.getHealth() <= 0.0F) {
                     this.killCount++;
                     if (this.task.targetCount > 0 && this.killCount >= this.task.targetCount) {
                        CreatePrefixUtil.send(ChatFormatting.GREEN + ClientText.label("Готово: убито ") + this.killCount);
                        this.stopInternal(false);
                     }
                  }
               }
            }
         } else if (this.task.targetCount > 0 && this.killCount >= this.task.targetCount) {
            CreatePrefixUtil.send(ChatFormatting.GREEN + ClientText.label("Готово: убито ") + this.killCount);
            this.stopInternal(false);
         } else {
            if (this.statusCooldown == 0) {
               this.statusCooldown = 60;
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Ищу цель… убито ") + this.killCount + (this.task.targetCount > 0 ? "/" + this.task.targetCount : ""));
            }
         }
      }
   }

   public void tickSoftStatus() {
      if (this.statusCooldown == 0) {
         this.statusCooldown = 120;
         IBaritone b = baritone();
         boolean active = b != null && (b.getPathingBehavior().isPathing() || b.getFollowProcess().isActive());
         if (!active) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("AI: задача ") + this.task.kind + ClientText.label(" завершена/простой"));
         }
      }
   }

   public void face(net.minecraft.world.entity.Entity e) {
      double dx = e.getX() - mc.player.getX();
      double dy = e.getEyeY() - mc.player.getEyeY();
      double dz = e.getZ() - mc.player.getZ();
      double dist = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, dist)));
      mc.player.setYRot(yaw);
      mc.player.setXRot(pitch);
   }

   public void handle(String raw) {
      String text = raw == null ? "" : raw.trim();
      if (text.isEmpty()) {
         this.help();
      } else {
         String lower = norm(text);
         if (isStop(lower)) {
            this.stopInternal(true);
         } else if (isPause(lower)) {
            this.pause();
         } else if (isResume(lower)) {
            this.resume();
         } else if (lower.equals("status") || lower.equals("статус") || lower.equals("info") || lower.equals("что")) {
            this.status();
         } else if (!lower.equals("help") && !lower.equals("помощь") && !lower.equals("?") && !lower.equals("команды")) {
            Parsed parsed = this.understand(text);
            if (parsed != null && parsed.intent() != null) {
               CreatePrefixUtil.send(ChatFormatting.DARK_GRAY + ClientText.label("Понял → ") + ChatFormatting.AQUA + parsed.canonical());
               this.execute(parsed.intent());
            } else {
               CreatePrefixUtil.send(
                  ChatFormatting.RED
                     + ClientText.label("Не понял. ")
                     + ChatFormatting.GRAY
                     + ClientText.label(".ai help — список. Примеры: ")
                     + ChatFormatting.WHITE
                     + ClientText.label("добудь 32 земли · убей овцу · stop")
               );
            }
         } else {
            this.help();
         }
      }
   }

   public void execute(Intent intent) {
      IBaritone b = baritone();
      if (b == null) {
         CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Baritone не найден"));
      } else {
         this.applySmartSettings(intent.kind);
         switch (intent.kind) {
            case MINE:
               this.doMine(b, intent);
               break;
            case GOTO:
               this.doGoto(b, intent);
               break;
            case FARM:
               this.doFarm(b, intent);
               break;
            case EXPLORE:
               this.doExplore(b, intent);
               break;
            case BUILD:
               this.doBuild(b, intent);
               break;
            case FOLLOW:
               this.doFollow(b, intent);
               break;
            case PICKUP:
               this.doPickup(b, intent);
               break;
            case KILL:
               this.doKill(b, intent);
               break;
            case TUNNEL:
               this.doTunnel(b, intent);
               break;
            case CLEAR:
               this.doClear(b, intent);
               break;
            case RAW:
               this.doRaw(b, intent);
               break;
            default:
               CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Неизвестное действие"));
         }
      }
   }

   public void doMine(IBaritone b, Intent intent) {
      if (intent.block == null) {
         CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Не знаю такой блок"));
      } else {
         int count = Math.max(1, intent.count);
         this.stopInternal(false);
         int baseline = this.countMatching(intent.block);
         this.task = new PilotTask(PilotTaskType.MINE, intent.block, intent.blockId, count, baseline, null, null, null);
         this.toolCooldown = 0;
         this.ensureBestTool(intent.block);
         b.getPathingBehavior().cancelEverything();
         b.getMineProcess().mine(count, new net.minecraft.world.level.block.Block[]{intent.block});
         CreatePrefixUtil.send(
            ChatFormatting.GRAY
               + ClientText.label("Копаю ")
               + ChatFormatting.WHITE
               + pretty(intent.blockId)
               + ChatFormatting.GRAY
               + " × "
               + ChatFormatting.WHITE
               + count
               + ChatFormatting.DARK_GRAY
               + ClientText.label(" (счёт с сейчас)")
         );
      }
   }

   public void doGoto(IBaritone b, Intent intent) {
      this.stopInternal(false);
      if (intent.pos != null) {
         b.getCustomGoalProcess().setGoalAndPath(new GoalBlock(intent.pos));
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Иду к ") + ChatFormatting.WHITE + fmt(intent.pos));
      } else if (intent.xz != null) {
         b.getCustomGoalProcess().setGoalAndPath(new GoalXZ(intent.xz[0], intent.xz[1]));
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Иду к XZ ") + ChatFormatting.WHITE + intent.xz[0] + " " + intent.xz[1]);
      } else if (intent.yLevel != Integer.MIN_VALUE) {
         b.getCustomGoalProcess().setGoalAndPath(new GoalYLevel(intent.yLevel));
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Иду на Y ") + ChatFormatting.WHITE + intent.yLevel);
      } else {
         if (intent.block == null) {
            CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Куда идти?"));
            return;
         }

         b.getGetToBlockProcess().getToBlock(intent.block);
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Ищу блок ") + ChatFormatting.WHITE + pretty(intent.blockId));
      }

      this.task = new PilotTask(PilotTaskType.GOTO, intent.block, intent.blockId, 0, 0, intent.pos, null, null);
   }

   public void doFarm(IBaritone b, Intent intent) {
      this.stopInternal(false);
      int range = intent.count > 0 ? intent.count : 0;
      BlockPos origin = mc.player.blockPosition();
      if (range > 0) {
         b.getFarmProcess().farm(range, origin);
      } else {
         b.getFarmProcess().farm();
      }

      this.task = new PilotTask(PilotTaskType.FARM, null, null, range, 0, origin, null, null);
      CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Ферма") + (range > 0 ? " r=" + range : ""));
   }

   public void doExplore(IBaritone b, Intent intent) {
      this.stopInternal(false);
      int x = intent.xz != null ? intent.xz[0] : mc.player.blockPosition().getX();
      int z = intent.xz != null ? intent.xz[1] : mc.player.blockPosition().getZ();
      b.getExploreProcess().explore(x, z);
      this.task = new PilotTask(PilotTaskType.EXPLORE, null, null, 0, 0, new BlockPos(x, 0, z), null, null);
      CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Исследую от ") + ChatFormatting.WHITE + x + " " + z);
   }

   public void doBuild(IBaritone b, Intent intent) {
      this.stopInternal(false);
      if (intent.schematic != null && !intent.schematic.isBlank()) {
         File dir = new File(mc.gameDirectory, "schematics");
         File file = this.resolveSchematic(dir, intent.schematic);
         if (file != null && file.isFile()) {
            BlockPos origin = mc.player.blockPosition();
            if (!b.getBuilderProcess().build(file.getName(), file, origin)) {
               CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Не открыл схему"));
            } else {
               this.task = new PilotTask(PilotTaskType.BUILD, null, file.getName(), 0, 0, origin, null, null);
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Строю ") + ChatFormatting.WHITE + file.getName());
            }
         } else {
            CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Схема не найдена в schematics/ — ") + intent.schematic);
         }
      } else {
         CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Укажи схему: .ai построй house"));
      }
   }

   public void doFollow(IBaritone b, Intent intent) {
      this.stopInternal(false);
      Predicate<net.minecraft.world.entity.Entity> filter = intent.entityFilter != null ? intent.entityFilter : e -> e instanceof Player && e != mc.player;
      b.getFollowProcess().follow(filter);
      this.task = new PilotTask(PilotTaskType.FOLLOW, null, intent.entityLabel, 0, 0, null, filter, null);
      CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Следую: ") + ChatFormatting.WHITE + (intent.entityLabel != null ? intent.entityLabel : ClientText.label("цель")));
   }

   public void doPickup(IBaritone b, Intent intent) {
      this.stopInternal(false);
      Predicate<ItemStack> items = s -> true;
      b.getFollowProcess().pickup(items);
      this.task = new PilotTask(PilotTaskType.PICKUP, null, "items", 0, 0, null, null, null);
      CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Подбираю дроп"));
   }

   public void doKill(IBaritone b, Intent intent) {
      if (intent.entityFilter == null) {
         CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Кого убить? Пример: .ai убей овцу"));
      } else {
         this.stopInternal(false);
         this.killCount = 0;
         this.attackCooldown = 0;
         int n = intent.count > 0 ? intent.count : 1;
         this.task = new PilotTask(PilotTaskType.KILL, null, intent.entityLabel, n, 0, null, intent.entityFilter, null);
         if (tryNativeKill(b, n, intent.entityFilter)) {
            CreatePrefixUtil.send(
               ChatFormatting.GRAY
                  + ClientText.label("Охота (Baritone KillProcess): ")
                  + ChatFormatting.WHITE
                  + (intent.entityLabel != null ? intent.entityLabel : "entity")
                  + ChatFormatting.GRAY
                  + " × "
                  + n
            );
         } else {
            net.minecraft.world.entity.Entity first = this.findNearest(intent.entityFilter);
            if (first != null) {
               b.getCustomGoalProcess().setGoalAndPath(new GoalNear(first.blockPosition(), 1));
            }

            CreatePrefixUtil.send(
               ChatFormatting.GRAY
                  + ClientText.label("Охота: ")
                  + ChatFormatting.WHITE
                  + (intent.entityLabel != null ? intent.entityLabel : "entity")
                  + ChatFormatting.GRAY
                  + " × "
                  + n
            );
         }
      }
   }

   public void doTunnel(IBaritone b, Intent intent) {
      this.stopInternal(false);
      int h = intent.count > 0 ? intent.count : 2;
      int w = intent.extraA > 0 ? intent.extraA : 1;
      int d = intent.extraB > 0 ? intent.extraB : 0;
      String cmd = d > 0 ? "tunnel " + h + " " + w + " " + d : "tunnel " + h + " " + w;
      boolean ok = b.getCommandManager().execute(cmd);
      this.task = new PilotTask(PilotTaskType.TUNNEL, null, cmd, 0, 0, null, null, null);
      CreatePrefixUtil.send(
         ok
            ? ChatFormatting.GRAY + ClientText.label("Туннель ") + ChatFormatting.WHITE + h + "x" + w + (d > 0 ? " depth " + d : "")
            : ChatFormatting.RED + ClientText.label("Команда tunnel не принята")
      );
   }

   public void doClear(IBaritone b, Intent intent) {
      if (intent.pos != null && intent.pos2 != null) {
         this.stopInternal(false);
         b.getBuilderProcess().clearArea(intent.pos, intent.pos2);
         this.task = new PilotTask(PilotTaskType.CLEAR, null, "clear", 0, 0, intent.pos, null, intent.pos2);
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Чищу область ") + ChatFormatting.WHITE + fmt(intent.pos) + " → " + fmt(intent.pos2));
      } else {
         CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Нужны 2 угла: .ai очисти 0 64 0 10 70 10"));
      }
   }

   public void doRaw(IBaritone b, Intent intent) {
      if (intent.schematic != null && !intent.schematic.isBlank()) {
         this.stopInternal(false);
         boolean ok = b.getCommandManager().execute(intent.schematic);
         CreatePrefixUtil.send(
            ok ? ChatFormatting.GRAY + "Baritone: " + ChatFormatting.WHITE + intent.schematic : ChatFormatting.RED + ClientText.label("Baritone не принял: ") + intent.schematic
         );
      } else {
         CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Пустая raw-команда"));
      }
   }

   public Parsed understand(String original) {
      String lower = norm(original);
      if (lower.isBlank()) {
         return null;
      }

      if (!lower.startsWith("#") && !lower.startsWith("baritone ") && !lower.startsWith("b ")) {
         PilotTaskType action = this.detectAction(lower);
         int count = this.parseCount(lower);
         int[] xyz = this.parseXYZ(lower);
         int[] xz = xyz == null ? this.parseXZ(lower) : null;
         Integer yLevel = this.parseYLevel(lower);
         BlockPos[] twoCorners = this.parseTwoCorners(lower);
         String forEntity = this.stripFiller(lower.replaceAll("\\d+", " "));
         Entity entity = this.resolveEntity(forEntity);
         String forBlock = this.stripFiller(lower.replaceAll("\\d+", " ").replaceAll("(?i)\\b(стак|стака|стаков|stack|stacks|полстака|шт|штук|штуки)\\b", " "));
         Block block = this.resolveBlock(forBlock);
         if (block == null) {
            block = this.resolveBlock(lower);
         }

         String schematic = this.detectSchematicName(original, lower);
         int[] nums = this.allNumbers(lower);
         if (action == null) {
            if (schematic != null) {
               action = PilotTaskType.BUILD;
            } else if (twoCorners != null) {
               action = PilotTaskType.CLEAR;
            } else if (xyz == null && xz == null && yLevel == null) {
               if (entity != null && hasAny(lower, "убей", "убей", "убить", "зарежь", "зарезать", "kill", "атакуй")) {
                  action = PilotTaskType.KILL;
               } else if (entity != null && hasAny(lower, "следуй", "follow", "иди за")) {
                  action = PilotTaskType.FOLLOW;
               } else if (block == null || count <= 0 && !this.hasMineishWords(lower)) {
                  if (block != null && this.hasGotoishWords(lower)) {
                     action = PilotTaskType.GOTO;
                  } else if (entity != null) {
                     action = PilotTaskType.KILL;
                  } else {
                     if (block == null) {
                        return null;
                     }

                     action = PilotTaskType.MINE;
                  }
               } else {
                  action = PilotTaskType.MINE;
               }
            } else {
               action = PilotTaskType.GOTO;
            }
         }
         return switch (action) {
            case MINE -> {
               if (block == null) {
                  yield null;
               } else {
                  int n = count > 0 ? count : 64;
                  yield new Parsed(Intent.mine(block.block(), block.id(), n), "mine " + n + " " + block.id());
               }
            }
            case GOTO -> xyz != null
               ? new Parsed(Intent.gotoPos(new BlockPos(xyz[0], xyz[1], xyz[2])), "goto " + xyz[0] + " " + xyz[1] + " " + xyz[2])
               : (
                  xz != null
                     ? new Parsed(Intent.gotoXZ(xz[0], xz[1]), "goto " + xz[0] + " " + xz[1])
                     : (
                        yLevel != null
                           ? new Parsed(Intent.gotoY(yLevel), "goto y=" + yLevel)
                           : (block != null ? new Parsed(Intent.gotoBlock(block.block(), block.id()), "goto block " + block.id()) : null)
                     )
               );
            case FARM -> {
               int range = count > 0 ? count : 0;
               yield new Parsed(Intent.farm(range), range > 0 ? "farm r=" + range : "farm");
            }
            case EXPLORE -> new Parsed(Intent.explore(xz), xz != null ? "explore " + xz[0] + " " + xz[1] : "explore here");
            case BUILD -> {
               String name = schematic != null ? schematic : "";
               yield new Parsed(Intent.build(name), name.isEmpty() ? "build ?" : "build " + name);
            }
            case FOLLOW -> {
               if (entity == null) {
                  Predicate<net.minecraft.world.entity.Entity> f = e -> e instanceof Player && e != mc.player;
                  yield new Parsed(Intent.follow(f, "player"), "follow player");
               } else {
                  yield new Parsed(Intent.follow(entity.filter(), entity.label()), "follow " + entity.label());
               }
            }
            case PICKUP -> new Parsed(Intent.pickup(), "pickup items");
            case KILL -> {
               if (entity == null) {
                  yield null;
               } else {
                  int n = count > 0 ? count : 1;
                  yield new Parsed(Intent.kill(entity.filter(), entity.label(), n), "kill " + n + " " + entity.label());
               }
            }
            case TUNNEL -> {
               int h = nums.length > 0 ? nums[0] : 2;
               int w = nums.length > 1 ? nums[1] : 1;
               int d = nums.length > 2 ? nums[2] : 0;
               Intent i = Intent.tunnel(h, w, d);
               yield new Parsed(i, d > 0 ? "tunnel " + h + " " + w + " " + d : "tunnel " + h + " " + w);
            }
            case CLEAR -> twoCorners == null
               ? null
               : new Parsed(Intent.clear(twoCorners[0], twoCorners[1]), "clear " + fmt(twoCorners[0]) + " " + fmt(twoCorners[1]));
            default -> null;
         };
      } else {
         String cmd = original.trim();
         if (cmd.startsWith("#")) {
            cmd = cmd.substring(1).trim();
         }

         if (cmd.toLowerCase(Locale.ROOT).startsWith("baritone ")) {
            cmd = cmd.substring(9).trim();
         }

         if (cmd.toLowerCase(Locale.ROOT).startsWith("b ")) {
            cmd = cmd.substring(2).trim();
         }

         return new Parsed(Intent.raw(cmd), "baritone " + cmd);
      }
   }

   public PilotTaskType detectAction(String lower) {
      if (hasAny(lower, "отмена", "стоп", "stop", "cancel", "хватит", "стой", "остановись", "стопни")) {
         return null;
      } else if (hasAny(lower, "туннель", "tunnel", "копай туннель", "нору", "коридор")) {
         return PilotTaskType.TUNNEL;
      } else if (hasAny(lower, "очисти", "очистить", "clear area", "снести", "снеси", "разровняй", "clear")) {
         return PilotTaskType.CLEAR;
      } else if (hasAny(lower, "построй", "построить", "строить", "застрой", "build", "схема", "schematic", "litematic")) {
         return PilotTaskType.BUILD;
      } else if (hasAny(lower, "ферма", "farm", "засей", "засеять", "урожай", "собери урожай", "полей")) {
         return PilotTaskType.FARM;
      } else if (hasAny(lower, "исследуй", "исследовать", "explore", "разведка", "карта чанков")) {
         return PilotTaskType.EXPLORE;
      } else if (hasAny(lower, "подбери", "подбирай", "собери дроп", "лут", "pickup", "collect items", "предметы с пола")) {
         return PilotTaskType.PICKUP;
      } else if (hasAny(lower, "следуй", "follow", "иди за", "за мной", "за игроком", "преследуй")) {
         return PilotTaskType.FOLLOW;
      } else if (hasAny(lower, "убей", "убить", "зарежь", "зарезать", "прибей", "прикончь", "kill", "атакуй", "бей", "замочи", "ликвидируй")) {
         return PilotTaskType.KILL;
      } else if (hasAny(
         lower,
         "копай",
         "вскопай",
         "вскоп",
         "добудь",
         "добыть",
         "накопай",
         "накопать",
         "выкопай",
         "выкопать",
         "добывай",
         "добыча",
         "mine",
         "mining",
         "наруби",
         "нарубить",
         "сбей",
         "добудька"
      )) {
         return PilotTaskType.MINE;
      } else {
         return hasAny(
               lower,
               "иди",
               "идите",
               "пойди",
               "сгоняй",
               "сбегай",
               "беги",
               "бегом",
               "goto",
               "go to",
               "путь",
               "маршрут",
               "добеги",
               "к координатам",
               "на координаты",
               "подбеги",
               "найди блок",
               "ищем",
               "приведи к"
            )
            ? PilotTaskType.GOTO
            : null;
      }
   }

   public Entity resolveEntity(String text) {
      String n = norm(text);
      if (n.isBlank()) {
         return null;
      }

      if (hasAny(n, "животн", "animal", "моб мирный", "passive")) {
         return new Entity(e -> e instanceof Animal, "animal");
      }

      if (hasAny(n, "монстр", "hostile", "враг", "enemy", "моб враждеб")) {
         return new Entity(e -> e instanceof Enemy, "hostile");
      }

      if (hasAny(n, "игрок", "player", "игрока", "человека")) {
         return new Entity(e -> e instanceof Player && e != mc.player, "player");
      }

      String best = null;
      EntityType<?> type = null;

      for (java.util.Map.Entry<String, EntityType<?>> e : ENTITY_ALIASES.entrySet()) {
         String k = e.getKey();
         if (k.length() >= 3 && (n.contains(k) || tokenStemMatch(n, k)) && (best == null || k.length() > best.length())) {
            best = k;
            type = e.getValue();
         }
      }

      if (type == null) {
         return null;
      }

      EntityType<?> t = type;
      String label = best != null ? best : t.toShortString();
      return new Entity(ent -> ent.getType() == t && ent != mc.player, label);
   }

   public static boolean tokenStemMatch(String hay, String key) {
      String ks = stemRu(key);

      for (String tok : hay.split("[\\s,;]+")) {
         if (tok.equals(key)) {
            return true;
         }

         String ts = stemRu(tok);
         if (ts.length() >= 3 && (ts.equals(ks) || tok.startsWith(ks) || key.startsWith(ts))) {
            return true;
         }
      }

      return false;
   }

   public net.minecraft.world.entity.Entity findNearest(Predicate<net.minecraft.world.entity.Entity> filter) {
      if (mc.level != null && mc.player != null) {
         AABB box = mc.player.getBoundingBox().inflate(96.0);
         List<net.minecraft.world.entity.Entity> list = mc.level.getEntities(mc.player, box, e -> e != null && e.isAlive() && filter.test(e));
         return list.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(mc.player))).orElse(null);
      } else {
         return null;
      }
   }

   public Block resolveBlock(String text) {
      String n = norm(text);
      if (n.isBlank()) {
         return null;
      }

      String bestKey = null;

      for (String key : BLOCK_ALIASES.keySet()) {
         if (key.length() >= 3 && (n.contains(key) || tokenStemMatch(n, key)) && (bestKey == null || key.length() > bestKey.length())) {
            bestKey = key;
         }
      }

      if (bestKey != null) {
         String id = BLOCK_ALIASES.get(bestKey);
         net.minecraft.world.level.block.Block block = blockById(id);
         if (block != null && block != Blocks.AIR) {
            return new Block(block, id);
         }
      }

      for (String token : n.split("[\\s,;]+")) {
         if (token.length() >= 3) {
            String stem = stemRu(token);
            String id = BLOCK_ALIASES.get(token);
            if (id == null) {
               id = BLOCK_ALIASES.get(stem);
            }

            if (id == null) {
               int bestLen = 0;
               String best = null;

               for (java.util.Map.Entry<String, String> e : BLOCK_ALIASES.entrySet()) {
                  String k = e.getKey();
                  if (k.length() >= 4) {
                     String ks = stemRu(k);
                     if ((stem.equals(ks) || token.startsWith(k) || stem.startsWith(ks) || ks.startsWith(stem)) && k.length() > bestLen) {
                        bestLen = k.length();
                        best = e.getValue();
                     }
                  }
               }

               id = best;
            }

            if (id != null) {
               net.minecraft.world.level.block.Block block = blockById(id);
               if (block != null && block != Blocks.AIR) {
                  return new Block(block, id);
               }
            }

            String rid = token.replace(' ', '_');
            net.minecraft.world.level.block.Block block = blockById(rid);
            if (block != null && block != Blocks.AIR) {
               return new Block(block, rid);
            }
         }
      }

      return null;
   }

   public static net.minecraft.world.level.block.Block blockById(String id) {
      try {
         Identifier rl = Identifier.parse(id.contains(":") ? id : "minecraft:" + id);
         return (net.minecraft.world.level.block.Block)BuiltInRegistries.BLOCK.getValue(rl);
      } catch (Exception e) {
         return null;
      }
   }

   public void ensureBestTool(net.minecraft.world.level.block.Block block) {
      if (mc.player != null && block != null && this.toolCooldown <= 0) {
         BlockState state = block.defaultBlockState();
         int slot = BasicThrowUtil.findBestToolForBlock(state);
         if (slot >= 0 && slot <= 8 && mc.player.getInventory().getSelectedSlot() != slot) {
            mc.player.getInventory().setSelectedSlot(slot);
         }

         this.toolCooldown = 8;
      }
   }

   public int countMatching(net.minecraft.world.level.block.Block block) {
      if (mc.player != null && block != null) {
         List<Item> accept = progressItemsFor(block);
         int total = 0;

         for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
               Item it = stack.getItem();

               for (Item a : accept) {
                  if (it == a) {
                     total += stack.getCount();
                     break;
                  }
               }
            }
         }

         return total;
      } else {
         return 0;
      }
   }

   public static List<Item> progressItemsFor(net.minecraft.world.level.block.Block block) {
      ArrayList<Item> list = new ArrayList<>();
      Item blockItem = block.asItem();
      if (blockItem != null && blockItem != Items.AIR) {
         list.add(blockItem);
      }

      String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
      if (id == null) {
         id = "";
      }
      String drop = switch (id) {
         case "iron_ore", "deepslate_iron_ore" -> "raw_iron";
         case "gold_ore", "deepslate_gold_ore", "nether_gold_ore" -> "raw_gold";
         case "copper_ore", "deepslate_copper_ore" -> "raw_copper";
         case "diamond_ore", "deepslate_diamond_ore" -> "diamond";
         case "emerald_ore", "deepslate_emerald_ore" -> "emerald";
         case "coal_ore", "deepslate_coal_ore" -> "coal";
         case "lapis_ore", "deepslate_lapis_ore" -> "lapis_lazuli";
         case "redstone_ore", "deepslate_redstone_ore" -> "redstone";
         case "nether_quartz_ore" -> "quartz";
         case "ancient_debris" -> "ancient_debris";
         default -> null;
      };
      if (drop != null) {
         try {
            Item di = (Item)BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:" + drop));
            if (di != null && di != Items.AIR && !list.contains(di)) {
               list.add(di);
            }
         } catch (Exception exception) {
         }
      }

      if (drop == null && id.endsWith("_ore")) {
         String base = id.replace("deepslate_", "").replace("_ore", "");

         for (String cand : List.of("raw_" + base, base)) {
            try {
               Item di = (Item)BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:" + cand));
               if (di != null && di != Items.AIR && !list.contains(di)) {
                  list.add(di);
               }
            } catch (Exception localException) {
            }
         }
      }

      return list;
   }

   public int minedSinceStart(PilotTask t) {
      return Math.max(0, this.countMatching(t.block) - t.baselineCount);
   }

   public void stopInternal(boolean announce) {
      IBaritone b = baritone();
      if (b != null) {
         try {
            b.getPathingBehavior().cancelEverything();
         } catch (Throwable throwable) {
         }

         try {
            b.getMineProcess().cancel();
         } catch (Throwable localThrowable) {
         }

         try {
            b.getFollowProcess().cancel();
         } catch (Throwable throwable2) {
         }

         try {
            b.getCommandManager().execute("stop");
         } catch (Throwable throwable3) {
         }
      }

      boolean had = this.task != null;
      this.task = null;
      this.killCount = 0;
      if (announce) {
         CreatePrefixUtil.send(had ? ChatFormatting.GRAY + ClientText.label("AI: стоп") : ChatFormatting.DARK_GRAY + ClientText.label("AI: нечего останавливать"));
      }
   }

   public void pause() {
      IBaritone b = baritone();
      if (b != null) {
         try {
            b.getBuilderProcess().pause();
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("AI: пауза (build)"));
         } catch (Throwable throwable) {
            CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Пауза недоступна"));
         }
      }
   }

   public void resume() {
      IBaritone b = baritone();
      if (b != null) {
         try {
            b.getBuilderProcess().resume();
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("AI: продолжаю"));
         } catch (Throwable throwable) {
            CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Resume недоступен"));
         }
      }
   }

   public void status() {
      if (this.task == null) {
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("AI: нет задачи. .ai help"));
      } else {
         switch (this.task.kind) {
            case MINE:
               CreatePrefixUtil.send(
                  ChatFormatting.GRAY
                     + ClientText.label("Копаю ")
                     + ChatFormatting.WHITE
                     + pretty(this.task.blockId)
                     + " "
                     + this.minedSinceStart(this.task)
                     + "/"
                     + this.task.targetCount
               );
               break;
            case GOTO:
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Иду") + (this.task.pos != null ? ChatFormatting.WHITE + " " + fmt(this.task.pos) : ""));
               break;
            case FARM:
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Ферма…"));
               break;
            case EXPLORE:
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Исследую…"));
               break;
            case BUILD:
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Строю ") + ChatFormatting.WHITE + this.task.blockId);
               break;
            case FOLLOW:
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Следую: ") + ChatFormatting.WHITE + this.task.blockId);
               break;
            case PICKUP:
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Подбираю дроп"));
               break;
            case KILL:
               CreatePrefixUtil.send(
                  ChatFormatting.GRAY + ClientText.label("Охота ") + ChatFormatting.WHITE + this.task.blockId + " " + this.killCount + "/" + this.task.targetCount
               );
               break;
            case TUNNEL:
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Туннель…"));
               break;
            case CLEAR:
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Чищу область…"));
               break;
            default:
               CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Задача: ") + this.task.kind);
         }
      }
   }

   public void help() {
      CreatePrefixUtil.send(ChatFormatting.WHITE + ".ai " + ChatFormatting.GRAY + ClientText.label("<фраза по-русски>"));
      CreatePrefixUtil.send(ChatFormatting.AQUA + ClientText.label("Добыча: ") + ChatFormatting.GRAY + ClientText.label("добудь 2 стака обломков · 32 земли"));
      CreatePrefixUtil.send(ChatFormatting.AQUA + ClientText.label("Путь: ") + ChatFormatting.GRAY + ClientText.label("сгоняй 100 64 -200 · найди алмазы"));
      CreatePrefixUtil.send(ChatFormatting.AQUA + ClientText.label("Ферма/карта: ") + ChatFormatting.GRAY + ClientText.label("ферма 64 · исследуй"));
      CreatePrefixUtil.send(ChatFormatting.AQUA + ClientText.label("Стройка: ") + ChatFormatting.GRAY + ClientText.label("построй house · пауза/продолжи"));
      CreatePrefixUtil.send(ChatFormatting.AQUA + ClientText.label("Мобы: ") + ChatFormatting.GRAY + ClientText.label("убей овцу · убей 5 зомби · следуй за игроком"));
      CreatePrefixUtil.send(ChatFormatting.AQUA + ClientText.label("Лут: ") + ChatFormatting.GRAY + ClientText.label("подбери дроп"));
      CreatePrefixUtil.send(ChatFormatting.AQUA + ClientText.label("Туннель: ") + ChatFormatting.GRAY + ClientText.label("туннель 2 1 · туннель 3 3 50"));
      CreatePrefixUtil.send(ChatFormatting.AQUA + ClientText.label("Очистка: ") + ChatFormatting.GRAY + ClientText.label("очисти 0 64 0 10 70 10"));
      CreatePrefixUtil.send(ChatFormatting.AQUA + ClientText.label("Стоп: ") + ChatFormatting.GRAY + ClientText.label("stop · отмена · хватит · status"));
      CreatePrefixUtil.send(ChatFormatting.DARK_GRAY + ClientText.label("Сырой Baritone: .ai #mine diamond_ore"));
   }

   public void applySmartSettings(PilotTaskType kind) {
      try {
         Settings s = BaritoneAPI.getSettings();
         s.freeLook.value = false;
         s.blockFreeLook.value = false;
         s.smoothLook.value = true;
         s.antiCheatCompatibility.value = true;
         s.allowSprint.value = true;
         s.allowParkour.value = true;
         s.allowInventory.value = true;
         s.assumeExternalAutoTool.value = true;
         if (kind == PilotTaskType.MINE) {
            s.legitMine.value = false;

            try {
               s.mineScanDroppedItems.value = true;
            } catch (Throwable throwable) {
            }
         }
      } catch (Throwable localThrowable) {
      }
   }

   public File resolveSchematic(File dir, String name) {
      if (dir == null) {
         return null;
      }

      File direct = new File(dir, name);
      if (direct.isFile()) {
         return direct;
      }

      for (String ext : List.of(".schematic", ".schem", ".litematic")) {
         if (!name.toLowerCase(Locale.ROOT).endsWith(ext)) {
            File f = new File(dir, name + ext);
            if (f.isFile()) {
               return f;
            }
         }
      }

      File[] files = dir.listFiles();
      if (files == null) {
         return null;
      }

      String want = name.toLowerCase(Locale.ROOT);

      for (File f : files) {
         if (f.isFile()) {
            String n = f.getName().toLowerCase(Locale.ROOT);
            if (n.equals(want) || n.startsWith(want + ".")) {
               return f;
            }
         }
      }

      return null;
   }

   public String stripFiller(String lower) {
      String t = lower;
      String[] filler = new String[]{
         "мне",
         "пожалуйста",
         "пж",
         "плиз",
         "please",
         "бы",
         "ну",
         "давай",
         "давайте",
         "можешь",
         "можно",
         "надо",
         "нужно",
         "хочу",
         "хотел",
         "хотела",
         "прошу",
         "сделай",
         "сделать",
         "помоги",
         "бот",
         "там",
         "тут",
         "здесь",
         "сейчас",
         "быстро",
         "аккуратно",
         "тихо",
         "штук",
         "штуки",
         "шт",
         "количество",
         "одного",
         "одну",
         "один",
         "пара",
         "пару"
      };

      for (String f : filler) {
         t = t.replace(f, " ");
      }

      t = stripVerbs(
         t,
         "копай",
         "вскопай",
         "вскоп",
         "добудь",
         "добыть",
         "накопай",
         "накопать",
         "выкопай",
         "выкопать",
         "добывай",
         "mine",
         "mining",
         "добудька",
         "наруби",
         "сбей",
         "иди",
         "идите",
         "пойди",
         "сгоняй",
         "сбегай",
         "беги",
         "бегом",
         "goto",
         "go",
         "путь",
         "маршрут",
         "добеги",
         "подбеги",
         "найди",
         "ищем",
         "построй",
         "построить",
         "строить",
         "build",
         "схема",
         "ферма",
         "farm",
         "засей",
         "урожай",
         "исследуй",
         "исследовать",
         "explore",
         "разведка",
         "убей",
         "убить",
         "зарежь",
         "зарезать",
         "прибей",
         "kill",
         "атакуй",
         "бей",
         "следуй",
         "follow",
         "преследуй",
         "подбери",
         "подбирай",
         "pickup",
         "лут",
         "туннель",
         "tunnel",
         "очисти",
         "очистить",
         "снести",
         "снеси",
         "clear",
         "к",
         "на",
         "до",
         "от",
         "для",
         "про",
         "из",
         "со",
         "во",
         "за",
         "с"
      );
      return t.replaceAll("\\s+", " ").trim();
   }

   public String detectSchematicName(String original, String lower) {
      if (hasAny(lower, "построй", "строить", "build", "схема", "schem", "litematic")) {
         String rest = stripVerbs(original, "построй", "построить", "строить", "build", "схема", "schematic");
         rest = this.stripFiller(norm(rest));
         return rest.isBlank() ? "" : rest.split("\\s+")[0];
      }

      for (String tok : original.trim().split("\\s+")) {
         String t = tok.toLowerCase(Locale.ROOT);
         if (t.endsWith(".schematic") || t.endsWith(".schem") || t.endsWith(".litematic")) {
            return tok;
         }
      }

      return null;
   }

   public boolean hasMineishWords(String lower) {
      return hasAny(lower, "стак", "stack", "руд", "облом", "обсид", "добы", "коп");
   }

   public boolean hasGotoishWords(String lower) {
      return hasAny(lower, "к ", "на ", "до ", "возле", "около", "рядом");
   }

   public static boolean hasAny(String hay, String... needles) {
      for (String n : needles) {
         if (hay.contains(n)) {
            return true;
         }
      }

      return false;
   }

   public int[] parseXYZ(String lower) {
      Matcher m3 = COORDS_3.matcher(lower);
      return m3.find() ? new int[]{Integer.parseInt(m3.group(1)), Integer.parseInt(m3.group(2)), Integer.parseInt(m3.group(3))} : null;
   }

   public int[] parseXZ(String lower) {
      Matcher m3 = COORDS_3.matcher(lower);
      if (m3.find()) {
         return null;
      }

      Matcher m2 = COORDS_2.matcher(lower);
      return m2.find() ? new int[]{Integer.parseInt(m2.group(1)), Integer.parseInt(m2.group(2))} : null;
   }

   public Integer parseYLevel(String lower) {
      Matcher yOnly = Pattern.compile("(?:^|\\s)y\\s*[:=]?\\s*(-?\\d{1,3})(?:\\s|$)").matcher(lower);
      return yOnly.find() ? Integer.parseInt(yOnly.group(1)) : null;
   }

   public BlockPos[] parseTwoCorners(String lower) {
      Matcher m = Pattern.compile("(-?\\d{1,7})\\D+(-?\\d{1,7})\\D+(-?\\d{1,7})\\D+(-?\\d{1,7})\\D+(-?\\d{1,7})\\D+(-?\\d{1,7})").matcher(lower);
      if (!m.find()) {
         return null;
      }

      BlockPos a = new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
      BlockPos b = new BlockPos(Integer.parseInt(m.group(4)), Integer.parseInt(m.group(5)), Integer.parseInt(m.group(6)));
      return new BlockPos[]{a, b};
   }

   public int parseCount(String lower) {
      if (!lower.contains("полстака") && !lower.contains("half stack")) {
         Matcher stack = Pattern.compile("(\\d{1,4})\\s*(?:стак|стака|стаков|stack|stacks)").matcher(lower);
         if (stack.find()) {
            return Integer.parseInt(stack.group(1)) * 64;
         } else if (lower.matches(".*\\bстак\\b.*") && !NUMBER.matcher(lower).find()) {
            return 64;
         } else if (!lower.contains("пару") && !lower.contains("пара")) {
            Matcher n = NUMBER.matcher(lower);
            return n.find() ? Integer.parseInt(n.group(1)) : -1;
         } else {
            return 2;
         }
      } else {
         return 32;
      }
   }

   public int[] allNumbers(String lower) {
      Matcher n = NUMBER.matcher(lower);
      ArrayList<Integer> list = new ArrayList<>();

      while (n.find()) {
         list.add(Integer.parseInt(n.group(1)));
      }

      int[] a = new int[list.size()];

      for (int i = 0; i < a.length; i++) {
         a[i] = list.get(i);
      }

      return a;
   }

   public static IBaritone baritone() {
      try {
         return BaritoneAPI.getProvider() == null ? null : BaritoneAPI.getProvider().getPrimaryBaritone();
      } catch (Throwable throwable) {
         return null;
      }
   }

   public static boolean tryNativeKill(IBaritone b, int n, Predicate<net.minecraft.world.entity.Entity> filter) {
      try {
         Method getter = b.getClass().getMethod("getKillProcess");
         Object kill = getter.invoke(b);
         if (kill == null) {
            return false;
         }

         Method killMethod = kill.getClass().getMethod("kill", int.class, Predicate.class);
         killMethod.invoke(kill, n, filter);
         return true;
      } catch (Throwable t) {
         return false;
      }
   }

   public static boolean isStop(String lower) {
      return lower.equals("stop")
         || lower.equals("стоп")
         || lower.equals("отмена")
         || lower.equals("cancel")
         || lower.equals("halt")
         || lower.equals("хватит")
         || lower.equals("стой")
         || lower.equals("остановись")
         || lower.equals("стопни")
         || lower.equals("сброс")
         || lower.equals("reset");
   }

   public static boolean isPause(String lower) {
      return lower.equals("пауза") || lower.equals("pause") || lower.equals("подожди");
   }

   public static boolean isResume(String lower) {
      return lower.equals("продолжи") || lower.equals("resume") || lower.equals("дальше");
   }

   public static String stripVerbs(String text, String... verbs) {
      String t = text;

      for (String v : verbs) {
         t = t.replaceAll("(?i)\\b" + Pattern.quote(v) + "\\b", " ");
      }

      return t.replaceAll("\\s+", " ").trim();
   }

   public static String norm(String s) {
      if (s == null) {
         return "";
      }

      String t = s.toLowerCase(Locale.ROOT).trim();
      t = t.replace('ё', 'е');
      t = t.replace('_', ' ');
      t = t.replaceAll("[\"'`]", "");
      return t.replaceAll("\\s+", " ");
   }

   public static String pretty(String id) {
      return id == null ? "?" : id.replace('_', ' ');
   }

   public static String fmt(BlockPos p) {
      return p.getX() + " " + p.getY() + " " + p.getZ();
   }

   static {
      alias("ancient_debris", "обломки", "обломок", "обломков", "обломка", "дебрис", "незеритовые обломки", "debris");
      alias("obsidian", "обсидиан", "обсидиана", "обса", "obsidian");
      alias("diamond_ore", "алмазы", "алмаз", "алмазов", "алмазная руда", "diamond", "diamonds");
      alias("deepslate_diamond_ore", "глубинные алмазы", "deepslate diamond");
      alias("iron_ore", "железо", "железа", "железная руда", "iron");
      alias("deepslate_iron_ore", "глубинное железо");
      alias("gold_ore", "золото", "золота", "золотая руда", "gold");
      alias("deepslate_gold_ore", "глубинное золото");
      alias("coal_ore", "уголь", "угля", "угольная руда", "coal");
      alias("deepslate_coal_ore", "глубинный уголь");
      alias("copper_ore", "медь", "меди", "медная руда", "copper");
      alias("deepslate_copper_ore", "глубинная медь");
      alias("lapis_ore", "лазурит", "лазурита", "лапис", "lapis");
      alias("deepslate_lapis_ore", "глубинный лазурит");
      alias("redstone_ore", "редстоун", "редстоуна", "redstone");
      alias("deepslate_redstone_ore", "глубинный редстоун");
      alias("emerald_ore", "изумруды", "изумруд", "изумрудов", "emerald");
      alias("deepslate_emerald_ore", "глубинные изумруды");
      alias("nether_quartz_ore", "кварц", "кварца", "quartz");
      alias("nether_gold_ore", "незер золото", "nether gold");
      alias("stone", "камень", "камня", "камней", "stone");
      alias("cobblestone", "булыжник", "булыжника", "кобл", "cobble", "cobblestone");
      alias("dirt", "земля", "земли", "землю", "dirt");
      alias("sand", "песок", "песка", "sand");
      alias("gravel", "гравий", "гравия", "gravel");
      alias("oak_log", "дуб", "дуба", "дубовые бревна", "oak");
      alias("spruce_log", "ель", "ели", "spruce");
      alias("birch_log", "береза", "берёза", "березы", "birch");
      alias("end_stone", "эндстоун", "end stone");
      alias("netherrack", "незерак", "незерака", "netherrack");
      alias("glowstone", "светокамень", "glowstone");
      alias("spawner", "спавнер", "спавнера", "spawner");
      ent(EntityTypes.SHEEP, "овца", "овцу", "овцы", "овец", "sheep");
      ent(EntityTypes.COW, "корова", "корову", "коровы", "коров", "cow");
      ent(EntityTypes.PIG, "свинья", "свинью", "свиньи", "свиней", "pig");
      ent(EntityTypes.CHICKEN, "курица", "курицу", "курицы", "кур", "chicken");
      ent(EntityTypes.RABBIT, "кролик", "кролика", "кролики", "rabbit");
      ent(EntityTypes.HORSE, "лошадь", "лошади", "horse");
      ent(EntityTypes.WOLF, "волк", "волка", "волки", "wolf");
      ent(EntityTypes.CAT, "кот", "кошка", "кота", "cat");
      ent(EntityTypes.VILLAGER, "житель", "жителя", "крестьянин", "villager");
      ent(EntityTypes.ZOMBIE, "зомби", "zombie");
      ent(EntityTypes.SKELETON, "скелет", "скелета", "skeleton");
      ent(EntityTypes.CREEPER, "крипер", "крипера", "creeper");
      ent(EntityTypes.SPIDER, "паук", "паука", "spider");
      ent(EntityTypes.ENDERMAN, "эндермен", "эндермена", "enderman");
      ent(EntityTypes.BLAZE, "блейз", "блейза", "blaze");
      ent(EntityTypes.WITHER_SKELETON, "визер скелет", "wither skeleton");
      ent(EntityTypes.IRON_GOLEM, "голем", "железный голем", "golem");
      ent(EntityTypes.PLAYER, "игрок", "игрока", "игрока", "player", "игроку");
   }
}
