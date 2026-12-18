package com.peter.slate.slayer.shuriken;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class ShurikenChecks {
    public static void main(String[] args) {
        shuriken();
        targets();
        migration();
        System.out.println("All slayer shuriken ownership, marker association, timing and preference migration checks passed.");
    }
    private static void shuriken() {
        var clock = new java.util.concurrent.atomic.AtomicLong();
        var state = new ShurikenState(clock::get);
        state.update(100, false);
        check(!state.visible(), "an unmarked boss cannot claim a hit");
        clock.set(500_000_000L);
        state.update(100, true);
        check(state.visible(), "server marker triggers even when the input hook missed the throw");
        clock.set(2_500_000_000L);
        check(!state.visible(), "title ends after two seconds");
        state.update(100, true);
        check(!state.visible(), "duplicate marker cannot extend title");
        state.update(100, false);
        state.update(100, true);
        check(!state.visible(), "temporary missing metadata cannot spam the same boss alert");
        state.update(101, true);
        check(state.visible(), "boss first discovered already tagged still reports its actual status");
        state.update(102, false);
        check(!state.visible(), "unmarked new boss cannot inherit old title");
        state.update(104, false);
        clock.addAndGet(5_000_000_000L);
        state.update(104, true);
        check(state.visible(), "slow hit confirmation is not discarded by an arbitrary input deadline");
        state.update(-1, true);
        check(!state.visible(), "marker without a tracked own boss cannot trigger");
        state.update(104, true);
        state.clear();
        check(!state.visible(), "disable, death and disconnect discard title");
        check(ShurikenCues.marker(net.minecraft.network.chat.Component.literal("§b✯ Packmaster Soul")), "legacy cyan server marker");
        check(ShurikenCues.marker(net.minecraft.network.chat.Component.empty()
            .append(net.minecraft.network.chat.Component.literal("✯").withColor(0x55FFFF))), "component-style cyan server marker");
        check(ShurikenCues.marker(net.minecraft.network.chat.Component.literal("§a48.9M/60M❤ §b\uE01A")),
            "modern Hypixel stats-font icon beside boss health");
        check(ShurikenCues.marker(net.minecraft.network.chat.Component.empty()
            .append(net.minecraft.network.chat.Component.literal("[Lv512] Packmaster Soul 48.9M/60M❤ "))
            .append(net.minecraft.network.chat.Component.literal("\uE01A").withColor(0x55FFFF))), "styled modern glyph");
        check(ShurikenCues.marker(net.minecraft.network.chat.Component.literal("\uE01A").withColor(0x55FFFF)),
            "root-style modern glyph");
        check(ShurikenCues.marker(net.minecraft.network.chat.Component.literal("§B§l\uE01A")), "legacy color with bold formatting");
        check(!ShurikenCues.marker(net.minecraft.network.chat.Component.literal("§bprefix §r✯")), "color reset removes cyan marker status");
        check(!ShurikenCues.marker(net.minecraft.network.chat.Component.literal("\uE01A")), "uncolored modern glyph ignored");
        check(!ShurikenCues.marker(net.minecraft.network.chat.Component.literal("§6\uE01A")), "non-cyan modern glyph ignored");
        check(!ShurikenCues.marker(net.minecraft.network.chat.Component.literal("✯ Packmaster Soul")), "white decorative star ignored");
        check(!ShurikenCues.marker(net.minecraft.network.chat.Component.literal("✯").withColor(0xFFAA00)), "gold star ignored");
    }

    private static void targets() {
        for(String name : List.of("Revenant Horror", "Atoned Horror", "Tarantula Broodfather", "Primordial Broodfather", "Sven Packmaster", "Packmaster Soul", "Voidgloom Seraph", "Inferno Demonlord", "Riftstalker Bloodfiend")) {
            var boss=tag(10,0,3,name+" 48M/60M❤ §b\uE01A");
            var owner=tag(11,0,3.4,"§eFnLover's SLAYER BOSS");
            var found=ShurikenTargets.find(List.of(boss,owner),"fnlover");
            check(found!=null && found.id()==10 && found.marked(), "own boss marker: "+name);
            check(ShurikenTargets.find(List.of(boss,tag(12,0,3.4,"OtherPlayer's SLAYER BOSS")),"fnlover")==null, "foreign boss ignored: "+name);
            check(ShurikenTargets.find(List.of(boss),"fnlover")==null, "unknown ownership ignored: "+name);
            check(ShurikenTargets.bossName(Component.literal(name+"§a60M❤")), "compact boss header: "+name);
        }
        var boss=tag(10,0,3,"Voidgloom Seraph 10M❤");
        var owner=tag(11,0,3.4,"Spawned by: [MVP+] FnLover");
        var found=ShurikenTargets.find(List.of(boss,owner,tag(12,0,3.7,"§b✯")),"FnLover");
        check(found!=null && found.marked(),"separate status line works above a tall mob");
        found=ShurikenTargets.find(List.of(boss,owner,tag(12,0,3.7,"§b✯ §5ᛤ")),"FnLover");
        check(found!=null && found.marked(),"combined Shuriken and Twilight status line");
        var foreign=tag(20,8,3,"Inferno Demonlord §b✯");
        found=ShurikenTargets.find(List.of(boss,owner,foreign,tag(21,8,3.4,"OtherPlayer's SLAYER BOSS"),tag(22,8,3.7,"§b✯")),"FnLover");
        check(found!=null && !found.marked(),"another boss's blue marker cannot tag yours");
        check(ShurikenTargets.find(List.of(boss,owner,tag(23,0,3.4,"OtherPlayer's SLAYER BOSS")),"FnLover")==null,"overlapping ownership is rejected");
        check(ShurikenTargets.find(List.of(boss,tag(24,0,3.4,"NotFnLover's SLAYER BOSS")),"FnLover")==null,"owner must match the whole username");
        check(ShurikenTargets.find(List.of(tag(30,0,3,"Voidling Radical §b✯"),owner),"FnLover")==null,"minibosses do not count as bosses");
    }
    private static void migration() {
        var old=com.google.gson.JsonParser.parseString("{\"enabled\":false,\"shurikenAlert\":false,\"shurikenText\":\"my message\",\"shurikenScale\":2.3,\"shurikenRgb\":123456}").getAsJsonObject();
        var config=ShurikenConfig.fromLegacy(old);
        check(!config.enabled && config.text.equals("my message") && config.scale==2.3 && config.colorRgb==123456,"legacy text, toggle, scale and color migrate");
        config=ShurikenConfig.fromLegacy(com.google.gson.JsonParser.parseString("{\"enabled\":false}").getAsJsonObject());
        check(config.enabled,"Sven Helper being off cannot disable an all-slayer alert");
        config=ShurikenConfig.fromLegacy(com.google.gson.JsonParser.parseString("{\"shurikenText\":\"\",\"shurikenScale\":null,\"shurikenRgb\":null}").getAsJsonObject());
        check(config.text.isEmpty() && config.scale==1.5,"blank title and missing legacy values migrate safely");
    }
    private static ShurikenTargets.Tag tag(int id,double x,double y,String name) { return new ShurikenTargets.Tag(id,new Vec3(x,y,0),Component.literal(name)); }
    private static void check(boolean value,String message) { if(!value) throw new AssertionError(message); }
}
