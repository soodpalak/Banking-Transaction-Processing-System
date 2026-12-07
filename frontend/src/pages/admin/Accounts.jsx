
import { useEffect, useState } from "react";
import { Search, Plus, X, Wallet, RefreshCw,MoreVertical } from "lucide-react";
import { apiRequest } from "../../services/api";

function Accounts() {
  const [accounts, setAccounts] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [search, setSearch] = useState("");

  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(10);
  const [totalAccounts, setTotalAccounts] = useState(0);
  const [totalPages, setTotalPages] = useState(0);

  const [customerSearch, setCustomerSearch] = useState("");
  const [customerLoading, setCustomerLoading] = useState(false);
  const [showCustomerOptions, setShowCustomerOptions] = useState(false);
  const [selectedCustomer, setSelectedCustomer] = useState(null);
const [openStatusMenuId, setOpenStatusMenuId] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [form, setForm] = useState({
    customerId: "",
    balance: "0",
    status: "ACTIVE",
  });

  const loadAccounts = async (
    targetPage = page,
    targetSearch = search,
    targetPageSize = pageSize
  ) => {
    try {
      setLoading(true);
      setError("");

      const data = await apiRequest(
        `/api/accounts/page?page=${targetPage}&size=${targetPageSize}&search=${encodeURIComponent(
          targetSearch
        )}`
      );

      setAccounts(data.content || []);
      setTotalAccounts(data.totalElements || 0);
      setTotalPages(data.totalPages || 0);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const loadCustomers = async (query) => {
    try {
      setCustomerLoading(true);

      const data = await apiRequest(
        `/api/customers/page?page=0&size=50&search=${encodeURIComponent(query)}`
      );

      setCustomers(data.content || []);
    } catch (err) {
      setError(err.message);
      setCustomers([]);
    } finally {
      setCustomerLoading(false);
    }
  };

  useEffect(() => {
    loadAccounts(page, search, pageSize);
  }, [page, pageSize, search]);

  useEffect(() => {
    if (showForm) {
      loadCustomers(customerSearch);
    }
  }, [showForm, customerSearch]);
const handleStatusChange = async (account, status) => {
  if (account.status === status) {
    setOpenStatusMenuId(null);
    return;
  }

  const action = status === "INACTIVE" ? "deactivate" : "activate";

  if (!window.confirm(
    `Are you sure you want to ${action} account ${account.accountNumber}?`
  )) {
    return;
  }

  setError("");
  setSuccess("");

  try {
    const updated = await apiRequest(
      `/api/accounts/${account.accountId}/status?status=${status}`,
      {
        method: "PUT",
      }
    );

    setAccounts((previous) =>
      previous.map((item) =>
        item.accountId === account.accountId
          ? { ...item, status: updated.status }
          : item
      )
    );

    setSuccess(
      `Account ${account.accountNumber} status changed to ${updated.status}.`
    );
  } catch (err) {
    setError(err.message);
  } finally {
    setOpenStatusMenuId(null);
  }
};
  const handleCreate = async (e) => {
    e.preventDefault();
    setError("");
    setSuccess("");

    try {
      const created = await apiRequest("/api/accounts", {
        method: "POST",
        body: JSON.stringify({
          customerId: Number(form.customerId),
          balance: Number(form.balance),
          status: form.status,
        }),
      });

      setSuccess(
        `Account created successfully! Account Number: ${created.accountNumber}`
      );

      setForm({
        customerId: "",
        balance: "0",
        status: "ACTIVE",
      });

      setSelectedCustomer(null);
      setCustomerSearch("");
      setShowCustomerOptions(false);
      setShowForm(false);

      setPage(0);
      await loadAccounts(0, search, pageSize);
    } catch (err) {
      setError(err.message);
    }
  };

  const handleCustomerSearch = (value) => {
    setCustomerSearch(value);
    setSelectedCustomer(null);
    setShowCustomerOptions(true);

    setForm((previous) => ({
      ...previous,
      customerId: "",
    }));
  };

  const handleCustomerSelect = (customer) => {
    setSelectedCustomer(customer);
    setCustomerSearch(
      `${customer.fullName} | ${customer.email || "No email"} | ID: ${customer.customerId}`
    );
    setForm((previous) => ({
      ...previous,
      customerId: String(customer.customerId),
    }));
    setShowCustomerOptions(false);
  };

  const formatCurrency = (amount) =>
    new Intl.NumberFormat("en-IN", {
      style: "currency",
      currency: "INR",
      minimumFractionDigits: 2,
    }).format(amount || 0);

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1>Accounts</h1>
          <p>Manage customer bank accounts</p>
        </div>

        <button
          onClick={() => {
            setError("");
            setSuccess("");
            setForm({
              customerId: "",
              balance: "0",
              status: "ACTIVE",
            });
            setSelectedCustomer(null);
            setCustomerSearch("");
            setShowForm(true);
          }}
        >
          <Plus size={17} />
          Create Account
        </button>
      </div>

      {error && <div className="error-message">{error}</div>}
      {success && <div className="success-message">{success}</div>}

      <div className="summary-card">
        <Wallet size={22} />
        <div>
          <span>Total Accounts</span>
          <h2>{totalAccounts}</h2>
        </div>
      </div>

      <div className="search-container">
        <Search size={18} />

        <input
          type="text"
          placeholder="Search by account number, customer ID or customer name..."
          value={search}
          onChange={(e) => {
            setSearch(e.target.value);
            setPage(0);
          }}
        />

        <button
          onClick={() => loadAccounts(page, search, pageSize)}
          title="Refresh"
        >
          <RefreshCw size={17} />
        </button>
      </div>

      <div className="table-container">
        <table>
          <thead>
            <tr>
              <th>Account Number</th>
              <th>Customer ID</th>
              <th>Customer Name</th>
              <th>Created At</th>
              <th>Balance</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>

          <tbody>
            {loading ? (
              <tr>
                <td colSpan="6">Loading accounts...</td>
              </tr>
            ) : accounts.length === 0 ? (
              <tr>
                <td colSpan="6">No accounts found.</td>
              </tr>
            ) : (
              accounts.map((account) => (
                <tr key={account.accountId}>
                  <td>{account.accountNumber}</td>
                  <td>{account.customerId}</td>
                  <td>{account.customerName || "—"}</td>
                  <td>
                    {account.createdAt
                      ? new Date(account.createdAt).toLocaleString("en-IN")
                      : "—"}
                  </td>
                  <td>{formatCurrency(account.balance)}</td>
                  <td>
                    <span
                      className={`status-badge ${account.status?.toLowerCase()}`}
                    >
                      {account.status}
                    </span>
                  </td>

<td>
  <div style={{ position: "relative" }}>
    <button
      type="button"
      title="Account Status"
      onClick={() =>
        setOpenStatusMenuId(
          openStatusMenuId === account.accountId
            ? null
            : account.accountId
        )
      }
      style={{
        background: "transparent",
        border: "none",
        cursor: "pointer",
        padding: "6px",
      }}
    >
      <MoreVertical size={20} />
    </button>

    {openStatusMenuId === account.accountId && (
      <div
        style={{
          position: "absolute",
          right: 0,
          top: "100%",
          width: "170px",
          background: "white",
          border: "1px solid #e2e8f0",
          borderRadius: "8px",
          boxShadow: "0 5px 15px rgba(0,0,0,0.12)",
          zIndex: 1000,
          padding: "10px",
        }}
      >
        <div
          style={{
            fontWeight: 600,
            fontSize: "13px",
            padding: "5px 8px 10px",
          }}
        >
          Account Status
        </div>

        <button
          type="button"
          disabled={account.status === "ACTIVE"}
          onClick={() => handleStatusChange(account, "ACTIVE")}
          style={{
            display: "block",
            width: "100%",
            textAlign: "left",
            padding: "9px",
            border: "none",
            borderRadius: "5px",
            cursor: account.status === "ACTIVE" ? "default" : "pointer",
            background: account.status === "ACTIVE" ? "#dcfce7" : "white",
            color: "#166534",
          }}
        >
          Active
        </button>

        <button
          type="button"
          disabled={account.status === "INACTIVE"}
          onClick={() => handleStatusChange(account, "INACTIVE")}
          style={{
            display: "block",
            width: "100%",
            textAlign: "left",
            padding: "9px",
            border: "none",
            borderRadius: "5px",
            cursor: account.status === "INACTIVE" ? "default" : "pointer",
            background: account.status === "INACTIVE" ? "#fee2e2" : "white",
            color: "#991b1b",
          }}
        >
          Inactive
        </button>
      </div>
    )}
  </div>
</td>

                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      <div
        style={{
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          flexWrap: "wrap",
          gap: "12px",
          marginTop: "18px",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
          <span>Rows per page:</span>

          <select
            value={pageSize}
            onChange={(e) => {
              setPageSize(Number(e.target.value));
              setPage(0);
            }}
            style={{ padding: "7px 10px", borderRadius: "6px" }}
          >
            <option value={10}>10</option>
            <option value={20}>20</option>
            <option value={50}>50</option>
          </select>
        </div>

        <div style={{ display: "flex", alignItems: "center", gap: "12px" }}>
          <span>
            {totalAccounts === 0
              ? "0 accounts"
              : `Showing ${page * pageSize + 1}–${Math.min(
                  (page + 1) * pageSize,
                  totalAccounts
                )} of ${totalAccounts}`}
          </span>

          <button
            type="button"
            disabled={page === 0 || loading}
            onClick={() => setPage((previous) => previous - 1)}
          >
            Previous
          </button>

          <span>
            Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
          </span>

          <button
            type="button"
            disabled={page + 1 >= totalPages || loading}
            onClick={() => setPage((previous) => previous + 1)}
          >
            Next
          </button>
        </div>
      </div>

      {showForm && (
        <div className="modal-overlay">
          <div className="modal">
            <div className="modal-header">
              <h2>Create New Account</h2>

              <button
                type="button"
                onClick={() => setShowForm(false)}
              >
                <X size={20} />
              </button>
            </div>

            <form onSubmit={handleCreate}>
              <label>Select Customer</label>

              <div style={{ position: "relative", marginBottom: "16px" }}>
                <input
                  type="text"
                  placeholder="Search customer by name, email or ID..."
                  value={customerSearch}
                  onChange={(e) => handleCustomerSearch(e.target.value)}
                  onFocus={() => setShowCustomerOptions(true)}
                  autoComplete="off"
                  required={!form.customerId}
                  style={{ width: "100%" }}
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
                      <div style={{ padding: "12px" }}>
                        Loading customers...
                      </div>
                    ) : customers.length === 0 ? (
                      <div style={{ padding: "12px" }}>
                        No customers found.
                      </div>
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
                          onMouseEnter={(e) => {
                            e.currentTarget.style.background = "#eef4ff";
                          }}
                          onMouseLeave={(e) => {
                            e.currentTarget.style.background =
                              selectedCustomer?.customerId === customer.customerId
                                ? "#eef4ff"
                                : "white";
                          }}
                        >
                          <div style={{ fontWeight: 600 }}>
                            {customer.fullName}
                          </div>
                          <div style={{ fontSize: "12px", color: "#64748b" }}>
                            {customer.email || "No email"} | ID:{" "}
                            {customer.customerId}
                          </div>
                        </div>
                      ))
                    )}
                  </div>
                )}
              </div>

              <label>Opening Balance (₹)</label>

              <input
                type="number"
                min="0"
                step="0.01"
                value={form.balance}
                onChange={(e) =>
                  setForm({
                    ...form,
                    balance: e.target.value,
                  })
                }
                required
              />

              <label>Account Status</label>

              <select
                value={form.status}
                onChange={(e) =>
                  setForm({
                    ...form,
                    status: e.target.value,
                  })
                }
              >
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
                <option value="BLOCKED">BLOCKED</option>
              </select>

              <div className="modal-actions">
                <button
                  type="button"
                  onClick={() => setShowForm(false)}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  disabled={!form.customerId}
                >
                  Create Account
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

export default Accounts;
