
import { useEffect, useState } from "react";
import { Routes, Route, Navigate, useNavigate } from "react-router-dom";

import "./App.css";

import Accounts from "./pages/admin/Accounts";
import Sidebar from "./components/Sidebar";
import Topbar from "./components/Topbar";
import Dashboard from "./pages/admin/Dashboard";
import Login from "./pages/auth/Login";
import Reports from "./pages/admin/Reports";
import Customers from "./pages/admin/Customers";
import Transactions from "./pages/admin/Transactions";
import FailedTransactions from "./pages/admin/FailedTransactions";
import CustomerDashboard from "./pages/customer/CustomerDashboard";

import {
  clearCredentials,
  apiRequest,
} from "./services/api";

const API_BASE_URL = "http://localhost:8080";

function App() {
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [customer, setCustomer] = useState(null);
  const [isRestoring, setIsRestoring] = useState(true);

  const navigate = useNavigate();

  useEffect(() => {
    const restoreSession = async () => {
      try {
        const customerResponse = await fetch(
          `${API_BASE_URL}/api/customers/my-profile`,
          { credentials: "include" }
        );

        if (customerResponse.ok) {
          const customerData = await customerResponse.json();
          setCustomer(customerData);
          return;
        }

        const adminResponse = await fetch(
          `${API_BASE_URL}/api/customers`,
          { credentials: "include" }
        );

        if (adminResponse.ok) {
          setIsAuthenticated(true);
        }
      } catch (error) {
        console.error("Session restoration failed:", error);
      } finally {
        setIsRestoring(false);
      }
    };

    restoreSession();
  }, []);

  const handleCustomerLogin = (customerData) => {
    setCustomer(customerData);
  };

  const handleAdminLogout = async () => {
    try {
      await fetch(`${API_BASE_URL}/api/admin/logout`, {
        method: "POST",
        credentials: "include",
      });
    } catch (error) {
      console.error("Admin logout request failed:", error);
    } finally {
      clearCredentials();
      setIsAuthenticated(false);
      setCustomer(null);
      navigate("/login", { replace: true });
    }
  };

  const handleCustomerLogout = async () => {
    try {
      await apiRequest("/api/customers/customer-logout", {
        method: "POST",
      });
    } catch (error) {
      console.error("Customer logout request failed:", error);
    } finally {
      clearCredentials();
      setCustomer(null);
      setIsAuthenticated(false);
      navigate("/login", { replace: true });
    }
  };

  if (isRestoring) {
    return <div className="app-loading">Restoring session...</div>;
  }

  return (
    <Routes>
      <Route
        path="/login"
        element={
          isAuthenticated ? (
            <Navigate to="/" replace />
          ) : customer ? (
            <Navigate to="/customer" replace />
          ) : (
            <Login
              onLoginSuccess={() => setIsAuthenticated(true)}
              onCustomerLoginSuccess={handleCustomerLogin}
            />
          )
        }
      />

      <Route
        path="/customer/*"
        element={
          customer ? (
            <CustomerDashboard
              customer={customer}
              onLogout={handleCustomerLogout}
            />
          ) : (
            <Navigate to="/login" replace />
          )
        }
      />

      <Route
        path="/*"
        element={
          isAuthenticated ? (
            <div className="app-layout">
              <Sidebar />

              <main className="main-content">
                <Topbar onLogout={handleAdminLogout} />

                <Routes>
                  <Route path="/" element={<Dashboard />} />
                  <Route path="/customers" element={<Customers />} />
                  <Route path="/accounts" element={<Accounts />} />
                  <Route path="/transactions" element={<Transactions />} />
                  <Route
                    path="/failed-transactions"
                    element={<FailedTransactions />}
                  />
                  <Route path="/reports" element={<Reports />} />
                </Routes>
              </main>
            </div>
          ) : (
            <Navigate to="/login" replace />
          )
        }
      />
    </Routes>
  );
}

export default App;
