
import { useEffect, useMemo, useState } from "react";
import { Search, RefreshCw } from "lucide-react";
import { apiRequest } from "../../services/api";

function AuditLogs() {
  const [logs, setLogs] = useState([]);
  const [search, setSearch] = useState("");
  const [eventFilter, setEventFilter] = useState("ALL");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const fetchLogs = async () => {
    try {
      setLoading(true);
      setError("");

      const response = await apiRequest(
        `/api/audit-logs?page=${page}&size=50`
      );

      setLogs(response.content || []);
      setTotalPages(response.totalPages || 0);
    } catch (err) {
      setError(err.message || "Unable to load audit logs.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchLogs();
  }, [page]);

  const eventTypes = useMemo(
    () => [...new Set(logs.map((log) => log.eventType).filter(Boolean))],
    [logs]
  );

  const filteredLogs = logs.filter((log) => {
    const searchText = search.toLowerCase();

    const matchesSearch =
      (log.transactionId || "").toLowerCase().includes(searchText) ||
      (log.threadName || "").toLowerCase().includes(searchText) ||
      (log.details || "").toLowerCase().includes(searchText) ||
      String(log.auditId || "").includes(searchText);

    const matchesEvent =
      eventFilter === "ALL" || log.eventType === eventFilter;

    return matchesSearch && matchesEvent;
  });

  const formatDate = (value) => {
    if (!value) return "—";

    return new Date(value).toLocaleString("en-IN", {
      day: "2-digit",
      month: "short",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
      second: "2-digit",
    });
  };

  return (
  //  <div className="page-container">
      <div className="page-container audit-logs-page">
      <div className="page-header">
        <div>
          <h2>Audit Logs</h2>
          <p>Monitor transaction events and system activity.</p>
        </div>

        <button
          className="primary-button"
          onClick={fetchLogs}
          disabled={loading}
        >
          <RefreshCw size={16} />
          Refresh
        </button>
      </div>

      <div className="table-card">
        <div className="table-toolbar">
          <div className="search-box">
            <Search size={17} />
            <input
              type="text"
              placeholder="Search transaction, thread or details..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>

          <select
            value={eventFilter}
            onChange={(e) => setEventFilter(e.target.value)}
          >
            <option value="ALL">All Event Types</option>
            {eventTypes.map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </select>
        </div>

        {error && <p className="error-message">{error}</p>}

        <div className="table-responsive">
          <table className="data-table">
            <thead>
              <tr>
                <th>Audit ID</th>
                <th>Transaction ID</th>
                <th>Event Type</th>
                <th>Thread Name</th>
                <th>Duration (ms)</th>
                <th>Details</th>
                <th>Date &amp; Time</th>
              </tr>
            </thead>

            <tbody>
              {loading ? (
                <tr>
                  <td colSpan="7" className="empty-state">
                    Loading audit logs...
                  </td>
                </tr>
              ) : filteredLogs.length === 0 ? (
                <tr>
                  <td colSpan="7" className="empty-state">
                    No audit logs found.
                  </td>
                </tr>
              ) : (
                filteredLogs.map((log) => (
                  <tr key={log.auditId}>
                    <td>{log.auditId}</td>
                    <td>{log.transactionId || "—"}</td>
                    <td>
                      <span className="status-badge">
                        {log.eventType || "—"}
                      </span>
                    </td>
                    <td>{log.threadName || "—"}</td>
                    <td>{log.durationMs ?? "—"}</td>
                    <td>{log.details || "—"}</td>
                    <td>{formatDate(log.eventTimestamp)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        <div className="pagination">
          <span>
            Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
          </span>

          <div>
            <button
              className="secondary-button"
              disabled={page === 0 || loading}
              onClick={() => setPage((current) => current - 1)}
            >
              Previous
            </button>

            <button
              className="secondary-button"
              disabled={page + 1 >= totalPages || loading}
              onClick={() => setPage((current) => current + 1)}
            >
              Next
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}

export default AuditLogs;
