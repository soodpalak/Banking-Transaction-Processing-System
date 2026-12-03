
const API_BASE_URL = "http://localhost:8080";

export function setCustomerSession() {
}

export function clearCredentials() {
}

export async function apiRequest(endpoint, options = {}) {
  const headers = {
    "Content-Type": "application/json",
    ...options.headers,
  };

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
