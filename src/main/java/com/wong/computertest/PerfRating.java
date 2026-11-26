package com.wong.computertest;

/**
 * 危险度评分：0–1000，越高代表这台机器越强、对夜之城的"威胁"越大，卡片配色也越亮。
 * 各维度 0–100：硬件 / 帧率 / 网络 / 内存 / 负载。
 */
final class PerfRating {
    private static final double[] WEIGHTS = {0.35, 0.30, 0.20, 0.10, 0.05};

    private PerfRating() {
    }

    static int[] scores(PerformanceSnapshot s) {
        return new int[]{hardware(s), fps(s), network(s), memory(s), load(s)};
    }

    /** 综合评分。 */
    static int danger(PerformanceSnapshot s) {
        int[] sc = scores(s);
        double sum = 0;
        for (int i = 0; i < sc.length; i++) {
            sum += sc[i] * WEIGHTS[i];
        }
        return clamp1000((int) Math.round(sum * 10));
    }

    /** 最弱的一项（评语以它为主）。 */
    static int weakest(PerformanceSnapshot s) {
        int[] sc = scores(s);
        int best = 0;
        for (int i = 1; i < sc.length; i++) {
            if (sc[i] < sc[best]) {
                best = i;
            }
        }
        return best;
    }

    static String tierWord(int danger) {
        if (danger >= 900) return "MAXIMUM";
        if (danger >= 780) return "CRITICAL";
        if (danger >= 640) return "SEVERE";
        if (danger >= 500) return "ELEVATED";
        if (danger >= 360) return "HIGH";
        if (danger >= 220) return "GUARDED";
        if (danger >= 100) return "LOW";
        return "MINIMAL";
    }

    private static int hardware(PerformanceSnapshot s) {
        String gpu = lower(s.gpuModel());
        String cpu = lower(s.cpuModel());
        double score = 32;
        if (containsAny(gpu, "4090", "5090", "5080", "4080", "3090", "3080", "titan",
                "7900 xtx", "7900 xt", "9070 xt", "6950", "6900", "6800 xt")) {
            score = 92;
        } else if (containsAny(gpu, "4070", "5070", "4060 ti", "3070", "2080", "a770",
                "7800", "7700", "6800", "6750", "6700", "9070")) {
            score = 78;
        } else if (containsAny(gpu, "4060", "5060", "3060", "2070", "2060", "1660", "a750",
                "6600", "7600", "9060", "5700", "5600")) {
            score = 62;
        } else if (containsAny(gpu, "1050", "1060", "1650", "3050", "580", "590", "570 ", "480", "470",
                "5500", "6400", "6500")) {
            score = 42;
        } else if (containsAny(gpu, "780m", "760m", "680m", "660m", "610m", "radeon graphics",
                "vega", "uhd graphics", "hd graphics", "iris", "mx150", "mx250")) {
            score = 20;
        } else if (containsAny(gpu, "apple m", "apple gpu")) {
            score = 55;
        }

        if (containsAny(cpu, "ryzen 9", "threadripper", "i9-", "ultra 9")) {
            score += 22;
        } else if (containsAny(cpu, "ryzen 7", "i7-", "ultra 7")) {
            score += 14;
        } else if (containsAny(cpu, "ryzen 5", "i5-", "ultra 5")) {
            score += 7;
        } else if (containsAny(cpu, "celeron", "pentium", "atom", "n100", "n5105", "ryzen 3", "i3-")) {
            score -= 8;
        }

        score += Math.min(14, Math.max(0, s.cores()) * 1.4);
        if (s.systemMemoryMb() > 0) {
            score += Math.min(12, s.systemMemoryMb() / 2048.0 * 1.6);
        }
        return clamp100(score);
    }

    private static int fps(PerformanceSnapshot s) {
        int fps = Math.max(0, s.fps());
        if (fps <= 0) {
            return 5;
        }
        return clamp100(100.0 * Math.pow(Math.min(1.0, fps / 144.0), 0.62));
    }

    private static int network(PerformanceSnapshot s) {
        int ping = s.network() == null ? s.ping() : s.network().pingAvg();
        double pingScore;
        if (ping <= 0) {
            pingScore = 60;
        } else if (ping <= 20) {
            pingScore = 100;
        } else if (ping <= 60) {
            pingScore = 100 - (ping - 20) * 0.7;
        } else if (ping <= 150) {
            pingScore = 72 - (ping - 60) * 0.45;
        } else if (ping <= 300) {
            pingScore = 31.5 - (ping - 150) * 0.18;
        } else {
            pingScore = Math.max(0, 4.5 - (ping - 300) * 0.02);
        }
        double bandwidth = s.network() == null ? 0 : s.network().bandwidthAvg();
        double bwScore = bandwidth <= 0 ? 45 : Math.min(100, 30 + Math.log10(1 + bandwidth) * 13);
        return clamp100(pingScore * 0.75 + bwScore * 0.25);
    }

    /** 只看系统内存：64G 拉满 100 分，往上不再加分，往下依次递减。 */
    private static int memory(PerformanceSnapshot s) {
        double gb = s.systemMemoryMb() / 1024.0;
        if (gb <= 0) {
            return 40;
        }
        if (gb >= 64) {
            return 100;
        }
        if (gb <= 2) {
            return clamp100(5 * gb / 2.0);
        }
        double[] anchors = {2, 4, 8, 16, 32, 48, 64};
        int[] values = {5, 12, 25, 45, 70, 88, 100};
        for (int i = 1; i < anchors.length; i++) {
            if (gb <= anchors[i]) {
                double t = (gb - anchors[i - 1]) / (anchors[i] - anchors[i - 1]);
                return clamp100(values[i - 1] + (values[i] - values[i - 1]) * t);
            }
        }
        return 100;
    }

    private static int load(PerformanceSnapshot s) {
        double score = 62 + s.fps() * 0.32 - s.entities() / 40.0 - s.chunks() / 25.0
                - Math.max(0, s.renderDistance() - 12) * 1.4;
        return clamp100(score);
    }

    private static int clamp100(double value) {
        return (int) Math.max(0, Math.min(100, Math.round(value)));
    }

    private static int clamp1000(int value) {
        return Math.max(0, Math.min(1000, value));
    }

    private static String lower(String value) {
        return value == null ? "" : value.toLowerCase(java.util.Locale.ROOT);
    }

    private static boolean containsAny(String value, String... needles) {
        for (String needle : needles) {
            if (value.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
