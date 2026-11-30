
import { useState } from "react";
import { Routes, Route, Navigate } from "react-router-dom";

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


function App() {
  const [isAuthenticated, setIsAuthenticated] = useState(false);

  return (
    <Routes>
      <Route
        path="/login"
        element={
          isAuthenticated ? (
            <Navigate to="/" replace />
          ) : (
            <Login onLoginSuccess={() => setIsAuthenticated(true)} />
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
                <Topbar />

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
