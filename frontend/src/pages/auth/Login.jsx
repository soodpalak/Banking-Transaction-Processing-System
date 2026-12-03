
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  ArrowLeft,
  Landmark,
  ShieldCheck,
  UserRound,
  LockKeyhole,
  KeyRound,
  CheckCircle2,
   Eye,
    EyeOff,
} from "lucide-react";
import {

  setCustomerSession,
  clearCredentials,
} from "../../services/api";

const API_BASE_URL = "http://localhost:8080";

function Login({ onLoginSuccess, onCustomerLoginSuccess }) {
  const navigate = useNavigate();

  const [screen, setScreen] = useState("welcome");

  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
const [showPassword, setShowPassword] = useState(false);
const [showNewPassword, setShowNewPassword] = useState(false);
const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [accountNumber, setAccountNumber] = useState("");
  const [activationCode, setActivationCode] = useState("");
  const [activationVerified, setActivationVerified] = useState(false);

  const [error, setError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [loading, setLoading] = useState(false);

  const resetMessages = () => {
    setError("");
    setSuccessMessage("");
  };

  const goTo = (nextScreen) => {
    resetMessages();
    setScreen(nextScreen);
  };

  const handleAdminLogin = async (e) => {
    e.preventDefault();
    resetMessages();
    setLoading(true);

    try {
const response = await fetch(`${API_BASE_URL}/api/admin/login`, {
  method: "POST",
  credentials: "include",
  headers: {
    "Content-Type": "application/x-www-form-urlencoded",
  },
  body: new URLSearchParams({
    username,
    password,
  }),
});

const data = await response.json().catch(() => null);

if (!response.ok) {
  throw new Error(
    data?.message || "Invalid username or password"
  );
}

onLoginSuccess();
navigate("/");

      if (!response.ok) {
        throw new Error(
          response.status === 401
            ? "Invalid username or password."
            : `Login failed (${response.status}).`
        );
      }


      onLoginSuccess();
      navigate("/");
    } catch (err) {
      clearCredentials();
      setError(err.message || "Unable to connect to the backend.");
    } finally {
      setLoading(false);
    }
  };

  const handleCustomerLogin = async (e) => {
    e.preventDefault();
    resetMessages();
    setLoading(true);

    try {
      clearCredentials();

      const response = await fetch(
        `${API_BASE_URL}/api/customers/customer-login`,
        {
          method: "POST",
          credentials: "include",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            accountNumber: accountNumber.trim(),
            password,
          }),
        }
      );

      const data = await response.json().catch(() => null);

      if (!response.ok) {
        throw new Error(
          data?.message || "Invalid account number or password."
        );
      }

      setCustomerSession();
      onCustomerLoginSuccess(data);
      navigate("/customer");
    } catch (err) {
      setError(err.message || "Unable to connect to the backend.");
    } finally {
      setLoading(false);
    }
  };

  const handleActivationVerification = async (e) => {
    e.preventDefault();
    resetMessages();
    setLoading(true);

    try {
      const response = await fetch(
        `${API_BASE_URL}/api/customers/verify-activation`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            accountNumber: accountNumber.trim(),
            activationCode: activationCode.trim(),
          }),
        }
      );

      const data = await response.json().catch(() => null);

      if (!response.ok) {
        throw new Error(
          data?.message || "Invalid or expired activation code."
        );
      }

      setActivationVerified(true);
      setSuccessMessage("");
      setError("");
    } catch (err) {
      setActivationVerified(false);
      setError(err.message || "Unable to verify activation code.");
    } finally {
      setLoading(false);
    }
  };

  const handleCustomerActivation = async (e) => {
    e.preventDefault();
    resetMessages();

    if (password.length < 8) {
      setError("Password must contain at least 8 characters.");
      return;
    }

    if (password !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    setLoading(true);

    try {
      const response = await fetch(
        `${API_BASE_URL}/api/customers/activate`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            accountNumber: accountNumber.trim(),
            activationCode: activationCode.trim(),
            password,
          }),
        }
      );

      const data = await response.json().catch(() => null);

      if (!response.ok) {
        throw new Error(data?.message || "Customer activation failed.");
      }

      setActivationVerified(false);
      setActivationCode("");
      setPassword("");
      setConfirmPassword("");

      setScreen("customer-form");
      setSuccessMessage(
        "Account activated successfully! Please sign in with your new password."
      );
    } catch (err) {
      setError(err.message || "Unable to activate account.");
    } finally {
      setLoading(false);
    }
  };

  const goBack = () => {
    resetMessages();

    if (screen === "admin" || screen === "customer") {
      setScreen("welcome");
    } else if (screen === "customer-mode" || screen === "customer-form") {
      setScreen("customer");
      setActivationVerified(false);
      setPassword("");
      setConfirmPassword("");
    }
  };

  const renderHeader = (subtitle) => (
    <div className="finora-header">
      <div className="finora-logo">
        <Landmark size={30} />
      </div>
      <h1>FINORA BANK</h1>
      <p className="finora-tagline">Smart Banking. Secure Future.</p>
      <p className="finora-subtitle">{subtitle}</p>
    </div>
  );

  return (
    <div className="login-page finora-page">
      <div className="finora-card">
        {screen !== "welcome" && (
          <button
            type="button"
            className="finora-back"
            onClick={goBack}
            disabled={loading}
          >
            <ArrowLeft size={17} />
            Back
          </button>
        )}

        {screen === "welcome" && (
          <>
            {renderHeader("Welcome! Choose how you want to continue.")}

            <div className="finora-choice-list">
              <button
                type="button"
                className="finora-choice"
                onClick={() => goTo("admin")}
              >
                <div className="finora-choice-icon">
                  <ShieldCheck size={26} />
                </div>
                <div>
                  <h2>Admin Login</h2>
                  <p>Access the bank administration portal</p>
                </div>
              </button>

              <button
                type="button"
                className="finora-choice"
                onClick={() => goTo("customer")}
              >
                <div className="finora-choice-icon">
                  <UserRound size={26} />
                </div>
                <div>
                  <h2>Customer Login</h2>
                  <p>Access your personal banking account</p>
                </div>
              </button>
            </div>
          </>
        )}

        {screen === "admin" && (
          <>
            {renderHeader("Secure administrator access")}

            <form onSubmit={handleAdminLogin} className="finora-form">
              <label>Username</label>
              <input
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="Enter admin username"
                autoComplete="username"
                required
              />

              <label>Password</label>
              <div className="finora-input-icon">
                <LockKeyhole size={18} />
                <input
                 type={showPassword ? "text" : "password"}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Enter admin password"
                  autoComplete="current-password"
                  required
                />
                <button
                  type="button"
                  className="password-toggle"
                  onClick={() => setShowPassword(!showPassword)}
                  aria-label={showPassword ? "Hide password" : "Show password"}
                >
                  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>

              {error && <div className="login-error">{error}</div>}

              <button
                type="submit"
                className="finora-submit"
                disabled={loading}
              >
                {loading ? "Signing in..." : "Sign In as Admin"}
              </button>
            </form>
          </>
        )}

        {screen === "customer" && (
          <>
            {renderHeader("Welcome to your personal banking")}

            <div className="finora-choice-list">
              <button
                type="button"
                className="finora-choice"
                onClick={() => {
                  setPassword("");
                  setConfirmPassword("");
                  goTo("customer-form");
                }}
              >
                <div className="finora-choice-icon">
                  <LockKeyhole size={25} />
                </div>
                <div>
                  <h2>Existing User</h2>
                  <p>Sign in with your account number and password</p>
                </div>
              </button>

              <button
                type="button"
                className="finora-choice"
                onClick={() => {
                  setActivationVerified(false);
                  setActivationCode("");
                  setPassword("");
                  setConfirmPassword("");
                  goTo("customer-mode");
                }}
              >
                <div className="finora-choice-icon">
                  <KeyRound size={25} />
                </div>
                <div>
                  <h2>New User</h2>
                  <p>Activate your account and create a password</p>
                </div>
              </button>
            </div>
          </>
        )}

        {screen === "customer-mode" && (
          <>
            {renderHeader(
              activationVerified
                ? "Create your secure banking password"
                : "Verify your account to get started"
            )}

            <form
              className="finora-form"
              onSubmit={
                activationVerified
                  ? handleCustomerActivation
                  : handleActivationVerification
              }
            >
              {!activationVerified && (
                <>
                  <label>Account Number</label>
                  <input
                    type="text"
                    value={accountNumber}
                    onChange={(e) => {
                      setAccountNumber(e.target.value);
                      resetMessages();
                    }}
                    placeholder="Enter your account number"
                    required
                  />

                  <label>Activation Code</label>
                  <input
                    type="text"
                    value={activationCode}
                    onChange={(e) => {
                      setActivationCode(e.target.value);
                      resetMessages();
                    }}
                    placeholder="Enter activation code"
                    required
                  />

                  <button
                    type="submit"
                    className="finora-submit"
                    disabled={loading}
                  >
                    {loading ? "Verifying..." : "Verify Activation Code"}
                  </button>
                </>
              )}

              {activationVerified && (
                <>
                  <div className="finora-verified">
                    <CheckCircle2 size={19} />
                    Activation code verified
                  </div>

                  <label>Create Password</label>
                  <div className="finora-input-icon">
                    <LockKeyhole size={18} />
                    <input
                     type={showNewPassword ? "text" : "password"}
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      placeholder="Create password (minimum 8 characters)"
                      minLength={8}
                      maxLength={72}
                      autoComplete="new-password"
                      required
                    />
                    <button
                      type="button"
                      className="password-toggle"
                      onClick={() => setShowNewPassword(!showNewPassword)}
                      aria-label={showNewPassword ? "Hide password" : "Show password"}
                    >
                      {showNewPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                    </button>
                  </div>


                  <label>Confirm Password</label>
                  <div className="finora-input-icon">
                    <LockKeyhole size={18} />
                    <input
                      type={showConfirmPassword ? "text" : "password"}
                      value={confirmPassword}
                      onChange={(e) => setConfirmPassword(e.target.value)}
                      placeholder="Re-enter your password"
                      minLength={8}
                      maxLength={72}
                      autoComplete="new-password"
                      required
                    />
                    <button
                      type="button"
                      className="password-toggle"
                      onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                      aria-label={showConfirmPassword ? "Hide password" : "Show password"}
                    >
                      {showConfirmPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                    </button>
                  </div>

                  <button
                    type="submit"
                    className="finora-submit"
                    disabled={loading}
                  >
                    {loading ? "Activating..." : "Create Password & Activate"}
                  </button>
                </>
              )}

              {error && <div className="login-error">{error}</div>}
            </form>
          </>
        )}

        {screen === "customer-form" && (
          <>
            {renderHeader("Sign in to your account")}

            <form onSubmit={handleCustomerLogin} className="finora-form">
              <label>Account Number</label>
              <input
                type="text"
                value={accountNumber}
                onChange={(e) => setAccountNumber(e.target.value)}
                placeholder="Enter your account number"
                autoComplete="username"
                required
              />

              <label>Password</label>
              <div className="finora-input-icon">
                <LockKeyhole size={18} />
                <input
                  type={showPassword ? "text" : "password"}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Enter your password"
                  autoComplete="current-password"
                  required
                /><button
  type="button"
  className="password-toggle"
  onClick={() => setShowPassword(!showPassword)}
  aria-label={showPassword ? "Hide password" : "Show password"}
>
  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
</button>
              </div>

              {error && <div className="login-error">{error}</div>}
              {successMessage && (
                <div className="login-success">{successMessage}</div>
              )}

              <button
                type="submit"
                className="finora-submit"
                disabled={loading}
              >
                {loading ? "Signing in..." : "Sign In as Customer"}
              </button>
            </form>
          </>
        )}

        <div className="finora-footer">
          <span>FINORA BANK</span>
          <span>Secure Banking Experience</span>
        </div>
      </div>
    </div>
  );
}

export default Login;
