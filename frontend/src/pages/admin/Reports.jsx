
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
  width: "180px",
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

function DataTable({ columns, rows, emptyMessage }) {
  if (!rows || rows.length === 0) {
    return (
      <p style={{ color: "#758197", marginTop: "16px" }}>
        {emptyMessage || "No records found."}
      </p>
    );
  }

  return (
    <div style={{ overflowX: "auto" }}>
      <table style={tableStyle}>
        <thead>
          <tr style={{ background: "#f7f8fc" }}>
            {columns.map((column) => (
              <th key={column.label} style={cellStyle}>
                {column.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row, index) => (
            <tr key={row.transactionId || row.accountId || index}>
              {columns.map((column) => (
                <td key={column.label} style={cellStyle}>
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
    <p style={{ color: "#dc2626", marginTop: "12px" }}>{message}</p>
  ) : null;
}

function Reports() {
  const [topAccounts, setTopAccounts] = useState([]);
  const [failedReasons, setFailedReasons] = useState([]);
  const [dailyTransactions, setDailyTransactions] = useState([]);

  const [threshold, setThreshold] = useState("10");
  const [thresholdResults, setThresholdResults] = useState([]);
  const [thresholdGenerated, setThresholdGenerated] = useState(false);

  const [customerId, setCustomerId] = useState("");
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

  async function generateCustomerHistory(event) {
    event.preventDefault();

    const value = Number(customerId);

    if (!Number.isInteger(value) || value <= 0) {
      setErrors((prev) => ({
        ...prev,
        history: "Please enter a valid Customer ID.",
      }));
      return;
    }

    setHistoryLoading(true);
    setHistoryGenerated(false);
    setErrors((prev) => ({ ...prev, history: "" }));

    try {
      const data = await apiRequest(
        `/api/reports/customer/${value}/transactions`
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

  return (
    <div style={{ padding: "28px", maxWidth: "1400px" }}>
      <div style={{ marginBottom: "28px" }}>
        <h2 style={{ margin: 0, color: "#172b4d" }}>Reports & Analytics</h2>
        <p style={{ color: "#758197", marginTop: "7px" }}>
          View banking transaction reports and account activity.
        </p>
      </div>

      {loading && (
        <p style={{ color: "#758197" }}>Loading reports...</p>
      )}

      {/* Report 1: Top 10 Accounts */}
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

      {/* Report 2: Failed Transactions */}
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

      {/* Report 3: Daily Transaction Amount */}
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

      {/* Report 4: Accounts Above Threshold */}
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

      {/* Report 5: Customer Transaction History */}
      <section style={sectionStyle}>
        <h3>5. Customer Transaction History</h3>
        <p style={{ color: "#758197", fontSize: "13px" }}>
          View all transactions associated with a customer's accounts.
        </p>

        <form
          onSubmit={generateCustomerHistory}
          style={{
            display: "flex",
            alignItems: "center",
            gap: "12px",
            flexWrap: "wrap",
            marginTop: "18px",
          }}
        >
          <label htmlFor="customerId">Customer ID:</label>

          <input
            id="customerId"
            type="number"
            min="1"
            step="1"
            value={customerId}
            onChange={(event) => setCustomerId(event.target.value)}
            placeholder="Enter Customer ID"
            style={inputStyle}
            required
          />

          <button
            type="submit"
            style={buttonStyle}
            disabled={historyLoading}
          >
            {historyLoading ? "Loading..." : "View History"}
          </button>
        </form>

        <ErrorMessage message={errors.history} />

        {historyGenerated && (
          <>
            <p style={{ marginTop: "18px", color: "#172b4d" }}>
              Total transactions: <strong>{customerHistory.length}</strong>
            </p>

            <DataTable
              rows={customerHistory.slice(0, 50)}
              emptyMessage="No transactions found for this customer."
              columns={[
                { label: "Transaction ID", key: "transactionId" },
                { label: "Type", key: "transactionType" },
                {
                  label: "Amount",
                  render: (row) => formatAmount(row.amount),
                },
                { label: "Status", key: "status" },
                { label: "Source Account", key: "sourceAccountNumber" },
                {
                  label: "Destination Account",
                  key: "destinationAccountNumber",
                },
                {
                  label: "Date & Time",
                  render: (row) => formatDate(row.createdAt),
                },
              ]}
            />

            {customerHistory.length > 50 && (
              <p style={{ color: "#758197", fontSize: "12px" }}>
                Showing first 50 of {customerHistory.length} records.
                The backend currently returns the complete history.
              </p>
            )}
          </>
        )}
      </section>
    </div>
  );
}

export default Reports;
