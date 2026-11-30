
import { useEffect, useState } from "react";
import {
  Search,
  Plus,
  Pencil,
  Users,
  X,
} from "lucide-react";
import { apiRequest } from "../../services/api";

function Customers() {
  const [customers, setCustomers] = useState([]);
  const [search, setSearch] = useState("");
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
      const data = await apiRequest("/api/customers");
      setCustomers(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadCustomers();
  }, []);

  const filteredCustomers = customers.filter((customer) => {
    const value = search.toLowerCase();

    return (
      customer.fullName?.toLowerCase().includes(value) ||
      customer.email?.toLowerCase().includes(value) ||
      customer.phone?.includes(value) ||
      String(customer.customerId).includes(value)
    );
  });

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

const handleSubmit = async (e) => {
  e.preventDefault();

  try {
    setSaving(true);
    setError("");
    setCreationResult(null);

    if (editingCustomer) {
      await apiRequest(`/api/customers/${editingCustomer.customerId}`, {
        method: "PUT",
        body: JSON.stringify(formData),
      });
    } else {
      // Create customer
      const createdCustomer = await apiRequest("/api/customers", {
        method: "POST",
        body: JSON.stringify(formData),
      });

      // Fetch automatically generated account
      const accounts = await apiRequest(
        `/api/accounts/customer/${createdCustomer.customerId}`
      );

      setCreationResult({
        customer: createdCustomer,
        account: accounts[0] || null,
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
  <section
    className="panel"
    style={{
      marginBottom: "22px",
      padding: "22px",
      border: "1px solid #bbf7d0",
      background: "#f0fdf4",
    }}
  >
    <div style={{ display: "flex", justifyContent: "space-between" }}>
      <div>
        <h3 style={{ color: "#166534", marginTop: 0 }}>
          Customer Created Successfully!
        </h3>
        <p style={{ marginBottom: "8px" }}>
          Customer: <strong>{creationResult.customer.fullName}</strong>
        </p>
        <p style={{ margin: 0 }}>
          Customer ID: #{creationResult.customer.customerId}
        </p>
      </div>
      <button
        type="button"
        onClick={() => setCreationResult(null)}
        style={{
          border: "none",
          background: "transparent",
          cursor: "pointer",
          fontSize: "20px",
        }}
      >
        ×
      </button>
    </div>

    {creationResult.account ? (
      <div style={{ marginTop: "18px" }}>
        <p style={{ marginBottom: "6px", color: "#166534" }}>
          Automatically Generated Account Number
        </p>

        <div style={{ display: "flex", alignItems: "center", gap: "12px", flexWrap: "wrap" }}>
          <strong style={{ fontSize: "20px", letterSpacing: "1px" }}>
            {creationResult.account.accountNumber}
          </strong>

          <button
            type="button"
            onClick={async () => {
              try {
                await navigator.clipboard.writeText(
                  creationResult.account.accountNumber
                );
                setCopyMessage("Account number copied successfully!");
              } catch {
                setCopyMessage("Unable to copy. Please copy it manually.");
              }
            }}
            style={{
              padding: "9px 15px",
              background: "#183153",
              color: "#ffffff",
              border: "none",
              borderRadius: "7px",
              cursor: "pointer",
            }}
          >
            Copy Account Number
          </button>
        </div>

        <p style={{ marginTop: "10px", color: "#475569", fontSize: "13px" }}>
          Opening Balance: {creationResult.account.balance}
          {" | "}Status: {creationResult.account.status}
        </p>

        {copyMessage && (
          <p style={{ color: "#166534", fontSize: "13px" }}>
            {copyMessage}
          </p>
        )}

        <p style={{ color: "#166534", fontSize: "13px" }}>
          Please save this account number for future transactions.
        </p>
      </div>
    ) : (
      <p style={{ color: "#b45309", marginTop: "15px" }}>
        Customer created, but account details could not be retrieved.
        Please check the Accounts section.
      </p>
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
            <h3>{customers.length}</h3>
          </div>
        </div>
      </section>

      <section className="panel customers-panel">
        <div className="customers-toolbar">
          <div>
            <h3>Customer Directory</h3>
            <p>View and manage registered customers</p>
          </div>

          <div className="customer-search">
            <Search size={17} />
            <input
              type="text"
              placeholder="Search customers..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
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
                {filteredCustomers.length === 0 ? (
                  <tr>
                    <td colSpan="6" className="customer-message">
                      No customers found.
                    </td>
                  </tr>
                ) : (
                  filteredCustomers.map((customer) => (
                    <tr key={customer.customerId}>
                      <td>#{customer.customerId}</td>
                      <td className="customer-name">
                        {customer.fullName}
                      </td>
                      <td>{customer.email}</td>
                      <td>{customer.phone}</td>
                      <td>
                        {customer.createdAt
                          ? new Date(customer.createdAt).toLocaleDateString()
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


                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}

        <div className="customer-table-footer">
          Showing {filteredCustomers.length} of {customers.length} customers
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
                placeholder="Enter phone number"
                pattern="\+?[0-9]{10,15}"
                title="Enter 10 to 15 digits, optionally starting with +"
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
