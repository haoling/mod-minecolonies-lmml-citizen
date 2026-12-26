package com.github.haoling.lmmlcitizen;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class HrwPickerTest {
    private static final int N = 10_000;
    private static final Function<String, String> ID = s -> s;

    private static List<String> candidates(int n) {
        List<String> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add("cand-" + i);
        }
        return list;
    }

    private static String resident(int i) {
        return "1:" + i;
    }

    @Test
    void sameInputSameResult() {
        List<String> c = candidates(10);
        for (int i = 0; i < N; i++) {
            assertEquals(
                    HrwPicker.pick("texture", resident(i), c, ID),
                    HrwPicker.pick("texture", resident(i), c, ID));
        }
    }

    @Test
    void orderDoesNotMatter() {
        List<String> c = candidates(10);
        List<String> shuffled = new ArrayList<>(c);
        Collections.shuffle(shuffled, new java.util.Random(1));
        for (int i = 0; i < N; i++) {
            assertEquals(
                    HrwPicker.pick("texture", resident(i), c, ID),
                    HrwPicker.pick("texture", resident(i), shuffled, ID));
        }
    }

    @Test
    void addingOneCandidateMovesAboutOneEleventhToTheNewOne() {
        List<String> ten = candidates(10);
        List<String> eleven = candidates(11);
        int changed = 0;
        for (int i = 0; i < N; i++) {
            String a = HrwPicker.pick("texture", resident(i), ten, ID);
            String b = HrwPicker.pick("texture", resident(i), eleven, ID);
            if (!a.equals(b)) {
                changed++;
                assertEquals("cand-10", b, "変わった先は、追加した候補だけ");
            }
        }
        double ratio = changed / (double) N;
        assertTrue(ratio > 1.0 / 11 - 0.02 && ratio < 1.0 / 11 + 0.02, "割合: " + ratio);
    }

    @Test
    void removingOneCandidateOnlyMovesItsResidents() {
        List<String> ten = candidates(10);
        List<String> nine = new ArrayList<>(ten);
        nine.remove("cand-3");
        for (int i = 0; i < N; i++) {
            String a = HrwPicker.pick("texture", resident(i), ten, ID);
            String b = HrwPicker.pick("texture", resident(i), nine, ID);
            if (a.equals("cand-3")) {
                assertNotEquals("cand-3", b);
            } else {
                assertEquals(a, b);
            }
        }
    }

    @Test
    void distributionIsNotSkewed() {
        List<String> c = candidates(10);
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < N; i++) {
            counts.merge(HrwPicker.pick("texture", resident(i), c, ID), 1, Integer::sum);
        }
        assertEquals(10, counts.size());
        for (int n : counts.values()) {
            assertTrue(n > 800 && n < 1200, "偏り: " + counts);
        }
    }

    @Test
    void purposesAreIndependent() {
        List<String> c = candidates(10);
        int same = 0;
        for (int i = 0; i < N; i++) {
            if (HrwPicker.pick("texture", resident(i), c, ID)
                    .equals(HrwPicker.pick("voice", resident(i), c, ID))) {
                same++;
            }
        }
        double ratio = same / (double) N;
        assertTrue(ratio > 0.07 && ratio < 0.13, "一致の割合: " + ratio);
    }

    @Test
    void emptyReturnsNull() {
        assertNull(HrwPicker.pick("texture", "x", List.<String>of(), ID));
    }
}
