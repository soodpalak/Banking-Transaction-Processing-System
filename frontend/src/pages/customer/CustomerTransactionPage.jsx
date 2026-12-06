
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

<div
  className="customer-recipient-search"
  style={{
    position: "relative",
    width: "100%"
  }}
>
  <div className="customer-lookup-row">
    <input
      type="text"
      placeholder="Search customer by name or account number..."
      value={recipientSearch}
      onFocus={() => setShowRecipientOptions(true)}
      onChange={(e) => {
        const value = e.target.value;

        setRecipientSearch(value);

        setTransferForm({
          ...transferForm,
          destinationAccountNumber: value,
          destinationAccountId: ""
        });

        setRecipient(null);
        setTransactionError("");
        setTransactionMessage("");
        setShowRecipientOptions(true);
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

{showRecipientOptions && (    <div
      style={{
        position: "absolute",
        top: "calc(100% + 6px)",
        left: 0,
        right: 0,
        maxHeight: "220px",
        overflowY: "auto",
        overflowX: "hidden",
        backgroundColor: "#ffffff",
        border: "1px solid #d5dce6",
        borderRadius: "10px",
        boxShadow: "0 8px 20px rgba(0, 0, 0, 0.14)",
        zIndex: 9999
      }}
    >
      {recipientSearchLoading ? (
        <div style={{ padding: "14px 18px", color: "#64748b" }}>
          Searching...
        </div>
      ) : recipientOptions.length > 0 ? (
        recipientOptions.map((account, index) => (
          <button
            type="button"
            key={account.accountId}
            onMouseDown={(e) => e.preventDefault()}
            onClick={() => handleRecipientSelect(account)}
            style={{
              display: "flex",
              flexDirection: "column",
              alignItems: "flex-start",
              width: "100%",
              padding: "12px 18px",
              border: "none",
              borderBottom:
                index !== recipientOptions.length - 1
                  ? "1px solid #e5e7eb"
                  : "none",
              backgroundColor: "#ffffff",
              cursor: "pointer",
              textAlign: "left",
              gap: "4px"
            }}
            onMouseEnter={(e) => {
              e.currentTarget.style.backgroundColor = "#f5f7fb";
            }}
            onMouseLeave={(e) => {
              e.currentTarget.style.backgroundColor = "#ffffff";
            }}
          >
            <span style={{ fontSize: "15px", fontWeight: 600, color: "#1e3357" }}>
              {account.customerName}
            </span>
            <span style={{ fontSize: "13px", color: "#647895" }}>
              {account.accountNumber}
            </span>
          </button>
        ))
      ) : (
        <div style={{ padding: "14px 18px", color: "#64748b" }}>
          No matching customer or account found.
        </div>
      )}
    </div>
  )}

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
