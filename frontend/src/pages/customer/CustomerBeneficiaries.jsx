
import { useEffect, useState } from "react";
import { apiRequest } from "../../services/api";
import {
  Users,
  Wallet,
  Plus,
  Trash2,
  Search,
  ShieldCheck,
  RefreshCw,
  AlertCircle,
  CheckCircle2
} from "lucide-react";

function CustomerBeneficiaries({ accounts = [] }) {
  const [selectedAccountId, setSelectedAccountId] = useState("");
  const [beneficiaries, setBeneficiaries] = useState([]);
  const [accountNumber, setAccountNumber] = useState("");
  const [verifiedRecipient, setVerifiedRecipient] = useState(null);
  const [loading, setLoading] = useState(false);
  const [verifying, setVerifying] = useState(false);
  const [saving, setSaving] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const selectedAccount = accounts.find(
    (account) => String(account.accountId) === String(selectedAccountId)
  );

  const styles = {
    page: {
      width: "100%",
      padding: "28px",
      boxSizing: "border-box",
      color: "#1e293b"
    },
    header: {
      display: "flex",
      justifyContent: "space-between",
      alignItems: "center",
      flexWrap: "wrap",
      gap: "16px",
      marginBottom: "28px"
    },
    title: {
      margin: 0,
      fontSize: "26px",
      fontWeight: 700,
      color: "#17365d"
    },
    subtitle: {
      margin: "7px 0 0",
      color: "#64748b",
      fontSize: "14px"
    },
    count: {
      display: "flex",
      alignItems: "center",
      gap: "9px",
      padding: "11px 17px",
      borderRadius: "10px",
      background: "#eff6ff",
      color: "#1d4ed8",
      fontWeight: 600,
      fontSize: "14px"
    },
    card: {
      background: "#ffffff",
      border: "1px solid #e2e8f0",
      borderRadius: "14px",
      padding: "24px",
      marginBottom: "22px",
      boxShadow: "0 3px 12px rgba(15, 23, 42, 0.04)"
    },
    label: {
      display: "block",
      marginBottom: "9px",
      fontSize: "14px",
      fontWeight: 600,
      color: "#334155"
    },
    select: {
      width: "100%",
      maxWidth: "480px",
      height: "46px",
      padding: "0 13px",
      border: "1px solid #cbd5e1",
      borderRadius: "9px",
      background: "#fff",
      color: "#1e293b",
      fontSize: "14px",
      outline: "none",
      boxSizing: "border-box"
    },
    accountNote: {
      margin: "12px 0 0",
      color: "#64748b",
      fontSize: "13px"
    },
    sectionHeading: {
      display: "flex",
      alignItems: "center",
      gap: "13px",
      marginBottom: "22px"
    },
    headingIcon: {
      width: "42px",
      height: "42px",
      display: "flex",
      alignItems: "center",
      justifyContent: "center",
      borderRadius: "11px",
      background: "#eaf2ff",
      color: "#1d4ed8",
      flexShrink: 0
    },
    sectionTitle: {
      margin: 0,
      fontSize: "18px",
      fontWeight: 700,
      color: "#17365d"
    },
    sectionSubtitle: {
      margin: "5px 0 0",
      fontSize: "13px",
      color: "#64748b"
    },
    inputRow: {
      display: "flex",
      gap: "12px",
      alignItems: "center",
      flexWrap: "wrap"
    },
    inputWrapper: {
      flex: "1 1 250px",
      minWidth: 0,
      height: "46px",
      display: "flex",
      alignItems: "center",
      gap: "10px",
      padding: "0 13px",
      border: "1px solid #cbd5e1",
      borderRadius: "9px",
      color: "#64748b",
      boxSizing: "border-box",
      background: "#fff"
    },
    input: {
      width: "100%",
      minWidth: 0,
      height: "100%",
      border: "none",
      outline: "none",
      background: "transparent",
      color: "#1e293b",
      fontSize: "14px"
    },
    primaryButton: {
      height: "46px",
      display: "inline-flex",
      alignItems: "center",
      justifyContent: "center",
      gap: "8px",
      padding: "0 20px",
      border: "none",
      borderRadius: "9px",
      background: "#173b67",
      color: "#fff",
      fontSize: "14px",
      fontWeight: 600,
      cursor: "pointer"
    },
    verifiedCard: {
      marginTop: "22px",
      padding: "19px",
      border: "1px solid #bbf7d0",
      borderRadius: "12px",
      background: "#f0fdf4"
    },
    verifiedHeading: {
      display: "flex",
      alignItems: "center",
      gap: "9px",
      color: "#15803d",
      fontSize: "15px",
      marginBottom: "16px"
    },
    detailRow: {
      display: "flex",
      justifyContent: "space-between",
      alignItems: "center",
      flexWrap: "wrap",
      gap: "8px",
      padding: "10px 0",
      borderBottom: "1px solid #dcfce7",
      fontSize: "13px"
    },
    detailLabel: {
      color: "#64748b"
    },
    detailValue: {
      color: "#1e293b",
      fontWeight: 600,
      overflowWrap: "anywhere"
    },
    addButton: {
      ...{
        marginTop: "17px",
        height: "43px",
        padding: "0 17px",
        display: "inline-flex",
        alignItems: "center",
        justifyContent: "center",
        gap: "8px",
        border: "none",
        borderRadius: "8px",
        background: "#15803d",
        color: "#fff",
        fontSize: "14px",
        fontWeight: 600,
        cursor: "pointer"
      }
    },
    alert: {
      display: "flex",
      alignItems: "center",
      gap: "10px",
      padding: "13px 16px",
      borderRadius: "9px",
      marginBottom: "17px",
      fontSize: "13px"
    },
    error: {
      background: "#fef2f2",
      color: "#b91c1c",
      border: "1px solid #fecaca"
    },
    success: {
      background: "#f0fdf4",
      color: "#15803d",
      border: "1px solid #bbf7d0"
    },
    listHeading: {
      display: "flex",
      justifyContent: "space-between",
      alignItems: "center",
      gap: "14px",
      marginBottom: "18px"
    },
    refreshButton: {
      width: "39px",
      height: "39px",
      display: "flex",
      alignItems: "center",
      justifyContent: "center",
      border: "1px solid #dbe3ed",
      borderRadius: "9px",
      background: "#fff",
      color: "#173b67",
      cursor: "pointer"
    },
    beneficiaryList: {
      display: "grid",
      gridTemplateColumns: "repeat(auto-fill, minmax(min(100%, 290px), 1fr))",
      gap: "14px"
    },
    beneficiaryItem: {
      display: "flex",
      alignItems: "flex-start",
      gap: "13px",
      padding: "17px",
      border: "1px solid #e2e8f0",
      borderRadius: "12px",
      background: "#fff",
      minWidth: 0
    },
    avatar: {
      width: "43px",
      height: "43px",
      flexShrink: 0,
      display: "flex",
      alignItems: "center",
      justifyContent: "center",
      borderRadius: "50%",
      background: "#eaf2ff",
      color: "#1d4ed8",
      fontSize: "17px",
      fontWeight: 700
    },
    beneficiaryDetails: {
      flex: 1,
      minWidth: 0
    },
    beneficiaryName: {
      margin: "1px 0 6px",
      color: "#17365d",
      fontSize: "15px",
      fontWeight: 700,
      overflowWrap: "anywhere"
    },
    beneficiaryAccount: {
      margin: "0 0 5px",
      color: "#475569",
      fontSize: "13px",
      overflowWrap: "anywhere"
    },
    bankName: {
      display: "block",
      color: "#64748b",
      fontSize: "12px",
      marginBottom: "7px"
    },
    date: {
      display: "block",
      color: "#94a3b8",
      fontSize: "11px"
    },
    itemActions: {
      display: "flex",
      flexDirection: "column",
      alignItems: "flex-end",
      gap: "12px",
      flexShrink: 0
    },
    verifiedBadge: {
      display: "inline-flex",
      alignItems: "center",
      gap: "5px",
      padding: "5px 8px",
      borderRadius: "20px",
      background: "#dcfce7",
      color: "#15803d",
      fontSize: "11px",
      fontWeight: 600
    },
    deleteButton: {
      width: "34px",
      height: "34px",
      display: "flex",
      alignItems: "center",
      justifyContent: "center",
      border: "1px solid #fecaca",
      borderRadius: "8px",
      background: "#fff5f5",
      color: "#dc2626",
      cursor: "pointer"
    },
    emptyState: {
      padding: "35px 20px",
      textAlign: "center",
      border: "1px dashed #cbd5e1",
      borderRadius: "12px",
      background: "#f8fafc",
      color: "#64748b"
    },
    emptyIcon: {
      color: "#94a3b8",
      marginBottom: "10px"
    },
    emptyTitle: {
      margin: "0 0 7px",
      color: "#334155",
      fontSize: "16px"
    },
    emptyText: {
      margin: 0,
      fontSize: "13px",
      lineHeight: 1.5
    }
  };

  useEffect(() => {
    if (!selectedAccountId && accounts.length > 0) {
      const activeAccount = accounts.find(
        (account) => account.status === "ACTIVE"
      );

      if (activeAccount) {
        setSelectedAccountId(String(activeAccount.accountId));
      }
    }
  }, [accounts, selectedAccountId]);

  const loadBeneficiaries = async (accountId) => {
    if (!accountId) {
      setBeneficiaries([]);
      return;
    }

    try {
      setLoading(true);
      setError("");

      const data = await apiRequest(
        `/api/beneficiaries/account/${accountId}`
      );

      setBeneficiaries(data || []);
    } catch (err) {
      setError(err.message || "Unable to load beneficiaries.");
      setBeneficiaries([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (selectedAccountId) {
      loadBeneficiaries(selectedAccountId);
    } else {
      setBeneficiaries([]);
    }

    setVerifiedRecipient(null);
    setAccountNumber("");
    setError("");
    setMessage("");
  }, [selectedAccountId]);

  const handleVerify = async (event) => {
    event.preventDefault();

    if (!selectedAccountId) {
      setError("Please select your source account.");
      return;
    }

    if (!accountNumber.trim()) {
      setError("Please enter beneficiary account number.");
      return;
    }

    try {
      setVerifying(true);
      setError("");
      setMessage("");
      setVerifiedRecipient(null);

      const data = await apiRequest(
        `/api/beneficiaries/verify/${selectedAccountId}/${encodeURIComponent(
          accountNumber.trim()
        )}`
      );

      setVerifiedRecipient(data);
      setMessage("Account verified successfully.");
    } catch (err) {
      setError(err.message || "Unable to verify account.");
    } finally {
      setVerifying(false);
    }
  };

  const handleAdd = async () => {
    if (!verifiedRecipient || !selectedAccountId) return;

    try {
      setSaving(true);
      setError("");
      setMessage("");

      await apiRequest(`/api/beneficiaries/${selectedAccountId}`, {
        method: "POST",
        body: JSON.stringify({
          accountNumber: verifiedRecipient.accountNumber
        })
      });

      setMessage("Beneficiary added successfully.");
      setAccountNumber("");
      setVerifiedRecipient(null);

      await loadBeneficiaries(selectedAccountId);
    } catch (err) {
      setError(err.message || "Unable to add beneficiary.");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (beneficiaryId) => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this beneficiary?"
    );

    if (!confirmed) return;

    try {
      setDeletingId(beneficiaryId);
      setError("");
      setMessage("");

      await apiRequest(
        `/api/beneficiaries/${selectedAccountId}/${beneficiaryId}`,
        { method: "DELETE" }
      );

      setMessage("Beneficiary deleted successfully.");
      await loadBeneficiaries(selectedAccountId);
    } catch (err) {
      setError(err.message || "Unable to delete beneficiary.");
    } finally {
      setDeletingId(null);
    }
  };

  const formatDate = (date) => {
    if (!date) return "Recently added";

    return new Date(date).toLocaleDateString("en-IN", {
      day: "2-digit",
      month: "short",
      year: "numeric"
    });
  };

  const buttonDisabled = (disabled) => ({
    opacity: disabled ? 0.55 : 1,
    cursor: disabled ? "not-allowed" : "pointer"
  });

  return (
    <div style={styles.page}>
      <div style={styles.header}>
        <div>
          <h1 style={styles.title}>Beneficiaries</h1>
          <p style={styles.subtitle}>
            Manage the accounts saved for your money transfers.
          </p>
        </div>

        <div style={styles.count}>
          <Users size={18} />
          <span>{beneficiaries.length} Saved</span>
        </div>
      </div>

      <div style={styles.card}>
        <label htmlFor="beneficiary-source-account" style={styles.label}>
          Select Your Account
        </label>

        <select
          id="beneficiary-source-account"
          style={styles.select}
          value={selectedAccountId}
          onChange={(event) => setSelectedAccountId(event.target.value)}
        >
          <option value="">Choose an account</option>

          {accounts.map((account) => (
            <option
              key={account.accountId}
              value={account.accountId}
              disabled={account.status !== "ACTIVE"}
            >
              {account.accountNumber} — ₹
              {Number(account.balance || 0).toLocaleString("en-IN", {
                minimumFractionDigits: 2
              })}
            </option>
          ))}
        </select>

        {selectedAccount && (
          <p style={styles.accountNote}>
            Beneficiaries saved for account:{" "}
            <strong>{selectedAccount.accountNumber}</strong>
          </p>
        )}
      </div>

      {!selectedAccountId ? (
        <div style={styles.emptyState}>
          <Wallet size={34} style={styles.emptyIcon} />
          <h3 style={styles.emptyTitle}>Select an account first</h3>
          <p style={styles.emptyText}>
            Choose your account to view and manage its beneficiaries.
          </p>
        </div>
      ) : (
        <>
          <div style={styles.card}>
            <div style={styles.sectionHeading}>
              <div style={styles.headingIcon}>
                <Plus size={20} />
              </div>
              <div>
                <h2 style={styles.sectionTitle}>Add New Beneficiary</h2>
                <p style={styles.sectionSubtitle}>
                  Verify the account before saving it.
                </p>
              </div>
            </div>

            <form onSubmit={handleVerify}>
              <label
                htmlFor="beneficiary-account-number"
                style={styles.label}
              >
                Beneficiary Account Number
              </label>

              <div style={styles.inputRow}>
                <div style={styles.inputWrapper}>
                  <Search size={18} />
                  <input
                    id="beneficiary-account-number"
                    type="text"
                    style={styles.input}
                    value={accountNumber}
                    onChange={(event) => {
                      setAccountNumber(event.target.value);
                      setVerifiedRecipient(null);
                      setError("");
                      setMessage("");
                    }}
                    placeholder="Enter account number"
                    maxLength={20}
                    required
                  />
                </div>

                <button
                  type="submit"
                  style={{
                    ...styles.primaryButton,
                    ...buttonDisabled(verifying || !accountNumber.trim())
                  }}
                  disabled={verifying || !accountNumber.trim()}
                >
                  {verifying ? "Verifying..." : "Verify Account"}
                </button>
              </div>
            </form>

            {verifiedRecipient && (
              <div style={styles.verifiedCard}>
                <div style={styles.verifiedHeading}>
                  <CheckCircle2 size={20} />
                  <strong>Account Verified</strong>
                </div>

                <div style={styles.detailRow}>
                  <span style={styles.detailLabel}>Beneficiary Name</span>
                  <strong style={styles.detailValue}>
                    {verifiedRecipient.customerName ||
                      verifiedRecipient.beneficiaryName ||
                      "Verified recipient"}
                  </strong>
                </div>

                <div style={styles.detailRow}>
                  <span style={styles.detailLabel}>Account Number</span>
                  <strong style={styles.detailValue}>
                    {verifiedRecipient.accountNumber}
                  </strong>
                </div>

                <div style={{ ...styles.detailRow, borderBottom: "none" }}>
                  <span style={styles.detailLabel}>Bank Name</span>
                  <strong style={styles.detailValue}>FINORA BANK</strong>
                </div>

                <button
                  type="button"
                  style={{
                    ...styles.addButton,
                    ...buttonDisabled(saving)
                  }}
                  onClick={handleAdd}
                  disabled={saving}
                >
                  <Plus size={17} />
                  {saving ? "Saving..." : "Add Beneficiary"}
                </button>
              </div>
            )}
          </div>

          {error && (
            <div style={{ ...styles.alert, ...styles.error }}>
              <AlertCircle size={18} />
              <span>{error}</span>
            </div>
          )}

          {message && (
            <div style={{ ...styles.alert, ...styles.success }}>
              <CheckCircle2 size={18} />
              <span>{message}</span>
            </div>
          )}

          <div style={styles.card}>
            <div style={styles.listHeading}>
              <div>
                <h2 style={styles.sectionTitle}>Saved Beneficiaries</h2>
                <p style={styles.sectionSubtitle}>
                  Accounts linked to your selected source account.
                </p>
              </div>

              <button
                type="button"
                style={{
                  ...styles.refreshButton,
                  ...buttonDisabled(loading)
                }}
                onClick={() => loadBeneficiaries(selectedAccountId)}
                disabled={loading}
                aria-label="Refresh beneficiaries"
              >
                <RefreshCw
                  size={17}
                  style={{
                    animation: loading ? "spin 1s linear infinite" : "none"
                  }}
                />
              </button>
            </div>

            {loading ? (
              <p style={styles.sectionSubtitle}>
                Loading beneficiaries...
              </p>
            ) : beneficiaries.length === 0 ? (
              <div style={styles.emptyState}>
                <Users size={34} style={styles.emptyIcon} />
                <h3 style={styles.emptyTitle}>No beneficiaries saved</h3>
                <p style={styles.emptyText}>
                  Add a beneficiary using the account verification form above.
                </p>
              </div>
            ) : (
              <div style={styles.beneficiaryList}>
                {beneficiaries.map((beneficiary) => (
                  <div
                    style={styles.beneficiaryItem}
                    key={beneficiary.beneficiaryId}
                  >
                    <div style={styles.avatar}>
                      {beneficiary.beneficiaryName?.charAt(0)?.toUpperCase() ||
                        "B"}
                    </div>

                    <div style={styles.beneficiaryDetails}>
                      <h3 style={styles.beneficiaryName}>
                        {beneficiary.beneficiaryName || "Beneficiary"}
                      </h3>
                      <p style={styles.beneficiaryAccount}>
                        {beneficiary.accountNumber}
                      </p>
                      <span style={styles.bankName}>
                        {beneficiary.bankName || "FINORA BANK"}
                      </span>
                      <small style={styles.date}>
                        Added on {formatDate(beneficiary.createdAt)}
                      </small>
                    </div>

                    <div style={styles.itemActions}>
                      <span style={styles.verifiedBadge}>
                        <ShieldCheck size={15} />
                        Verified
                      </span>

                      <button
                        type="button"
                        style={{
                          ...styles.deleteButton,
                          ...buttonDisabled(
                            deletingId === beneficiary.beneficiaryId
                          )
                        }}
                        onClick={() =>
                          handleDelete(beneficiary.beneficiaryId)
                        }
                        disabled={deletingId === beneficiary.beneficiaryId}
                        aria-label="Delete beneficiary"
                      >
                        {deletingId === beneficiary.beneficiaryId ? (
                          "..."
                        ) : (
                          <Trash2 size={18} />
                        )}
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
}

export default CustomerBeneficiaries;
