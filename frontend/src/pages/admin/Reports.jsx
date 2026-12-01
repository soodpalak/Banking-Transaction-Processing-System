
import { useEffect, useState } from "react";
import { apiRequest } from "../../services/api";

const sectionStyle = {
  background: "#ffffff",
  border: "1px solid #e5e7eb",
  borderRadius: "12px",
  padding: "22px",
  marginBottom: "22px",
};

const inputStyle = {
  padding: "10px 12px",
  border: "1px solid #d1d5db",
  borderRadius: "7px",
  outline: "none",
  width: "220px",
  maxWidth: "100%",
};

const buttonStyle = {
  padding: "10px 18px",
  background: "#183153",
  color: "#ffffff",
  border: "none",
  borderRadius: "7px",
  cursor: "pointer",
  fontWeight: "600",
};

const tableStyle = {
  width: "100%",
  borderCollapse: "collapse",
  marginTop: "16px",
  fontSize: "13px",
};

const cellStyle = {
  padding: "12px",
  textAlign: "left",
  borderBottom: "1px solid #e5e7eb",
};

function DataTable({ columns, rows, emptyMessage, className = "" }) {
  if (!rows || rows.length === 0) {
    return (
      <p
        className={className ? "report-table-empty" : ""}
        style={!className ? { color: "#758197", marginTop: "16px" } : undefined}
      >
        {emptyMessage || "No records found."}
      </p>
    );
  }

  const reportTable = Boolean(className);

  return (
    <div className={className || ""} style={!reportTable ? { overflowX: "auto" } : undefined}>
      <table style={!reportTable ? tableStyle : undefined}>
        <thead>
          <tr style={!reportTable ? { background: "#f7f8fc" } : undefined}>
            {columns.map((column) => (
              <th
                key={column.label}
                style={!reportTable ? cellStyle : undefined}
              >
                {column.label}
              </th>
            ))}
          </tr>
        </thead>

        <tbody>
          {rows.map((row, index) => (
            <tr key={row.transactionId || row.accountId || index}>
              {columns.map((column) => (
                <td
                  key={column.label}
                  style={!reportTable ? cellStyle : undefined}
                >
                  {column.render
                    ? column.render(row)
                    : row[column.key] ?? "-"}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function ErrorMessage({ message }) {
  return message ? (
    <p style={{ color: "#dc2626", marginTop: "12px" }}>
      {message}
    </p>
  ) : null;
}

function Reports() {
  const [topAccounts, setTopAccounts] = useState([]);
  const [failedReasons, setFailedReasons] = useState([]);
  const [dailyTransactions, setDailyTransactions] = useState([]);

  const [threshold, setThreshold] = useState("10");
  const [thresholdResults, setThresholdResults] = useState([]);
  const [thresholdGenerated, setThresholdGenerated] = useState(false);

  const [customers, setCustomers] = useState([]);
  const [customerSearch, setCustomerSearch] = useState("");
  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [customerHistory, setCustomerHistory] = useState([]);
  const [historyGenerated, setHistoryGenerated] = useState(false);

  const [loading, setLoading] = useState(true);
  const [thresholdLoading, setThresholdLoading] = useState(false);
  const [historyLoading, setHistoryLoading] = useState(false);

  const [errors, setErrors] = useState({
    topAccounts: "",
    failedReasons: "",
    dailyTransactions: "",
    threshold: "",
    history: "",
  });

  useEffect(() => {
    async function loadReports() {
      setLoading(true);

      const results = await Promise.allSettled([
        apiRequest("/api/reports/top-accounts"),
        apiRequest("/api/reports/failed-reasons"),
        apiRequest("/api/reports/daily-transactions"),
        apiRequest("/api/customers"),
      ]);

      if (results[0].status === "fulfilled") {
        setTopAccounts(results[0].value);
      } else {
        setErrors((prev) => ({
          ...prev,
          topAccounts: results[0].reason.message,
        }));
      }

      if (results[1].status === "fulfilled") {
        setFailedReasons(results[1].value);
      } else {
        setErrors((prev) => ({
          ...prev,
          failedReasons: results[1].reason.message,
        }));
      }

      if (results[2].status === "fulfilled") {
        setDailyTransactions(results[2].value);
      } else {
        setErrors((prev) => ({
          ...prev,
          dailyTransactions: results[2].reason.message,
        }));
      }

      if (results[3].status === "fulfilled") {
        setCustomers(results[3].value);
      } else {
        setErrors((prev) => ({
          ...prev,
          history: "Could not load customers. " + results[3].reason.message,
        }));
      }

      setLoading(false);
    }

    loadReports();
  }, []);

  async function generateThresholdReport(event) {
    event.preventDefault();

    const value = Number(threshold);

    if (!Number.isInteger(value) || value < 0) {
      setErrors((prev) => ({
        ...prev,
        threshold: "Please enter a valid non-negative whole number.",
      }));
      return;
    }

    setThresholdLoading(true);
    setThresholdGenerated(false);
    setErrors((prev) => ({ ...prev, threshold: "" }));

    try {
      const data = await apiRequest(
        `/api/reports/accounts-above-threshold?threshold=${value}`
      );

      setThresholdResults(data);
      setThresholdGenerated(true);
    } catch (error) {
      setErrors((prev) => ({ ...prev, threshold: error.message }));
    } finally {
      setThresholdLoading(false);
    }
  }

  const getCustomerId = (customer) =>
    customer.customerId ?? customer.id;

  const getCustomerName = (customer) =>
    customer.fullName ?? customer.name ?? "Unnamed Customer";

  const filteredCustomers = customers.filter((customer) => {
    const search = customerSearch.trim().toLowerCase();

    if (!search) return false;

    return (
      getCustomerName(customer).toLowerCase().includes(search) ||
      (customer.email || "").toLowerCase().includes(search) ||
      (customer.phone || "").toLowerCase().includes(search)
    );
  });

  async function generateCustomerHistory(event) {
    event.preventDefault();

    if (!selectedCustomer) {
      setErrors((prev) => ({
        ...prev,
        history: "Please select a customer first.",
      }));
      return;
    }

    const customerId = getCustomerId(selectedCustomer);

    if (!customerId) {
      setErrors((prev) => ({
        ...prev,
        history: "Customer ID is missing from the selected customer.",
      }));
      return;
    }

    setHistoryLoading(true);
    setHistoryGenerated(false);
    setErrors((prev) => ({ ...prev, history: "" }));

    try {
      const data = await apiRequest(
        `/api/reports/customer/${customerId}/transactions`
      );

      setCustomerHistory(data);
      setHistoryGenerated(true);
    } catch (error) {
      setErrors((prev) => ({ ...prev, history: error.message }));
    } finally {
      setHistoryLoading(false);
    }
  }

  const formatAmount = (amount) =>
    Number(amount || 0).toLocaleString("en-IN", {
      style: "currency",
      currency: "INR",
    });

  const formatDate = (date) =>
    date ? new Date(date).toLocaleString("en-IN") : "-";

  const getTransactionType = (row) =>
    (row.transactionType || row.type || "").toUpperCase();

  const deposits = customerHistory.filter(
    (row) => getTransactionType(row) === "DEPOSIT"
  );

  const withdrawals = customerHistory.filter(
    (row) => getTransactionType(row) === "WITHDRAWAL"
  );

  const transfers = customerHistory.filter(
    (row) => getTransactionType(row) === "TRANSFER"
  );

  return (
    <div style={{ padding: "28px", maxWidth: "1400px" }}>
      <div style={{ marginBottom: "28px" }}>
        <h2 style={{ margin: 0, color: "#172b4d" }}>
          Reports & Analytics
        </h2>

        <p style={{ color: "#758197", marginTop: "7px" }}>
          View banking transaction reports and account activity.
        </p>
      </div>

      {loading && (
        <p style={{ color: "#758197" }}>Loading reports...</p>
      )}

      {/* Report 1 */}
      <section style={sectionStyle}>
        <h3>1. Top 10 Accounts by Transaction Volume</h3>

        <p style={{ color: "#758197", fontSize: "13px" }}>
          Accounts ranked by successful transaction count.
        </p>

        <ErrorMessage message={errors.topAccounts} />

        {!loading && !errors.topAccounts && (
          <DataTable
            rows={topAccounts}
            emptyMessage="No successful account transactions found."
            columns={[
              { label: "Account Number", key: "accountNumber" },
              { label: "Customer Name", key: "customerName" },
              { label: "Transactions", key: "transactionCount" },
            ]}
          />
        )}
      </section>

      {/* Report 2 */}
      <section style={sectionStyle}>
        <h3>2. Failed Transactions by Reason</h3>

        <p style={{ color: "#758197", fontSize: "13px" }}>
          Breakdown of failed transactions by error category and reason.
        </p>

        <ErrorMessage message={errors.failedReasons} />

        {!loading && !errors.failedReasons && (
          <DataTable
            rows={failedReasons}
            emptyMessage="No failed transactions found."
            columns={[
              { label: "Error Category", key: "errorCategory" },
              { label: "Failure Reason", key: "reason" },
              { label: "Count", key: "failureCount" },
            ]}
          />
        )}
      </section>

      {/* Report 3 */}
      <section style={sectionStyle}>
        <h3>3. Daily Transaction Amount by Type</h3>

        <p style={{ color: "#758197", fontSize: "13px" }}>
          Daily successful transaction count and total amount.
        </p>

        <ErrorMessage message={errors.dailyTransactions} />

        {!loading && !errors.dailyTransactions && (
          <DataTable
            rows={dailyTransactions}
            emptyMessage="No daily transaction data found."
            columns={[
              { label: "Date", key: "transactionDate" },
              { label: "Transaction Type", key: "transactionType" },
              { label: "Transaction Count", key: "transactionCount" },
              {
                label: "Total Amount",
                render: (row) => formatAmount(row.totalAmount),
              },
            ]}
          />
        )}
      </section>

      {/* Report 4 */}
      <section style={sectionStyle}>
        <h3>4. Accounts Above Threshold</h3>

        <p style={{ color: "#758197", fontSize: "13px" }}>
          Admin can select a transaction threshold to find accounts
          having more than that number of transactions.
        </p>

        <form
          onSubmit={generateThresholdReport}
          style={{
            display: "flex",
            alignItems: "center",
            gap: "12px",
            flexWrap: "wrap",
            marginTop: "18px",
          }}
        >
          <label htmlFor="threshold">
            Minimum transaction threshold (N):
          </label>

          <input
            id="threshold"
            type="number"
            min="0"
            step="1"
            value={threshold}
            onChange={(event) => setThreshold(event.target.value)}
            style={inputStyle}
            required
          />

          <button
            type="submit"
            style={buttonStyle}
            disabled={thresholdLoading}
          >
            {thresholdLoading ? "Generating..." : "Generate Report"}
          </button>
        </form>

        <ErrorMessage message={errors.threshold} />

        {thresholdGenerated && (
          <>
            <p style={{ marginTop: "18px", color: "#172b4d" }}>
              Accounts with more than <strong>{threshold}</strong>{" "}
              transactions: <strong>{thresholdResults.length}</strong>
            </p>

            <DataTable
              rows={thresholdResults}
              emptyMessage={`No accounts found with more than ${threshold} transactions.`}
              columns={[
                { label: "Account Number", key: "accountNumber" },
                { label: "Customer Name", key: "customerName" },
                { label: "Transaction Count", key: "transactionCount" },
              ]}
            />
          </>
        )}
      </section>

      {/* Report 5 */}
      <section style={sectionStyle}>
        <h3>5. Customer Transaction History</h3>

        <p style={{ color: "#758197", fontSize: "13px" }}>
          Search for a customer by name, email or phone number
          to view transactions across all their accounts.
        </p>

        {/* Customer Search */}
        <div className="report-history-search">
          <label htmlFor="customerSearch">
            Search Customer
          </label>

          <input
            id="customerSearch"
            type="text"
            value={customerSearch}
            onChange={(event) => {
              setCustomerSearch(event.target.value);
              setSelectedCustomer(null);
              setHistoryGenerated(false);
              setCustomerHistory([]);
              setErrors((prev) => ({ ...prev, history: "" }));
            }}
            placeholder="Enter name, email or phone"
          />

          {/* Search Results */}
          {customerSearch.trim() && !selectedCustomer && (
            <div className="report-customer-results">
              {filteredCustomers.length > 0 ? (
                filteredCustomers.map((customer) => (
                  <button
                    key={getCustomerId(customer)}
                    type="button"
                    className="report-customer-option"
                    onClick={() => {
                      setSelectedCustomer(customer);
                      setCustomerSearch(getCustomerName(customer));
                      setHistoryGenerated(false);
                      setCustomerHistory([]);
                      setErrors((prev) => ({ ...prev, history: "" }));
                    }}
                  >
                    <strong>{getCustomerName(customer)}</strong>

                    <span>
                      {customer.email || "No email"} ·{" "}
                      {customer.phone || "No phone"}
                    </span>
                  </button>
                ))
              ) : (
                <p className="report-customer-empty">
                  No matching customers found.
                </p>
              )}
            </div>
          )}

          {/* Selected Customer */}
          {selectedCustomer && (
            <div className="report-selected-customer">
              <div>
                <strong>{getCustomerName(selectedCustomer)}</strong>

                <p>
                  {selectedCustomer.email || "No email"} ·{" "}
                  {selectedCustomer.phone || "No phone"}
                </p>
              </div>

              <button
                type="button"
                className="report-change-customer"
                onClick={() => {
                  setSelectedCustomer(null);
                  setCustomerSearch("");
                  setCustomerHistory([]);
                  setHistoryGenerated(false);
                  setErrors((prev) => ({ ...prev, history: "" }));
                }}
              >
                Change Customer
              </button>
            </div>
          )}

          {/* View History Button */}
          <button
            type="button"
            className="report-history-button"
            onClick={generateCustomerHistory}
            disabled={!selectedCustomer || historyLoading}
          >
            {historyLoading
              ? "Loading History..."
              : "View Transaction History"}
          </button>
        </div>

        <ErrorMessage message={errors.history} />

        {/* Transaction History */}
        {historyGenerated && (
          <>
            {/* Summary */}
            <div className="report-history-summary">
              <strong>Transaction Summary</strong>

              <p>
                Total Transactions: {customerHistory.length}
                {" · "}Deposits: {deposits.length}
                {" · "}Withdrawals: {withdrawals.length}
                {" · "}Transfers: {transfers.length}
              </p>
            </div>

            {/* Deposits */}
            <div className="report-history-group">
              <h4 style={{ color: "#166534" }}>
                1. Deposits ({deposits.length})
              </h4>

              <p>
                Shows only the destination account where money was deposited.
              </p>

              <DataTable
                className="report-table-wrapper"
                rows={deposits}
                emptyMessage="No deposit transactions found."
                columns={[
                  {
                    label: "Destination Account",
                    key: "destinationAccountNumber",
                  },
                  {
                    label: "Amount",
                    render: (row) => formatAmount(row.amount),
                  },
                  { label: "Status", key: "status" },
                  {
                    label: "Date & Time",
                    render: (row) => formatDate(row.createdAt),
                  },
                ]}
              />
            </div>

            {/* Withdrawals */}
            <div className="report-history-group">
              <h4 style={{ color: "#b45309" }}>
                2. Withdrawals ({withdrawals.length})
              </h4>

              <p>
                Shows only the source account from which money was withdrawn.
              </p>

              <DataTable
                className="report-table-wrapper"
                rows={withdrawals}
                emptyMessage="No withdrawal transactions found."
                columns={[
                  {
                    label: "Source Account",
                    key: "sourceAccountNumber",
                  },
                  {
                    label: "Amount",
                    render: (row) => formatAmount(row.amount),
                  },
                  { label: "Status", key: "status" },
                  {
                    label: "Date & Time",
                    render: (row) => formatDate(row.createdAt),
                  },
                ]}
              />
            </div>

            {/* Transfers */}
            <div className="report-history-group">
              <h4 style={{ color: "#1d4ed8" }}>
                3. Transfers ({transfers.length})
              </h4>

              <p>
                Shows both the source and destination accounts for each transfer.
              </p>

              <DataTable
                className="report-table-wrapper"
                rows={transfers}
                emptyMessage="No transfer transactions found."
                columns={[
                  { label: "From Account", key: "sourceAccountNumber" },
                  { label: "To Account", key: "destinationAccountNumber" },
                  {
                    label: "Amount",
                    render: (row) => formatAmount(row.amount),
                  },
                  { label: "Status", key: "status" },
                  {
                    label: "Date & Time",
                    render: (row) => formatDate(row.createdAt),
                  },
                ]}
              />
            </div>
          </>
        )}
      </section>
    </div>
  );
}

export default Reports;
