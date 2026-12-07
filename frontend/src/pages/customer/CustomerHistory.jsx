import { useState } from "react";
import { History, RefreshCw, ChevronLeft, ChevronRight } from "lucide-react";

function CustomerHistory({
  transactions,
  historyLoading,
  loadTransactions,
  formatMoney,
  currentPage,
  totalPages,
  onPageChange
}) {
  const [refreshing, setRefreshing] = useState(false);

  const isHistoryRefreshing = historyLoading || refreshing;

  const handleHistoryRefresh = async () => {
    if (isHistoryRefreshing) return;

    const startTime = Date.now();
    setRefreshing(true);

    try {
      await loadTransactions(currentPage);
    } finally {
      const elapsed = Date.now() - startTime;
      const remaining = Math.max(0, 1000 - elapsed);

      if (remaining > 0) {
        await new Promise((resolve) => setTimeout(resolve, remaining));
      }

      setRefreshing(false);
    }
  };

  return (
    <>
      <div className="customer-section-heading">
        <div>
          <h2>Transaction History</h2>
          <p>View your banking transactions.</p>
        </div>

<button
  type="button"
  className="customer-refresh-button"
  onClick={handleHistoryRefresh}
  disabled={isHistoryRefreshing}
  style={{
    display: "flex",
    alignItems: "center",
    justifyContent: "center",
    gap: "9px",
    minWidth: "125px",
    padding: "10px 16px",
    opacity: isHistoryRefreshing ? 0.75 : 1,
    cursor: isHistoryRefreshing ? "not-allowed" : "pointer",
    background: isHistoryRefreshing ? "#e8f0fa" : undefined,
    transition: "all 0.2s ease"
  }}
>
  <RefreshCw
    size={16}
    style={{
      animation: isHistoryRefreshing
        ? "customer-refresh-spin 0.8s linear infinite"
        : "none"
    }}
  />
  {isHistoryRefreshing ? "Refreshing..." : "Refresh"}
</button>
      </div>

      <div className="customer-history-card">
        <div className="customer-history-title">
          <History size={20} />
          <h3>Transaction History</h3>
        </div>
        {isHistoryRefreshing && (
          <div
            style={{
              display: "flex",
              alignItems: "center",
              gap: "10px",
              padding: "12px 16px",
              margin: "12px 0",
              background: "#eff6ff",
              border: "1px solid #bfdbfe",
              borderRadius: "8px",
              color: "#1d4ed8",
              fontSize: "13px",
              fontWeight: "500"
            }}
          >
            <RefreshCw
              size={16}
              style={{
                animation: "customer-refresh-spin 0.8s linear infinite"
              }}
            />
            Updating your transactions. Please wait...
          </div>
        )}

{transactions.length === 0 && isHistoryRefreshing ? (
    <p style={{ padding: "20px", textAlign: "center" }}>
    Loading transactions...
  </p>
) : transactions.length === 0 ? (
  <p>No transactions found.</p>
) : (
  <>
            <div className="customer-table-wrapper">
              <table className="customer-table">
                <thead>
                  <tr>
                    <th>Type</th>
                    <th>Account Details</th>
                    <th>Amount</th>
                    <th>Status</th>
                    <th>Date & Time</th>
                  </tr>
                </thead>

                <tbody>
                  {transactions.map((transaction) => (
                    <tr key={transaction.transactionId}>
                      <td>{transaction.type}</td>

                      <td>
                        {transaction.type === "DEPOSIT"
                          ? transaction.destinationAccountNumber || "-"
                          : transaction.type === "WITHDRAWAL"
                          ? transaction.sourceAccountNumber || "-"
                          : `${transaction.sourceAccountNumber || "-"} → ${transaction.destinationAccountNumber || "-"}`}
                      </td>

                      <td>₹{formatMoney(transaction.amount)}</td>

                      <td>
                        <span
                          className={`account-status ${transaction.status?.toLowerCase()}`}
                        >
                          {transaction.status}
                        </span>
                      </td>

                      <td>
                        {transaction.createdAt
                          ? new Date(transaction.createdAt).toLocaleString("en-IN")
                          : "-"}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>


<div
  className="customer-pagination"
  style={{
    display: "flex",
    alignItems: "center",
    justifyContent: "center",
    gap: "18px",
    padding: "18px 16px",
    marginTop: "18px",
    borderTop: "1px solid #e8edf3"
  }}
>
  <button
    type="button"
    onClick={() => onPageChange(currentPage - 1)}
    disabled={currentPage === 0 || historyLoading}
    style={{
      display: "flex",
      alignItems: "center",
      gap: "7px",
      padding: "9px 15px",
      border: "1px solid #d8e1ec",
      borderRadius: "8px",
      background: "#ffffff",
      color: "#142d50",
      fontSize: "13px",
      fontWeight: 600,
      cursor: "pointer"
    }}
  >
    <ChevronLeft size={17} />
    Previous
  </button>

  <span style={{
    color: "#475569",
    fontSize: "13px",
    fontWeight: 600,
    whiteSpace: "nowrap"
  }}>
    Page {currentPage + 1} of {totalPages}
  </span>

  <button
    type="button"
    onClick={() => onPageChange(currentPage + 1)}
    disabled={currentPage + 1 >= totalPages || historyLoading}
    style={{
      display: "flex",
      alignItems: "center",
      gap: "7px",
      padding: "9px 15px",
      border: "1px solid #d8e1ec",
      borderRadius: "8px",
      background: "#ffffff",
      color: "#142d50",
      fontSize: "13px",
      fontWeight: 600,
      cursor: "pointer"
    }}
  >
    Next
    <ChevronRight size={17} />
  </button>
</div>

          </>
        )}
      </div>
      <style>
        {`
          @keyframes customer-refresh-spin {
            from { transform: rotate(0deg); }
            to { transform: rotate(360deg); }
          }
        `}
      </style>
    </>
  );
}

export default CustomerHistory;
