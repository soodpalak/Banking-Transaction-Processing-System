
const API_BASE_URL = "http://localhost:8080";

let authorizationHeader = null;

// Login credentials ko sirf app ki memory mein rakhenge
export function setCredentials(username, password) {
  authorizationHeader = `Basic ${btoa(`${username}:${password}`)}`;
}

export function clearCredentials() {
  authorizationHeader = null;
}

// Common function for all backend API requests
export async function apiRequest(endpoint, options = {}) {
  if (!authorizationHeader) {
    throw new Error("Please log in first.");
  }

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...options.headers,
      Authorization: authorizationHeader,
    },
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
