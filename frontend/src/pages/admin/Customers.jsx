
import { useEffect, useState } from "react";
import {
  Search,
  Plus,
  Pencil,
  Users,
  X,
  CheckCircle2,
  Copy,
  ShieldCheck,
  Clock3,
  RefreshCw,
} from "lucide-react";
import { apiRequest } from "../../services/api";

function Customers() {
const [customers, setCustomers] = useState([]);
const [search, setSearch] = useState("");
const [page, setPage] = useState(0);
const [pageSize, setPageSize] = useState(10);
const [totalCustomers, setTotalCustomers] = useState(0);
const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [showForm, setShowForm] = useState(false);
  const [editingCustomer, setEditingCustomer] = useState(null);
  const [saving, setSaving] = useState(false);
  const [creationResult, setCreationResult] = useState(null);
  const [copyMessage, setCopyMessage] = useState("");
  const [formData, setFormData] = useState({
    fullName: "",
    email: "",
    phone: "",
  });

const loadCustomers = async () => {
  try {
    setLoading(true);
    setError("");

    const data = await apiRequest(
      `/api/customers/page?page=${page}&size=${pageSize}&search=${encodeURIComponent(search)}`
    );

    setCustomers(data.content || []);
    setTotalCustomers(data.totalElements || 0);
    setTotalPages(data.totalPages || 0);
  } catch (err) {
    setError(err.message);
  } finally {
    setLoading(false);
  }
};

useEffect(() => {
  loadCustomers();
}, [page, pageSize, search]);

//   const filteredCustomers = customers.filter((customer) => {
//     const value = search.toLowerCase();
//
//     return (
//       customer.fullName?.toLowerCase().includes(value) ||
//       customer.email?.toLowerCase().includes(value) ||
//       customer.phone?.includes(value) ||
//       String(customer.customerId).includes(value)
//     );
//   });

  const openAddForm = () => {
    setEditingCustomer(null);
    setFormData({ fullName: "", email: "", phone: "" });
    setShowForm(true);
  };

  const openEditForm = (customer) => {
    setEditingCustomer(customer);
    setFormData({
      fullName: customer.fullName,
      email: customer.email,
      phone: customer.phone,
    });
    setShowForm(true);
  };

  const handleChange = (e) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value,
    });
  };

  const handleRegenerateCode = async (customer) => {
    try {
      setError("");
      setCopyMessage("");
      setCreationResult(null);
      setSaving(true);

      const result = await apiRequest(
        `/api/customers/${customer.customerId}/activation-code`,
        {
          method: "POST",
        }
      );

      setCreationResult({
        customer: result,
        type: "regenerated",
      });
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    try {
      setSaving(true);
      setError("");
      setCreationResult(null);
      setCopyMessage("");

      if (editingCustomer) {
        await apiRequest(
          `/api/customers/${editingCustomer.customerId}`,
          {
            method: "PUT",
            body: JSON.stringify(formData),
          }
        );
      } else {
        const createdCustomer = await apiRequest("/api/customers", {
          method: "POST",
          body: JSON.stringify(formData),
        });

        setCreationResult({
          customer: createdCustomer,
          type: "created",
        });
      }

      setShowForm(false);
      setEditingCustomer(null);
      setFormData({ fullName: "", email: "", phone: "" });

      await loadCustomers();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const copyToClipboard = async (value, label) => {
    try {
      await navigator.clipboard.writeText(value);
      setCopyMessage(`${label} copied successfully.`);
    } catch {
      setCopyMessage(`Unable to copy ${label.toLowerCase()}.`);
    }
  };

  return (
    <div className="dashboard-content">
      <div className="dashboard-welcome">
        <div>
          <h2>Customers</h2>
          <p>Manage and monitor your bank customers.</p>
        </div>

        <button className="customer-add-btn" onClick={openAddForm}>
          <Plus size={17} />
          Add Customer
        </button>
      </div>

      {creationResult && (
        <section className="activation-result-card">
          <div className="activation-result-header">
            <div className="activation-success-icon">
              <CheckCircle2 size={25} />
            </div>

            <div className="activation-result-heading">
              <span className="activation-status-label">
                {creationResult.type === "regenerated"
                  ? "ACTIVATION CODE UPDATED"
                  : "CUSTOMER REGISTRATION COMPLETE"}
              </span>

              <h3>
                {creationResult.type === "regenerated"
                  ? "New Activation Code Generated"
                  : "Customer Created Successfully"}
              </h3>

              <p>
                {creationResult.type === "regenerated"
                  ? "The previous activation code is no longer valid."
                  : "The customer account has been created successfully."}
              </p>
            </div>

            <button
              type="button"
              className="activation-close-btn"
              onClick={() => {
                setCreationResult(null);
                setCopyMessage("");
              }}
              aria-label="Close"
            >
              <X size={19} />
            </button>
          </div>

          <div className="activation-customer-info">
            <div>
              <span>Customer Name</span>
              <strong>{creationResult.customer.fullName}</strong>
            </div>

            <div>
              <span>Customer ID</span>
              <strong>#{creationResult.customer.customerId}</strong>
            </div>
          </div>

          <div className="activation-credentials">
            <div className="activation-credential-box">
              <div className="activation-credential-label">
                <span>Account Number</span>
              </div>

              <div className="activation-credential-value">
                <strong>
                  {creationResult.customer.accountNumber}
                </strong>

                <button
                  type="button"
                  className="activation-copy-btn"
                  onClick={() =>
                    copyToClipboard(
                      creationResult.customer.accountNumber,
                      "Account number"
                    )
                  }
                >
                  <Copy size={15} />
                  Copy
                </button>
              </div>
            </div>

            <div className="activation-credential-box activation-code-box">
              <div className="activation-credential-label">
                <span>One-Time Activation Code</span>
                <span className="activation-one-time">
                  ONE TIME USE
                </span>
              </div>

              <div className="activation-credential-value">
                <strong className="activation-code-value">
                  {creationResult.customer.activationCode}
                </strong>

                <button
                  type="button"
                  className="activation-copy-btn"
                  onClick={() =>
                    copyToClipboard(
                      creationResult.customer.activationCode,
                      "Activation code"
                    )
                  }
                >
                  <Copy size={15} />
                  Copy Code
                </button>
              </div>
            </div>
          </div>

          <div className="activation-security-note">
            <div className="activation-security-icon">
              <ShieldCheck size={20} />
            </div>

            <div className="activation-security-content">
              <strong>Activation Security</strong>

              <div className="activation-security-details">
                <span>
                  <Clock3 size={14} />
                  Valid for 24 hours
                </span>

                <span>5 verification attempts</span>
                <span>Single use only</span>
              </div>
            </div>
          </div>

          {copyMessage && (
            <div className="activation-copy-feedback">
              <CheckCircle2 size={15} />
              {copyMessage}
            </div>
          )}
        </section>
      )}

      <section className="customer-stats">
        <div className="panel customer-stat-card">
          <div className="customer-stat-icon">
            <Users size={21} />
          </div>

          <div>
            <p>Total Customers</p>
{/*             <h3>{customers.length}</h3> */}
 <h3>{totalCustomers}</h3>
          </div>
        </div>
      </section>

      <section className="panel customers-panel">
        <div className="customers-toolbar">
          <div>
            <h3>Customer Directory</h3>
            <p>View and manage registered customers</p>
          </div>



<div className="customers-toolbar-actions">
  <div className="customer-search">
    <Search size={17} />

    <input
      type="text"
      placeholder="Search customers..."
      value={search}
//       onChange={(e) => setSearch(e.target.value)}
onChange={(e) => {
  setSearch(e.target.value);
  setPage(0);
}}
    />
  </div>

  <button
    type="button"
    className="customer-refresh-icon-btn"
    onClick={loadCustomers}
    disabled={loading}
    title="Refresh customer list"
    aria-label="Refresh customer list"
  >
    <RefreshCw
      size={18}
      className={loading ? "refresh-spinning" : ""}
    />
  </button>
</div>


        </div>

        {error && <div className="customer-error">{error}</div>}

        {loading ? (
          <p className="customer-message">Loading customers...</p>
        ) : (
          <div className="table-wrapper">
            <table className="customers-table">
              <thead>
                <tr>
                  <th>Customer ID</th>
                  <th>Full Name</th>
                  <th>Email</th>
                  <th>Phone</th>
                  <th>Created At</th>
                  <th>Actions</th>
                </tr>
              </thead>

              <tbody>
                {customers.length === 0 ? (
                  <tr>
                    <td colSpan="6" className="customer-message">
                      No customers found.
                    </td>
                  </tr>
                ) : (
                  customers.map((customer)=> (
                    <tr key={customer.customerId}>
                      <td>#{customer.customerId}</td>

                      <td className="customer-name">
                        {customer.fullName}
                      </td>

                      <td>{customer.email}</td>
                      <td>{customer.phone}</td>

                      <td>
                        {customer.createdAt
                          ? new Date(
                              customer.createdAt
                            ).toLocaleDateString()
                          : "-"}
                      </td>

                      <td>
                        <div className="customer-actions">
                          <button
                            className="edit-action"
                            title="Edit customer"
                            onClick={() => openEditForm(customer)}
                          >
                            <Pencil size={16} />
                          </button>

{customer.canRegenerateActivationCode && (
  <button
    type="button"
    className="edit-action activation-regenerate-action"
    title="Regenerate Activation Code"
    aria-label="Regenerate Activation Code"
    disabled={saving}
    onClick={() => handleRegenerateCode(customer)}
  >
    <RefreshCw size={17} />
  </button>
)}
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}

<div
  className="customer-table-footer"
  style={{
    display: "flex",
    justifyContent: "space-between",
    alignItems: "center",
    flexWrap: "wrap",
    gap: "12px",
  }}
>
  <span>
    Showing{" "}
    {totalCustomers === 0 ? 0 : page * pageSize + 1}
    {" - "}
    {Math.min((page + 1) * pageSize, totalCustomers)}
    {" of "}
    {totalCustomers} customers
  </span>

  <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
    <label htmlFor="customer-page-size">Rows per page:</label>

    <select
      id="customer-page-size"
      value={pageSize}
      onChange={(e) => {
        setPageSize(Number(e.target.value));
        setPage(0);
      }}
    >
      <option value={10}>10</option>
      <option value={20}>20</option>
      <option value={50}>50</option>
    </select>

    <button
      type="button"
      onClick={() => setPage((current) => current - 1)}
      disabled={page === 0 || loading}
    >
      Previous
    </button>

    <span>
      Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
    </span>

    <button
      type="button"
      onClick={() => setPage((current) => current + 1)}
      disabled={page + 1 >= totalPages || loading}
    >
      Next
    </button>
  </div>
</div>
      </section>

      {showForm && (
        <div className="customer-modal-overlay">
          <div className="customer-modal">
            <div className="customer-modal-header">
              <div>
                <h3>
                  {editingCustomer ? "Edit Customer" : "Add New Customer"}
                </h3>

                <p>
                  {editingCustomer
                    ? "Update customer information"
                    : "Enter the customer details below"}
                </p>
              </div>

              <button
                className="modal-close-btn"
                onClick={() => setShowForm(false)}
              >
                <X size={20} />
              </button>
            </div>

            <form onSubmit={handleSubmit}>
              <label>Full Name</label>
              <input
                name="fullName"
                value={formData.fullName}
                onChange={handleChange}
                placeholder="Enter full name"
                maxLength="100"
                required
              />

              <label>Email Address</label>
              <input
                type="email"
                name="email"
                value={formData.email}
                onChange={handleChange}
                placeholder="Enter email address"
                maxLength="150"
                required
              />

<label>Phone Number</label>
<input
  type="tel"
  name="phone"
  value={formData.phone}
  onChange={handleChange}
  placeholder="Enter 10-digit phone number"
  pattern="([+]91)?[0-9]{10}"
  title="Enter 10 digits, or 10 digits with optional +91 prefix"
  maxLength={13}
  required
/>

              <div className="customer-modal-actions">
                <button
                  type="button"
                  className="cancel-btn"
                  onClick={() => setShowForm(false)}
                >
                  Cancel
                </button>

                <button type="submit" disabled={saving}>
                  {saving
                    ? "Saving..."
                    : editingCustomer
                      ? "Update Customer"
                      : "Save Customer"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

export default Customers;
