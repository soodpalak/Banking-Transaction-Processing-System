
import { useEffect, useRef, useState } from "react";
import {
  Wallet,
  UserRound,
  RefreshCw,
  ArrowDownToLine,
  ArrowUpFromLine,
  Send,
  History,
  Search,
  LogOut,
  Mail,
  Phone,
  X,
  ShieldCheck,
  CheckCircle2,
  AlertCircle
} from "lucide-react";
import { apiRequest } from "../../services/api";

function CustomerDashboard({ customer, onLogout }) {
  const [accounts, setAccounts] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [profile, setProfile] = useState(customer || null);

  const [loading, setLoading] = useState(true);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [profileLoading, setProfileLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const [error, setError] = useState("");
  const [transactionError, setTransactionError] = useState("");
  const [transactionMessage, setTransactionMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const submittingRef = useRef(false);
  const pendingTransactionRef = useRef(null);

  const [pendingTransaction, setPendingTransaction] = useState(null);

  const [activeTab, setActiveTab] = useState("deposit");
  const [showProfile, setShowProfile] = useState(false);

  const [depositForm, setDepositForm] = useState({
    accountId: "",
    amount: ""
  });

  const [withdrawForm, setWithdrawForm] = useState({
    accountId: "",
    amount: ""
  });

  const [transferForm, setTransferForm] = useState({
    sourceAccountId: "",
    destinationAccountNumber: "",
    destinationAccountId: "",
    amount: ""
  });

  const [recipient, setRecipient] = useState(null);
  const [lookupLoading, setLookupLoading] = useState(false);

  const formatMoney = (amount) =>
    Number(amount || 0).toLocaleString("en-IN", {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2
    });

  const getAccountNumber = (accountId) => {
    const account = accounts.find(
      (item) => Number(item.accountId) === Number(accountId)
    );

    return account?.accountNumber || "Account";
  };

  // Load customer profile
  const loadProfile = async () => {
    try {
      setProfileLoading(true);

      const data = await apiRequest("/api/customers/my-profile");
      setProfile(data);
    } catch (err) {
      setError(err.message || "Unable to load customer profile.");
    } finally {
      setProfileLoading(false);
    }
  };

  // Load customer accounts
  const loadAccounts = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await apiRequest("/api/accounts/my-accounts");
      setAccounts(data);
    } catch (err) {
      setError(err.message || "Unable to load accounts.");
    } finally {
      setLoading(false);
    }
  };

  // Load transaction history
  const loadTransactions = async () => {
    try {
      setHistoryLoading(true);

      const data = await apiRequest(
        "/api/transactions/customer/history?page=0&size=20"
      );

      setTransactions(data.content || []);
    } catch (err) {
      console.error("TRANSACTION HISTORY ERROR:", err);
      setError("Transaction History: " + err.message);
    } finally {
      setHistoryLoading(false);
    }
  };

  // Initial dashboard loading
  useEffect(() => {
    loadProfile();
    loadAccounts();
    loadTransactions();
  }, []);

  // Refresh complete customer dashboard
  const refreshCustomerDashboard = async () => {
    if (refreshing) return;

    try {
      setRefreshing(true);
      setError("");

      await Promise.all([
        loadProfile(),
        loadAccounts(),
        loadTransactions()
      ]);
    } finally {
      setRefreshing(false);
    }
  };

  const generateTransactionId = () =>
    `CUST-${crypto.randomUUID()}`;

  // Submit transaction
  const submitTransaction = async (
    endpoint,
    payload,
    transactionId
  ) => {
    if (submittingRef.current) return false;

    submittingRef.current = true;

    try {
      setSubmitting(true);
      setTransactionError("");
      setTransactionMessage("");

      await apiRequest(endpoint, {
        method: "POST",
        body: JSON.stringify({
          transactionId,
          ...payload
        })
      });

      setTransactionMessage("Transaction completed successfully!");

      await Promise.all([
        loadAccounts(),
        loadTransactions()
      ]);

      return true;
    } catch (err) {
      setTransactionError(
        err.message || "Transaction could not be completed."
      );

      return false;
    } finally {
      submittingRef.current = false;
      setSubmitting(false);
    }
  };

  // Open transaction confirmation
  const openTransactionConfirmation = (transaction) => {
    if (submittingRef.current) return;

    setTransactionError("");
    setTransactionMessage("");

    let transactionWithId;

    const previousTransaction = pendingTransactionRef.current;

    // Reuse same ID when retrying the same failed transaction
    if (
      previousTransaction &&
      previousTransaction.endpoint === transaction.endpoint &&
      JSON.stringify(previousTransaction.payload) ===
        JSON.stringify(transaction.payload)
    ) {
      transactionWithId = previousTransaction;
    } else {
      transactionWithId = {
        ...transaction,
        transactionId: generateTransactionId()
      };

      pendingTransactionRef.current = transactionWithId;
    }

    setPendingTransaction(transactionWithId);
  };

  // Cancel confirmation
  const cancelTransactionConfirmation = () => {
    if (submittingRef.current) return;

    pendingTransactionRef.current = null;
    setPendingTransaction(null);
  };

  // Confirm transaction
  const confirmTransaction = async () => {
    const transaction = pendingTransactionRef.current;

    if (!transaction || submittingRef.current) return;

    const success = await submitTransaction(
      transaction.endpoint,
      transaction.payload,
      transaction.transactionId
    );

    setPendingTransaction(null);

    if (success) {
      pendingTransactionRef.current = null;

      if (transaction.type === "DEPOSIT") {
        setDepositForm({
          accountId: "",
          amount: ""
        });
      }

      if (transaction.type === "WITHDRAWAL") {
        setWithdrawForm({
          accountId: "",
          amount: ""
        });
      }

      if (transaction.type === "TRANSFER") {
        setTransferForm({
          sourceAccountId: "",
          destinationAccountNumber: "",
          destinationAccountId: "",
          amount: ""
        });

        setRecipient(null);
      }
    }
  };

  // Deposit validation
  const handleDeposit = (event) => {
    event.preventDefault();

    if (
      !depositForm.accountId ||
      !Number.isFinite(Number(depositForm.amount)) ||
      Number(depositForm.amount) <= 0
    ) {
      setTransactionError(
        "Please select an account and enter a valid amount."
      );
      return;
    }

    openTransactionConfirmation({
      type: "DEPOSIT",
      endpoint: "/api/transactions/customer/deposit",
      payload: {
        accountId: Number(depositForm.accountId),
        amount: Number(depositForm.amount)
      }
    });
  };

  // Withdrawal validation
  const handleWithdrawal = (event) => {
    event.preventDefault();

    if (
      !withdrawForm.accountId ||
      !Number.isFinite(Number(withdrawForm.amount)) ||
      Number(withdrawForm.amount) <= 0
    ) {
      setTransactionError(
        "Please select an account and enter a valid amount."
      );
      return;
    }

    openTransactionConfirmation({
      type: "WITHDRAWAL",
      endpoint: "/api/transactions/customer/withdraw",
      payload: {
        accountId: Number(withdrawForm.accountId),
        amount: Number(withdrawForm.amount)
      }
    });
  };

  // Verify recipient account
  const lookupRecipient = async () => {
    const accountNumber =
      transferForm.destinationAccountNumber.trim();

    if (!accountNumber) {
      setTransactionError("Please enter the recipient account number.");
      return;
    }

    try {
      setLookupLoading(true);
      setTransactionError("");
      setTransactionMessage("");
      setRecipient(null);

      const data = await apiRequest(
        `/api/accounts/lookup/${encodeURIComponent(accountNumber)}`
      );

      setRecipient(data);

      setTransferForm((previous) => ({
        ...previous,
        destinationAccountId: data.accountId
      }));
    } catch (err) {
      setTransactionError(
        err.message || "Recipient account not found."
      );
    } finally {
      setLookupLoading(false);
    }
  };

  // Transfer validation
  const handleTransfer = (event) => {
    event.preventDefault();

    if (
      !transferForm.sourceAccountId ||
      !transferForm.destinationAccountId ||
      !Number.isFinite(Number(transferForm.amount)) ||
      Number(transferForm.amount) <= 0
    ) {
      setTransactionError("Please complete all transfer details.");
      return;
    }

    if (
      Number(transferForm.sourceAccountId) ===
      Number(transferForm.destinationAccountId)
    ) {
      setTransactionError(
        "Source and destination accounts must be different."
      );
      return;
    }

    if (!recipient) {
      setTransactionError(
        "Please verify the recipient account first."
      );
      return;
    }

    openTransactionConfirmation({
      type: "TRANSFER",
      endpoint: "/api/transactions/customer/transfer",
      payload: {
        sourceAccountId: Number(transferForm.sourceAccountId),
        destinationAccountId: Number(transferForm.destinationAccountId),
        amount: Number(transferForm.amount)
      }
    });
  };

  const handleLogout = async () => {
    await onLogout();
  };

  const transactionTitle = {
    DEPOSIT: "Confirm Deposit",
    WITHDRAWAL: "Confirm Withdrawal",
    TRANSFER: "Confirm Money Transfer"
  };

  const transactionDescription = {
    DEPOSIT: "You are about to deposit money into your account.",
    WITHDRAWAL: "You are about to withdraw money from your account.",
    TRANSFER: "Please verify the recipient and transfer details."
  };

  return (
    <div className="customer-dashboard">

      {/* Welcome Header */}
      <div className="customer-welcome">
        <div>
          <h1>
            Welcome, {profile?.fullName || customer?.fullName}
          </h1>
          <p>Manage your accounts and banking transactions.</p>
        </div>

        <div className="customer-profile">
          <button
            type="button"
            className="customer-profile-button"
            onClick={() => setShowProfile(true)}
          >
            <UserRound size={21} />
            <span>My Profile</span>
          </button>

          <button
            type="button"
            className="customer-logout-button"
            onClick={handleLogout}
          >
            <LogOut size={18} />
            <span>Logout</span>
          </button>
        </div>
      </div>

      {/* Profile Popup */}
      {showProfile && (
        <div className="customer-profile-overlay">
          <div className="customer-profile-modal">
            <div className="customer-profile-modal-header">
              <div>
                <h2>My Profile</h2>
                <p>Your registered customer details</p>
              </div>

              <button
                type="button"
                onClick={() => setShowProfile(false)}
                aria-label="Close profile"
              >
                <X size={20} />
              </button>
            </div>

            {profileLoading ? (
              <p>Loading profile...</p>
            ) : profile ? (
              <div className="customer-profile-details">
                <div className="profile-avatar">
                  <UserRound size={30} />
                </div>

                <h3>{profile.fullName}</h3>
                <p>Customer ID: {profile.customerId}</p>

                <div className="profile-detail-row">
                  <Mail size={19} />
                  <div>
                    <span>Email Address</span>
                    <strong>{profile.email || "Not available"}</strong>
                  </div>
                </div>

                <div className="profile-detail-row">
                  <Phone size={19} />
                  <div>
                    <span>Phone Number</span>
                    <strong>{profile.phone || "Not available"}</strong>
                  </div>
                </div>

                <div className="profile-detail-row">
                  <Wallet size={19} />
                  <div>
                    <span>Member Since</span>
                    <strong>
                      {profile.createdAt
                        ? new Date(profile.createdAt).toLocaleDateString("en-IN")
                        : "Not available"}
                    </strong>
                  </div>
                </div>
              </div>
            ) : (
              <p>Unable to load profile details.</p>
            )}
          </div>
        </div>
      )}

      {/* General Loading Errors */}
      {error && (
        <div className="customer-alert error" role="alert">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {/* Accounts */}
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

      {/* Banking Services */}
      <div className="customer-section-heading">
        <div>
          <h2>Banking Services</h2>
          <p>Make deposits, withdrawals and transfers.</p>
        </div>
      </div>

      <div className="customer-tabs">
        <button
          type="button"
          className={activeTab === "deposit" ? "active" : ""}
          onClick={() => {
            setActiveTab("deposit");
            setTransactionError("");
            setTransactionMessage("");
          }}
        >
          <ArrowDownToLine size={17} />
          Deposit
        </button>

        <button
          type="button"
          className={activeTab === "withdraw" ? "active" : ""}
          onClick={() => {
            setActiveTab("withdraw");
            setTransactionError("");
            setTransactionMessage("");
          }}
        >
          <ArrowUpFromLine size={17} />
          Withdraw
        </button>

        <button
          type="button"
          className={activeTab === "transfer" ? "active" : ""}
          onClick={() => {
            setActiveTab("transfer");
            setTransactionError("");
            setTransactionMessage("");
          }}
        >
          <Send size={17} />
          Transfer
        </button>
      </div>

      <div className="customer-form-card">

        {/* Deposit Form */}
        {activeTab === "deposit" && (
          <form onSubmit={handleDeposit}>
            <h3>Deposit Money</h3>
            <p>Add money to one of your active accounts.</p>

            <label>Select Account</label>
            <select
              value={depositForm.accountId}
              onChange={(e) =>
                setDepositForm({
                  ...depositForm,
                  accountId: e.target.value
                })
              }
              required
            >
              <option value="">Choose account</option>

              {accounts
                .filter((account) => account.status === "ACTIVE")
                .map((account) => (
                  <option
                    key={account.accountId}
                    value={account.accountId}
                  >
                    {account.accountNumber}
                  </option>
                ))}
            </select>

            <label>Amount (₹)</label>
            <input
              type="number"
              min="0.01"
              step="0.01"
              placeholder="Enter amount"
              value={depositForm.amount}
              onChange={(e) =>
                setDepositForm({
                  ...depositForm,
                  amount: e.target.value
                })
              }
              required
            />

            <button type="submit" disabled={submitting}>
              <ArrowDownToLine size={17} />
              Deposit Money
            </button>
          </form>
        )}

        {/* Withdrawal Form */}
        {activeTab === "withdraw" && (
          <form onSubmit={handleWithdrawal}>
            <h3>Withdraw Money</h3>
            <p>Withdraw money from your active account.</p>

            <label>Select Account</label>
            <select
              value={withdrawForm.accountId}
              onChange={(e) =>
                setWithdrawForm({
                  ...withdrawForm,
                  accountId: e.target.value
                })
              }
              required
            >
              <option value="">Choose account</option>

              {accounts
                .filter((account) => account.status === "ACTIVE")
                .map((account) => (
                  <option
                    key={account.accountId}
                    value={account.accountId}
                  >
                    {account.accountNumber}
                  </option>
                ))}
            </select>

            <label>Amount (₹)</label>
            <input
              type="number"
              min="0.01"
              step="0.01"
              placeholder="Enter amount"
              value={withdrawForm.amount}
              onChange={(e) =>
                setWithdrawForm({
                  ...withdrawForm,
                  amount: e.target.value
                })
              }
              required
            />

            <button type="submit" disabled={submitting}>
              <ArrowUpFromLine size={17} />
              Withdraw Money
            </button>
          </form>
        )}

        {/* Transfer Form */}
        {activeTab === "transfer" && (
          <form onSubmit={handleTransfer}>
            <h3>Transfer Money</h3>
            <p>Transfer funds to another active bank account.</p>

            <label>From Account</label>
            <select
              value={transferForm.sourceAccountId}
              onChange={(e) =>
                setTransferForm({
                  ...transferForm,
                  sourceAccountId: e.target.value
                })
              }
              required
            >
              <option value="">Choose your account</option>

              {accounts
                .filter((account) => account.status === "ACTIVE")
                .map((account) => (
                  <option
                    key={account.accountId}
                    value={account.accountId}
                  >
                    {account.accountNumber}
                  </option>
                ))}
            </select>

            <label>Recipient Account Number</label>

            <div className="customer-lookup-row">
              <input
                type="text"
                placeholder="Enter recipient account number"
                value={transferForm.destinationAccountNumber}
                onChange={(e) => {
                  setTransferForm({
                    ...transferForm,
                    destinationAccountNumber: e.target.value,
                    destinationAccountId: ""
                  });

                  setRecipient(null);
                }}
                required
              />

              <button
                type="button"
                onClick={lookupRecipient}
                disabled={lookupLoading}
              >
                <Search size={17} />
                {lookupLoading ? "Checking..." : "Verify"}
              </button>
            </div>

            {recipient && (
              <div className="recipient-confirmation">
                <strong>Recipient verified</strong>
                <p>{recipient.customerName}</p>
                <span>{recipient.accountNumber}</span>
              </div>
            )}

            <label>Amount (₹)</label>
            <input
              type="number"
              min="0.01"
              step="0.01"
              placeholder="Enter amount"
              value={transferForm.amount}
              onChange={(e) =>
                setTransferForm({
                  ...transferForm,
                  amount: e.target.value
                })
              }
              required
            />

            <button
              type="submit"
              disabled={submitting || !recipient}
            >
              <Send size={17} />
              Transfer Money
            </button>
          </form>
        )}

        {/* Transaction Result Messages */}
        {transactionError && (
          <div className="customer-alert error" role="alert">
            <AlertCircle size={18} />
            <span>{transactionError}</span>
          </div>
        )}

        {transactionMessage && (
          <div className="customer-alert success" role="status">
            <CheckCircle2 size={18} />
            <span>{transactionMessage}</span>
          </div>
        )}
      </div>

      {/* Transaction History */}
      <div className="customer-section-heading">
        <div>
          <h2>Recent Transactions</h2>
          <p>Your latest banking transactions.</p>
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
        )}
      </div>

      {/* Transaction Confirmation Modal */}
      {pendingTransaction && (
        <div
          style={{
            position: "fixed",
            inset: 0,
            zIndex: 9999,
            background: "rgba(15, 23, 42, 0.65)",
            backdropFilter: "blur(5px)",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            padding: "20px"
          }}
        >
          <div
            style={{
              width: "100%",
              maxWidth: "440px",
              background: "#ffffff",
              borderRadius: "20px",
              padding: "30px",
              boxShadow: "0 25px 70px rgba(0,0,0,0.25)",
              position: "relative"
            }}
          >
            <button
              type="button"
              onClick={cancelTransactionConfirmation}
              disabled={submitting}
              aria-label="Close confirmation"
              style={{
                position: "absolute",
                right: "18px",
                top: "18px",
                border: "none",
                background: "#f1f5f9",
                borderRadius: "50%",
                width: "34px",
                height: "34px",
                display: "grid",
                placeItems: "center",
                cursor: submitting ? "not-allowed" : "pointer",
                color: "#475569"
              }}
            >
              <X size={19} />
            </button>

            <div
              style={{
                width: "62px",
                height: "62px",
                borderRadius: "18px",
                background: "#eff6ff",
                color: "#2563eb",
                display: "grid",
                placeItems: "center",
                marginBottom: "20px"
              }}
            >
              <ShieldCheck size={32} />
            </div>

            <h2
              style={{
                fontSize: "23px",
                color: "#0f172a",
                margin: "0 0 8px"
              }}
            >
              {transactionTitle[pendingTransaction.type]}
            </h2>

            <p
              style={{
                color: "#64748b",
                fontSize: "14px",
                lineHeight: 1.6,
                margin: "0 0 22px"
              }}
            >
              {transactionDescription[pendingTransaction.type]}
            </p>

            <div
              style={{
                background: "#f8fafc",
                border: "1px solid #e2e8f0",
                borderRadius: "14px",
                padding: "18px",
                marginBottom: "22px"
              }}
            >
              {pendingTransaction.type === "DEPOSIT" && (
                <div style={{ marginBottom: "15px" }}>
                  <span style={{ color: "#64748b", fontSize: "12px" }}>
                    Deposit To
                  </span>

                  <div style={{ color: "#0f172a", fontWeight: 600 }}>
                    {getAccountNumber(pendingTransaction.payload.accountId)}
                  </div>
                </div>
              )}

              {pendingTransaction.type === "WITHDRAWAL" && (
                <div style={{ marginBottom: "15px" }}>
                  <span style={{ color: "#64748b", fontSize: "12px" }}>
                    Withdraw From
                  </span>

                  <div style={{ color: "#0f172a", fontWeight: 600 }}>
                    {getAccountNumber(pendingTransaction.payload.accountId)}
                  </div>
                </div>
              )}

              {pendingTransaction.type === "TRANSFER" && (
                <>
                  <div style={{ marginBottom: "15px" }}>
                    <span style={{ color: "#64748b", fontSize: "12px" }}>
                      From Account
                    </span>

                    <div style={{ color: "#0f172a", fontWeight: 600 }}>
                      {getAccountNumber(
                        pendingTransaction.payload.sourceAccountId
                      )}
                    </div>
                  </div>

                  <div style={{ marginBottom: "15px" }}>
                    <span style={{ color: "#64748b", fontSize: "12px" }}>
                      Recipient
                    </span>

                    <div style={{ color: "#0f172a", fontWeight: 600 }}>
                      {recipient?.customerName || "Verified recipient"}
                    </div>

                    <div style={{ color: "#64748b", fontSize: "13px" }}>
                      {recipient?.accountNumber || ""}
                    </div>
                  </div>
                </>
              )}

              <div
                style={{
                  borderTop: "1px solid #e2e8f0",
                  paddingTop: "15px"
                }}
              >
                <span style={{ color: "#64748b", fontSize: "12px" }}>
                  Transaction Amount
                </span>

                <div
                  style={{
                    fontSize: "27px",
                    fontWeight: 700,
                    color: "#0f172a",
                    marginTop: "4px"
                  }}
                >
                  ₹{formatMoney(pendingTransaction.payload.amount)}
                </div>
              </div>
            </div>

            <div
              style={{
                display: "flex",
                gap: "10px"
              }}
            >
              <button
                type="button"
                onClick={cancelTransactionConfirmation}
                disabled={submitting}
                style={{
                  flex: 1,
                  padding: "13px",
                  borderRadius: "10px",
                  border: "1px solid #cbd5e1",
                  background: "#ffffff",
                  color: "#334155",
                  fontWeight: 600,
                  cursor: submitting ? "not-allowed" : "pointer"
                }}
              >
                Cancel
              </button>

              <button
                type="button"
                onClick={confirmTransaction}
                disabled={submitting}
                style={{
                  flex: 1,
                  padding: "13px",
                  borderRadius: "10px",
                  border: "none",
                  background: submitting ? "#94a3b8" : "#2563eb",
                  color: "#ffffff",
                  fontWeight: 600,
                  cursor: submitting ? "not-allowed" : "pointer"
                }}
              >
                {submitting ? "Processing..." : "Confirm"}
              </button>
            </div>

            <p
              style={{
                textAlign: "center",
                fontSize: "11px",
                color: "#94a3b8",
                margin: "16px 0 0"
              }}
            >
              Please verify the details before confirming.
            </p>
          </div>
        </div>
      )}
    </div>
  );
}

export default CustomerDashboard;
