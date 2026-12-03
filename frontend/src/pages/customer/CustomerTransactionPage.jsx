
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
  lookupLoading,
  lookupRecipient,
  handleDeposit,
  handleWithdrawal,
  handleTransfer,
  submitting,
  transactionError,
  transactionMessage,
  setTransactionError,
  setTransactionMessage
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
                  setTransactionError("");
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
