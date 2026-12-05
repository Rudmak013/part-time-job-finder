export interface JobSummary {
  id: string; title: string; company: string; sourcePortal: string; category: string; jobType: string;
  location: string; city?: string; postedDate: string; hourlyWage?: number; sourceUrl: string; hasDescription: boolean; snippet?: string;
}
export interface JobPosting extends JobSummary {
  description: string; province?: string; lastSeenAt?: string; hiringStatus?: string; origin?: string; jobTypeSource?: string;
}
export interface Suggestion { word: string; distance: number }
export interface SearchHit { job: JobSummary; score: number; totalOccurrences: number; keywordsMatched: number; occurrences: Record<string, number> }
export interface SearchResponse {
  query: string; terms: string[]; phrase: boolean; mode: string; sort: string; total: number; page: number; size: number;
  results: SearchHit[]; corrections: Record<string, Suggestion[]>; didYouMean?: string; didYouMeanResults?: number;
  timesSearched: number; elapsedMicros: number; boyerMooreComparisons: number;
  facets: Record<"company" | "city" | "category" | "jobType", Record<string, number>>;
  relaxations: { filter: "company" | "city" | "category" | "jobType"; value: string; total: number }[];
  pipeline?: { queryPassedRegex: boolean; indexedJobs: number; indexedWords: number; postings: Record<string, number>;
    matchedBeforeFilters: number; afterFilters: number; rankFormula: string };
  /** Set when the search text is not a job keyword (email, phone number, postal code ...), recognised with regex on the server. */
  notAKeyword?: { type: string; value: string };
}
export interface CompletionItem { word: string; frequency: number }
export interface TopSearch { query: string; count: number }
export interface WordCount { word: string; count: number }
export interface FrequencyResult {
  jobId: string; title: string; company: string; url: string; word?: string; wholeWordCount: number; substringCount: number;
  boyerMooreComparisons: number; naiveComparisons: number; totalWords: number; distinctWords: number; topWords: WordCount[];
}
export interface Preferences {
  city?: string; jobTypes: string[]; categories: string[]; companies: string[]; keywords: string[]; minHourlyWage?: number;
}
export interface User { id: string; name: string; email: string; phone?: string; role: "USER" | "ADMIN"; preferences?: Preferences }
export interface AuthResponse { token: string; expiresInSeconds: number; user: User }
export interface SavedJobView { jobId: string; savedAt: string; job?: JobSummary }
export type ApplicationStatus = "INTERESTED" | "APPLIED" | "INTERVIEW" | "OFFER" | "REJECTED" | "WITHDRAWN" | "ACCEPTED" | "DECLINED";
export interface JobApplication {
  id: string; jobId: string; jobTitle: string; company: string; status: ApplicationStatus; notes?: string;
  sourceApplyUrl?: string; appliedAt?: string; createdAt: string; updatedAt: string;
  history?: { from?: ApplicationStatus; to: ApplicationStatus; at: string }[];
}
export interface ApplyInfo { jobId: string; title: string; company: string; location: string; applyUrl: string; notice: string; feedbackOptions: string[] }
export interface Recommendation { job: JobSummary; score: number; reasons: string[] }
export interface CrawlRun {
  id: string; portal: string; author: string; crawlerClass: string; startedAt: string; finishedAt?: string; status: string;
  hiringStatus: string; jobsExtracted: number; jobsSaved: number; jobsUpdated: number; jobsRejected: number; jobsRemoved?: number; errors: string[];
}
export interface PortalStatus {
  portal: string; author: string; startUrl: string; jobsStored: number; hiringStatus: string; lastCrawl?: string;
  lastCrawlStatus?: string; lastCrawlJobs?: number; note?: string;
}
export interface SearchHistoryEntry { id: string; displayQuery: string; normalizedQuery: string; count: number; lastResultCount: number; lastSearchedAt: string }
export interface RecentJob { job: JobSummary; changedAt?: string; newSinceLastApplication: boolean }
export interface RecentFeed { since?: string; basis: "latest" | "since-last-application"; newCount: number; jobs: RecentJob[] }
