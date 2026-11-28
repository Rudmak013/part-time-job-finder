package com.jobfinder.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.jobfinder.algorithms.completion.WordCompleter;
import com.jobfinder.algorithms.frequency.WordHashTable;
import com.jobfinder.algorithms.index.InvertedIndex;
import com.jobfinder.algorithms.spell.SpellChecker;
import com.jobfinder.model.JobPosting;
import com.jobfinder.repository.JobPostingRepository;
import com.jobfinder.text.TextNormalizer;

/**
 * Builds and holds the in-memory search structures from the jobs stored in MongoDB:
 *   - inverted index on a trie (Darshan)          word -> job positions
 *   - spell-check vocabulary (Nilang)             cuckoo hash table + trie
 *   - word completion AVL tree (Meet)             word -> frequency
 *   - dataset word counts (Darshan, A2 Task 3)    chained hash table
 * The structures are rebuilt after every CSV import or crawl and swapped in one step, so a
 * search never sees a half-built index.
 */
@Service
public class JobIndexService {

    private static final Logger log = LoggerFactory.getLogger(JobIndexService.class);

    /** Everything one search needs, built together and never changed afterwards. */
    public static final class Snapshot {
        public final List<JobPosting> jobs;
        public final Map<String, Integer> positionById;
        public final List<String> searchText;      // cleaned text (Rudra's JobPage rule) for phrase search
        public final List<String> tokenText;       // tokens joined by spaces, used for Boyer-Moore counts
        public final List<List<String>> tokens;    // all tokens of each job (stop words included)
        public final InvertedIndex index;
        public final SpellChecker spellChecker;
        public final WordCompleter completer;
        public final WordHashTable datasetWordCounts;
        public final Instant builtAt;
        public final long buildMillis;

        Snapshot(List<JobPosting> jobs, Map<String, Integer> positionById, List<String> searchText, List<String> tokenText,
                 List<List<String>> tokens, InvertedIndex index, SpellChecker spellChecker, WordCompleter completer,
                 WordHashTable datasetWordCounts, long buildMillis) {
            this.jobs = jobs;
            this.positionById = positionById;
            this.searchText = searchText;
            this.tokenText = tokenText;
            this.tokens = tokens;
            this.index = index;
            this.spellChecker = spellChecker;
            this.completer = completer;
            this.datasetWordCounts = datasetWordCounts;
            this.builtAt = Instant.now();
            this.buildMillis = buildMillis;
        }
    }

    private final JobPostingRepository jobs;
    private volatile Snapshot snapshot;

    public JobIndexService(JobPostingRepository jobs) {
        this.jobs = jobs;
        this.snapshot = build(List.of());
    }

    public Snapshot current() {
        return snapshot;
    }

    /** Reloads all jobs from MongoDB and rebuilds every structure. */
    public synchronized Snapshot rebuild() {
        List<JobPosting> all = jobs.findAll(Sort.by("sourcePortal", "company", "title", "location"));
        snapshot = build(all);
        log.info("Search structures rebuilt: {} jobs, {} indexed words, vocabulary {} words, {} ms",
                all.size(), snapshot.index.getUniqueWordCount(), snapshot.spellChecker.vocabularySize(), snapshot.buildMillis);
        return snapshot;
    }

    static Snapshot build(List<JobPosting> all) {
        long start = System.nanoTime();
        List<JobPosting> list = Collections.unmodifiableList(new ArrayList<>(all));
        Map<String, Integer> positions = new HashMap<>();
        List<String> searchText = new ArrayList<>(list.size());
        List<String> tokenText = new ArrayList<>(list.size());
        List<List<String>> tokens = new ArrayList<>(list.size());
        InvertedIndex index = new InvertedIndex();
        List<String> allTokens = new ArrayList<>();
        WordHashTable datasetCounts = new WordHashTable();

        for (int i = 0; i < list.size(); i++) {
            JobPosting job = list.get(i);
            if (job.getId() != null) {
                positions.put(job.getId(), i);
            }
            String text = searchableText(job);
            searchText.add(text);
            List<String> jobTokens = TextNormalizer.tokenizeAll(text);
            tokens.add(jobTokens);
            tokenText.add(String.join(" ", jobTokens));
            List<String> indexed = new ArrayList<>();
            for (String t : jobTokens) {
                if (!TextNormalizer.STOP_WORDS.contains(t)) {
                    indexed.add(t);
                    datasetCounts.increment(t);
                }
            }
            index.addDocument(i, indexed);
            allTokens.addAll(jobTokens);
        }
        SpellChecker spell = new SpellChecker(allTokens);
        WordCompleter completer = new WordCompleter(allTokens);
        long ms = (System.nanoTime() - start) / 1_000_000;
        return new Snapshot(list, Collections.unmodifiableMap(positions), searchText, tokenText, tokens, index, spell,
                completer, datasetCounts, ms);
    }

    /**
     * The text of a job that searches look at: company, title, category, type, location and
     * description, without the crawlers' "Not specified" placeholders and without the URL
     * (otherwise "walmart" would match every Walmart link). Same rule as Rudra's A3 JobPage.
     */
    public static String searchableText(JobPosting job) {
        String[] parts = {job.getCompany(), job.getTitle(), job.getCategory(), job.getJobType(), job.getLocation(),
                job.getDescription()};
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (TextNormalizer.isMissing(part)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(" | ");
            }
            sb.append(part);
        }
        return TextNormalizer.clean(sb.toString());
    }
}
