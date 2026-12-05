
import { useEffect, useMemo, useRef, useState } from "react";
import { apiRequest } from "../../services/api";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Line,
  LineChart,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";

const PAGE_SIZES = [10, 20, 50];

const REPORTS = [
  { id: 1, title: "Top 10 Accounts", description: "Accounts ranked by transaction volume." },
  { id: 2, title: "Failed Transactions", description: "Failures grouped by category and reason." },
  { id: 3, title: "Daily Transaction Trends", description: "Daily successful transaction activity." },
  { id: 4, title: "Accounts Above Threshold", description: "Find accounts exceeding a transaction threshold." },
  { id: 5, title: "Customer Transaction History", description: "View deposits, withdrawals and transfers by customer." },
];

const COLORS = ["#183153", "#2563eb", "#0d9488", "#d97706", "#7c3aed", "#dc2626", "#0891b2"];

const sectionStyle = {
  background: "#ffffff",
  border: "1px solid #e5e7eb",
  borderRadius: "12px",
  padding: "22px",
  marginBottom: "20px",
};

const inputStyle = {
  padding: "10px 12px",
  border: "1px solid #d1d5db",
  borderRadius: "7px",
  outline: "none",
  width: "220px",
  maxWidth: "100%",
};

const primaryButtonStyle = {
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
  whiteSpace: "nowrap",
};

function getPageData(response) {
  return {
    content: response?.content || [],
    totalElements: Number(response?.totalElements || 0),
    totalPages: Number(response?.totalPages || 0),
    number: Number(response?.number || 0),
    size: Number(response?.size || 10),
  };
}

function formatAmount(amount) {
  return Number(amount || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  });
}

function formatDate(date) {
  if (!date) return "-";

  const parsedDate = new Date(date);

  return Number.isNaN(parsedDate.getTime())
    ? date
    : parsedDate.toLocaleString("en-IN");
}

function DataTable({ columns, rows, emptyMessage = "No records found." }) {
  if (!rows || rows.length === 0) {
    return (
      <p style={{ color: "#758197", marginTop: "16px" }}>
        {emptyMessage}
      </p>
    );
  }

  return (
    <div style={{ overflowX: "auto", width: "100%" }}>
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
            <tr key={row.transactionId || row.accountId || `${index}`}>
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

function Pagination({ page, pageSize, totalElements, totalPages, onPageChange, onPageSizeChange }) {
  const start = totalElements === 0 ? 0 : page * pageSize + 1;
  const end = Math.min((page + 1) * pageSize, totalElements);

  return (
    <div
      style={{
        display: "flex",
        alignItems: "center",
        justifyContent: "space-between",
        gap: "12px",
        flexWrap: "wrap",
        marginTop: "18px",
      }}
    >
      <span style={{ color: "#758197", fontSize: "13px" }}>
        Showing {start}–{end} of {totalElements}
      </span>

      <div style={{ display: "flex", alignItems: "center", gap: "8px", flexWrap: "wrap" }}>
        <label style={{ fontSize: "13px", color: "#475569" }}>
          Rows:
          <select
            value={pageSize}
            onChange={(event) => onPageSizeChange(Number(event.target.value))}
            style={{ ...inputStyle, width: "75px", marginLeft: "7px", padding: "7px" }}
          >
            {PAGE_SIZES.map((size) => (
              <option key={size} value={size}>{size}</option>
            ))}
          </select>
        </label>

        <button
          type="button"
          onClick={() => onPageChange(page - 1)}
          disabled={page <= 0}
          style={{
            ...primaryButtonStyle,
            padding: "8px 12px",
            opacity: page <= 0 ? 0.45 : 1,
            cursor: page <= 0 ? "not-allowed" : "pointer",
          }}
        >
          Previous
        </button>

        <span style={{ color: "#475569", fontSize: "13px" }}>
          Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
        </span>

        <button
          type="button"
          onClick={() => onPageChange(page + 1)}
          disabled={page + 1 >= totalPages}
          style={{
            ...primaryButtonStyle,
            padding: "8px 12px",
            opacity: page + 1 >= totalPages ? 0.45 : 1,
            cursor: page + 1 >= totalPages ? "not-allowed" : "pointer",
          }}
        >
          Next
        </button>
      </div>
    </div>
  );
}

function SummaryCard({ label, value, color = "#183153" }) {
  return (
    <div
      style={{
        background: "#f8fafc",
        border: "1px solid #e5e7eb",
        borderRadius: "10px",
        padding: "17px",
        minWidth: "150px",
        flex: "1 1 150px",
      }}
    >
      <p style={{ margin: 0, color: "#758197", fontSize: "13px" }}>{label}</p>
      <h3 style={{ margin: "9px 0 0", color, fontSize: "22px" }}>{value}</h3>
    </div>
  );
}

function ChartContainer({ children, height = 300 }) {
  return (
    <div style={{ width: "100%", height, marginTop: "18px" }}>
      {children}
    </div>
  );
}

function Reports() {
  const contentRef = useRef(null);

  const [selectedReport, setSelectedReport] = useState(1);

  const [topAccounts, setTopAccounts] = useState([]);
  const [failedReasons, setFailedReasons] = useState([]);
  const [dailyChartData, setDailyChartData] = useState([]);

  const [dailyPage, setDailyPage] = useState(getPageData(null));
  const [dailyPageNumber, setDailyPageNumber] = useState(0);
  const [dailyPageSize, setDailyPageSize] = useState(10);

  const [threshold, setThreshold] = useState("10");
  const [thresholdApplied, setThresholdApplied] = useState(null);
  const [thresholdGenerated, setThresholdGenerated] = useState(false);
  const [thresholdPage, setThresholdPage] = useState(getPageData(null));
  const [thresholdPageNumber, setThresholdPageNumber] = useState(0);
  const [thresholdPageSize, setThresholdPageSize] = useState(10);
  const [thresholdLoading, setThresholdLoading] = useState(false);

  const [customers, setCustomers] = useState([]);
  const [customerSearch, setCustomerSearch] = useState("");
  const [customerLoading, setCustomerLoading] = useState(false);
  const [showCustomerOptions, setShowCustomerOptions] = useState(false);
  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [historyGenerated, setHistoryGenerated] = useState(false);
  const [historyLoading, setHistoryLoading] = useState(false);

  const [historyPageSize, setHistoryPageSize] = useState(10);

  const [depositPageNumber, setDepositPageNumber] = useState(0);
  const [withdrawalPageNumber, setWithdrawalPageNumber] = useState(0);
  const [transferPageNumber, setTransferPageNumber] = useState(0);

  const [depositPage, setDepositPage] = useState(getPageData(null));
  const [withdrawalPage, setWithdrawalPage] = useState(getPageData(null));
  const [transferPage, setTransferPage] = useState(getPageData(null));

  const [loading, setLoading] = useState(true);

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
        setTopAccounts(Array.isArray(results[0].value) ? results[0].value : []);
      } else {
        setErrors((prev) => ({ ...prev, topAccounts: results[0].reason?.message || "Could not load top accounts." }));
      }

      if (results[1].status === "fulfilled") {
        setFailedReasons(Array.isArray(results[1].value) ? results[1].value : []);
      } else {
        setErrors((prev) => ({ ...prev, failedReasons: results[1].reason?.message || "Could not load failed transaction data." }));
      }

      if (results[2].status === "fulfilled") {
        setDailyChartData(Array.isArray(results[2].value) ? results[2].value : []);
      } else {
        setErrors((prev) => ({ ...prev, dailyTransactions: results[2].reason?.message || "Could not load daily transaction data." }));
      }

      if (results[3].status === "fulfilled") {
        setCustomers(Array.isArray(results[3].value) ? results[3].value : []);
      } else {
        setErrors((prev) => ({ ...prev, history: `Could not load customers. ${results[3].reason?.message || ""}` }));
      }

      setLoading(false);
    }

    loadReports();
  }, []);

  useEffect(() => {
    async function loadDailyPage() {
      try {
        const response = await apiRequest(
          `/api/reports/daily-transactions/page?page=${dailyPageNumber}&size=${dailyPageSize}`
        );
        setDailyPage(getPageData(response));
        setErrors((prev) => ({ ...prev, dailyTransactions: "" }));
      } catch (error) {
        setErrors((prev) => ({
          ...prev,
          dailyTransactions: error.message || "Could not load daily transaction records.",
        }));
      }
    }

    loadDailyPage();
  }, [dailyPageNumber, dailyPageSize]);

  useEffect(() => {
    if (!thresholdGenerated || thresholdApplied === null) return;

    async function loadThresholdPage() {
      setThresholdLoading(true);

      try {
        const response = await apiRequest(
          `/api/reports/accounts-above-threshold/page?threshold=${thresholdApplied}&page=${thresholdPageNumber}&size=${thresholdPageSize}`
        );
        setThresholdPage(getPageData(response));
        setErrors((prev) => ({ ...prev, threshold: "" }));
      } catch (error) {
        setErrors((prev) => ({
          ...prev,
          threshold: error.message || "Could not load threshold report.",
        }));
      } finally {
        setThresholdLoading(false);
      }
    }

    loadThresholdPage();
  }, [thresholdGenerated, thresholdApplied, thresholdPageNumber, thresholdPageSize]);

  const getCustomerId = (customer) => customer?.customerId ?? customer?.id;

  const getCustomerName = (customer) =>
    customer?.fullName ?? customer?.name ?? "Unnamed Customer";

//   const filteredCustomers = useMemo(() => {
//     const search = customerSearch.trim().toLowerCase();
//
//     if (!search || selectedCustomer) return [];
//
//     return customers.filter((customer) =>
//       getCustomerName(customer).toLowerCase().includes(search) ||
//       (customer.email || "").toLowerCase().includes(search) ||
//       (customer.phone || "").toLowerCase().includes(search) ||
//       String(getCustomerId(customer) || "").includes(search)
//     );
//   }, [customers, customerSearch, selectedCustomer]);
useEffect(() => {
  if (selectedReport !== 5 || !showCustomerOptions) return;

  async function loadCustomers() {
    setCustomerLoading(true);

    try {
      const data = await apiRequest(
        `/api/customers/page?page=0&size=50&search=${encodeURIComponent(customerSearch)}`
      );

      setCustomers(data.content || []);
    } catch (error) {
      setCustomers([]);
      setErrors((prev) => ({
        ...prev,
        history: error.message || "Could not load customers.",
      }));
    } finally {
      setCustomerLoading(false);
    }
  }

  loadCustomers();
}, [customerSearch, showCustomerOptions, selectedReport]);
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

    setThresholdApplied(value);
    setThresholdPageNumber(0);
    setThresholdGenerated(true);
    setErrors((prev) => ({ ...prev, threshold: "" }));
  }
  function handleCustomerSelect(customer) {
    setSelectedCustomer(customer);

    setCustomerSearch(
      `${customer.fullName} | ${customer.email || "No email"} | ID: ${customer.customerId}`
    );

    setShowCustomerOptions(false);
    setHistoryGenerated(false);

    setDepositPageNumber(0);
    setWithdrawalPageNumber(0);
    setTransferPageNumber(0);

    setDepositPage(getPageData(null));
    setWithdrawalPage(getPageData(null));
    setTransferPage(getPageData(null));

    setErrors((prev) => ({ ...prev, history: "" }));
  }

  async function generateCustomerHistory(event) {
    event.preventDefault();

    if (!selectedCustomer) {
      setErrors((prev) => ({ ...prev, history: "Please select a customer first." }));
      return;
    }

    const customerId = getCustomerId(selectedCustomer);

    if (!customerId) {
      setErrors((prev) => ({ ...prev, history: "Customer ID is missing from the selected customer." }));
      return;
    }

    setHistoryGenerated(true);
    setDepositPageNumber(0);
    setWithdrawalPageNumber(0);
    setTransferPageNumber(0);
    setErrors((prev) => ({ ...prev, history: "" }));
  }

  useEffect(() => {
    if (!historyGenerated || !selectedCustomer) return;

    const customerId = getCustomerId(selectedCustomer);

    async function loadCustomerHistory() {
      setHistoryLoading(true);

      const requests = await Promise.allSettled([
        apiRequest(`/api/reports/customer/${customerId}/transactions/page?type=DEPOSIT&page=${depositPageNumber}&size=${historyPageSize}`),
        apiRequest(`/api/reports/customer/${customerId}/transactions/page?type=WITHDRAWAL&page=${withdrawalPageNumber}&size=${historyPageSize}`),
        apiRequest(`/api/reports/customer/${customerId}/transactions/page?type=TRANSFER&page=${transferPageNumber}&size=${historyPageSize}`),
      ]);

      let hasError = false;

      if (requests[0].status === "fulfilled") {
        setDepositPage(getPageData(requests[0].value));
      } else {
        hasError = true;
      }

      if (requests[1].status === "fulfilled") {
        setWithdrawalPage(getPageData(requests[1].value));
      } else {
        hasError = true;
      }

      if (requests[2].status === "fulfilled") {
        setTransferPage(getPageData(requests[2].value));
      } else {
        hasError = true;
      }

      setErrors((prev) => ({
        ...prev,
        history: hasError
          ? "Some transaction history records could not be loaded. Please try again."
          : "",
      }));

      setHistoryLoading(false);
    }

    loadCustomerHistory();
  }, [
    historyGenerated,
    selectedCustomer,
    depositPageNumber,
    withdrawalPageNumber,
    transferPageNumber,
    historyPageSize,
  ]);

  function selectReport(reportId) {
    setSelectedReport(reportId);

    requestAnimationFrame(() => {
      contentRef.current?.scrollIntoView({
        behavior: "smooth",
        block: "start",
      });
    });
  }

  const dailyChartRows = useMemo(() => {
    const grouped = {};

    dailyChartData.forEach((row) => {
      const date = String(row.transactionDate || "").slice(0, 10);
      if (!date) return;

      if (!grouped[date]) {
        grouped[date] = {
          date,
          DEPOSIT: 0,
          WITHDRAWAL: 0,
          TRANSFER: 0,
        };
      }

      const type = String(row.transactionType || "").toUpperCase();

      if (Object.prototype.hasOwnProperty.call(grouped[date], type)) {
        grouped[date][type] += Number(row.totalAmount || 0);
      }
    });

    return Object.values(grouped).sort((a, b) => a.date.localeCompare(b.date));
  }, [dailyChartData]);

  const failedChartRows = useMemo(() => {
    const grouped = {};

    failedReasons.forEach((row) => {
      const category = row.errorCategory || "OTHER";
      grouped[category] = (grouped[category] || 0) + Number(row.failureCount || 0);
    });

    return Object.entries(grouped).map(([name, value]) => ({ name, value }));
  }, [failedReasons]);

  const formatCustomerOption = (customer) => (
    <span>
      <strong>{getCustomerName(customer)}</strong>
      <span style={{ display: "block", color: "#758197", fontSize: "12px", marginTop: "4px" }}>
        {customer.email || "No email"} · {customer.phone || "No phone"}
      </span>
    </span>
  );

  const reportTitle = REPORTS.find((report) => report.id === selectedReport)?.title;

  return (
    <div style={{ padding: "28px", maxWidth: "1500px" }}>
      <div style={{ marginBottom: "26px" }}>
        <h2 style={{ margin: 0, color: "#172b4d" }}>Reports & Analytics</h2>
        <p style={{ color: "#758197", marginTop: "7px" }}>
          View banking transaction reports and account activity.
        </p>
      </div>

      {loading && <p style={{ color: "#758197" }}>Loading reports...</p>}

      <div
        style={{
          display: "grid",
          gridTemplateColumns: "minmax(0, 1fr) 255px",
          gap: "22px",
          alignItems: "start",
        }}
      >
        <main ref={contentRef} style={{ minWidth: 0, scrollMarginTop: "24px" }}>
          <div style={sectionStyle}>
            <h3 style={{ margin: 0, color: "#172b4d" }}>{reportTitle}</h3>
            <p style={{ margin: "7px 0 0", color: "#758197", fontSize: "13px" }}>
              {REPORTS.find((report) => report.id === selectedReport)?.description}
            </p>
          </div>

          {selectedReport === 1 && (
            <section style={sectionStyle}>
              <h3 style={{ marginTop: 0, color: "#172b4d" }}>Top 10 Accounts by Transaction Volume</h3>
              <ErrorMessage message={errors.topAccounts} />

              {!loading && !errors.topAccounts && (
                <>
<ChartContainer height={400}>
  <ResponsiveContainer width="100%" height="100%">
    <BarChart
      data={topAccounts}
      layout="vertical"
      margin={{ top: 10, right: 30, left: 20, bottom: 10 }}
    >
      <CartesianGrid strokeDasharray="3 3" />
      <XAxis type="number" />
      <YAxis
        type="category"
        dataKey="accountNumber"
        width={190}
        tick={{ fontSize: 12 }}
      />
      <Tooltip />
      <Bar
        dataKey="transactionCount"
        name="Transactions"
        fill="#183153"
        radius={[0, 5, 5, 0]}
      />
    </BarChart>
  </ResponsiveContainer>
</ChartContainer>

                  <h4 style={{ marginBottom: "8px", color: "#172b4d" }}>Account Details</h4>
                  <DataTable
                    rows={topAccounts}
                    emptyMessage="No successful account transactions found."
                    columns={[
                      { label: "Account Number", key: "accountNumber" },
                      { label: "Customer Name", key: "customerName" },
                      { label: "Transactions", key: "transactionCount" },
                    ]}
                  />
                </>
              )}
            </section>
          )}

          {selectedReport === 2 && (
            <section style={sectionStyle}>
              <h3 style={{ marginTop: 0, color: "#172b4d" }}>Failed Transactions by Category</h3>
              <ErrorMessage message={errors.failedReasons} />

              {!loading && !errors.failedReasons && (
                <>
                  {failedChartRows.length > 0 && (
                    <ChartContainer>
                      <ResponsiveContainer width="100%" height="100%">
                        <PieChart>
 <Pie
   data={failedChartRows}
   dataKey="value"
   nameKey="name"
   cx="50%"
   cy="50%"
   outerRadius={105}
   label={false}
   labelLine={false}
 >
                            {failedChartRows.map((entry, index) => (
                              <Cell key={entry.name} fill={COLORS[index % COLORS.length]} />
                            ))}
                          </Pie>
                          <Tooltip />
                          <Legend />
                        </PieChart>
                      </ResponsiveContainer>
                    </ChartContainer>
                  )}

                  <h4 style={{ marginBottom: "8px", color: "#172b4d" }}>Failure Details</h4>
                  <DataTable
                    rows={failedReasons}
                    emptyMessage="No failed transactions found."
                    columns={[
                      { label: "Error Category", key: "errorCategory" },
                      { label: "Failure Reason", key: "reason" },
                      { label: "Count", key: "failureCount" },
                    ]}
                  />
                </>
              )}
            </section>
          )}

          {selectedReport === 3 && (
            <section style={sectionStyle}>
              <h3 style={{ marginTop: 0, color: "#172b4d" }}>Daily Transaction Amount by Type</h3>
              <ErrorMessage message={errors.dailyTransactions} />

              {!loading && !errors.dailyTransactions && (
                <>
                  <ChartContainer height={330}>
                    <ResponsiveContainer width="100%" height="100%">
                      <LineChart data={dailyChartRows} margin={{ top: 10, right: 20, left: 15, bottom: 10 }}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="date" />
                        <YAxis />
                        <Tooltip formatter={(value) => formatAmount(value)} />
                        <Legend />
                        <Line type="monotone" dataKey="DEPOSIT" name="Deposits" stroke="#0d9488" strokeWidth={2} />
                        <Line type="monotone" dataKey="WITHDRAWAL" name="Withdrawals" stroke="#d97706" strokeWidth={2} />
                        <Line type="monotone" dataKey="TRANSFER" name="Transfers" stroke="#2563eb" strokeWidth={2} />
                      </LineChart>
                    </ResponsiveContainer>
                  </ChartContainer>

                  <h4 style={{ marginBottom: "8px", color: "#172b4d" }}>Daily Transaction Records</h4>
                  {dailyPage.totalElements > 0 && (
                    <div style={{ display: "flex", gap: "12px", flexWrap: "wrap", marginTop: "12px" }}>
                      <SummaryCard label="Daily Records" value={dailyPage.totalElements} />
                      <SummaryCard label="Current Page" value={`${dailyPage.number + 1} / ${dailyPage.totalPages}`} />
                    </div>
                  )}

                  <DataTable
                    rows={dailyPage.content}
                    emptyMessage="No daily transaction data found."
                    columns={[
                      { label: "Date", key: "transactionDate" },
                      { label: "Transaction Type", key: "transactionType" },
                      { label: "Transaction Count", key: "transactionCount" },
                      { label: "Total Amount", render: (row) => formatAmount(row.totalAmount) },
                    ]}
                  />

                  <Pagination
                    page={dailyPageNumber}
                    pageSize={dailyPageSize}
                    totalElements={dailyPage.totalElements}
                    totalPages={dailyPage.totalPages}
                    onPageChange={setDailyPageNumber}
                    onPageSizeChange={(size) => {
                      setDailyPageSize(size);
                      setDailyPageNumber(0);
                    }}
                  />
                </>
              )}
            </section>
          )}

          {selectedReport === 4 && (
            <section style={sectionStyle}>
              <h3 style={{ marginTop: 0, color: "#172b4d" }}>Accounts Above Threshold</h3>
              <p style={{ color: "#758197", fontSize: "13px" }}>
                Find accounts having more than a selected number of transactions.
              </p>

              <form
                onSubmit={generateThresholdReport}
                style={{ display: "flex", alignItems: "center", gap: "12px", flexWrap: "wrap", marginTop: "18px" }}
              >
                <label htmlFor="threshold">Minimum transaction threshold (N):</label>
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
                <button type="submit" style={primaryButtonStyle} disabled={thresholdLoading}>
                  {thresholdLoading ? "Loading..." : "Generate Report"}
                </button>
              </form>

              <ErrorMessage message={errors.threshold} />

              {thresholdGenerated && (
                <>
                  <div style={{ display: "flex", gap: "12px", flexWrap: "wrap", marginTop: "20px" }}>
                    <SummaryCard label="Matching Accounts" value={thresholdPage.totalElements} />
                    <SummaryCard label="Transaction Threshold" value={`More than ${thresholdApplied}`} />
                  </div>

                  <h4 style={{ color: "#172b4d", marginBottom: "8px" }}>Matching Account Records</h4>
                  {thresholdLoading ? (
                    <p style={{ color: "#758197" }}>Loading account records...</p>
                  ) : (
                    <>
                      <DataTable
                        rows={thresholdPage.content}
                        emptyMessage={`No accounts found with more than ${thresholdApplied} transactions.`}
                        columns={[
                          { label: "Account Number", key: "accountNumber" },
                          { label: "Customer Name", key: "customerName" },
                          { label: "Transaction Count", key: "transactionCount" },
                        ]}
                      />

                      <Pagination
                        page={thresholdPageNumber}
                        pageSize={thresholdPageSize}
                        totalElements={thresholdPage.totalElements}
                        totalPages={thresholdPage.totalPages}
                        onPageChange={setThresholdPageNumber}
                        onPageSizeChange={(size) => {
                          setThresholdPageSize(size);
                          setThresholdPageNumber(0);
                        }}
                      />
                    </>
                  )}
                </>
              )}
            </section>
          )}

          {selectedReport === 5 && (
            <section style={sectionStyle}>
              <h3 style={{ marginTop: 0, color: "#172b4d" }}>Customer Transaction History</h3>
              <p style={{ color: "#758197", fontSize: "13px" }}>
                Search customers by name, email, phone or customer ID.
              </p>

<div style={{ position: "relative", maxWidth: "480px", marginTop: "18px" }}>
  <label
    htmlFor="customerSearch"
    style={{ display: "block", marginBottom: "8px", fontWeight: "600" }}
  >
    Select Customer
  </label>

  <input
    id="customerSearch"
    type="text"
    placeholder="Search customer by name, email or ID..."
    value={customerSearch}
    onChange={(event) => {
      setCustomerSearch(event.target.value);
      setSelectedCustomer(null);
      setHistoryGenerated(false);
      setShowCustomerOptions(true);

      setDepositPage(getPageData(null));
      setWithdrawalPage(getPageData(null));
      setTransferPage(getPageData(null));

      setErrors((prev) => ({ ...prev, history: "" }));
    }}
    onFocus={() => setShowCustomerOptions(true)}
    autoComplete="off"
    style={{ ...inputStyle, width: "100%" }}
  />

  {showCustomerOptions && (
    <div
      style={{
        position: "absolute",
        top: "100%",
        left: 0,
        right: 0,
        maxHeight: "220px",
        overflowY: "auto",
        background: "white",
        border: "1px solid #d1d5db",
        borderRadius: "6px",
        zIndex: 1000,
        boxShadow: "0 4px 10px rgba(0,0,0,0.12)",
      }}
    >
      {customerLoading ? (
        <div style={{ padding: "12px" }}>Loading customers...</div>
      ) : customers.length === 0 ? (
        <div style={{ padding: "12px" }}>No customers found.</div>
      ) : (
        customers.map((customer) => (
          <div
            key={customer.customerId}
            onClick={() => handleCustomerSelect(customer)}
            style={{
              padding: "10px 12px",
              cursor: "pointer",
              borderBottom: "1px solid #eee",
              background:
                selectedCustomer?.customerId === customer.customerId
                  ? "#eef4ff"
                  : "white",
            }}
            onMouseEnter={(event) => {
              event.currentTarget.style.background = "#eef4ff";
            }}
            onMouseLeave={(event) => {
              event.currentTarget.style.background = "white";
            }}
          >
            <div style={{ fontWeight: 600 }}>{customer.fullName}</div>

            <div style={{ fontSize: "12px", color: "#64748b" }}>
              {customer.email || "No email"} | ID: {customer.customerId}
            </div>
          </div>
        ))
      )}
    </div>
  )}
</div>

              {selectedCustomer && (
                <div
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    gap: "12px",
                    flexWrap: "wrap",
                    padding: "14px",
                    marginTop: "16px",
                    background: "#f8fafc",
                    border: "1px solid #e5e7eb",
                    borderRadius: "9px",
                  }}
                >
                  <div>
                    <strong>{getCustomerName(selectedCustomer)}</strong>
                    <p style={{ margin: "5px 0 0", color: "#758197", fontSize: "13px" }}>
                      {selectedCustomer.email || "No email"} · {selectedCustomer.phone || "No phone"}
                    </p>
                  </div>

                  <button
                    type="button"
                    onClick={() => {
                      setSelectedCustomer(null);
                      setShowCustomerOptions(true);
                      setCustomerSearch("");
                      setHistoryGenerated(false);
                      setDepositPage(getPageData(null));
                      setWithdrawalPage(getPageData(null));
                      setTransferPage(getPageData(null));
                    }}
                    style={{ ...primaryButtonStyle, background: "#64748b" }}
                  >
                    Change Customer
                  </button>
                </div>
              )}

              <div style={{ display: "flex", gap: "12px", alignItems: "center", flexWrap: "wrap", marginTop: "16px" }}>
                <button
                  type="button"
                  style={primaryButtonStyle}
                  onClick={generateCustomerHistory}
                  disabled={!selectedCustomer || historyLoading}
                >
                  {historyLoading ? "Loading History..." : "View Transaction History"}
                </button>
              </div>

              <ErrorMessage message={errors.history} />

              {historyGenerated && (
                <>
                  <div style={{ display: "flex", gap: "12px", flexWrap: "wrap", marginTop: "22px" }}>
                    <SummaryCard label="Deposit Records" value={depositPage.totalElements} color="#15803d" />
                    <SummaryCard label="Withdrawal Records" value={withdrawalPage.totalElements} color="#b45309" />
                    <SummaryCard label="Transfer Records" value={transferPage.totalElements} color="#1d4ed8" />
                    <SummaryCard
                      label="Total Transactions"
                      value={depositPage.totalElements + withdrawalPage.totalElements + transferPage.totalElements}
                    />
                  </div>

                  {historyLoading && <p style={{ color: "#758197" }}>Loading transaction records...</p>}

                  <div style={{ marginTop: "26px" }}>
                    <h4 style={{ color: "#15803d", marginBottom: "6px" }}>
                      Deposits ({depositPage.totalElements})
                    </h4>
                    <p style={{ color: "#758197", fontSize: "13px", marginTop: 0 }}>
                      Shows the destination account where money was deposited.
                    </p>

                    <DataTable
                      rows={depositPage.content}
                      emptyMessage="No deposit transactions found."
                      columns={[
                        { label: "Destination Account", key: "destinationAccountNumber" },
                        { label: "Amount", render: (row) => formatAmount(row.amount) },
                        { label: "Status", key: "status" },
                        { label: "Date & Time", render: (row) => formatDate(row.createdAt) },
                      ]}
                    />

{depositPage.totalPages > 1 && (
  <Pagination
    page={depositPageNumber}
    pageSize={historyPageSize}
    totalElements={depositPage.totalElements}
    totalPages={depositPage.totalPages}
    onPageChange={setDepositPageNumber}
    onPageSizeChange={(size) => {
      setHistoryPageSize(size);
      setDepositPageNumber(0);
      setWithdrawalPageNumber(0);
      setTransferPageNumber(0);
    }}
  />
)}
                  </div>

                  <div style={{ marginTop: "30px" }}>
                    <h4 style={{ color: "#b45309", marginBottom: "6px" }}>
                      Withdrawals ({withdrawalPage.totalElements})
                    </h4>
                    <p style={{ color: "#758197", fontSize: "13px", marginTop: 0 }}>
                      Shows the source account from which money was withdrawn.
                    </p>

                    <DataTable
                      rows={withdrawalPage.content}
                      emptyMessage="No withdrawal transactions found."
                      columns={[
                        { label: "Source Account", key: "sourceAccountNumber" },
                        { label: "Amount", render: (row) => formatAmount(row.amount) },
                        { label: "Status", key: "status" },
                        { label: "Date & Time", render: (row) => formatDate(row.createdAt) },
                      ]}
                    />

       {withdrawalPage.totalPages > 1 && (
         <Pagination
           page={withdrawalPageNumber}
           pageSize={historyPageSize}
           totalElements={withdrawalPage.totalElements}
           totalPages={withdrawalPage.totalPages}
           onPageChange={setWithdrawalPageNumber}
           onPageSizeChange={(size) => {
             setHistoryPageSize(size);
             setDepositPageNumber(0);
             setWithdrawalPageNumber(0);
             setTransferPageNumber(0);
           }}
         />
       )}
                  </div>

                  <div style={{ marginTop: "30px" }}>
                    <h4 style={{ color: "#1d4ed8", marginBottom: "6px" }}>
                      Transfers ({transferPage.totalElements})
                    </h4>
                    <p style={{ color: "#758197", fontSize: "13px", marginTop: 0 }}>
                      Shows both source and destination accounts for each transfer.
                    </p>

                    <DataTable
                      rows={transferPage.content}
                      emptyMessage="No transfer transactions found."
                      columns={[
                        { label: "From Account", key: "sourceAccountNumber" },
                        { label: "To Account", key: "destinationAccountNumber" },
                        { label: "Amount", render: (row) => formatAmount(row.amount) },
                        { label: "Status", key: "status" },
                        { label: "Date & Time", render: (row) => formatDate(row.createdAt) },
                      ]}
                    />

{transferPage.totalPages > 1 && (
  <Pagination
    page={transferPageNumber}
    pageSize={historyPageSize}
    totalElements={transferPage.totalElements}
    totalPages={transferPage.totalPages}
    onPageChange={setTransferPageNumber}
    onPageSizeChange={(size) => {
      setHistoryPageSize(size);
      setDepositPageNumber(0);
      setWithdrawalPageNumber(0);
      setTransferPageNumber(0);
    }}
  />
)}
                  </div>
                </>
              )}
            </section>
          )}
        </main>

        <aside
          style={{
            ...sectionStyle,
            position: "sticky",
            top: "20px",
            padding: "16px",
          }}
        >
          <h3 style={{ margin: "2px 0 14px", color: "#172b4d", fontSize: "16px" }}>
            Reports Navigation
          </h3>

          <div style={{ display: "flex", flexDirection: "column", gap: "8px" }}>
            {REPORTS.map((report) => {
              const active = selectedReport === report.id;

              return (
                <button
                  key={report.id}
                  type="button"
                  onClick={() => selectReport(report.id)}
                  style={{
                    width: "100%",
                    textAlign: "left",
                    padding: "12px",
                    borderRadius: "8px",
                    border: active ? "1px solid #183153" : "1px solid #e5e7eb",
                    background: active ? "#183153" : "#ffffff",
                    color: active ? "#ffffff" : "#334155",
                    cursor: "pointer",
                    transition: "all 0.2s ease",
                  }}
                >
                  <span style={{ display: "block", fontWeight: "600", fontSize: "13px" }}>
                    {report.id}. {report.title}
                  </span>
                  <span
                    style={{
                      display: "block",
                      marginTop: "5px",
                      fontSize: "11px",
                      lineHeight: 1.4,
                      color: active ? "#dbeafe" : "#758197",
                    }}
                  >
                    {report.description}
                  </span>
                </button>
              );
            })}
          </div>
        </aside>
      </div>
    </div>
  );
}

export default Reports;
