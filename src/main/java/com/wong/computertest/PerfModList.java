package com.wong.computertest;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.util.ArrayList;
import java.util.List;

/** 只读地列出当前客户端加载的模组数量与 id（排除原版 / Java / 加载器本身）。 */
final class PerfModList {
    private static boolean loaded;
    private static int count;
    private static String ids = "";
    private static String names = "";

    private PerfModList() {
    }

    static int count() {
        ensure();
        return count;
    }

    static String ids() {
        ensure();
        return ids;
    }

    private static synchronized void ensure() {
        if (loaded) {
            return;
        }
        loaded = true;
        List<String> idList = new ArrayList<>();
        List<String> nameList = new ArrayList<>();
        try {
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                String id = mod.getMetadata().getId();
                if (id == null || id.isBlank()) {
                    continue;
                }
                String lower = id.toLowerCase(java.util.Locale.ROOT);
                if (lower.equals("minecraft") || lower.equals("java") || lower.equals("fabricloader")) {
                    continue;
                }
                idList.add(id);
                String name = mod.getMetadata().getName();
                nameList.add(name == null || name.isBlank() ? id : name);
            }
        } catch (Throwable ignored) {
        }
        idList.sort(String.CASE_INSENSITIVE_ORDER);
        nameList.sort(String.CASE_INSENSITIVE_ORDER);
        count = idList.size();
        ids = String.join(" · ", idList);
        names = String.join(" · ", nameList);
        if (ids.length() > 900) {
            ids = ids.substring(0, 900) + " …";
        }
        if (names.length() > 900) {
            names = names.substring(0, 900) + " …";
        }
    }
}
