
import { useEffect, useState } from "react";
import { apiRequest } from "../../services/api";

function FailedTransactions() {
  const [transactions, setTransactions] = useState([]);
  const [summary, setSummary] = useState({});
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const pageSize = 50;

  const categories = [
    { key: "INSUFFICIENT_BALANCE", label: "Insufficient Balance" },
    { key: "ACCOUNT_INACTIVE", label: "Account Inactive" },
    { key: "INVALID_AMOUNT", label: "Invalid Amount" },
    { key: "ACCOUNT_NOT_FOUND", label: "Account Not Found" },
    { key: "INVALID_TRANSACTION", label: "Invalid Transaction" },
    { key: "DUPLICATE_TRANSACTION", label: "Duplicate Transaction" }
  ];

  const loadTransactions = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await apiRequest(
        `/api/failed-transactions?page=${page}&size=${pageSize}`
      );

      setTransactions(data.content || []);
      setTotalPages(data.totalPages || 0);
      setTotalElements(data.totalElements || 0);

      try {
        const summaryData = await apiRequest(
          "/api/failed-transactions/summary"
        );
        setSummary(summaryData || {});
      } catch (summaryError) {
        console.error("Failed to load failure summary:", summaryError);
      }
    } catch (err) {
      setError(err.message);
      setTransactions([]);
      setTotalPages(0);
      setTotalElements(0);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTransactions();
  }, [page]);

  const filteredTransactions = transactions.filter((t) => {
    const query = search.trim().toLowerCase();

    return (
      String(t.errorCategory || "").toLowerCase().includes(query) ||
      String(t.reason || "").toLowerCase().includes(query) ||
      String(t.transactionType || "").toLowerCase().includes(query) ||
      String(t.sourceAccountNumber || "").toLowerCase().includes(query) ||
      String(t.destinationAccountNumber || "").toLowerCase().includes(query) ||
      String(t.sourceCustomerName || "").toLowerCase().includes(query) ||
      String(t.destinationCustomerName || "").toLowerCase().includes(query)
    );
  });

  const getCustomer = (t) => {
    if (t.transactionType === "DEPOSIT") {
      return t.destinationCustomerName || "—";
    }

    if (t.transactionType === "WITHDRAWAL") {
      return t.sourceCustomerName || "—";
    }

    return `${t.sourceCustomerName || "—"} → ${t.destinationCustomerName || "—"}`;
  };

  const getAccount = (t) => {
    if (t.transactionType === "DEPOSIT") {
      return t.destinationAccountNumber || "—";
    }

    if (t.transactionType === "WITHDRAWAL") {
      return t.sourceAccountNumber || "—";
    }

    return `${t.sourceAccountNumber || "—"} → ${t.destinationAccountNumber || "—"}`;
  };

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1>Failed Transactions</h1>
          <p>Monitor unsuccessful banking transactions and their failure reasons.</p>
        </div>

        <button className="primary-button" onClick={loadTransactions}>
          Refresh
        </button>
      </div>

      <div className="failed-summary-card">
        <div>
          <p>Total Failed Transactions</p>
          <h2>{totalElements.toLocaleString("en-IN")}</h2>
        </div>
        <div className="failed-summary-icon">!</div>
      </div>

      <div className="failure-category-grid">
        {categories.map((category) => (
          <div className="failure-category-card" key={category.key}>
            <p>{category.label}</p>
            <h2>
              {(summary[category.key] || 0).toLocaleString("en-IN")}
            </h2>
          </div>
        ))}
      </div>

      <div className="search-container">
        <input
          type="text"
          placeholder="Search by customer, account or failure reason..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      {error && <p className="error-message">{error}</p>}

      <div className="table-container">
        <table>
          <thead>
            <tr>
              <th>Type</th>
              <th>Customer</th>
              <th>Account Number</th>
              <th>Amount</th>
              <th>Failure Reason</th>
              <th>Date & Time</th>
            </tr>
          </thead>

          <tbody>
            {loading ? (
              <tr>
                <td colSpan="6">Loading failed transactions...</td>
              </tr>
            ) : filteredTransactions.length === 0 ? (
              <tr>
                <td colSpan="6">No failed transactions found.</td>
              </tr>
            ) : (
              filteredTransactions.map((t) => (
                <tr key={t.failureId || t.transactionId}>
                  <td>{t.transactionType || "—"}</td>
                  <td>{getCustomer(t)}</td>
                  <td>{getAccount(t)}</td>
                  <td>
                    {t.amount != null
                      ? `₹${Number(t.amount).toLocaleString("en-IN")}`
                      : "—"}
                  </td>
                  <td>
                    <span className="failure-reason">
                      {t.errorCategory || "Unknown"}
                    </span>
                  </td>
                  <td>
                    {t.failedAt
                      ? new Date(t.failedAt).toLocaleString("en-IN")
                      : "—"}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      <div className="pagination">
        <button
          className="secondary-button"
          disabled={page === 0 || loading}
          onClick={() => setPage((prev) => prev - 1)}
        >
          Previous
        </button>

        <span>
          Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
        </span>

        <button
          className="secondary-button"
          disabled={page + 1 >= totalPages || loading}
          onClick={() => setPage((prev) => prev + 1)}
        >
          Next
        </button>
      </div>
    </div>
  );
}

export default FailedTransactions;
