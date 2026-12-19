package com.peter.slate.general.ragtimer;

import com.google.gson.Gson;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.resources.Identifier;

import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.util.concurrent.atomic.AtomicLong;
import java.util.List;

public final class RagTimerChecks {
    public static void main(String[] args) throws Exception {
        state();
        cues();
        config();
        layout();
        strength();
        cancellation();
        wired("com/peter/slate/core/bootstrap/SlateClient", "register");
        wired("com/peter/slate/core/ui/settings/SlateGuiAdapter", "module");
        wired("com/peter/slate/mixin/general/autoclicker/AutoclickerHudMixin", "render");
        wired("com/peter/slate/mixin/general/etherwarp/EtherwarpUseMixin", "onUse");
        wired("com/peter/slate/mixin/f7/DungeonTimingPacketMixin", "onGamePacket");
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        check(!SoundEvents.WOLF_SOUNDS.isEmpty(), "Minecraft wolf sound variants available");
        for (var variant : SoundEvents.WOLF_SOUNDS.values()) {
            var id = variant.adultSounds().deathSound().value().location();
            check(RagTimer.castSound(id, 1.4920635f, 0), "actual wolf variant cast cue: " + id);
            check(!RagTimer.castSound(id, 1f, 0), "ordinary wolf death pitch ignored");
        }
        for (String id : new String[]{"hypixel_skyblock:mob.wolf_howl1", "hypixel_skyblock:mob.wolf_howl2"}) {
            check(RagTimer.castSound(Identifier.parse(id), 1.4920635f, 0), "current Hypixel cast sound: " + id);
            check(!RagTimer.castSound(Identifier.parse(id), 1f, 0), "custom sound still requires cast pitch");
            check(!RagTimer.castSound(Identifier.parse(id), 1.4920635f, 100), "other players' distant casts ignored");
        }
        check(!RagTimer.castSound(Identifier.parse("hypixel_skyblock:mob.wolf_howl3"), 1.4920635f, 0), "unverified custom sounds ignored");
        check(!RagTimer.castSound(Identifier.fromNamespaceAndPath("minecraft", "entity.cat.death"), 1.4920635f, 0), "different mob ignored");
        System.out.println("Rag Timer confirmation, countdown, cancellation, item, packet cue and integration checks passed.");
    }

    private static void state() {
        var clock = new AtomicLong();
        var state = new RagTimerState(clock::get);
        check(!state.confirm(), "unrelated cast cue without a local use cannot start timer");
        check(state.arm(), "first local attempt arms detection");
        check(state.text(true, true) == null && !state.buff(), "a click alone does not claim a channel or buff");
        check(!state.castAlert(), "a click alone cannot show Rag Casted");
        check(!state.arm(), "holding right-click does not reset the attempt");
        clock.set(200_000_000L);
        state.acknowledge();
        check("Rag channel: 3.0s".equals(state.text(true, true)), "server acknowledgement starts channel title");
        check(!state.castAlert(), "channel acknowledgement cannot show a successful cast");
        check("Rag channel: 3000ms".equals(state.text(true, true, true)), "channel milliseconds");
        check(state.text(true, false) == null, "channel title can be hidden");
        clock.set(700_000_000L);
        state.acknowledge();
        check("Rag channel: 2.5s".equals(state.text(true, true)), "duplicate acknowledgement cannot restart channel");
        check(!state.confirm(), "immediate unrelated sound cannot finish a three-second channel");
        clock.set(3_200_000_000L);
        check(state.confirm(), "server cast confirms buff");
        check(state.castAlert(), "confirmed server cast starts Rag Casted alert");
        check("Rag: 10.0s".equals(state.text(true, true)), "buff gets a full ten seconds after confirmation");
        check(!state.confirm() && !state.arm(), "duplicate sound and clicks cannot extend active buff");
        clock.set(3_879_000_000L);
        check("Rag: 9321ms".equals(state.text(true, true, true)), "buff uses actual milliseconds, without rounding to tenths");
        check("9321ms".equals(state.text(false, true, true)), "milliseconds work with label disabled");
        clock.set(3_879_500_001L);
        check("9321ms".equals(state.text(false, true, true)), "partial milliseconds round up while still active");
        clock.set(3_900_000_000L);
        state.swapped();
        check("9.3s".equals(state.text(false, true)), "confirmed buff survives weapon swaps");
        clock.set(5_200_000_000L);
        check(!state.castAlert() && state.buff(), "cast alert ends after two seconds while buff countdown continues");
        clock.set(13_200_000_000L);
        check(state.text(true, true) == null && !state.buff(), "title disappears exactly at expiry");
        check(state.text(true, true, true) == null, "no stuck zero-millisecond title");

        state.arm();
        state.acknowledge();
        clock.addAndGet(1_000_000_000L);
        state.cancel();
        clock.addAndGet(2_000_000_000L);
        check(!state.confirm() && state.text(true, true) == null, "cancelled channel cannot later become a buff");
        state.arm();
        state.acknowledge();
        clock.addAndGet(3_100_000_000L);
        check(state.text(true, true) == null && !state.buff(), "elapsed channel alone never fabricates a buff");
        clock.addAndGet(3_000_000_000L);
        check(!state.confirm(), "missing acknowledgement/cast cue times out without a buff");

        state.arm();
        clock.addAndGet(500_000_000L);
        state.swapped();
        clock.addAndGet(2_500_000_000L);
        check(!state.confirm(), "early weapon swap cancels pending channel");
        state.arm();
        state.acknowledge();
        clock.addAndGet(3_000_000_000L);
        state.swapped();
        check(state.confirm(), "late swap allows already-cast server cue in transit");
        state.clear();
        state.arm();
        state.acknowledge(1);
        check("Rag channel: 1.0s".equals(state.text(true, true)), "late server countdown uses remaining channel time");
        state.rejectAttempt();
        check(state.pending(), "repeat-click cooldown does not cancel an acknowledged channel");
        clock.addAndGet(1_000_000_000L);
        state.swapped();
        check(state.confirm(), "late acknowledgement and weapon swap can still confirm cast");
        state.clear();
        state.arm();
        state.rejectAttempt();
        check(!state.pending(), "rejected initial cast stays idle");
        state.arm();
        state.acknowledge(Double.NaN);
        check(state.text(true, true) == null, "invalid countdown ignored");
        state.clear();
        check(!state.confirm() && !state.buff(), "disable, death or world reset clears pending and active state");
        state.preview();
        check(state.isPreview() && "Rag: 10.0s".equals(state.text(true, true)), "preview uses real countdown presentation");
        check(!state.castAlert() && !state.previewCastAlert(), "normal timer preview cannot show Rag Casted");
        state.preview(true);
        check(!state.castAlert() && state.previewCastAlert(), "explicit cast preview stays separate from server confirmation");
        clock.addAndGet(2_000_000_000L);
        check(!state.previewCastAlert() && state.buff(), "cast preview expires while countdown continues");
        state.preview(true);
        state.arm();
        check(!state.isPreview() && !state.buff() && !state.previewCastAlert(), "real use replaces preview without pretending to cast");
        state.clear();
    }

    private static void cues() {
        check(RagCues.cancelled("§cRagnarock was cancelled due to taking damage!"), "current cancellation from local server log");
        check(RagCues.cancelled("Ragnarock was cancelled due to being hit!"), "legacy cancellation");
        check(!RagCues.cancelled("Party > Player: Ragnarock was cancelled due to taking damage!"), "player chat cannot cancel timer");
        check(RagCues.used("Used Ragnarock! (500 Mana)", false), "system use confirmation");
        check(RagCues.used("500/1000❤   §bUsed Ragnarock! (500 Mana)   400✎", true), "actionbar use acknowledgement");
        check(RagCues.used("6513/6513❤   §b-500 Mana (§6Ragnarock§b)   590✎", true), "current mana actionbar acknowledgement");
        check(RagCues.channelSeconds("6513❤ §6§lCASTING IN 2.5s 590✎", true) == 2.5, "current server channel countdown");
        check(RagCues.channelSeconds("CASTING IN 3s", false) == -1, "chat cannot impersonate actionbar countdown");
        check(RagCues.channelSeconds("CASTING IN 30s", true) == -1, "unrelated long channel ignored");
        check(RagCues.channelSeconds("CASTING IN 3.5s", true) == -1, "invalid channel value ignored");
        check(!RagCues.used("Party > Player: Used Ragnarock!", false), "player chat cannot acknowledge use");
        check(!RagCues.used("Used Wither Impact!", true), "different ability ignored");
        check(RagCues.failed("This ability is on cooldown for 10s.") && RagCues.failed("You do not have enough mana to do this!"), "rejected uses clear pending state");
        check(!RagCues.failed("Party > Player: Not enough mana!"), "player chat cannot reject use");
        check(RagCues.castSound(true, 1.4920635f, 6.25), "nearby expected cast cue");
        check(!RagCues.castSound(true, 1.4920635f, 9), "distant caster ignored");
        check(!RagCues.castSound(true, Float.NaN, 0) && !RagCues.castSound(true, 1.4920635f, Double.NaN), "invalid packet values ignored");
        var root = new CompoundTag();
        root.putString("id", "RAGNAROCK_AXE");
        check(RagCues.item(root), "modern item ID");
        var nested = new CompoundTag();
        nested.put("ExtraAttributes", root);
        check(RagCues.item(nested), "legacy nested item ID");
        root.putString("id", "ASPECT_OF_THE_VOID");
        check(!RagCues.item(root) && !RagCues.item(null), "other or missing item metadata ignored");
    }

    private static void config() {
        var config = new Gson().fromJson("{\"enabled\":false,\"scale\":99,\"verticalPercent\":-20,\"buffRgb\":-1}", RagTimerConfig.class);
        config.normalize();
        check(!config.enabled && config.scale == 4 && config.verticalPercent == 0 && config.buffRgb == 0xFFFFFF
            && config.showStrength, "saved config preserved, new strength display enabled, values bounded");
        check(config.castAlertScale == 4, "old settings copy the existing title scale into cast size once");
        config.scale = Double.NaN;
        config.normalize();
        check(config.scale == 2 && config.showChannel && config.showLabel, "missing fields and nonfinite values use defaults");
        check(config.castAlertScale == 4, "changing timer size does not change migrated cast size");
        config.castAlertScale = 8.0;
        var saved = new Gson().fromJson(new Gson().toJson(config), RagTimerConfig.class);
        saved.normalize();
        check(saved.castAlertScale == 8 && saved.scale == 2, "cast and timer sizes persist independently");
        config.castAlertScale = Double.POSITIVE_INFINITY;
        config.normalize();
        check(config.castAlertScale == 2, "invalid cast size uses the valid timer scale");
        config.castAlertScale = 99.0;
        config.normalize();
        check(config.castAlertScale == 8, "cast title supports sizes above the timer limit");
        config.showStrength = false;
        check(!new Gson().fromJson(new Gson().toJson(config), RagTimerConfig.class).showStrength, "strength toggle persists");
    }

    private static void strength() {
        check(RagStrength.gained(List.of("§7Strength: §c+331 §e(+30) §e(+30) §9(+157)")) == 497,
            "Noamm calculation rounds half up and does not double-count tooltip breakdowns");
        check(RagStrength.gained(List.of("Damage: +200", "Strength: +1,200 (+30)")) == 1800, "comma-separated weapon strength");
        check(RagStrength.gained(List.of("Strength: +331.5")) == 497, "decimal tooltip strength");
        check(RagStrength.gained(List.of("Strength: +0")) == 0, "explicit zero is a valid stat");
        for (String invalid : List.of("", "Crit Damage: +331", "Gain +331 Strength", "Strength: -331", "Strength: +1,23",
            "Strength: +NaN", "Strength: +Infinity", "Strength: +999999999999999999999999999999")) {
            check(RagStrength.gained(List.of(invalid)) == -1, "unknown strength is not fabricated: " + invalid);
        }
        check(RagStrength.gained(null) == -1 && RagStrength.gained(List.of()) == -1, "missing tooltip");
        check("Rag Casted (+497 Strength)".equals(RagStrength.title("Rag Casted", true, 497)), "strength appears beside Rag Casted");
        check("My rag (+1,800 Strength)".equals(RagStrength.title("My rag", true, 1800)), "custom cast text preserved");
        check("Rag Casted".equals(RagStrength.title("Rag Casted", false, 497))
            && "Rag Casted".equals(RagStrength.title("Rag Casted", true, -1)), "toggle off and unavailable stats keep normal alert");
        check(RagStrength.title(null, true, 497) == null && RagStrength.title("", true, 497).isEmpty(), "hidden alert stays hidden");

        var clock = new AtomicLong();
        var state = new RagTimerState(clock::get);
        state.arm();
        state.captureStrength(497);
        check(state.strength() == -1, "a use attempt alone cannot show a strength gain");
        state.acknowledge();
        state.captureStrength(657);
        state.captureStrength(-1);
        clock.set(3_000_000_000L);
        check(state.confirm() && state.strength() == 657, "successful cast uses latest valid weapon tooltip");
        state.captureStrength(999);
        check(!state.confirm() && state.strength() == 657, "duplicate cues and later items cannot overwrite the cast strength");
        state.swapped();
        check(state.strength() == 657 && "Rag: 10.0s".equals(state.text(true, true)), "weapon swap retains bonus without changing countdown text");
        clock.set(13_000_000_000L);
        check(state.strength() == -1, "expired buff clears cached strength");
        state.arm();
        state.captureStrength(497);
        state.cancel();
        clock.addAndGet(6_000_000_001L);
        state.arm();
        clock.addAndGet(3_000_000_000L);
        check(state.confirm() && state.strength() == -1, "cancelled cast cannot leak its bonus into a later cast with missing stats");
        state.clear();
        state.arm();
        state.captureStrength(497);
        clock.addAndGet(2_800_000_000L);
        state.swapped();
        clock.addAndGet(200_000_000L);
        check(state.confirm() && state.strength() == 497, "late weapon swap retains snapshot until in-flight cast cue arrives");
        state.preview(true, 497);
        check(state.previewCastAlert() && !state.castAlert() && state.strength() == 497, "preview can use held weapon strength without confirming a real cast");
        state.clear();
        check(state.strength() == -1, "disable or disconnect clears bonus");
    }

    private static void cancellation() {
        var clock = new AtomicLong();
        var state = new RagTimerState(clock::get);
        state.arm();
        state.acknowledge();
        state.captureStrength(497);
        clock.set(3_000_000_000L);
        check(state.confirm() && state.castAlert(), "cast sound can arrive before cancellation message");
        clock.addAndGet(50_000_000L);
        state.cancel();
        check(!state.buff() && !state.castAlert() && state.strength() == -1 && state.text(true, true) == null,
            "late cancellation clears the buff timer, cast title and strength");
        check(!state.confirm() && !state.armFromServer(-1), "late sound and lingering mana-use line cannot restart cancelled cast");

        clock.addAndGet(50_000_000L);
        state.arm(); // Holding use can make another local attempt immediately.
        state.captureStrength(999);
        state.acknowledgeUse();
        state.acknowledge(1);
        state.rejectAttempt();
        check(!state.armFromServer(-1) && state.text(true, true) == null, "cooldown rejection cannot erase cancellation guard");
        state.arm();
        state.acknowledgeUse();
        clock.addAndGet(2_500_000_000L);
        check(!state.confirm() && state.text(true, true) == null, "repeated clicks plus stale acknowledgements cannot claim a buff");

        state.clear();
        state.arm();
        state.acknowledge();
        clock.addAndGet(1_000_000_000L);
        state.cancel();
        clock.addAndGet(50_000_000L);
        check(!state.armFromServer(1), "old backdated countdown cannot rearm a cancelled attempt");
        clock.addAndGet(100_000_000L);
        check(state.armFromServer(3), "a genuinely new server channel can rearm without waiting for a guessed cooldown");
        state.acknowledge(3);
        state.captureStrength(657);
        clock.addAndGet(3_000_000_000L);
        check(state.confirm() && state.strength() == 657, "new acknowledged cast still works after cancellation");

        state.cancel();
        clock.addAndGet(6_000_000_001L);
        check(state.armFromServer(-1), "server-only use works again after the old attempt window expires");
        state.acknowledgeUse();
        clock.addAndGet(3_000_000_000L);
        check(state.confirm(), "normal acknowledgement remains supported after cancellation guard expires");
    }

    private static void layout() {
        var small = RagTitleLayout.layout(512, 300, 9, 50, 60, 2, 1, 40);
        var large = RagTitleLayout.layout(512, 300, 9, 50, 60, 2, 8, 40);
        var hidden = RagTitleLayout.layout(512, 300, 9, 50, 0, 2, 8, 40);
        check(small.timer().equals(large.timer()) && small.timer().equals(hidden.timer()),
            "enlarging or hiding Rag Casted cannot resize or move the countdown");
        check(small.cast().scale() == 1 && large.cast().scale() == 8, "only cast title enlarges");
        var wide = RagTitleLayout.layout(512, 300, 9, 50, 1500, 2, 8, 40);
        check(wide.timer().equals(small.timer()) && wide.cast().scale() < 1,
            "long custom cast text fits independently without shrinking the countdown");
        var bigTimer = RagTitleLayout.layout(512, 300, 9, 50, 60, 4, 1, 40);
        check(bigTimer.cast().scale() == small.cast().scale(), "timer size does not control cast text size");
        for (double position : new double[]{0, 40, 100}) {
            var result = RagTitleLayout.layout(320, 80, 9, 70, 90, 4, 8, position);
            check(result.timer() != null && result.cast() != null, "titles fit small screen at " + position);
            var timer = result.timer();
            var cast = result.cast();
            check(Math.abs(timer.y() - cast.y()) + 0.001 >= 9 * (timer.scale() + cast.scale()) / 2,
                "large cast title cannot overlap countdown at " + position);
            for (var line : new RagTitleLayout.Line[]{timer, cast}) {
                check(line.y() - 9 * line.scale() / 2 >= -0.001 && line.y() + 9 * line.scale() / 2 <= 80.001,
                    "each title stays inside screen at " + position);
            }
        }
        check(RagTitleLayout.layout(0, 0, 9, 20, 20, 2, 8, 40).timer() == null, "empty viewport does not draw");
    }

    private static void wired(String caller, String method) throws Exception {
        try (var stream = RagTimerChecks.class.getClassLoader().getResourceAsStream(caller + ".class")) {
            var model = ClassFile.of().parse(stream.readAllBytes());
            check(model.methods().stream().flatMap(m -> m.code().stream()).flatMap(c -> c.elementStream())
                .anyMatch(e -> e instanceof InvokeInstruction call && call.owner().asInternalName().equals("com/peter/slate/general/ragtimer/RagTimer")
                    && call.name().equalsString(method)), caller + " calls RagTimer." + method);
        }
    }

    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
