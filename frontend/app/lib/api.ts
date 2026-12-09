// Small fetch wrapper: adds the JWT, parses JSON and turns the API's error body into an ApiError.
export const API_URL = process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";
const TOKEN_KEY = "ptjf_token";

export class ApiError extends Error {
  status: number;
  fieldErrors: Record<string, string>;
  correlationId?: string;
  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}, correlationId?: string) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors;
    this.correlationId = correlationId;
  }
}

export function getToken(): string | null {
  try {
    return typeof window === "undefined" ? null : window.localStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function setToken(token: string | null) {
  try {
    if (token) window.localStorage.setItem(TOKEN_KEY, token);
    else window.localStorage.removeItem(TOKEN_KEY);
  } catch {
    /* storage blocked: the user stays logged in for this page only */
  }
}

/**
 * The back end runs on Render's free plan, which sleeps after 15 minutes without visitors and needs
 * 30-60 seconds to wake up. When a request takes longer than 3 seconds, a "ptjf-slow" event tells the
 * page to show a short "starting up" notice instead of a bare "Loading…".
 */
let slowPending = 0;
function slowSignal(on: boolean) {
  if (typeof window === "undefined") return;
  slowPending = Math.max(0, slowPending + (on ? 1 : -1));
  window.dispatchEvent(new CustomEvent("ptjf-slow", { detail: slowPending > 0 }));
}

export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  let slow = false;
  const slowTimer = typeof window === "undefined" ? null : setTimeout(() => { slow = true; slowSignal(true); }, 3000);
  try {
    return await request<T>(path, options);
  } finally {
    if (slowTimer) clearTimeout(slowTimer);
    if (slow) slowSignal(false);
  }
}

async function request<T>(path: string, options: RequestInit): Promise<T> {
  const headers = new Headers(options.headers);
  const token = getToken();
  if (token) headers.set("Authorization", `Bearer ${token}`);
  if (options.body && !(options.body instanceof FormData)) headers.set("Content-Type", "application/json");
  let res: Response;
  try {
    res = await fetch(API_URL + path, { ...options, headers });
  } catch {
    throw new ApiError(0, `Cannot reach the server at ${API_URL}. Is the back end running?`);
  }
  if (res.status === 204) return undefined as T;
  const text = await res.text();
  const body = text ? safeJson(text) : null;
  if (!res.ok) {
    if (res.status === 401 && token) setToken(null);
    throw new ApiError(res.status, body?.message || `Request failed (${res.status})`, body?.fieldErrors || {}, body?.correlationId);
  }
  return (body ?? text) as T;
}

function safeJson(text: string) {
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}

export const qs = (params: Record<string, string | number | undefined | null>) => {
  const p = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== "") p.set(k, String(v));
  });
  return p.toString();
};
