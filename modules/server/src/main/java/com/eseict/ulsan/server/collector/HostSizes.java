package com.eseict.ulsan.server.collector;

/** 서버 자원 칸 아래 크기 글자. 1024 단위(GiB)로 「G」·「T」. */
final class HostSizes {

    private HostSizes() {}

    /** 바이트 → 「5.9G」 (메모리). */
    static String mem(double bytes) {
        return trim(bytes / (1L << 30)) + "G";
    }

    /** df -P 한 줄 「12% 쓴KB 전체KB」 → 「120G/446G」. 크기가 없으면(옛 출력) null. */
    static String disk(String line) {
        String[] a = line == null ? new String[0] : line.trim().split("\\s+");
        if (a.length < 3) return null;
        try {
            long used = Long.parseLong(a[1]), total = Long.parseLong(a[2]);
            return total <= 0 ? null : kb(used) + "/" + kb(total);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** KB → 1T 미만은 「446G」, 넘으면 「7.3T」. */
    static String kb(long kb) {
        double g = kb / (double) (1L << 20);
        return g < 1024 ? Math.round(g) + "G" : trim(g / 1024) + "T";
    }

    private static String trim(double d) {
        String t = String.format("%.1f", d);
        return t.endsWith(".0") ? t.substring(0, t.length() - 2) : t;
    }
}
