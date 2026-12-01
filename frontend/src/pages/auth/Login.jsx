
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { LockKeyhole, Landmark, UserRound } from "lucide-react";
import {
  setCredentials,
  setCustomerSession,
  clearCredentials,
} from "../../services/api";
function Login({ onLoginSuccess, onCustomerLoginSuccess }) {
  const navigate = useNavigate();

  const [loginType, setLoginType] = useState("admin");

  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");

  const [fullName, setFullName] = useState("");
  const [accountNumber, setAccountNumber] = useState("");

  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleAdminLogin = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
      const response = await fetch(
        "http://localhost:8080/api/customers",
        {
          headers: {
            Authorization: `Basic ${btoa(`${username}:${password}`)}`,
          },
        }
      );

      if (!response.ok) {
        throw new Error(
          response.status === 401
            ? "Invalid username or password."
            : `Login failed (${response.status}).`
        );
      }

      setCredentials(username, password);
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
    setError("");
    setLoading(true);

    try {
      clearCredentials();

      const response = await fetch(
        "http://localhost:8080/api/customers/customer-login",
        {
          method: "POST",
          credentials: "include",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            fullName,
            accountNumber,
          }),
        }
      );

      const data = await response.json().catch(() => null);

      if (!response.ok) {
        throw new Error(
          data?.message || "Invalid customer name or account number."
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

  return (
    <div className="login-page">
      <form
        className="login-card"
        onSubmit={
          loginType === "admin"
            ? handleAdminLogin
            : handleCustomerLogin
        }
      >
        <div className="login-logo">
          <Landmark size={30} />
        </div>

        <h1>NovaBank</h1>
        <p>Welcome! Sign in to continue.</p>

        <div className="login-tabs">
          <button
            type="button"
            className={loginType === "admin" ? "active" : ""}
            onClick={() => {
              setLoginType("admin");
              setError("");
            }}
          >
            Admin Login
          </button>

          <button
            type="button"
            className={loginType === "customer" ? "active" : ""}
            onClick={() => {
              setLoginType("customer");
              setError("");
            }}
          >
            Customer Login
          </button>
        </div>

        {loginType === "admin" ? (
          <>
            <label>Username</label>
            <input
              type="text"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="Enter admin username"
              required
            />

            <label>Password</label>
            <div className="password-input">
              <LockKeyhole size={18} />
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter password"
                required
              />
            </div>
          </>
        ) : (
          <>
            <label>Customer Full Name</label>
            <div className="password-input">
              <UserRound size={18} />
              <input
                type="text"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder="Enter your full name"
                required
              />
            </div>

            <label>Account Number</label>
            <input
              type="text"
              value={accountNumber}
              onChange={(e) => setAccountNumber(e.target.value)}
              placeholder="Enter your account number"
              required
            />
          </>
        )}

        {error && <div className="login-error">{error}</div>}

        <button type="submit" disabled={loading}>
          {loading
            ? "Signing in..."
            : loginType === "admin"
              ? "Sign In as Admin"
              : "Sign In as Customer"}
        </button>
      </form>
    </div>
  );
}

export default Login;
