
import { Wallet, RefreshCw, History, AlertCircle } from "lucide-react";

function CustomerOverview({
  profile,
  customer,
  accounts,
  recentTransactions,
  loading,
  historyLoading,
  refreshing,
  error,
  refreshCustomerDashboard,
  loadTransactions,
  formatMoney
}) {
  return (
    <>
      <div className="customer-welcome">
        <div>
          <h1>
            Welcome, {profile?.fullName || customer?.fullName}
          </h1>
          <p>Manage your accounts and banking transactions.</p>
        </div>
      </div>

      {error && (
        <div className="customer-alert error" role="alert">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      <div className="customer-section-heading">
        <div>
          <h2>My Accounts</h2>
          <p>View your account details and available balances.</p>
        </div>

        <button
          type="button"
          onClick={refreshCustomerDashboard}
          disabled={refreshing}
        >
          <RefreshCw size={16} />
          {refreshing ? "Refreshing..." : "Refresh"}
        </button>
      </div>

      {loading ? (
        <p>Loading your accounts...</p>
      ) : accounts.length === 0 ? (
        <p>No accounts found.</p>
      ) : (
        <div className="customer-account-grid">
          {accounts.map((account) => (
            <div
              className="customer-account-card"
              key={account.accountId}
            >
              <div className="customer-account-icon">
                <Wallet size={24} />
              </div>

              <p>Account Number</p>
              <h3>{account.accountNumber}</h3>

              <p>Available Balance</p>
              <h2>₹{formatMoney(account.balance)}</h2>

              <span
                className={`account-status ${account.status?.toLowerCase()}`}
              >
                {account.status}
              </span>
            </div>
          ))}
        </div>
      )}

      <div className="customer-section-heading">
        <div>
          <h2>Recent Transactions</h2>
          <p>Your latest 5 banking transactions.</p>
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
          <h3>Recent Transactions</h3>
        </div>

        {historyLoading ? (
          <p>Loading transactions...</p>
        ) : recentTransactions.length === 0 ? (
          <p>No transactions found.</p>
        ) : (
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
                {recentTransactions.map((transaction) => (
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
        )}
      </div>
    </>
  );
}

export default CustomerOverview;
