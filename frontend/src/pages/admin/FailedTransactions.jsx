

import { useEffect, useState, useRef } from "react";

import {
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Tooltip,
  Legend,
} from "recharts";
import { apiRequest } from "../../services/api";

const chartColors = [
  "#D97706",
  "#DC5555",
  "#3B82F6",
  "#8B5CF6",
  "#0D9488",
  "#DB2777",
  "#64748B",
  "#65A30D",
  "#EA580C",
  "#0891B2",
];

function FailedTransactions() {
  const [summary, setSummary] = useState({});
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState("");
  const [pageSize, setPageSize] = useState(10);
  const [categoryPages, setCategoryPages] = useState({});
  const [categoryRecords, setCategoryRecords] = useState({});

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
const recordsSectionRef = useRef(null);
  const loadSummary = async () => {
    try {
      const data = await apiRequest("/api/failed-transactions/summary");
      setSummary(data || {});
    } catch (err) {
      setError(err.message);
    }
  };

  useEffect(() => {
    loadSummary();
  }, []);

  const categoryData = Object.entries(summary)
    .map(([key, value]) => ({
      key,
      name: key.replaceAll("_", " "),
      value: Number(value) || 0,
    }))
    .filter((item) => item.value > 0);

  const totalFailed = categoryData.reduce(
    (total, item) => total + item.value,
    0
  );

const handleCategorySelect = (selectedCategory) => {
  setCategory(selectedCategory);
  setCategoryPages({});
  setCategoryRecords({});

  recordsSectionRef.current?.scrollIntoView({
    behavior: "smooth",
    block: "start",
  });
};

  useEffect(() => {
    let cancelled = false;

    const loadCategoryRecords = async () => {
      const selectedCategories = category
        ? [category]
        : categoryData.map((item) => item.key);

      if (selectedCategories.length === 0) {
        setCategoryRecords({});
        setLoading(false);
        return;
      }

      try {
        setLoading(true);
        setError("");

        const results = await Promise.all(
          selectedCategories.map(async (categoryKey) => {
            const currentPage = categoryPages[categoryKey] || 0;

            const params = new URLSearchParams({
              page: String(currentPage),
              size: String(pageSize),
              category: categoryKey,
              search: search.trim(),
            });

            const data = await apiRequest(
              `/api/failed-transactions?${params.toString()}`
            );

            return {
              categoryKey,
              content: data.content || [],
              totalPages: data.totalPages || 0,
              totalElements: data.totalElements || 0,
            };
          })
        );

        if (!cancelled) {
          const recordsMap = {};

          results.forEach((result) => {
            recordsMap[result.categoryKey] = {
              content: result.content,
              totalPages: result.totalPages,
              totalElements: result.totalElements,
            };
          });

          setCategoryRecords(recordsMap);
        }
      } catch (err) {
        if (!cancelled) {
          setError(err.message);
          setCategoryRecords({});
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    };

    loadCategoryRecords();

    return () => {
      cancelled = true;
    };
  }, [category, search, pageSize, categoryPages, summary, reloadKey]);

  const formatCurrency = (amount) =>
    amount != null
      ? `₹${Number(amount).toLocaleString("en-IN", {
          minimumFractionDigits: 2,
          maximumFractionDigits: 2,
        })}`
      : "—";

  const getCustomer = (t) => {
    if (t.transactionType === "DEPOSIT") {
      return t.destinationCustomerName || "—";
    }

    if (t.transactionType === "WITHDRAWAL") {
      return t.sourceCustomerName || "—";
    }

    return `${t.sourceCustomerName || "—"} → ${
      t.destinationCustomerName || "—"
    }`;
  };

  const getAccount = (t) => {
    if (t.transactionType === "DEPOSIT") {
      return t.destinationAccountNumber || "—";
    }

    if (t.transactionType === "WITHDRAWAL") {
      return t.sourceAccountNumber || "—";
    }

    return `${t.sourceAccountNumber || "—"} → ${
      t.destinationAccountNumber || "—"
    }`;
  };

  const changeCategoryPage = (categoryKey, nextPage) => {
    setCategoryPages((prev) => ({
      ...prev,
      [categoryKey]: nextPage,
    }));
  };

  const renderCategoryTable = (categoryItem) => {
    const records = categoryRecords[categoryItem.key] || {
      content: [],
      totalPages: 0,
      totalElements: 0,
    };

    const currentPage = categoryPages[categoryItem.key] || 0;
    const { content, totalPages, totalElements } = records;

    return (
      <div
        key={categoryItem.key}
        style={{ marginBottom: "30px" }}
      >
        <div
          style={{
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
            flexWrap: "wrap",
            gap: "10px",
            marginBottom: "12px",
          }}
        >
          <h3 style={{ margin: 0 }}>
            {categoryItem.name} ({totalElements.toLocaleString("en-IN")})
          </h3>

          {category && (
            <button
              type="button"
              onClick={() => handleCategorySelect("")}
              style={{
                padding: "7px 12px",
                borderRadius: "6px",
                border: "1px solid #d1d5db",
                background: "transparent",
                cursor: "pointer",
              }}
            >
              All Failures
            </button>
          )}
        </div>

        <div className="table-container">
          <table>
            <thead>
              <tr>
                <th>Type</th>
                <th>Customer</th>
                <th>Account Number</th>
                <th>Amount</th>
                <th>Date & Time</th>
              </tr>
            </thead>

            <tbody>
              {loading ? (
                <tr>
                  <td colSpan="5">Loading failed transactions...</td>
                </tr>
              ) : content.length === 0 ? (
                <tr>
                  <td colSpan="5">
                    No failed transactions found in this category.
                  </td>
                </tr>
              ) : (
                content.map((t) => (
                  <tr key={t.failureId || t.transactionId}>
                    <td>{t.transactionType || "—"}</td>
                    <td>{getCustomer(t)}</td>
                    <td>{getAccount(t)}</td>
                    <td>{formatCurrency(t.amount)}</td>
                    <td>
                      {t.failedAt
                        ? new Date(t.failedAt).toLocaleString("en-IN")
                        : "—"}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        <div
          className="pagination"
          style={{
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
            flexWrap: "wrap",
            gap: "12px",
            marginTop: "12px",
          }}
        >
          <span>
            {totalElements === 0
              ? "0 records"
              : `Showing ${
                  currentPage * pageSize + 1
                }–${Math.min(
                  (currentPage + 1) * pageSize,
                  totalElements
                )} of ${totalElements}`}
          </span>

          <div
            style={{
              display: "flex",
              alignItems: "center",
              gap: "12px",
            }}
          >
            <button
              className="secondary-button"
              disabled={currentPage === 0 || loading}
              onClick={() =>
                changeCategoryPage(categoryItem.key, currentPage - 1)
              }
            >
              Previous
            </button>

            <span>
              Page {totalPages === 0 ? 0 : currentPage + 1} of {totalPages}
            </span>

            <button
              className="secondary-button"
              disabled={currentPage + 1 >= totalPages || loading}
              onClick={() =>
                changeCategoryPage(categoryItem.key, currentPage + 1)
              }
            >
              Next
            </button>
          </div>
        </div>
      </div>
    );
  };

  const visibleCategories = category
    ? categoryData.filter((item) => item.key === category)
    : categoryData;

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1>Failed Transactions</h1>
          <p>
            Monitor unsuccessful banking transactions and their failure
            reasons.
          </p>
        </div>

        <button
          className="primary-button"
          onClick={() => {
            loadSummary();
            setReloadKey((prev) => prev + 1);
          }}
          disabled={loading}
        >
          Refresh
        </button>
      </div>

      {error && <p className="error-message">{error}</p>}

      <div className="failed-summary-card">
        <div>
          <p>Total Failed Transactions</p>
          <h2>{totalFailed.toLocaleString("en-IN")}</h2>
        </div>
        <div className="failed-summary-icon">!</div>
      </div>

      <div
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(auto-fit, minmax(300px, 1fr))",
          gap: "20px",
          marginTop: "22px",
          marginBottom: "24px",
        }}
      >
        <div
          style={{
            background: "var(--card-background, #fff)",
            border: "1px solid var(--border-color, #e5e7eb)",
            borderRadius: "12px",
            padding: "20px",
            minWidth: 0,
          }}
        >
          <h3 style={{ marginTop: 0 }}>Failure Distribution</h3>
          <p style={{ color: "#64748b", fontSize: "13px" }}>
            Click a chart section to view its records.
          </p>

          {categoryData.length === 0 ? (
            <div
              style={{
                height: "280px",
                display: "grid",
                placeItems: "center",
                color: "#64748b",
              }}
            >
              No failure categories available.
            </div>
          ) : (
            <div style={{ width: "100%", height: "300px" }}>
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={categoryData}
                    dataKey="value"
                    nameKey="name"
                    cx="50%"
                    cy="48%"
                    outerRadius="75%"
                    innerRadius="42%"
                    paddingAngle={3}
                    onClick={(entry) =>
                      handleCategorySelect(entry?.key || "")
                    }
                    style={{ cursor: "pointer" }}
                  >
                    {categoryData.map((item, index) => (
                      <Cell
                        key={item.key}
                        fill={chartColors[index % chartColors.length]}
                        stroke="#ffffff"
                        strokeWidth={2}
                      />
                    ))}
                  </Pie>

                  <Tooltip
                    formatter={(value, name) => [
                      `${value} failures`,
                      name,
                    ]}
                  />
                  <Legend />
                </PieChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        <div
          style={{
            background: "var(--card-background, #fff)",
            border: "1px solid var(--border-color, #e5e7eb)",
            borderRadius: "12px",
            padding: "20px",
          }}
        >
          <h3 style={{ marginTop: 0 }}>Failure Categories</h3>
          <p style={{ color: "#64748b", fontSize: "13px" }}>
            Select a category to filter failed transaction records.
          </p>

          <button
            type="button"
            onClick={() => handleCategorySelect("")}
            style={{
              width: "100%",
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              padding: "12px",
              marginBottom: "8px",
              borderRadius: "8px",
              border:
                category === "" ? "1px solid #2563eb" : "1px solid #e5e7eb",
              background: category === "" ? "#eff6ff" : "transparent",
              cursor: "pointer",
              fontWeight: 600,
            }}
          >
            <span>All Failures</span>
            <span>{totalFailed.toLocaleString("en-IN")}</span>
          </button>

          {categoryData.map((item, index) => (
            <button
              type="button"
              key={item.key}
              onClick={() => handleCategorySelect(item.key)}
              style={{
                width: "100%",
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                gap: "10px",
                padding: "12px",
                marginBottom: "8px",
                borderRadius: "8px",
                border:
                  category === item.key
                    ? "1px solid #2563eb"
                    : "1px solid #e5e7eb",
                background:
                  category === item.key ? "#eff6ff" : "transparent",
                cursor: "pointer",
                textAlign: "left",
              }}
            >
              <span
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: "9px",
                }}
              >
                <span
                  style={{
                    width: "10px",
                    height: "10px",
                    borderRadius: "50%",
                    background: chartColors[index % chartColors.length],
                    flexShrink: 0,
                  }}
                />
                {item.name}
              </span>

              <strong>{item.value.toLocaleString("en-IN")}</strong>
            </button>
          ))}
        </div>
      </div>


      <div
        ref={recordsSectionRef}
        style={{
          display: "flex",
          alignItems: "center",
          flexWrap: "wrap",
          gap: "10px",
          marginBottom: "16px",
          scrollMarginTop: "20px",
        }}
      >
        <h3 style={{ margin: 0 }}>
          {category
            ? `${category.replaceAll("_", " ")} Records`
            : "Failed Transactions by Category"}
        </h3>

        {category && (
          <button
            type="button"
            onClick={() => handleCategorySelect("")}
            style={{
              padding: "6px 10px",
              borderRadius: "6px",
              border: "1px solid #d1d5db",
              background: "transparent",
              cursor: "pointer",
            }}
          >
            Clear Category ×
          </button>
        )}
      </div>

      <div className="search-container">
        <input
          type="text"
          placeholder="Search by customer, account or failure reason..."
          value={search}
          onChange={(e) => {
            setSearch(e.target.value);
            setCategoryPages({});
          }}
        />
      </div>

      <div
        style={{
          display: "flex",
          alignItems: "center",
          gap: "10px",
          marginBottom: "18px",
        }}
      >
        <span>Rows per page:</span>
        <select
          value={pageSize}
          onChange={(e) => {
            setPageSize(Number(e.target.value));
            setCategoryPages({});
          }}
          style={{ padding: "7px 10px", borderRadius: "6px" }}
        >
          <option value={10}>10</option>
          <option value={20}>20</option>
          <option value={50}>50</option>
        </select>
      </div>

      {visibleCategories.length === 0 ? (
        <p>No failure categories available.</p>
      ) : (
        visibleCategories.map((item) => renderCategoryTable(item))
      )}
    </div>
  );
}

export default FailedTransactions;
