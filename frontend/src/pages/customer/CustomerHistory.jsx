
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
  return (
    <>
      <div className="customer-section-heading">
        <div>
          <h2>Transaction History</h2>
          <p>View your banking transactions.</p>
        </div>

        <button
          type="button"
          onClick={loadTransactions}
          disabled={historyLoading}
        >
          <RefreshCw size={16} />
          {historyLoading ? "Refreshing..." : "Refresh"}
        </button>
      </div>

      <div className="customer-history-card">
        <div className="customer-history-title">
          <History size={20} />
          <h3>Transaction History</h3>
        </div>

        {historyLoading ? (
          <p>Loading transactions...</p>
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

            <div className="customer-pagination">
              <button
                type="button"
                onClick={() => onPageChange(currentPage - 1)}
                disabled={currentPage === 0 || historyLoading}
              >
                <ChevronLeft size={17} />
                Previous
              </button>

              <span>
                Page {currentPage + 1} of {Math.max(totalPages, 1)}
              </span>

              <button
                type="button"
                onClick={() => onPageChange(currentPage + 1)}
                disabled={currentPage + 1 >= totalPages || historyLoading}
              >
                Next
                <ChevronRight size={17} />
              </button>
            </div>
          </>
        )}
      </div>
    </>
  );
}

export default CustomerHistory;
