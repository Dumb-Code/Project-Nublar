package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.SPOT;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.note;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Pattern;
import net.dumbcode.projectnublar.clientgametest.OtherModsRig.Panel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** The box of Jade at the crosshair and the map of Xaero's Minimap. GameTest thread only. */
final class OtherModsHudPart {
    private static final String JADE = "snownee.jade.JadeClient";
    private static final String XAERO = "xaero.common.HudMod";
    private static final String ICONS = "xaero.hud.minimap.radar.icon.RadarIconManager";

    /** A translation key that no language file turned into a text. */
    private static final Pattern RAW_KEY =
            Pattern.compile("\\b[a-z][a-z0-9_]*(\\.[a-z0-9_]+){2,}\\b");

    /** Jade asks the server for its lines, some times in a second. */
    private static final int BOX_TICKS = 60;

    private static final double LOOK_BLOCKS = 2.5;

    /** The map draws one new icon in a frame, and a frame of this machine takes some ticks. */
    private static final int ICON_TICKS = 400;

    private static final double MIN_MAP_SHARE = 0.02;

    /** The species around the player, far enough from each other that no body meets another one. */
    private static final Vec3 PLAYER = new Vec3(4.5, -60, -8);

    private final OtherModsRig rig;

    OtherModsHudPart(OtherModsRig rig) {
        this.rig = rig;
    }

    void play() {
        List<String> jade = List.of("jade");
        this.rig.part(jade, "furnace", () -> box(OtherModsThing.FURNACE, false));
        for (OtherModsThing thing : OtherModsThing.MACHINES) {
            this.rig.part(jade, thing.label(), () -> box(thing, false));
            this.rig.part(jade, thing.label() + "_part_cell", () -> box(thing, true));
        }
        this.rig.part(jade, "cow", () -> box(EntityTypes.COW));
        this.rig.part(jade, "velociraptor", () -> box(EntityInit.VELOCIRAPTOR.get()));
        this.rig.part(List.of("xaerominimap"), "map", this::map);
    }

    // Jade.

    private void box(OtherModsThing thing, boolean isPartCell) {
        this.rig.place(thing, SPOT, true);
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW)) {
            BlockPos cell = isPartCell ? partCell(thing) : SPOT;
            this.rig.aim(cell, LOOK_BLOCKS);
            String name =
                    this.rig.context.computeOnClient(client -> thing.block().getName().getString());
            read(thing.label() + (isPartCell ? "_part_cell" : ""), name);
        }
    }

    /** Returns the first cell beside the master cell that the crosshair can meet. */
    private BlockPos partCell(OtherModsThing thing) {
        List<BlockPos> cells =
                this.rig.context.computeOnClient(client -> thing.cells(client.level, SPOT));
        for (BlockPos cell : cells) {
            if (!cell.equals(SPOT) && this.rig.canAim(cell, LOOK_BLOCKS)) {
                return cell;
            }
        }
        throw new IllegalStateException("No part cell of the " + thing.label() + " shows");
    }

    private void box(EntityType<?> type) {
        // In creative mode no animal hunts the player.
        this.rig.input.gameMode(GameType.CREATIVE);
        Vec3 feet = Vec3.atBottomCenterOf(SPOT);
        UUID id = OtherModsAnimals.spawnStill(this.rig, type, feet);
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW)) {
            Vec3 middle =
                    this.rig.context.computeOnClient(
                            client -> client.level.getEntity(id).getBoundingBox().getCenter());
            this.rig.input.stand(feet.add(0, 0, -LOOK_BLOCKS), middle);
            this.rig.context.waitTicks(OtherModsRig.ANSWER_TICKS);
            note(
                    "the crosshair meets {}",
                    this.rig.context.computeOnClient(OtherModsHudPart::hitEntity));
            String name =
                    this.rig.context.computeOnClient(client -> type.getDescription().getString());
            read(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(), name);
        }
    }

    private static String hitEntity(Minecraft client) {
        return client.hitResult instanceof EntityHitResult hit
                ? BuiltInRegistries.ENTITY_TYPE.getKey(hit.getEntity().getType()).toString()
                : String.valueOf(client.hitResult);
    }

    /** Reads the box, logs its lines and requires the name and no raw key. */
    private void read(String what, String name) {
        try {
            this.rig.context.waitFor(client -> !jadeText().isEmpty(), BOX_TICKS);
        } catch (AssertionError timeout) {
            this.rig.picture("jade_" + what);
            throw new IllegalStateException("Jade shows no box for the " + what, timeout);
        }
        // The lines of the server come later than the name.
        this.rig.context.waitTicks(BOX_TICKS);
        String text = this.rig.context.computeOnClient(client -> jadeText());
        note("jade {} shows \"{}\"", what, text.replace("\n", " / "));
        this.rig.picture("jade_" + what);
        this.rig.check(text.contains(name), "the box lacks the name \"" + name + "\": " + text);
        var raw = RAW_KEY.matcher(text);
        this.rig.check(!raw.find(), "the box shows a raw key: " + text);
    }

    private static String jadeText() {
        Object root =
                OtherModsApi.read(OtherModsApi.callStatic(JADE, "tickHandler"), "rootElement");
        if (root == null) {
            return "";
        }
        Object lines = OtherModsApi.call(root, "getTooltip");
        return String.valueOf(OtherModsApi.call(lines, "getNarration"));
    }

    // Xaero's Minimap.

    private void map() {
        this.rig.input.gameMode(GameType.CREATIVE);
        List<EntityType<?>> types = new ArrayList<>(EntityInit.dinosaurTypes());
        types.add(EntityTypes.COW);
        types.add(EntityTypes.SHEEP);
        for (int i = 0; i < types.size(); i++) {
            // Two rows of four, eight blocks apart, inside the range of the map.
            OtherModsAnimals.spawnStill(
                    this.rig, types.get(i), PLAYER.add(-12 + 8 * (i % 4), 0, 8 + 8 * (i / 4)));
        }
        this.rig.input.stand(PLAYER, PLAYER.add(0, 1.5, 10));
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW)) {
            this.rig.context.waitTicks(ICON_TICKS);
            note("the open screen beside the map is \"{}\"", this.rig.screenName());
            this.rig.closeScreens();
            BufferedImage withMap = Pictures.read(this.rig.picture("xaero_map"));
            BufferedImage plain;
            try (Restore _ = this.rig.hiddenHud()) {
                plain = Pictures.read(this.rig.picture("xaero_no_hud"));
            }
            requireMap(plain, withMap);
        }
        Map<String, String> icons =
                this.rig.context.computeOnClient(client -> iconsOf(client, types));
        icons.forEach((type, icon) -> note("xaero icon of {}: {}", type, icon));
        this.rig.check(
                "drawn".equals(icons.get("minecraft:cow")),
                "the control has no icon: a cow has \"" + icons.get("minecraft:cow") + "\"");
        icons.forEach((type, icon) -> {
            this.rig.check(!"never asked for".equals(icon), "the map never drew " + type);
            if (icon.startsWith("failed")) {
                this.rig.finding("no icon but a dot for " + type);
            }
        });
    }

    /** Requires that the HUD covers a part of the window's top corners, where the map can be. */
    private void requireMap(BufferedImage plain, BufferedImage withMap) {
        Panel left = new Panel(0, 0, plain.getWidth() / 3, plain.getHeight() / 3);
        Panel right = new Panel(plain.getWidth() * 2 / 3, 0, left.width(), left.height());
        double share =
                Math.max(changedShare(plain, withMap, left), changedShare(plain, withMap, right));
        note("xaero map changes {} of a top corner of the window", share);
        this.rig.check(share >= MIN_MAP_SHARE, "no map in the window's top corners: " + share);
    }

    private static double changedShare(BufferedImage first, BufferedImage second, Panel box) {
        int changed = 0;
        for (int y = box.top(); y < box.top() + box.height(); y++) {
            for (int x = box.left(); x < box.left() + box.width(); x++) {
                if (Pictures.differs(first.getRGB(x, y), second.getRGB(x, y), Pictures.CHANGE)) {
                    changed++;
                }
            }
        }
        return changed / (double) (box.width() * box.height());
    }

    /** Returns for each type what the map draws: an icon, or a dot in place of a failed one. */
    private static Map<String, String> iconsOf(Minecraft client, List<EntityType<?>> types) {
        require(client.level != null, "No world is open");
        Object minimap =
                OtherModsApi.call(OtherModsApi.readStatic(XAERO, "INSTANCE"), "getMinimap");
        Object renderer = OtherModsApi.call(minimap, "getMinimapFBORenderer");
        Object manager = OtherModsApi.read(renderer, "radarIconManager");
        require(manager != null, "Xaero's map draws no icons: its frame buffer did not load");
        Object cache = OtherModsApi.read(manager, "iconCache");
        Object failed = OtherModsApi.readStatic(ICONS, "FAILED");
        Object dot = OtherModsApi.readStatic(ICONS, "DOT");
        Map<String, String> found = new TreeMap<>();
        for (EntityType<?> type : types) {
            var icons =
                    (Map<?, ?>)
                            OtherModsApi.read(
                                    OtherModsApi.call(cache, "getEntityCache", type), "storage");
            String text = icons.isEmpty() ? "never asked for" : "drawn";
            if (icons.containsValue(failed)) {
                text = "failed, a dot in its place (Xaero reads only a LivingEntityRenderer)";
            } else if (icons.containsValue(dot)) {
                text = "a dot by Xaero's own rule";
            }
            found.put(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString(), text);
        }
        return found;
    }
}
