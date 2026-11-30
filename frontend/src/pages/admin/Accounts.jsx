
import { useEffect, useState } from "react";
import { Search, Plus, X, Wallet, RefreshCw } from "lucide-react";
import { apiRequest } from "../../services/api";

function Accounts() {
  const [accounts, setAccounts] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [search, setSearch] = useState("");
  const [showForm, setShowForm] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [form, setForm] = useState({
    customerId: "",
    balance: "0",
    status: "ACTIVE",
  });

  const loadAccounts = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await apiRequest("/api/accounts");
      setAccounts(data || []);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const loadCustomers = async () => {
    try {
      const data = await apiRequest("/api/customers");
      setCustomers(data || []);
    } catch (err) {
      setError(err.message);
    }
  };

  useEffect(() => {
    loadAccounts();
    loadCustomers();
  }, []);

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

      setShowForm(false);
      await loadAccounts();
    } catch (err) {
      setError(err.message);
    }
  };


const filteredAccounts = accounts.filter((account) => {
  const query = search.trim().toLowerCase();

  return (
    String(account.accountNumber || "")
      .toLowerCase()
      .includes(query) ||
    String(account.customerId || "")
      .toLowerCase()
      .includes(query) ||
    String(account.customerName || "")
      .toLowerCase()
      .includes(query)
  );
});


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

        <button onClick={() => setShowForm(true)}>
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
          <h2>{accounts.length}</h2>
        </div>
      </div>

      <div className="search-container">
        <Search size={18} />

        <input
          type="text"
         placeholder="Search by account number, customer ID or customer name..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />

        <button onClick={loadAccounts} title="Refresh">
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
            </tr>
          </thead>

          <tbody>
            {loading ? (
              <tr>
                <td colSpan="6">Loading accounts...</td>
              </tr>
            ) : filteredAccounts.length === 0 ? (
              <tr>
                <td colSpan="6">No accounts found.</td>
              </tr>
            ) : (
              filteredAccounts.map((account) => (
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
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {showForm && (
        <div className="modal-overlay">
          <div className="modal">
            <div className="modal-header">
              <h2>Create New Account</h2>

              <button onClick={() => setShowForm(false)}>
                <X size={20} />
              </button>
            </div>

            <form onSubmit={handleCreate}>
              <label>Select Customer</label>

              <select
                value={form.customerId}
                onChange={(e) =>
                  setForm({
                    ...form,
                    customerId: e.target.value,
                  })
                }
                required
              >
                <option value="">Choose a customer</option>

                {customers.map((customer) => (
                  <option
                    key={customer.customerId}
                    value={customer.customerId}
                  >
                    {customer.fullName} (ID: {customer.customerId})
                  </option>
                ))}
              </select>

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

                <button type="submit">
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
