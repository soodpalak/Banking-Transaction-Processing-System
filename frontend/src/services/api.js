
const API_BASE_URL = "http://localhost:8080";

let authorizationHeader = null;
let customerSessionActive = false;

// Admin authentication
export function setCredentials(username, password) {
  authorizationHeader = `Basic ${btoa(`${username}:${password}`)}`;
  customerSessionActive = false;
}

// Customer session authentication
export function setCustomerSession() {
  authorizationHeader = null;
  customerSessionActive = true;
}

// Clear authentication
export function clearCredentials() {
  authorizationHeader = null;
  customerSessionActive = false;
}

// Common API request function
export async function apiRequest(endpoint, options = {}) {
  if (!authorizationHeader && !customerSessionActive) {
    throw new Error("Please log in first.");
  }

  const headers = {
    "Content-Type": "application/json",
    ...options.headers,
  };

  if (authorizationHeader) {
    headers.Authorization = authorizationHeader;
  }

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    credentials: "include",
    headers,
  });

  if (response.status === 204) {
    return null;
  }

  const data = await response.json().catch(() => null);

  if (!response.ok) {
    const message =
      data?.message ||
      data?.error ||
      (data?.fieldErrors
        ? Object.values(data.fieldErrors).join(", ")
        : null) ||
      `Request failed (${response.status})`;

    throw new Error(message);
  }

  return data;
}
