import Link from "next/link";

/**
 * Feature map for the demo: each required feature, who wrote it, the data structure / algorithm,
 * where a customer meets it on the live site (without seeing its name), where an admin can watch
 * it work, and the source files. Everything listed here is real code in this repository.
 * Paths are relative to backend/src/main/java/com/jobfinder/ and frontend/app/.
 */

interface Feature {
  id: string;
  name: string;
  who: string;
  how: string;
  complexity: string;
  customer: string;
  admin: string;
  code: string[];
  tryIt?: { href: string; label: string };
}

const REQUIRED: Feature[] = [
  {
    id: "crawler", name: "1. Web crawler", who: "One crawler per member: Walmart (Darshan), Tim Hortons (Meet), McDonald's (Nilang), Starbucks (Rudra), Canadian Tire (Mahima)",
    how: "Each site crawler implements one JobCrawler interface and is looked up by name in CrawlerRegistry, so CrawlService runs any of them the same way. Selenium sites use WebDriverFactory. BfsPageCrawler is the breadth-first crawler for plain-HTML sites (queue + visited set, robots.txt Disallow rules respected, polite delay, limited retries). CrawlerCli runs a crawler on a laptop and writes a CSV in the group format.",
    complexity: "BFS visits each page once: O(V + E) for V pages and E links.",
    customer: "Every job on Find jobs and For you came from these crawls (stored in MongoDB).",
    admin: "Overview tab: \"Crawl now\" per site, recent crawl runs (found / new / updated / rejected / closed removed), CSV import of a laptop crawl.",
    code: ["crawler/JobCrawler.java", "crawler/CrawlerRegistry.java", "crawler/BfsPageCrawler.java", "crawler/RobotsTxt.java", "crawler/sites/*/", "service/CrawlService.java", "crawler/CrawlerCli.java"],
    tryIt: { href: "/admin", label: "Overview: crawlers" },
  },
  {
    id: "parser", name: "2. HTML parser", who: "Darshan (HTML-to-text conversion), extended for the final project",
    how: "HtmlJobParser removes script/style/noscript/template elements and extracts one job: schema.org JobPosting JSON-LD first, then Open Graph / meta tags, then common elements (h1, location, description). Missing fields stay null. CsvJobReader reads the crawler CSVs (quoted fields, line breaks in quotes, BOM). JobFactory cleans each record; JobValidator rejects bad ones with reasons.",
    complexity: "Linear in the size of the page or CSV.",
    customer: "Clean titles, companies and locations on every job card and job page.",
    admin: "Overview tab: the import report shows rows read / new / updated / rejected.",
    code: ["parser/HtmlJobParser.java", "parser/CsvJobReader.java", "parser/JobFactory.java", "parser/JobValidator.java", "parser/UrlNormalizer.java", "service/JobImportService.java"],
  },
  {
    id: "spell", name: "3. Spell checking", who: "Nilang",
    how: "SpellChecker: unique words of all postings go into a cuckoo hash table (duplicate check), then into a trie (exact lookup). For an unknown word, edit distance (dynamic programming) is computed against the vocabulary; words within distance 2 are kept and ordered with merge sort (distance, then A-Z). The vocabulary is rebuilt from the jobs by JobIndexService.",
    complexity: "Lookup O(L) in the trie; suggestions O(V · n · m) edit distance over V words; cuckoo insert/lookup O(1).",
    customer: "Find jobs: a search that finds nothing because of a typo shows \"Did you mean …?\" with the job count (step 3 of SearchService).",
    admin: "Search page (logged in as admin): the \"Spell check\" tile. Algorithm tools: Spell check box.",
    code: ["algorithms/spell/SpellChecker.java", "algorithms/spell/CuckooHashTable.java", "algorithms/spell/VocabularyTrie.java", "algorithms/spell/EditDistance.java", "algorithms/spell/SuggestionMergeSort.java", "service/SuggestionService.java", "service/SearchService.java"],
    tryIt: { href: "/search?q=baristta", label: "Search \"baristta\"" },
  },
  {
    id: "completion", name: "4. Word completion", who: "Meet",
    how: "WordCompleter: every token of the dataset is inserted into an AVL tree that counts frequencies; withPrefix() walks only the part of the tree in the prefix range; a size-K min-heap keeps the K most frequent matches.",
    complexity: "Insert O(log n). Query O(log n + c log K) for c words with the prefix.",
    customer: "Find jobs: the drop-down under the \"What\" box completes the last word typed (/api/search/suggestions, components/SearchBox.tsx).",
    admin: "Admins also see each suggestion's frequency in the drop-down, and the \"Word completion\" tile on the search page.",
    code: ["algorithms/completion/WordCompleter.java", "algorithms/completion/WordFrequencyAVL.java", "algorithms/completion/SuggestionMinHeap.java", "service/SuggestionService.java", "frontend: components/SearchBox.tsx"],
    tryIt: { href: "/search", label: "Type \"bar\" in the search box" },
  },
  {
    id: "frequency", name: "5. Frequency count", who: "Rudra (Boyer-Moore, keyword AVL tree); Darshan (dataset hash table + heap sort)",
    how: "BoyerMoore uses the bad-character and good-suffix rules to count each keyword (whole word and substring); NaiveMatcher runs on the same text so the comparison counts can be shown side by side. A page's words are counted in a keyword AVL tree and the top words are ordered with merge sort. Across the whole dataset, a chained hash table counts words and heap sort lists the most frequent.",
    complexity: "Boyer-Moore: O(n/m) best case, O(n + m) with the good-suffix rule in practice; naive O(n · m). AVL O(log n) per word. Hash table O(1) average; heap sort O(n log n).",
    customer: "Every keyword search: each keyword is counted in every matching job (SearchService step 7), and those counts produce the ranking. The \"For you\" recommendations also count preference keywords with Boyer-Moore.",
    admin: "Search page tile \"Frequency count\" (occurrences + comparisons). Job page \"Admin view · page analysis\": search words on the page, any word you type, top words. Algorithm tools: word frequency in a job URL, and dataset top words.",
    code: ["algorithms/frequency/BoyerMoore.java", "algorithms/frequency/NaiveMatcher.java", "algorithms/frequency/KeywordAVLTree.java", "algorithms/frequency/WordHashTable.java", "algorithms/frequency/HeapSorter.java", "service/FrequencyService.java", "service/SearchService.java", "service/RecommendationService.java"],
    tryIt: { href: "/search?q=barista", label: "Search \"barista\", open a job" },
  },
  {
    id: "searchfreq", name: "6. Search frequency", who: "Mahima",
    how: "SearchFrequencyTable: a HashMap from the normalized query to its count, updated on every search; top searches sorted by count, then text. Each search is also logged in MongoDB (searchHistory) so counts survive restarts. Searches that found nothing are kept out of the popular list. KMP searches the past queries (/api/search/find).",
    complexity: "Update and lookup O(1) average; top-k O(q log q) for q distinct queries; KMP O(n + m).",
    customer: "\"Popular searches\" on Find jobs. The \"For you\" page lists the user's own recent searches.",
    admin: "Search page tile \"Search frequency\": how many times this query has been searched.",
    code: ["algorithms/search/SearchFrequencyTable.java", "algorithms/search/KmpMatcher.java", "service/SearchFrequencyService.java", "controller/SearchController.java"],
    tryIt: { href: "/search", label: "Find jobs: Popular searches" },
  },
  {
    id: "ranking", name: "7. Page ranking", who: "Rudra",
    how: "Every matching job goes into PageMaxHeap with score = 2 × (distinct keywords found) + (total occurrences), using the Boyer-Moore counts; jobs are taken out best first.",
    complexity: "Insert O(log n) each, O(n log n) for n jobs; extract top k O(k log n).",
    customer: "Find jobs with \"Sort by: Relevance\" (the default): the best-matching jobs come first.",
    admin: "Each job card on the search page shows its rank # and score with the count per keyword, plus the \"Page ranking\" tile.",
    code: ["algorithms/ranking/PageMaxHeap.java", "algorithms/ranking/RankedJob.java", "service/SearchService.java"],
    tryIt: { href: "/search?q=crew%20member", label: "Search \"crew member\"" },
  },
  {
    id: "index", name: "8. Inverted indexing", who: "Darshan",
    how: "InvertedIndex stores word → job positions in a trie (IndexTrie). The main search takes the union of the posting lists (searchAny); searchAll gives the intersection. JobIndexService rebuilds the index, spell checker and completion tree after every import or crawl and swaps them in one step.",
    complexity: "Lookup O(L) per word; a query costs O(sum of word lengths + result size) instead of scanning every posting.",
    customer: "Every keyword search on Find jobs finds its candidate jobs through the index (SearchService step 4).",
    admin: "Search page tile \"Inverted index\" (jobs matched, words indexed). Overview: \"Rebuild now\". Algorithm tools: dataset card.",
    code: ["algorithms/index/InvertedIndex.java", "algorithms/index/IndexTrie.java", "algorithms/index/IndexTrieNode.java", "service/JobIndexService.java", "text/TextNormalizer.java"],
  },
  {
    id: "patterns", name: "9. Finding patterns using regex", who: "Rudra (A4 TextExtractor); job-specific patterns added for the final project",
    how: "TextExtractor finds dates, URLs, phone numbers, emails and prices. PatternFinder adds hourly wages, job types, shifts, posting age and postal codes. LocationNormalizer uses regex for the province and postal code.",
    complexity: "Linear in the text length for these patterns.",
    customer: "When jobs are imported, JobFactory fills a missing job type and the hourly wage from the posting text, so cards show \"$17.60 an hour\" and \"Part-time\"; locations show as \"City, ON\".",
    admin: "Job page \"Admin view · page analysis\": patterns found in that posting. Algorithm tools: Find patterns in text.",
    code: ["regex/TextExtractor.java", "regex/PatternFinder.java", "text/LocationNormalizer.java", "parser/JobFactory.java", "controller/JobController.java (/{id}/patterns)"],
    tryIt: { href: "/admin/tools", label: "Algorithm tools" },
  },
  {
    id: "validation", name: "10. Data validation using regex", who: "Rudra (A4 phone pattern), final-project rules for the rest",
    how: "RegexValidators checks names, emails (right format and a standard domain ending such as .com, .ca, .org; made-up endings like .india are refused at sign-up and login), passwords (8-64 chars, lower, upper, digit, symbol, no spaces), North American phone numbers, URLs, postal codes, dates, search text and completion prefixes. After the email regex, EmailDomainChecker catches common domain typos and checks the domain has a mail server (DNS MX).",
    complexity: "Linear in the input length.",
    customer: "Sign up: each field is checked as the user types (\"✓ Looks good\"), and again on the server. Search text and \"For you\" preferences are validated before use; an email, phone number, postal code, web address, date, pay amount or bare number typed in the search box is recognised (RegexValidators.nonKeywordType) and not searched; the page says what it looks like and where it belongs. Imported jobs need a valid http(s) URL.",
    admin: "Algorithm tools: Validate input (pick a type and test any value). Search page tile \"Regex check\".",
    code: ["regex/RegexValidators.java", "service/EmailDomainChecker.java", "service/AuthService.java", "controller/RegexController.java", "parser/JobValidator.java", "frontend: register/page.tsx"],
    tryIt: { href: "/register", label: "Sign-up form" },
  },
];

const EXTRAS: Feature[] = [
  {
    id: "sorting", name: "Result sorting", who: "Rudra (merge sort from A3)",
    how: "ResultSorter is a stable merge sort with the comparison passed in, so jobs that tie keep their relevance order.",
    complexity: "O(n log n) in every case.",
    customer: "Find jobs: \"Sort by\" Date posted, Title A-Z, Company or Location.",
    admin: "Same as customers.",
    code: ["algorithms/ranking/ResultSorter.java", "service/SearchService.java"],
  },
  {
    id: "phrase", name: "Exact phrase search", who: "Mahima (KMP)",
    how: "Text in quotes is matched as a phrase: candidates from the index are kept only if KmpMatcher finds the exact phrase (SearchService step 5).",
    complexity: "O(n + m) per job.",
    customer: "Find jobs: search with quotes, e.g. \"team member\".",
    admin: "Same as customers.",
    code: ["algorithms/search/KmpMatcher.java", "service/SearchService.java"],
    tryIt: { href: "/search?q=%22team%20member%22", label: "Search \"team member\" in quotes" },
  },
  {
    id: "recs", name: "Recommendations (\"For you\")", who: "Final project",
    how: "Scores each job from the user's preferences and top past search words (city is a hard filter; +3 job type, +2 category, +2 company, +2 per keyword found with Boyer-Moore, +1 per frequent search word, wage bonus). Best K kept with a size-K min-heap.",
    complexity: "O(n log K).",
    customer: "\"For you\" page with the reasons for each match.",
    admin: "Admins also see the numeric match score.",
    code: ["service/RecommendationService.java", "frontend: profile/page.tsx"],
  },
  {
    id: "hiring", name: "Hiring status per site", who: "Final project",
    how: "PortalStatusDetector labels each crawl: ACTIVE_LISTINGS, NO_LISTINGS (page says so), BLOCKED (bot check / 403), ERROR or UNKNOWN.",
    complexity: "Linear in the page text.",
    customer: "Not shown to customers.",
    admin: "Hiring status tab.",
    code: ["crawler/PortalStatusDetector.java", "service/CrawlService.java"],
    tryIt: { href: "/admin/hiring-status", label: "Hiring status" },
  },
  {
    id: "accounts", name: "Accounts, saved jobs, application tracker", who: "Final project",
    how: "JWT login (JwtService, JwtAuthFilter) with BCrypt passwords and a login attempt limiter. Saved jobs are per user and idempotent. Applications move through allowed status changes only.",
    complexity: "Database lookups by indexed keys.",
    customer: "Log in / Sign up, Saved, Applications.",
    admin: "Admin role comes from ADMIN_EMAILS; /api/admin, /api/portals and /api/stats need it.",
    code: ["security/JwtService.java", "security/LoginAttemptLimiter.java", "config/SecurityConfig.java", "service/SavedJobService.java", "service/ApplicationService.java", "service/RecentJobsService.java"],
  },
  {
    id: "export", name: "CSV export and filter counts", who: "Final project",
    how: "ExportService writes search results as CSV (formula-safe cells). Filter drop-downs show how many jobs each choice would give with the query and other filters kept.",
    complexity: "O(n) per export; O(4n) for the filter counts.",
    customer: "Find jobs: Export CSV button; company / type / category / city filters with counts.",
    admin: "Same as customers.",
    code: ["service/ExportService.java", "service/SearchService.java (facetCounts)"],
  },
];

function FeatureCard({ f }: { f: Feature }) {
  return (
    <article id={f.id} className="card feature">
      <div>
        <h3>{f.name}</h3>
        <p className="who">{f.who}</p>
      </div>
      <dl>
        <dt>How it works</dt><dd>{f.how}</dd>
        <dt>Time complexity</dt><dd>{f.complexity}</dd>
        <dt>Customer site</dt><dd>{f.customer}</dd>
        <dt>Admin view</dt><dd>{f.admin}</dd>
        <dt>Code</dt><dd>{f.code.map((c) => <code key={c}>{c}</code>).reduce<React.ReactNode[]>((a, c, i) => (i ? [...a, " ", c] : [c]), [])}</dd>
      </dl>
      {f.tryIt && <div><Link href={f.tryIt.href} className="btn ghost small">Try it: {f.tryIt.label}</Link></div>}
    </article>
  );
}

export default function FeaturesPage() {
  return (
    <div className="stack">
      <div className="page-head"><div>
        <h1>Features &amp; code</h1>
        <p className="muted">Where each feature runs in the live app. Customers use all of them without seeing their names; logged in as an admin you also see the numbers on the search and job pages.
          Backend paths are under <code>backend/src/main/java/com/jobfinder/</code>, frontend paths under <code>frontend/app/</code>.</p>
      </div></div>

      <div className="card">
        <h3>One search, step by step</h3>
        <p className="tiny muted">SearchService.search() runs these steps for every search on Find jobs:</p>
        <ol className="tiny" style={{ margin: 0 }}>
          <li>Regex: the search text is validated (feature 10)</li>
          <li>Words are tokenized with the shared TextNormalizer</li>
          <li>Each word is spell-checked; corrections give &quot;Did you mean&quot; (feature 3)</li>
          <li>The inverted index finds the candidate jobs (feature 8)</li>
          <li>Text in quotes must match exactly, checked with KMP</li>
          <li>Company / city / job type / category filters</li>
          <li>Boyer-Moore counts every keyword in every candidate (feature 5)</li>
          <li>The max-heap ranks by score (feature 7)</li>
          <li>Optional merge sort by date, title, company or location</li>
          <li>The query is counted for popular searches (feature 6)</li>
        </ol>
        <p className="tiny muted" style={{ margin: 0 }}>Word completion (feature 4) runs while typing, before the search. Crawler and parser (features 1, 2) and regex pattern finding (feature 9) run when jobs are imported.</p>
      </div>

      <div className="toc">
        {[...REQUIRED, ...EXTRAS].map((f) => <a key={f.id} href={`#${f.id}`} className="chip">{f.name}</a>)}
      </div>

      <h2 className="section-title">Required features</h2>
      <div className="feature-list">{REQUIRED.map((f) => <FeatureCard key={f.id} f={f} />)}</div>

      <h2 className="section-title">Additional features</h2>
      <div className="feature-list">{EXTRAS.map((f) => <FeatureCard key={f.id} f={f} />)}</div>
    </div>
  );
}
