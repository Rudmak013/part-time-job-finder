package com.jobfinder.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.jobfinder.algorithms.frequency.BoyerMoore;
import com.jobfinder.algorithms.frequency.HeapSorter;
import com.jobfinder.algorithms.frequency.KeywordAVLTree;
import com.jobfinder.algorithms.frequency.KeywordCount;
import com.jobfinder.algorithms.frequency.NaiveMatcher;
import com.jobfinder.algorithms.frequency.WordFrequency;
import com.jobfinder.algorithms.ranking.ResultSorter;
import com.jobfinder.dto.SearchDtos.FrequencyResult;
import com.jobfinder.dto.SearchDtos.WordCount;
import com.jobfinder.exception.NotFoundException;
import com.jobfinder.exception.ValidationException;
import com.jobfinder.model.JobPosting;
import com.jobfinder.regex.RegexValidators;
import com.jobfinder.text.TextNormalizer;

/**
 * Frequency count: how many times a word occurs in one job page (one URL).
 *
 * Rudra's features:
 *   - Boyer-Moore (A3) counts the word, whole-word and substring, and reports its character
 *     comparisons next to the naive method's, to show the saving;
 *   - the page's words are counted in his AVL tree (A2), O(log n) per word, and the most
 *     frequent ones are listed (sorted with his merge sort).
 * Darshan's chained hash table + heap sort (A2 Task 3) give the same statistic for the whole dataset.
 */
@Service
public class FrequencyService {

    private final JobIndexService indexService;

    public FrequencyService(JobIndexService indexService) {
        this.indexService = indexService;
    }

    public FrequencyResult forJob(String jobId, String word, int topN) {
        JobIndexService.Snapshot snap = indexService.current();
        Integer pos = snap.positionById.get(jobId);
        if (pos == null) {
            throw new NotFoundException("No job with id " + jobId);
        }
        return count(snap, pos, word, topN);
    }

    /** The brief asks for occurrences "in a specific url": several jobs can share one URL, so a list is returned. */
    public List<FrequencyResult> forUrl(String url, String word, int topN) {
        if (!RegexValidators.isValidUrl(url)) {
            throw new ValidationException("Not a valid http(s) URL", java.util.Map.of("url", "must start with http:// or https://"));
        }
        JobIndexService.Snapshot snap = indexService.current();
        List<FrequencyResult> results = new ArrayList<>();
        String wanted = com.jobfinder.parser.UrlNormalizer.normalize(url);
        for (int i = 0; i < snap.jobs.size(); i++) {
            if (com.jobfinder.parser.UrlNormalizer.normalize(snap.jobs.get(i).getSourceUrl()).equals(wanted)) {
                results.add(count(snap, i, word, topN));
            }
        }
        if (results.isEmpty()) {
            throw new NotFoundException("No stored job page has the URL " + url);
        }
        return results;
    }

    private FrequencyResult count(JobIndexService.Snapshot snap, int pos, String word, int topN) {
        JobPosting job = snap.jobs.get(pos);
        String keyword = null;
        int whole = 0;
        int substring = 0;
        long bmComparisons = 0;
        long naiveComparisons = 0;
        if (word != null && !word.isBlank()) {
            List<String> parts = TextNormalizer.tokenizeAll(word);
            if (parts.isEmpty()) {
                throw new ValidationException("The word must contain letters or digits", java.util.Map.of("word", "no letters or digits"));
            }
            keyword = String.join(" ", parts);
            BoyerMoore bm = new BoyerMoore(keyword);
            String text = snap.tokenText.get(pos);
            whole = bm.countWholeWordOccurrences(text);
            substring = bm.countOccurrences(text);
            bmComparisons = bm.getComparisons();
            NaiveMatcher naive = new NaiveMatcher();
            naive.countOccurrences(text, keyword);
            naiveComparisons = naive.getComparisons();
        }

        // Rudra A2: the page's keyword counts in an AVL tree (stop words left out)
        KeywordAVLTree tree = new KeywordAVLTree();
        for (String t : snap.tokens.get(pos)) {
            if (!TextNormalizer.STOP_WORDS.contains(t)) {
                tree.add(t);
            }
        }
        List<KeywordCount> counts = tree.toList();   // alphabetical (in-order traversal)
        ResultSorter.sort(counts, (a, b) -> Integer.compare(b.getCount(), a.getCount()));   // stable: ties stay A-Z
        List<WordCount> top = new ArrayList<>();
        for (KeywordCount kc : counts.subList(0, Math.min(Math.max(topN, 0), counts.size()))) {
            top.add(new WordCount(kc.getWord(), kc.getCount()));
        }
        return new FrequencyResult(job.getId(), job.getTitle(), job.getCompany(), job.getSourceUrl(), keyword, whole,
                substring, bmComparisons, naiveComparisons, tree.totalWords(), tree.distinctWords(), top);
    }

    /** Most frequent words across all job postings (Darshan's hash table + heap sort). */
    public List<WordCount> datasetTopWords(int limit) {
        WordFrequency[] all = indexService.current().datasetWordCounts.toArray();
        HeapSorter.sortByFrequencyDesc(all);
        List<WordCount> top = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, all.length); i++) {
            top.add(new WordCount(all[i].getWord(), all[i].getCount()));
        }
        return top;
    }
}
