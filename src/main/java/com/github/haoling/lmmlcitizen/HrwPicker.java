package com.github.haoling.lmmlcitizen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.function.Function;

/**
 * Rendezvous hashing（Highest Random Weight）で、候補から 1 つ選ぶ。
 * 候補の並び順や件数が変わっても、選ばれた候補が消えない限り、同じ住民は同じ候補のままになる。
 * Minecraft には依存しない（テストできるように、純粋な関数にしてある）。
 */
public final class HrwPicker {
    private HrwPicker() {}

    /**
     * @param purpose 用途（"texture" や "voice"）。用途ごとに独立して決まる。
     * @param residentId 住民の変わらない ID
     * @param candidates 候補（並び順は結果に影響しない）
     * @param idOf 候補の安定した名前
     * @return 選ばれた候補。候補が 0 件なら null
     */
    public static <T> T pick(
            String purpose, String residentId, List<T> candidates, Function<T, String> idOf) {
        T best = null;
        String bestId = null;
        long bestScore = 0;
        for (T candidate : candidates) {
            String id = idOf.apply(candidate);
            long score = score(purpose, residentId, id);
            if (best == null) {
                best = candidate;
                bestId = id;
                bestScore = score;
                continue;
            }
            int cmp = Long.compareUnsigned(score, bestScore);
            // 同点なら、候補 ID の辞書順で小さいほうを採る。
            if (cmp > 0 || (cmp == 0 && id.compareTo(bestId) < 0)) {
                best = candidate;
                bestId = id;
                bestScore = score;
            }
        }
        return best;
    }

    /** SHA-256 の先頭 8 バイトを、符号なしの 64 ビットとして使う。 */
    static long score(String purpose, String residentId, String candidateId) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d =
                    md.digest(
                            (purpose + "\u0000" + residentId + "\u0000" + candidateId)
                                    .getBytes(StandardCharsets.UTF_8));
            long v = 0;
            for (int i = 0; i < 8; i++) {
                v = (v << 8) | (d[i] & 0xFF);
            }
            return v;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
