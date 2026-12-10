
import {
  ArrowDownToLine,
  ArrowUpFromLine,
  Send,
  Search,
  AlertCircle,
  CheckCircle2
} from "lucide-react";

function CustomerTransactionPage({
  activeTab,
  accounts,
  depositForm,
  setDepositForm,
  withdrawForm,
  setWithdrawForm,
  transferForm,
  setTransferForm,
  recipient,
  setRecipient,
  lookupLoading,
  lookupRecipient,
  handleDeposit,
  handleWithdrawal,
  handleTransfer,
  submitting,
  transactionError,
  transactionMessage,
  setTransactionError,
  setTransactionMessage,
    recipientSearch,
    setRecipientSearch,
    recipientOptions,
    recipientSearchLoading,
    showRecipientOptions,
    setShowRecipientOptions,
    handleRecipientSelect,

}) {
  const pageDetails = {
    deposit: {
      title: "Deposit Money",
      description: "Add money to one of your active accounts."
    },
    withdraw: {
      title: "Withdraw Money",
      description: "Withdraw money from your active account."
    },
    transfer: {
      title: "Transfer Money",
      description: "Transfer funds to another active bank account."
    }
  };

  const currentPage = pageDetails[activeTab];

const filteredRecipientOptions = recipientOptions.filter((account) => {
  const search = recipientSearch.trim().toLowerCase();

  return (
    (account.beneficiaryName || account.customerName || "")
      .toLowerCase()
      .includes(search) ||
    (account.accountNumber || "").toLowerCase().includes(search)
  );
});

  return (
    <>
      <div className="customer-section-heading">
        <div>
          <h2>{currentPage.title}</h2>
          <p>{currentPage.description}</p>
        </div>
      </div>

      <div className="customer-form-card">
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

        {activeTab === "transfer" && (
          <form onSubmit={handleTransfer}>
            <h3>Transfer Money</h3>
            <p>Transfer funds to another active bank account.</p>

            <label>From Account</label>
            <select
              value={transferForm.sourceAccountId}
             onChange={(e) => {
               setTransferForm({
                 ...transferForm,
                 sourceAccountId: e.target.value,
                 destinationAccountNumber: "",
                 destinationAccountId: ""
               });

               setRecipient(null);
               setRecipientSearch("");
               setTransactionError("");
               setTransactionMessage("");
               setShowRecipientOptions(false);
             }}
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





<label style={{
  display: "block",
  fontSize: "14px",
  fontWeight: 600,
  color: "#334155",
  marginBottom: "9px"
}}>
  Recipient Account Number
</label>

<div
  className="customer-recipient-search"
  style={{
    position: "relative",
    width: "100%",
    marginBottom: "18px"
  }}
>
  <div style={{
    display: "flex",
    alignItems: "stretch",
    gap: "10px",
    width: "100%"
  }}>

<input
  type="text"
  placeholder="Search by name or account number..."
  value={recipientSearch || transferForm.destinationAccountNumber}
  onFocus={(e) => {
    e.currentTarget.style.borderColor = "#2563eb";
    e.currentTarget.style.boxShadow =
      "0 0 0 3px rgba(37,99,235,0.10)";

    if (transferForm.sourceAccountId) {
      setShowRecipientOptions(true);
    }
  }}
  onChange={(e) => {
    const value = e.target.value;

    setRecipientSearch(value);

    setTransferForm((previous) => ({
      ...previous,
      destinationAccountNumber: "",
      destinationAccountId: ""
    }));

    setRecipient(null);
    setTransactionError("");
    setTransactionMessage("");
    setShowRecipientOptions(true);
  }}
  onBlur={(e) => {
    e.currentTarget.style.borderColor = "#cbd5e1";
    e.currentTarget.style.boxShadow = "none";
  }}
  required
  style={{
    flex: 1,
    minWidth: 0,
    height: "46px",
    padding: "0 14px",
    border: "1px solid #cbd5e1",
    borderRadius: "10px",
    outline: "none",
    fontSize: "14px",
    color: "#1e293b",
    background: "#ffffff",
    boxSizing: "border-box",
    transition: "border-color 0.2s, box-shadow 0.2s"
  }}
/>



    <button
      type="button"
      onClick={() => {
        setShowRecipientOptions(false);
        lookupRecipient();
      }}
      disabled={lookupLoading || !transferForm.destinationAccountNumber}
      style={{
        height: "46px",
        minWidth: "112px",
        padding: "0 17px",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        gap: "7px",
        border: "none",
        borderRadius: "10px",
        background: lookupLoading || !transferForm.destinationAccountNumber
          ? "#94a3b8"
          : "#2563eb",
        color: "#ffffff",
        fontSize: "14px",
        fontWeight: 600,
        cursor: lookupLoading || !transferForm.destinationAccountNumber
          ? "not-allowed"
          : "pointer",
        whiteSpace: "nowrap",
        transition: "background 0.2s"
      }}
    >
      <Search size={17} />
      {lookupLoading ? "Checking..." : "Verify"}
    </button>
  </div>

  {showRecipientOptions && transferForm.sourceAccountId && (
    <div style={{
      position: "absolute",
      top: "calc(100% + 7px)",
      left: 0,
      right: 0,
      maxHeight: "240px",
      overflowY: "auto",
      overflowX: "hidden",
      background: "#ffffff",
      border: "1px solid #e2e8f0",
      borderRadius: "12px",
      boxShadow: "0 12px 28px rgba(15,23,42,0.13)",
      zIndex: 9999,
      padding: "5px"
    }}>
      {recipientSearchLoading ? (
        <div style={{
          padding: "16px",
          textAlign: "center",
          color: "#64748b",
          fontSize: "13px"
        }}>
          Loading beneficiaries...
        </div>
      ) : filteredRecipientOptions.length > 0 ? (
        filteredRecipientOptions.map((account, index) => (
          <button
            type="button"
            key={account.beneficiaryId}
            onMouseDown={(e) => e.preventDefault()}
            onClick={() => handleRecipientSelect(account)}
            style={{
              display: "flex",
              flexDirection: "column",
              alignItems: "flex-start",
              width: "100%",
              padding: "12px 14px",
              border: "none",
              borderBottom: index !== filteredRecipientOptions.length - 1
                ? "1px solid #f1f5f9"
                : "none",
              borderRadius: "8px",
              background: "#ffffff",
              cursor: "pointer",
              textAlign: "left",
              gap: "5px",
              transition: "background 0.15s"
            }}
            onMouseEnter={(e) => {
              e.currentTarget.style.background = "#eff6ff";
            }}
            onMouseLeave={(e) => {
              e.currentTarget.style.background = "#ffffff";
            }}
          >
           <span style={{
             fontSize: "14px",
             fontWeight: 600,
             color: "#1e293b"
           }}>
             {account.accountNumber}
           </span>
          </button>
        ))
      ) : (
        <div style={{
          padding: "16px",
          textAlign: "center",
          color: "#64748b",
          fontSize: "13px"
        }}>
          {recipientOptions.length === 0
            ? "No saved beneficiaries for this account."
            : "No matching beneficiary found."}
        </div>
      )}
    </div>
  )}
</div>

{recipient && (
  <div style={{
    display: "flex",
    flexDirection: "column",
    gap: "7px",
    padding: "15px 17px",
    marginBottom: "20px",
    background: "#f0fdf4",
    border: "1px solid #bbf7d0",
    borderRadius: "12px"
  }}>
    <div style={{
      display: "flex",
      alignItems: "center",
      gap: "7px",
      color: "#15803d",
      fontSize: "14px",
      fontWeight: 700
    }}>
      <CheckCircle2 size={18} />
      Recipient verified
    </div>

    <p style={{
      margin: 0,
      color: "#166534",
      fontSize: "15px",
      fontWeight: 600
    }}>
   {recipient.customerName || recipient.beneficiaryName || "Verified recipient"}
    </p>

    <span style={{
      color: "#475569",
      fontSize: "13px"
    }}>
      {recipient.accountNumber}
    </span>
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
    </>
  );
}

export default CustomerTransactionPage;
