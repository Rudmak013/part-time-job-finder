package com.jobfinder.algorithms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.jobfinder.algorithms.completion.WordCompleter;
import com.jobfinder.algorithms.completion.WordSuggestion;
import com.jobfinder.algorithms.frequency.BoyerMoore;
import com.jobfinder.algorithms.frequency.KeywordAVLTree;
import com.jobfinder.algorithms.frequency.NaiveMatcher;
import com.jobfinder.algorithms.index.InvertedIndex;
import com.jobfinder.algorithms.ranking.PageMaxHeap;
import com.jobfinder.algorithms.ranking.RankedJob;
import com.jobfinder.algorithms.ranking.ResultSorter;
import com.jobfinder.algorithms.search.KmpMatcher;
import com.jobfinder.algorithms.search.SearchFrequencyTable;
import com.jobfinder.algorithms.spell.EditDistance;
import com.jobfinder.algorithms.spell.SpellChecker;
import com.jobfinder.algorithms.spell.SuggestionMergeSort;

/** One test group per data structure / algorithm ported from the members' assignments. */
class AlgorithmsTest {

    // ---- Inverted index on a trie (Darshan) ----
    @Test
    void invertedIndexAnyAndAll() {
        InvertedIndex idx = new InvertedIndex();
        idx.addDocument(0, List.of("barista", "windsor", "part"));
        idx.addDocument(1, List.of("cashier", "windsor"));
        idx.addDocument(2, List.of("barista", "toronto"));
        assertEquals(Set.of(0, 2), idx.search("barista"));
        assertEquals(Set.of(0, 1, 2), idx.searchAny(List.of("barista", "windsor")));
        assertEquals(Set.of(0), idx.searchAll(List.of("barista", "windsor")));
        assertTrue(idx.search("missing").isEmpty());
        assertEquals(3, idx.getDocumentCount());
    }

    // ---- Spell checking: cuckoo hash + edit distance + merge sort (Nilang) ----
    @Test
    void editDistanceClassicCases() {
        assertEquals(3, EditDistance.calculate("kitten", "sitting"));
        assertEquals(0, EditDistance.calculate("same", "same"));
        assertEquals(4, EditDistance.calculate("", "abcd"));
    }

    @Test
    void spellCheckerSuggestsClosestWords() {
        SpellChecker sc = new SpellChecker(List.of("cashier", "cashiers", "barista", "manager", "crew"));
        assertTrue(sc.isCorrect("cashier"));
        assertFalse(sc.isCorrect("cashere"));
        List<SuggestionMergeSort.Suggestion> s = sc.suggest("cashere", 3);
        assertFalse(s.isEmpty());
        assertEquals("cashier", s.get(0).getWord());
        for (int i = 1; i < s.size(); i++) {
            assertTrue(s.get(i - 1).getDistance() <= s.get(i).getDistance(), "sorted by distance");
        }
    }

    // ---- Word completion: AVL frequency tree + min-heap (Meet) ----
    @Test
    void completionReturnsMostFrequentFirst() {
        List<String> tokens = new ArrayList<>();
        tokens.addAll(Arrays.asList("sales", "sales", "sales", "salary", "sandwich", "store"));
        WordCompleter c = new WordCompleter(tokens);
        List<WordSuggestion> top = c.complete("sa", 2);
        assertEquals(2, top.size());
        assertEquals("sales", top.get(0).getWord());
        assertEquals(3, top.get(0).getFrequency());
        assertTrue(c.isBalanced());
        assertTrue(c.complete("zz", 5).isEmpty());
    }

    // ---- Frequency count: Boyer-Moore vs naive (Rudra) and keyword AVL tree ----
    @Test
    void boyerMooreCountsLikeNaive() {
        String text = "barista shift barista baristas the barista";
        BoyerMoore bm = new BoyerMoore("barista");
        assertEquals(4, bm.countOccurrences(text));
        assertEquals(3, bm.countWholeWordOccurrences(text));
        NaiveMatcher naive = new NaiveMatcher();
        assertEquals(4, naive.countOccurrences(text, "barista"));
        assertTrue(bm.getComparisons() < naive.getComparisons(), "Boyer-Moore skips characters");
    }

    @Test
    void keywordTreeCountsWords() {
        KeywordAVLTree t = new KeywordAVLTree();
        for (String w : List.of("crew", "store", "crew", "barista")) {
            t.add(w);
        }
        assertEquals(4, t.totalWords());
        assertEquals(3, t.distinctWords());
        assertEquals("barista", t.toList().get(0).getWord());   // in-order = alphabetical
    }

    // ---- Page ranking: max-heap (Rudra) ----
    @Test
    void maxHeapReturnsHighestScoreFirstWithTieBreaks() {
        PageMaxHeap heap = new PageMaxHeap();
        RankedJob a = new RankedJob(0, "Cashier", "X");
        a.addCount("cashier", 1);                 // 2*1 + 1 = 3
        RankedJob b = new RankedJob(1, "Barista", "Y");
        b.addCount("barista", 1);                 // 3, ties with a, title A-Z puts Barista first
        RankedJob c = new RankedJob(2, "Crew", "Z");
        c.addCount("crew", 2);
        c.addCount("shift", 1);                   // 2*2 + 3 = 7
        heap.insert(a);
        heap.insert(b);
        heap.insert(c);
        List<RankedJob> top = heap.extractTop(3);
        assertEquals(List.of(2, 1, 0), top.stream().map(RankedJob::getIndex).toList());
        assertEquals(7, top.get(0).getScore());
    }

    // ---- Result sorting: stable merge sort ----
    @Test
    void mergeSortIsStable() {
        List<String[]> rows = new ArrayList<>(List.of(new String[]{"b", "1"}, new String[]{"a", "2"},
                new String[]{"b", "3"}, new String[]{"a", "4"}));
        ResultSorter.sort(rows, (x, y) -> x[0].compareTo(y[0]));
        assertEquals(List.of("2", "4", "1", "3"), rows.stream().map(r -> r[1]).toList());
    }

    // ---- Search frequency: KMP + hash map (Mahima) ----
    @Test
    void kmpFindsPattern() {
        assertEquals(6, KmpMatcher.indexOf("part time barista", "ime"));
        assertEquals(-1, KmpMatcher.indexOf("cashier", "crew"));
        assertTrue(KmpMatcher.contains("aaab", "aab"));
    }

    @Test
    void searchFrequencyCountsAndRanks() {
        SearchFrequencyTable t = new SearchFrequencyTable();
        t.increment("Barista");
        t.increment("barista ");
        t.increment("cashier");
        assertEquals(2, t.frequencyOf("BARISTA"));
        assertEquals("Barista", t.top(1).get(0).query());   // first spelling is kept
        assertEquals(1, t.containing("ash").size());
    }
}
