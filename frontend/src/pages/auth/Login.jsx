
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { LockKeyhole, Landmark } from "lucide-react";
import { setCredentials, clearCredentials } from "../../services/api";
function Login({ onLoginSuccess })  {
  const navigate = useNavigate();

  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleLogin = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
   //   setCredentials(username, password);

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

  return (
    <div className="login-page">
      <form className="login-card" onSubmit={handleLogin}>
        <div className="login-logo">
          <Landmark size={30} />
        </div>

        <h1>Banking System</h1>
        <p>Sign in to access your admin dashboard</p>

        <label>Username</label>
        <input
          type="text"
          value={username}
          onChange={(e) => setUsername(e.target.value)}
          placeholder="Enter username"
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

        {error && <div className="login-error">{error}</div>}

        <button type="submit" disabled={loading}>
          {loading ? "Signing in..." : "Sign In"}
        </button>
      </form>
    </div>
  );
}

export default Login;
