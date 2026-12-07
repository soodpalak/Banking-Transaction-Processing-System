
import { useEffect, useState } from "react";
import { apiRequest } from "../../services/api";

function Transactions() {
  const [transactions, setTransactions] = useState([]);
  const [search, setSearch] = useState("");
  const [type, setType] = useState("DEPOSIT");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

// const pageSize = 50;
const [pageSize, setPageSize] = useState(10);
  const loadTransactions = async () => {
    try {
      setLoading(true);
      setError("");

      const params = new URLSearchParams({
        type,
        search: search.trim(),
        page: String(page),
        size: String(pageSize),
      });

      const data = await apiRequest(
        `/api/transactions?${params.toString()}`
      );

      setTransactions(data.content || []);
      setTotalPages(data.totalPages || 0);
      setTotalElements(data.totalElements || 0);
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
  }, [type, page, search, pageSize]);

  const handleTypeChange = (selectedType) => {
    setType(selectedType);
    setPage(0);
  };

  const handleSearchChange = (value) => {
    setSearch(value);
    setPage(0);
  };

  return (
    <div className="page-container">
      {/* Page Header */}
      <div className="page-header">
        <div>
          <h1>Transactions</h1>
          <p>View and monitor successful banking transactions.</p>
        </div>

        <button
          className="primary-button"
          onClick={loadTransactions}
          disabled={loading}
        >
          {loading ? "Loading..." : "Refresh"}
        </button>
      </div>

      {/* Summary Card */}
      <div className="transaction-summary-card">
        <div>
          <p>Total Successful Transactions</p>
          <h2>{totalElements.toLocaleString("en-IN")}</h2>
        </div>

        <div className="transaction-summary-icon">↗</div>
      </div>

      {/* Transaction Type Tabs */}
      <div className="transaction-tabs">
        {["DEPOSIT", "WITHDRAWAL", "TRANSFER"].map((item) => (
          <button
            key={item}
            className={`transaction-tab ${type === item ? "active" : ""}`}
            onClick={() => handleTypeChange(item)}
          >
            {item}
          </button>
        ))}
      </div>

      {/* Search */}
      <div className="search-container">
        <input
          type="text"
          placeholder="Search by transaction ID, account number or customer name..."
          value={search}
          onChange={(e) => handleSearchChange(e.target.value)}
        />
      </div>

      {error && <p className="error-message">{error}</p>}

      {/* Transactions Table */}
      <div className="table-container">
        <table>
          <thead>
            {type === "TRANSFER" ? (
              <tr>
                <th>Source Customer</th>
                <th>Source Account</th>
                <th>Destination Customer</th>
                <th>Destination Account</th>
                <th>Amount</th>
                <th>Date & Time</th>
              </tr>
            ) : (
              <tr>
                <th>Customer Name</th>
                <th>Account Number</th>
                <th>Amount</th>
                <th>Date & Time</th>
              </tr>
            )}
          </thead>

          <tbody>
            {loading ? (
              <tr>
                <td colSpan={type === "TRANSFER" ? 6 : 4}>
                  Loading transactions...
                </td>
              </tr>
            ) : transactions.length === 0 ? (
              <tr>
                <td colSpan={type === "TRANSFER" ? 6 : 4}>
                  No transactions found.
                </td>
              </tr>
            ) : (
              transactions.map((t) => (
                <tr key={t.transactionId}>
                  {type === "TRANSFER" ? (
                    <>
                      <td>{t.sourceCustomerName || "—"}</td>
                      <td>{t.sourceAccountNumber || "—"}</td>
                      <td>{t.destinationCustomerName || "—"}</td>
                      <td>{t.destinationAccountNumber || "—"}</td>
                    </>
                  ) : (
                    <>
                      <td>
                        {type === "DEPOSIT"
                          ? t.destinationCustomerName || "—"
                          : t.sourceCustomerName || "—"}
                      </td>

                      <td>
                        {type === "DEPOSIT"
                          ? t.destinationAccountNumber || "—"
                          : t.sourceAccountNumber || "—"}
                      </td>
                    </>
                  )}

                  <td>
                    ₹{Number(t.amount).toLocaleString("en-IN")}
                  </td>

                  <td>
                    {t.createdAt
                      ? new Date(t.createdAt).toLocaleString("en-IN")
                      : "—"}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {/* Pagination */}

{/* Pagination */}
{totalPages > 1 && (
  <div
    className="pagination"
    style={{
      display: "flex",
      justifyContent: "space-between",
      alignItems: "center",
      flexWrap: "wrap",
      gap: "12px",
    }}
  >
    <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
      <span>Rows per page:</span>

      <select
        value={pageSize}
        onChange={(e) => {
          setPageSize(Number(e.target.value));
          setPage(0);
        }}
        style={{ padding: "7px 10px", borderRadius: "6px" }}
      >
        <option value={10}>10</option>
        <option value={20}>20</option>
        <option value={50}>50</option>
      </select>
    </div>

    <div style={{ display: "flex", alignItems: "center", gap: "12px" }}>
      <span>
        {`Showing ${page * pageSize + 1}–${Math.min(
          (page + 1) * pageSize,
          totalElements
        )} of ${totalElements}`}
      </span>

      <button
        className="secondary-button"
        disabled={page === 0 || loading}
        onClick={() => setPage((prev) => prev - 1)}
      >
        Previous
      </button>

      <span>
        Page {page + 1} of {totalPages}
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
)}




    </div>
  );
}

export default Transactions;
