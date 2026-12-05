# Part-Time Job Finder (COMP 8547, Fall 2026, Group 1)

Search part-time jobs crawled from five Canadian career sites (Walmart, Tim Hortons, McDonald's, Starbucks, Canadian Tire brands). Built from the group's individual assignments, following the Project Plan: Java Spring Boot back end, MongoDB, JWT login, Next.js front end.

Team: Darshan Desai (110220804), Meetkumar Gajjar (110241179), Nilang Jotaniya (110238399), Rudra Patel (110225020), Mahima Ahmed Priotee (110235167).

## Folders

    backend/    Spring Boot 3.5 (Java 21) REST API, algorithms, crawlers, tests
    frontend/   Next.js 15 (React 19, TypeScript) web app

## Running it

Needs Java 21 and Node 20 or newer. Maven is not needed: `./mvnw` (Mac/Linux) or `mvnw.cmd` (Windows) downloads it.

1. Back end (no MongoDB install needed):

       cd backend
       ./mvnw spring-boot:run

   It starts on http://localhost:8080 with the "embedded" profile: a MongoDB-compatible server runs inside the app (mongo-java-server) and keeps data in `backend/data/jobfinder.mv`. On the first start it imports `src/main/resources/data/combined_normalized_jobs_1.csv` (197 jobs) and builds the search structures.

   To use a real MongoDB instead:

       MONGODB_URI=mongodb://localhost:27017/jobfinder ./mvnw spring-boot:run -Dspring-boot.run.profiles=mongo

2. Front end:

       cd frontend
       npm install
       npm run dev

   Open http://localhost:3000. Set `NEXT_PUBLIC_API_URL` if the API is not on localhost:8080.

3. Admin pages: in the embedded profile, registering with `admin@jobfinder.local` gives the ADMIN role. Anywhere else, set `ADMIN_EMAILS`.

Environment variables (never commit real values):

| Variable | Used for | Default |
|---|---|---|
| JWT_SECRET | signing login tokens, at least 32 characters | random per start (everyone is logged out on restart) |
| MONGODB_URI | real MongoDB, profile `mongo` | mongodb://localhost:27017/jobfinder |
| ADMIN_EMAILS | comma-separated emails that become ADMIN on sign-up | admin@jobfinder.local in embedded profile only |
| CORS_ORIGINS | front-end address allowed to call the API | http://localhost:3000 |
| EMBEDDED_DB_FILE | H2 file for the embedded profile; empty = in memory | data/jobfinder.mv |
| CRAWLER_HEADLESS | set to true to run Selenium crawlers without a visible browser (needed on a server) | false |
| NEXT_PUBLIC_API_URL | API address for the front end | http://localhost:8080 |

Tests: `cd backend && ./mvnw test` (50 tests, all passing on 2026-11-28).

## Running in VS Code

Open the `part-time-job-finder` folder in VS Code (File > Open Folder) and install the recommended extensions when asked (Java Extension Pack, Spring Boot Tools). Then Terminal > Run Task: "Front end: install" once, and "Run the whole app" to start both parts. Or use Run and Debug > "Whole app" to run with the debugger. "Back end: tests" runs the JUnit tests.

## Status against the user guide and exception-handling plan

Checked on 2026-11-28 against the group's "A-Z User Guide and Exception-Handling" document. The product name stays Part-Time Job Finder.

| Guide item | Status | Notes |
|---|---|---|
| Guest can search without an account | Implemented | Only saved jobs, tracker, preferences and admin need a login |
| Search input validation, empty query | Implemented | Empty search shows "Enter a job title, skill or keyword"; 100-character limit; server checks again |
| Autocomplete, keyboard and mouse | Implemented | Arrow keys, Enter, Escape; never blocks a normal search |
| Spelling suggestions, user-controlled | Implemented | "Did you mean" link; the query is never rewritten silently |
| Consistent result fields, filters, sorting | Implemented | Missing values show "not provided by employer", never invented |
| Zero results recovery | Implemented | Shows the query, the active filters and a clear-filters button |
| Job detail with source and last-checked date | Partial | Shows the source link and when the job was last stored. For CSV jobs that is the import time, not a live re-check |
| External apply link validated and clearly identified | Implemented | Only http/https URLs are stored; the Apply pop-up says you are leaving for the employer site |
| Crawler timeouts, retries, 429, 403 and robots.txt | Implemented in the BFS crawler | Members' Selenium crawlers keep their own logic; a blocked or failed site is recorded, never bypassed |
| One source failing does not stop others | Implemented | Each crawl is its own run with its own record |
| Invalid records rejected with a reason | Partial | Rejected and listed in the crawl run; not kept in a quarantine collection for review |
| Duplicate detection across runs | Implemented | Canonical key on normalized URL + title + location |
| Index refresh after data changes | Implemented | After every import or crawl that adds or updates jobs |
| Explainable ranking | Implemented | Score and per-keyword counts shown; the formula is the group's (2 x keywords matched + occurrences), not the guide's example weights |
| Safe, consistent errors with a reference ID | Implemented | One JSON shape with correlationId; no stack traces. Validation uses 400 rather than 422 |
| Private features need login; users see only their own records | Implemented | Another user's record answers 404 so its existence is not revealed |
| Too many login attempts | Implemented | 5 failures for one email in 15 minutes gives HTTP 429 |
| Sign-in keeps the intended page | Implemented | Login and sign-up return to the page that asked |
| Sign out returns to the home page | Implemented | |
| Logs with request/run IDs and no secrets | Implemented | |
| Password reset, account deletion, job alerts, saved searches, report a listing, map, source configuration screen | Planned | Not built |

## Features and where they are

| Feature | How it works | Main files |
|---|---|---|
| Web crawling | One Selenium crawler per site, from each member's Assignment 1, behind a common `JobCrawler` interface. Admin starts a crawl; it runs in the background, is recorded as a CrawlRun, and results are validated and stored without duplicates. Crawlers respect robots.txt (BFS crawler) and never try to get past CAPTCHAs or blocks; a blocked site is recorded as BLOCKED. `CrawlerCli` runs one crawler from Eclipse and writes a CSV the admin page can import. | crawler/*, crawler/sites/*, service/CrawlService |
| HTML parsing | jsoup. JSON-LD JobPosting first, then meta tags, then common HTML elements. Darshan's HTML-to-text conversion is kept. | parser/HtmlJobParser, crawler/BfsPageCrawler |
| Data validation / CSV | Hand-written CSV reader (quotes, commas and line breaks inside fields, CRLF, header aliases). Each row is checked (title, https URL, lengths) before storing. Canonical key = normalized URL + title + location, because 27 Tim Hortons rows share one URL. | parser/CsvJobReader, JobValidator, JobFactory, UrlNormalizer |
| Inverted index | Trie whose word nodes hold the set of job ids. OR search (any word) and AND search (all words). | algorithms/index |
| Spell checking | Vocabulary in a cuckoo hash table (O(1) lookup) and a trie; unknown words get candidates within edit distance 2, sorted by merge sort. The search page shows "Did you mean". | algorithms/spell, service/SuggestionService |
| Word completion | Word frequencies in an AVL tree; the k most frequent words with the typed prefix are kept in a bounded min-heap. Used by the search box as you type. | algorithms/completion |
| Frequency count | Boyer-Moore counts a word on one job page or URL, with the comparison count next to a naive scan. Each page's words are counted in an AVL tree. Across the dataset, a chained hash table plus heap sort gives the top words. | algorithms/frequency, service/FrequencyService |
| Search frequency | Every search increments a HashMap count (persisted in MongoDB, per user as well); past searches containing some text are found with KMP. Shown as "Most searched" and in the user's history. | algorithms/search, service/SearchFrequencyService |
| Page ranking | Score = 2 x distinct keywords matched + total Boyer-Moore occurrences. Top results come out of a max-heap; ties go to more matched words, then title A-Z. | algorithms/ranking/PageMaxHeap, RankedJob |
| Result sorting | Stable merge sort by relevance, title, company, location or newest posting. | algorithms/ranking/ResultSorter |
| Regex | Validation of sign-up fields, search input, URLs, postal codes and dates; pattern finding of wages, job types, shifts, "posted N days ago", postal codes, emails, phones, URLs, dates and prices in postings. | regex/* |
| Recommendations | Based on saved preferences (city, job types, categories, companies, keywords, minimum wage) and words from the user's search history. Scores each job, keeps the top k with a priority queue, and says why each job was picked. | service/RecommendationService |
| Login / registration | BCrypt password hashes, JWT (HS384) in the Authorization header, ADMIN and USER roles. Same error for wrong email and wrong password. | security/*, service/AuthService |
| Saved jobs | Save and unsave; saving twice is harmless. | service/SavedJobService |
| Application tracker | Status as an enum with allowed moves: INTERESTED to APPLIED or WITHDRAWN, APPLIED to INTERVIEW, OFFER, REJECTED or WITHDRAWN, INTERVIEW to OFFER, REJECTED or WITHDRAWN, OFFER to ACCEPTED or DECLINED. Other moves are refused. History of every change. | model/ApplicationStatus, service/ApplicationService |
| Apply pop-up and feedback | "Apply" explains that the user applies on the company site and opens the official link. Afterwards the user answers Applied, Not yet or Couldn't apply; "Applied" moves the job to APPLIED in the tracker. | components/ApplyDialog, controller/FeedbackController |
| Hiring status per site | From each site's latest crawl: hiring, not hiring, blocked, error, or not checked yet. | crawler/PortalStatusDetector, /portals page |
| Error handling | One JSON error shape (status, errorCode, message, field errors, correlationId). Every response carries X-Correlation-Id; no stack traces are returned; passwords and tokens are never logged. | exception/* |
| CSV export | Current search results as a CSV download. | service/ExportService |

## Who wrote what

Every file that came from an assignment says so in its header comment, with what was changed.

| Member | Assignment work used | Files in this project |
|---|---|---|
| Darshan Desai | Walmart crawler (A1), BFS jsoup crawler + HTML to text (A1), hash table + heap sort word frequency (A2), inverted index on a trie (A3) | crawler/sites/walmart/*, crawler/BfsPageCrawler, parser/HtmlJobParser (toText), algorithms/index/*, algorithms/frequency/WordHashTable, HeapSorter, WordFrequency |
| Meetkumar Gajjar | Tim Hortons crawler (A1), word completion with AVL tree + min-heap (A2) | crawler/sites/timhortons/*, algorithms/completion/* |
| Nilang Jotaniya | McDonald's crawler (A1), spell checking with cuckoo hash, trie, edit distance, merge sort (A2/A3) | crawler/sites/mcdonalds/*, algorithms/spell/* |
| Rudra Patel | Starbucks crawler (A1), frequency count with keyword AVL tree + page ranking with max-heap (A2), Boyer-Moore + naive matcher (A3), regex text extraction (A4) | crawler/sites/starbucks/*, algorithms/frequency/BoyerMoore, NaiveMatcher, KeywordAVLTree, KeywordCount, algorithms/ranking/*, regex/TextExtractor |
| Mahima Ahmed Priotee | Canadian Tire crawler (A1), search frequency with KMP + HashMap | crawler/sites/canadiantire/*, algorithms/search/* |

Written new for the final project (integration): Spring Boot application, MongoDB model and repositories, CSV reader, validators, services, REST controllers, security, crawl orchestration, tests and the whole Next.js front end.

Gaps in the material we had: Meet's A3/A4 and Mahima's A2/A4 were not among the uploaded files. The proposal assigns the inverted index to Meet, but the only inverted index code was Darshan's, so that is the one used. Nilang's and Darshan's A4 regex code is not used; the regex features use Rudra's A4 TextExtractor plus new validators.

## Time complexity of the main operations

n = jobs, m = length of a job's text, L = word length, V = vocabulary size, k = results wanted.

| Operation | Structure | Cost |
|---|---|---|
| Look up a word in the index | trie | O(L) |
| AND / OR of q words | trie + set union/intersection | O(q L + size of the posting sets) |
| Count a word on a page | Boyer-Moore | O(m) typical with skips, O(m L) worst case; naive is O(m L) |
| Rank r matching jobs | max-heap | O(r) to build, O(k log r) to take the top k |
| Sort r results | merge sort | O(r log r), stable |
| Is a word spelled right | cuckoo hash | O(1) |
| Spelling suggestions | edit distance against same-length-range words | O(V L^2) worst case |
| Complete a prefix | AVL walk + bounded min-heap | tree walk to collect the V' words with that prefix, then O(V' log k) in the heap |
| Search count update / top searches | HashMap / sort | O(1) / O(s log s) |
| Find past searches containing text | KMP | O(s (t + p)) for s queries |

## Known limits

- The dataset has no wage column and 132 of 197 descriptions are "Not specified", so wage filters and description-based matching only help on jobs that have that data.
- The crawlers need a real browser (Chrome, or Firefox for McDonald's). Career sites often block cloud servers, so the demo uses the group's crawled CSV; run crawlers from a laptop with `CrawlerCli` and import the CSV, or from the admin page where a browser is installed.
- The optional confirmation email from the Project Plan is not implemented.
- Nothing is deployed; AWS/Vercel hosting from the plan was left for the group to decide.

## Customer site and admin panel

- Customer site (`/search`, which `/` opens, `/saved`, `/applications`, `/profile`): a plain job board. No algorithm names, scores or crawler status.
- Admin panel (`/admin`): Overview (crawlers, CSV import, rebuild index), Features & code (where every feature runs, with file paths), Algorithm tools, Hiring status. Old `/tools` and `/portals` links redirect there.
- An account is an admin when its email is in `ADMIN_EMAILS` (Render > Environment; locally `admin@jobfinder.local`). Existing accounts become admin at their next login.
- Logged in as an admin, the customer pages also show the live feature numbers (search tiles, rank and score per job, job page analysis).
- The server enforces it: `/api/admin/**`, `/api/portals/**` and `/api/stats/**` need the ADMIN role.
- Sign-up and login accept only standard email endings (.com, .ca, .org, .net, .edu and a few other common ones; list in `RegexValidators.STANDARD_TLDS`). Emails in `ADMIN_EMAILS` are exempt.
