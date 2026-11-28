// Readable names for the pattern keys the API returns.
const LABELS: Record<string, string> = {
  wages: "Wages", jobTypes: "Job types", shifts: "Shifts", postedAgo: "Posted", postalCodes: "Postal codes",
  emails: "Emails", phoneNumbers: "Phone numbers", urls: "Links", dates: "Dates", prices: "Prices",
  lowestHourlyWage: "Lowest hourly wage",
};
export const patternLabel = (key: string) =>
  LABELS[key] || key.replace(/([A-Z])/g, " $1").replace(/^./, (c) => c.toUpperCase());

// Some career sites publish titles in lower case ("barista - Store# 123"); show them with a capital first letter.
export const displayTitle = (t: string) => (t ? t.charAt(0).toUpperCase() + t.slice(1) : t);
