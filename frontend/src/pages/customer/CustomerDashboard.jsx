
import { useLocation } from "react-router-dom";
import { useEffect, useRef, useState } from "react";
import CustomerLayout from "../../components/customer/CustomerLayout";
import CustomerOverview from "./CustomerOverview";
import CustomerTransactionPage from "./CustomerTransactionPage";
import CustomerHistory from "./CustomerHistory";
import CustomerBeneficiaries from "./CustomerBeneficiaries";
import {
  Wallet,
  UserRound,
  Mail,
  Phone,
  X,
  ShieldCheck,
  CheckCircle2,
  AlertCircle,
  Eye,
  EyeOff,
  LockKeyhole
} from "lucide-react";
import { apiRequest } from "../../services/api";

function CustomerDashboard({ customer, onLogout }) {
  const location = useLocation();

const [accounts, setAccounts] = useState([]);
const [transactions, setTransactions] = useState([]);
const [recentTransactions, setRecentTransactions] = useState([]);
const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [profile, setProfile] = useState(customer || null);

  const [loading, setLoading] = useState(true);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [recentLoading, setRecentLoading] = useState(true);
  const [profileLoading, setProfileLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const [error, setError] = useState("");
  const [transactionError, setTransactionError] = useState("");
  const [transactionMessage, setTransactionMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const [newPin, setNewPin] = useState("");
  const [confirmPin, setConfirmPin] = useState("");
  const [showNewPin, setShowNewPin] = useState(false);
  const [showConfirmPin, setShowConfirmPin] = useState(false);
  const [pinLoading, setPinLoading] = useState(false);
  const [pinError, setPinError] = useState("");
  const [pinMessage, setPinMessage] = useState("");

  const submittingRef = useRef(false);
  const pendingTransactionRef = useRef(null);

  const [pendingTransaction, setPendingTransaction] = useState(null);
  const [transactionPin, setTransactionPin] = useState("");
  const [showTransactionPin, setShowTransactionPin] = useState(false);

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
  const [recipientSearch, setRecipientSearch] = useState("");
  const [recipientOptions, setRecipientOptions] = useState([]);
  const [recipientSearchLoading, setRecipientSearchLoading] = useState(false);
  const [showRecipientOptions, setShowRecipientOptions] = useState(false);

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

const loadTransactions = async (page = currentPage) => {
  const pageNumber = Number.isInteger(page) ? page : currentPage;
const refreshStartTime = Date.now();
  try {
    setHistoryLoading(true);

    const data = await apiRequest(
      `/api/transactions/customer/history?page=${pageNumber}&size=10`
    );

    setTransactions(data.content || []);
    console.log("CUSTOMER HISTORY RESPONSE:", data);
    setCurrentPage(pageNumber);
    setTotalPages(data.totalPages || 0);
  } catch (err) {
    console.error("TRANSACTION HISTORY ERROR:", err);
    setError("Transaction History: " + err.message);
  } finally {
      const elapsedTime = Date.now() - refreshStartTime;
        const remainingTime = Math.max(0, 700 - elapsedTime);

        if (remainingTime > 0) {
          await new Promise((resolve) => setTimeout(resolve, remainingTime));
        }

    setHistoryLoading(false);
  }
};

const loadRecentTransactions = async () => {
  try {
    setRecentLoading(true);

    const data = await apiRequest(
      "/api/transactions/customer/history?page=0&size=5"
    );

    setRecentTransactions(data.content || []);
  } catch (err) {
    console.error("RECENT TRANSACTIONS ERROR:", err);
    setError("Recent Transactions: " + err.message);
  } finally {
    setRecentLoading(false);
  }
};

  const handlePageChange = (page) => {
    if (page < 0 || page >= totalPages || historyLoading) {
      return;
    }

    loadTransactions(page);
  };

  useEffect(() => {
    loadProfile();
    loadAccounts();
    loadTransactions(0);
    loadRecentTransactions();
  }, []);
  useEffect(() => {
    const sourceAccountId = transferForm.sourceAccountId;

    if (
      location.pathname !== "/customer/transfer" ||
      !sourceAccountId
    ) {
      setRecipientOptions([]);
      setRecipientSearchLoading(false);
      return;
    }

    let cancelled = false;

    const loadSourceBeneficiaries = async () => {
      try {
        setRecipientSearchLoading(true);

        const data = await apiRequest(
          `/api/beneficiaries/account/${sourceAccountId}`
        );

        if (!cancelled) {
          setRecipientOptions(data || []);
        }
      } catch (err) {
        console.error("BENEFICIARY LOAD ERROR:", err);

        if (!cancelled) {
          setRecipientOptions([]);
        }
      } finally {
        if (!cancelled) {
          setRecipientSearchLoading(false);
        }
      }
    };

    loadSourceBeneficiaries();

    return () => {
      cancelled = true;
    };
  }, [transferForm.sourceAccountId, location.pathname]);

useEffect(() => {
  setTransactionError("");
  setTransactionMessage("");

  setDepositForm({
    accountId: "",
    amount: ""
  });

  setWithdrawForm({
    accountId: "",
    amount: ""
  });

  setTransferForm({
    sourceAccountId: "",
    destinationAccountNumber: "",
    destinationAccountId: "",
    amount: ""
  });

  setRecipient(null);
  setTransactionPin("");
  setShowTransactionPin(false);
  setPendingTransaction(null);
  pendingTransactionRef.current = null;
  setShowRecipientOptions(false);
  setRecipientOptions([]);
  setRecipientSearch("");
}, [location.pathname]);

  const refreshCustomerDashboard = async () => {
    if (refreshing) return;

    try {
      setRefreshing(true);
      setError("");

      await Promise.all([
        loadProfile(),
        loadAccounts(),
        loadTransactions(),
        loadRecentTransactions()
      ]);
    } finally {
      setRefreshing(false);
    }
  };

  const generateTransactionId = () =>
    `CUST-${crypto.randomUUID()}`;

 const submitTransaction = async (
   endpoint,
   payload,
   transactionId,
   pin
 ) => {
   if (submittingRef.current) return { success: false };

   submittingRef.current = true;

   try {
     setSubmitting(true);
     setTransactionError("");
     setTransactionMessage("");

     await apiRequest(endpoint, {
       method: "POST",
       body: JSON.stringify({
         transactionId,
         ...payload,
         pin
       })
     });

     setTransactionMessage("Transaction completed successfully!");

     await Promise.all([
       loadAccounts(),
       loadTransactions(),
         loadRecentTransactions()
     ]);

     return { success: true };
   } catch (err) {
     const errorMessage =
       err.message || "Transaction could not be completed.";

     setTransactionError(errorMessage);

     return {
       success: false,
       errorMessage
     };
   } finally {
     submittingRef.current = false;
     setSubmitting(false);
   }
 };

  const openTransactionConfirmation = (transaction) => {
    if (submittingRef.current) return;

    setTransactionError("");
    setTransactionMessage("");

    let transactionWithId;

    const previousTransaction = pendingTransactionRef.current;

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

  const cancelTransactionConfirmation = () => {
    if (submittingRef.current) return;

    pendingTransactionRef.current = null;
    setPendingTransaction(null);
    setTransactionPin("");
    setShowTransactionPin(false);
    setTransactionError("");
  };

const confirmTransaction = async () => {
  const transaction = pendingTransactionRef.current;

  if (!transaction || submittingRef.current) return;

  if (!/^[0-9]{4}$/.test(transactionPin)) {
    setTransactionError("Please enter your 4-digit transaction PIN.");
    return;
  }

  const result = await submitTransaction(
    transaction.endpoint,
    transaction.payload,
    transaction.transactionId,
    transactionPin
  );

  setTransactionPin("");
  setShowTransactionPin(false);

  if (!result.success) {
    const isInsufficientBalance =
      result.errorMessage?.toLowerCase().includes("insufficient balance");

    if (isInsufficientBalance) {
      pendingTransactionRef.current = null;
      setPendingTransaction(null);
    }

    // Incorrect PIN: modal remains open.
    // Insufficient balance: modal closes.
    return;
  }

  pendingTransactionRef.current = null;
  setPendingTransaction(null);

  if (transaction.type === "DEPOSIT") {
    setDepositForm({ accountId: "", amount: "" });
  }

  if (transaction.type === "WITHDRAWAL") {
    setWithdrawForm({ accountId: "", amount: "" });
  }

  if (transaction.type === "TRANSFER") {
    setTransferForm({
      sourceAccountId: "",
      destinationAccountNumber: "",
      destinationAccountId: "",
      amount: ""
    });

    setRecipient(null);
      setRecipientSearch("");
      setRecipientOptions([]);
      setShowRecipientOptions(false);
  }
};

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

const handleRecipientSelect = (account) => {
  setTransferForm((previous) => ({
    ...previous,
    destinationAccountNumber: account.accountNumber,
    destinationAccountId: ""
  }));

  setRecipient(null);
  setRecipientSearch("");
  setShowRecipientOptions(false);
  setTransactionError("");
  setTransactionMessage("");
};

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

  const handleSetTransactionPin = async (event) => {
    event.preventDefault();

    setPinError("");
    setPinMessage("");

    if (!/^[0-9]{4}$/.test(newPin)) {
      setPinError("PIN must contain exactly 4 digits.");
      return;
    }

    if (newPin !== confirmPin) {
      setPinError("PIN and Confirm PIN do not match.");
      return;
    }

    try {
      setPinLoading(true);

      await apiRequest("/api/customers/transaction-pin", {
        method: "POST",
        body: JSON.stringify({
          pin: newPin
        })
      });

      setProfile((previous) => ({
        ...previous,
        hasTransactionPin: true
      }));

      setNewPin("");
      setConfirmPin("");
      setPinMessage("Transaction PIN set successfully!");
    } catch (err) {
      setPinError(err.message || "Unable to set transaction PIN.");
    } finally {
      setPinLoading(false);
    }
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

  const pageContent = (() => {
    if (location.pathname === "/customer") {
      return (
        <CustomerOverview
          profile={profile}
          customer={customer}
          accounts={accounts}
recentTransactions={recentTransactions}
          loading={loading}
          historyLoading={historyLoading}
          refreshing={refreshing}
          error={error}
          refreshCustomerDashboard={refreshCustomerDashboard}
          loadTransactions={loadTransactions}
          formatMoney={formatMoney}
        />
      );
    }

    if (
      location.pathname === "/customer/deposit" ||
      location.pathname === "/customer/withdraw" ||
      location.pathname === "/customer/transfer"
    ) {
      const tab = location.pathname.split("/").pop();

      return (
        <CustomerTransactionPage
          activeTab={tab}
          accounts={accounts}
          depositForm={depositForm}
          setDepositForm={setDepositForm}
          withdrawForm={withdrawForm}
          setWithdrawForm={setWithdrawForm}
          transferForm={transferForm}
          setTransferForm={setTransferForm}
          recipient={recipient}
          setRecipient={setRecipient}

          lookupLoading={lookupLoading}
          lookupRecipient={lookupRecipient}
                    recipientSearch={recipientSearch}
                    setRecipientSearch={setRecipientSearch}
                    recipientOptions={recipientOptions}
                    recipientSearchLoading={recipientSearchLoading}
                    showRecipientOptions={showRecipientOptions}
                    setShowRecipientOptions={setShowRecipientOptions}
                    handleRecipientSelect={handleRecipientSelect}
          handleDeposit={handleDeposit}
          handleWithdrawal={handleWithdrawal}
          handleTransfer={handleTransfer}
          submitting={submitting}
          transactionError={transactionError}
          transactionMessage={transactionMessage}
          setTransactionError={setTransactionError}
          setTransactionMessage={setTransactionMessage}
        />
      );
    }

    if (location.pathname === "/customer/history") {
      return (
        <CustomerHistory
          transactions={transactions}
          recentLoading={recentLoading}
          loadTransactions={loadRecentTransactions}
          formatMoney={formatMoney}
          currentPage={currentPage}
          totalPages={totalPages}
          onPageChange={handlePageChange}
        />
      );
    }
if (location.pathname === "/customer/beneficiaries") {
  return (
    <CustomerBeneficiaries
      accounts={accounts}
    />
  );
}

    return null;
  })();

  return (
    <CustomerLayout
      customer={customer}
      onLogout={handleLogout}
      onProfileClick={() => setShowProfile(true)}
    >
      <>
        {pageContent}

        {/* Mandatory First-Time PIN Setup */}
        {!profileLoading &&
          profile &&
          profile.hasTransactionPin === false && (
            <div
              style={{
                position: "fixed",
                inset: 0,
                zIndex: 10000,
                background: "rgba(15, 23, 42, 0.75)",
                backdropFilter: "blur(6px)",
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
                  boxShadow: "0 25px 70px rgba(0,0,0,0.25)"
                }}
              >
                <div
                  style={{
                    width: "60px",
                    height: "60px",
                    borderRadius: "18px",
                    background: "#eff6ff",
                    color: "#2563eb",
                    display: "grid",
                    placeItems: "center",
                    marginBottom: "20px"
                  }}
                >
                  <LockKeyhole size={30} />
                </div>

                <h2 style={{ color: "#0f172a", margin: "0 0 8px" }}>
                  Set Your Transaction PIN
                </h2>

                <p style={{ color: "#64748b", fontSize: "14px", lineHeight: 1.6 }}>
                  Create a 4-digit PIN to securely authorize your deposits,
                  withdrawals and money transfers. This PIN can only be set once.
                </p>

                <form onSubmit={handleSetTransactionPin}>
                  <label>Transaction PIN</label>

                  <div style={{ position: "relative", marginBottom: "16px" }}>
                    <input
                      type={showNewPin ? "text" : "password"}
                      inputMode="numeric"
                      maxLength={4}
                      placeholder="Enter 4-digit PIN"
                      value={newPin}
                      onChange={(e) =>
                        setNewPin(e.target.value.replace(/\D/g, "").slice(0, 4))
                      }
                      required
                      style={{ width: "100%", paddingRight: "45px" }}
                    />

                    <button
                      type="button"
                      onClick={() => setShowNewPin(!showNewPin)}
                      aria-label={showNewPin ? "Hide PIN" : "Show PIN"}
                      style={{
                        position: "absolute",
                        right: "12px",
                        top: "50%",
                        transform: "translateY(-50%)",
                        border: "none",
                        background: "transparent",
                        cursor: "pointer",
                        color: "#64748b"
                      }}
                    >
                      {showNewPin ? <EyeOff size={19} /> : <Eye size={19} />}
                    </button>
                  </div>

                  <label>Confirm Transaction PIN</label>

                  <div style={{ position: "relative", marginBottom: "16px" }}>
                    <input
                      type={showConfirmPin ? "text" : "password"}
                      inputMode="numeric"
                      maxLength={4}
                      placeholder="Re-enter 4-digit PIN"
                      value={confirmPin}
                      onChange={(e) =>
                        setConfirmPin(e.target.value.replace(/\D/g, "").slice(0, 4))
                      }
                      required
                      style={{ width: "100%", paddingRight: "45px" }}
                    />

                    <button
                      type="button"
                      onClick={() => setShowConfirmPin(!showConfirmPin)}
                      aria-label={showConfirmPin ? "Hide PIN" : "Show PIN"}
                      style={{
                        position: "absolute",
                        right: "12px",
                        top: "50%",
                        transform: "translateY(-50%)",
                        border: "none",
                        background: "transparent",
                        cursor: "pointer",
                        color: "#64748b"
                      }}
                    >
                      {showConfirmPin ? <EyeOff size={19} /> : <Eye size={19} />}
                    </button>
                  </div>

                  {pinError && (
                    <div className="customer-alert error" role="alert">
                      <AlertCircle size={18} />
                      <span>{pinError}</span>
                    </div>
                  )}

                  {pinMessage && (
                    <div className="customer-alert success" role="status">
                      <CheckCircle2 size={18} />
                      <span>{pinMessage}</span>
                    </div>
                  )}

                  <button
                    type="submit"
                    disabled={
                      pinLoading ||
                      newPin.length !== 4 ||
                      confirmPin.length !== 4
                    }
                    style={{
                      width: "100%",
                      padding: "13px",
                      marginTop: "10px",
                      border: "none",
                      borderRadius: "10px",
                      background: pinLoading ? "#94a3b8" : "#2563eb",
                      color: "#ffffff",
                      fontWeight: 600,
                      cursor: pinLoading ? "not-allowed" : "pointer"
                    }}
                  >
                    {pinLoading ? "Setting PIN..." : "Set Transaction PIN"}
                  </button>
                </form>
              </div>
            </div>
          )}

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

                  <div className="profile-detail-row">
                    <ShieldCheck size={19} />
                    <div>
                      <span>Security Settings</span>
                      <strong
                        style={{
                          color: profile.hasTransactionPin ? "#16a34a" : "#d97706"
                        }}
                      >
                        {profile.hasTransactionPin
                          ? "Transaction PIN Active"
                          : "Transaction PIN Not Set"}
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

        {/* General Error */}
        {error && (
          <div className="customer-alert error" role="alert">
            <AlertCircle size={18} />
            <span>{error}</span>
          </div>
        )}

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

              {/* Transaction PIN */}
              <div style={{ marginBottom: "22px" }}>
                <label
                  style={{
                    display: "block",
                    color: "#334155",
                    fontSize: "13px",
                    fontWeight: 600,
                    marginBottom: "8px"
                  }}
                >
                  Enter Transaction PIN
                </label>

                <div style={{ position: "relative" }}>
                  <input
                    type={showTransactionPin ? "text" : "password"}
                    inputMode="numeric"
                    maxLength={4}
                    placeholder="Enter your 4-digit PIN"
                    value={transactionPin}
                    onChange={(e) => {
                      setTransactionPin(
                        e.target.value.replace(/\D/g, "").slice(0, 4)
                      );
                      setTransactionError("");
                    }}
                    style={{
                      width: "100%",
                      padding: "13px 45px 13px 14px",
                      border: "1px solid #cbd5e1",
                      borderRadius: "10px",
                      fontSize: "15px",
                      boxSizing: "border-box"
                    }}
                  />

                  <button
                    type="button"
                    onClick={() => setShowTransactionPin(!showTransactionPin)}
                    aria-label={showTransactionPin ? "Hide PIN" : "Show PIN"}
                    style={{
                      position: "absolute",
                      right: "12px",
                      top: "50%",
                      transform: "translateY(-50%)",
                      border: "none",
                      background: "transparent",
                      color: "#64748b",
                      cursor: "pointer"
                    }}
                  >
                    {showTransactionPin ? <EyeOff size={19} /> : <Eye size={19} />}
                  </button>
                </div>

                {transactionError && (
                  <div
                    style={{
                      color: "#dc2626",
                      fontSize: "12px",
                      marginTop: "7px"
                    }}
                  >
                    {transactionError}
                  </div>
                )}
              </div>

              <div style={{ display: "flex", gap: "10px" }}>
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
                  disabled={submitting || transactionPin.length !== 4}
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
      </>
    </CustomerLayout>
  );
}

export default CustomerDashboard;
