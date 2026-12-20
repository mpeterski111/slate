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
        strengthTitle();
        wired("com/peter/slate/core/bootstrap/SlateClient", "register");
        wired("com/peter/slate/core/ui/settings/SlateGuiAdapter", "module");
        wired("com/peter/slate/mixin/general/autoclicker/AutoclickerHudMixin", "render");
        wired("com/peter/slate/mixin/general/etherwarp/EtherwarpUseMixin", "onUse");
        wired("com/peter/slate/mixin/f7/DungeonTimingPacketMixin", "onGamePacket");
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        chat();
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
        check(!state.arm(), "holding right-click does not reset the attempt");
        clock.set(200_000_000L);
        state.acknowledge();
        check("Rag channel: 3.0s".equals(state.text(true, true)), "server acknowledgement starts channel title");
        check("Rag channel: 3000ms".equals(state.text(true, true, true)), "channel milliseconds");
        check(state.text(true, false) == null, "channel title can be hidden");
        clock.set(700_000_000L);
        state.acknowledge();
        check("Rag channel: 2.5s".equals(state.text(true, true)), "duplicate acknowledgement cannot restart channel");
        check(!state.confirm(), "immediate unrelated sound cannot finish a three-second channel");
        clock.set(3_200_000_000L);
        check(state.confirm(), "server cast confirms buff");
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
        check(state.buff(), "confirmed buff countdown continues after two seconds");
        clock.set(13_200_000_000L);
        check(state.text(true, true) == null && !state.buff(), "title disappears exactly at expiry");
        check(state.text(true, true, true) == null, "no stuck zero-millisecond title");

        state.arm();
        state.acknowledge();
        clock.addAndGet(1_000_000_000L);
        state.cancel();
        clock.addAndGet(2_000_000_000L);
        check(!state.confirm() && state.text(true, true) == null, "cancelled channel cannot later become a buff");
        clock.addAndGet(6_000_000_001L);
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
        clock.addAndGet(6_000_000_001L);
        state.arm();
        state.acknowledge();
        clock.addAndGet(2_800_000_000L);
        state.swapped();
        check(state.text(true, true) == null && !state.confirm(), "late swap immediately clears channel and rejects an in-flight cast sound");
        state.clear();
        state.arm();
        state.acknowledge(1);
        check("Rag channel: 1.0s".equals(state.text(true, true)), "late server countdown uses remaining channel time");
        state.rejectAttempt();
        check(state.pending(), "repeat-click cooldown does not cancel an acknowledged channel");
        clock.addAndGet(1_000_000_000L);
        check(state.confirm(), "late acknowledgement can confirm while the casting weapon remains held");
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
        check(!state.confirm(), "timer preview cannot confirm a real cast");
        state.arm();
        check(!state.isPreview() && !state.buff(), "real use replaces preview without pretending to cast");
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
        var config = new Gson().fromJson("{\"enabled\":false,\"scale\":99,\"verticalPercent\":-20,\"buffRgb\":-1,\"castChat\":false,\"showCastAlert\":false,\"castAlertScale\":8}", RagTimerConfig.class);
        config.normalize();
        check(!config.enabled && config.scale == 4 && config.verticalPercent == 0 && config.buffRgb == 0xFFFFFF, "old timer settings preserved and bounded");
        config.scale = Double.NaN;
        config.normalize();
        check(config.scale == 2 && config.showChannel && config.showLabel, "missing fields and nonfinite values use defaults");
        config.castAlertText = "My rag";
        var saved = new Gson().fromJson(new Gson().toJson(config), RagTimerConfig.class);
        check(saved.castAlertText.equals("My rag") && saved.scale == 2, "cast message and timer preferences persist");
        config.castAlertText = "!!!!! RAG CASTED !!!!!";
        config.strengthTitleScale = Double.NaN;
        config.strengthHudX = -99;
        config.strengthTitleRgb = -1;
        config.normalize();
        check(config.castAlertText.equals("Your ragnarock casted for") && config.showStrengthTitle
            && config.strengthTitleScale == 2 && config.strengthHudX == -1 && config.strengthTitleRgb == 0xFFFFFF,
            "legacy shout text migrates and strength title defaults are safe");
        config.strengthHudX = 123;
        config.strengthHudY = 77;
        config.strengthTitleScale = 3.5;
        config.showStrengthTitle = false;
        saved = new Gson().fromJson(new Gson().toJson(config), RagTimerConfig.class);
        saved.normalize();
        check(saved.strengthHudX == 123 && saved.strengthHudY == 77 && saved.strengthTitleScale == 3.5
            && !saved.showStrengthTitle && saved.scale == config.scale && saved.verticalPercent == config.verticalPercent,
            "strength position, scale and toggle persist independently of the countdown");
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
        check("Your ragnarock casted for 855 strength".equals(RagStrength.message("!!!!! RAG CASTED !!!!!", 855)),
            "actual saved shout prefix becomes the requested sentence without quotes or bonus parentheses");
        check("My rag 1,800 strength".equals(RagStrength.message("My rag", 1800)), "custom cast text preserved");
        check("Your ragnarock casted".equals(RagStrength.message("Rag Casted", -1)), "unavailable stats do not invent strength");
        check("Your ragnarock casted for 497 strength".equals(RagStrength.message(null, 497))
            && "Your ragnarock casted".equals(RagStrength.message("", -1)), "blank legacy text cannot suppress chat");
        check(RagStrength.amount(-1) == null && RagStrength.amount(0).equals("0 strength"), "title handles unavailable and explicit zero strength");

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
        check(!state.confirm() && state.strength() == -1, "late weapon swap discards pending strength and cast cue");
        state.preview();
        check(state.isPreview() && state.strength() == -1, "timer preview cannot retain a previous cast's strength");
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
        check(state.confirm(), "cast sound can arrive before cancellation message");
        state.cancel();
        check(!state.buff() && state.strength() == -1 && state.text(true, true) == null, "late cancellation clears timer and strength");
        for (int tick = 0; tick < 100; tick++) {
            clock.addAndGet(50_000_000L);
            check(!state.arm(), "repeated local use and server acknowledgements cannot rearm a cancelled attempt");
            state.acknowledgeUse();
            state.acknowledge(3);
            state.rejectAttempt();
            check(state.text(true, true) == null && !state.confirm(), "even a stale full countdown stays hidden after cancellation");
        }
        clock.addAndGet(1_000_000_001L);
        check(state.arm(), "fresh use works after the old attempt window expires");
        state.acknowledge(3);
        state.captureStrength(657);
        clock.addAndGet(3_000_000_000L);
        check(state.confirm() && state.strength() == 657, "next valid cast still works");
        state.damaged();
        state.swapped();
        check(state.buff(), "damage and swapping after success do not cancel an already-granted buff");

        for (boolean damage : new boolean[]{true, false}) {
            state.clear();
            state.arm();
            state.acknowledge();
            state.captureStrength(497);
            clock.addAndGet(2_950_000_000L);
            if (damage) state.damaged(); else state.swapped();
            check(state.text(true, true) == null && state.strength() == -1, "damage or any late swap immediately hides the channel");
            clock.addAndGet(50_000_000L);
            check(!state.confirm() && !state.arm(), "queued cast sound and full countdown cannot revive interrupted channel");
            state.acknowledge(3);
            check(state.text(true, true) == null, "interrupted channel stays hidden");
        }
    }

    private static void layout() {
        var timer = RagTitleLayout.timer(512, 300, 9, 50, 2, 40);
        check(timer != null && timer.scale() == 2 && timer.y() == 120, "countdown keeps its own size and position");
        for (double position : new double[]{0, 40, 100}) {
            var line = RagTitleLayout.timer(320, 80, 9, 70, 4, position);
            check(line != null && line.y() - 9 * line.scale() / 2 >= -0.001
                && line.y() + 9 * line.scale() / 2 <= 80.001, "timer fits small screens and edge positions");
        }
        check(RagTitleLayout.timer(0, 0, 9, 20, 2, 40) == null, "empty viewport does not draw");
    }

    private static void chat() {
        var clock = new AtomicLong();
        var state = new RagTimerState(clock::get);
        var config = new Gson().fromJson("{\"castChat\":false,\"showCastAlert\":false,\"showStrength\":false}", RagTimerConfig.class);
        check(RagTimer.confirmChat(state, config) == null, "unrelated sound cannot write success");
        state.arm();
        state.captureStrength(497);
        check(RagTimer.confirmChat(state, config) == null, "a click alone cannot write success");
        state.acknowledge();
        clock.set(3_000_000_000L);
        var message = RagTimer.confirmChat(state, config);
        check(message != null && message.getString().equals("[slate] Your ragnarock casted for 497 strength"), "successful cast always prints the requested sentence regardless of removed legacy toggles");
        var colors = new java.util.ArrayList<Integer>();
        message.visit((style, text) -> {
            for (int i = 0; i < text.length(); i++) colors.add(style.getColor() == null ? null : style.getColor().getValue());
            return java.util.Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
        check(colors.get(0) == 0xFF85C0 && colors.get(6) == 0xFF85C0, "Rag chat uses pink brackets");
        for (int i = 1; i <= 5; i++) check(colors.get(i) == 0x55AAFF, "Rag chat keeps the light-blue brand");
        for (int i = 8; i < colors.size(); i++) check(colors.get(i) == 0xFFFFFF, "entire Rag chat body is white regardless of buff color");
        check(state.buff() && RagTimer.confirmChat(state, config) == null, "one chat message per confirmed buff");
        check(state.text(true, true).equals("Rag: 10.0s"), "screen renders the countdown rather than the cast message");

        for (boolean damage : new boolean[]{true, false}) {
            state.clear();
            state.arm();
            state.acknowledge();
            clock.addAndGet(2_950_000_000L);
            if (damage) state.damaged(); else state.swapped();
            clock.addAndGet(50_000_000L);
            check(RagTimer.confirmChat(state, config) == null && state.text(true, true) == null, "damage/swap cancellation cannot print success or leave a channel");
        }
        state.preview();
        check(RagTimer.confirmChat(state, config) == null, "timer preview does not write success");
        state.clear();
        state.arm();
        state.captureStrength(497);
        clock.addAndGet(3_000_000_000L);
        config.castAlertText = "§cMy rag";
        var custom = RagTimer.confirmChat(state, config);
        check(custom.getString().equals("[slate] My rag 497 strength")
            && custom.getSiblings().getLast().getStyle().getColor().getValue() == 0xFFFFFF, "custom message keeps strength and cannot recolor the white body");
        state.clear();
        state.arm();
        clock.addAndGet(3_000_000_000L);
        config.castAlertText = "";
        check(RagTimer.confirmChat(state, config).getString().equals("[slate] Your ragnarock casted"), "blank text and missing stats still print a message");
    }

    private static void strengthTitle() {
        var clock = new AtomicLong();
        var state = new RagTimerState(clock::get);
        check(state.titleStrength() == -1, "idle cannot show strength title");
        state.arm();
        state.captureStrength(855);
        state.acknowledge();
        check(state.titleStrength() == -1, "channel cannot show success title");
        clock.set(3_000_000_000L);
        check(state.confirm() && state.titleStrength() == 855, "confirmed cast shows only its actual gained strength");
        check(!state.confirm(), "duplicate cue cannot extend strength title");
        clock.addAndGet(1_999_999_999L);
        check(state.titleStrength() == 855, "title remains for two seconds");
        clock.incrementAndGet();
        check(state.titleStrength() == -1 && state.buff(), "strength title expires independently of the buff countdown");
        state.clear();
        state.arm();
        state.captureStrength(855);
        clock.addAndGet(3_000_000_000L);
        state.confirm();
        state.cancel();
        check(state.titleStrength() == -1, "late server cancellation clears title");
        state.preview();
        check(state.titleStrength() == -1, "countdown preview cannot claim a real strength gain");

        var config = new RagTimerConfig();
        var timer = RagTitleLayout.timer(512, 300, 9, 60, config.scale, config.verticalPercent);
        var centered = RagStrengthHud.layout(512, 300, 60, 9, config);
        check(centered.x() == 196 && centered.y() == 141 && centered.scale() == 2, "strength title defaults to its own centered box");
        config.strengthHudX = 20;
        config.strengthHudY = 30;
        config.strengthTitleScale = 3;
        var moved = RagStrengthHud.layout(512, 300, 60, 9, config);
        check(moved.x() == 20 && moved.y() == 30 && moved.scale() == 3, "strength title moves and scales independently");
        check(timer.equals(RagTitleLayout.timer(512, 300, 9, 60, config.scale, config.verticalPercent)), "moving the strength title cannot change countdown layout");
        config.strengthHudX = config.strengthHudY = Integer.MAX_VALUE;
        config.strengthTitleScale = 8;
        var fitted = RagStrengthHud.layout(80, 30, 180, 9, config);
        check(fitted.x() >= 0 && fitted.y() >= 0 && fitted.x() + fitted.width() <= 80
            && fitted.y() + fitted.height() <= 30, "long amounts and resized windows stay on screen");
        check(RagStrengthHud.layout(0, 0, 60, 9, config).scale() == 0, "empty viewport is not rendered");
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
