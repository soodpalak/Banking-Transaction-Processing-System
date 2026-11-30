
import { useEffect, useState } from "react";
import {
  Users,
  Wallet,
  CheckCircle,
  XCircle,
  RefreshCw
} from "lucide-react";

import { apiRequest } from "../../services/api";

function Dashboard() {
  const [summary, setSummary] = useState(null);
//  const [recentTransactions, setRecentTransactions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  async function fetchDashboardData() {
    try {
      setLoading(true);
      setError("");

//       const [summaryData, transactionData] = await Promise.all([
//         apiRequest("/api/dashboard/summary"),
//         apiRequest("/api/dashboard/recent-transactions")
//       ]);
//
//       setSummary(summaryData);
//       setRecentTransactions(transactionData);
const data = await apiRequest("/api/dashboard/summary");
setSummary(data);
    } catch (err) {
      setError(err.message || "Unable to load dashboard data.");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    fetchDashboardData();
  }, []);

  if (loading) {
    return (
      <div className="dashboard-content">
        <h2>Loading dashboard data...</h2>
      </div>
    );
  }

  if (error) {
    return (
      <div className="dashboard-content">
        <h2>Dashboard Overview</h2>
        <p>{error}</p>
        <button onClick={fetchDashboardData}>Retry</button>
      </div>
    );
  }

  const totalTransactions =
    summary.successfulTransactions + summary.failedTransactions;

  const successPercentage =
    totalTransactions === 0
      ? 0
      : (summary.successfulTransactions / totalTransactions) * 100;

  const failurePercentage =
    totalTransactions === 0
      ? 0
      : (summary.failedTransactions / totalTransactions) * 100;

  const summaryCards = [
    {
      title: "Total Customers",
      value: summary.totalCustomers.toLocaleString("en-IN"),
      icon: Users
    },
    {
      title: "Total Accounts",
      value: summary.totalAccounts.toLocaleString("en-IN"),
      icon: Wallet
    },
    {
      title: "Active Accounts",
      value: summary.activeAccounts.toLocaleString("en-IN"),
      icon: Wallet
    },
    {
      title: "Successful Transactions",
      value: summary.successfulTransactions.toLocaleString("en-IN"),
      icon: CheckCircle
    },
    {
      title: "Failed Transactions",
      value: summary.failedTransactions.toLocaleString("en-IN"),
      icon: XCircle
    }
  ];

  return (
    <div className="dashboard-content">

      <div className="dashboard-welcome">
        <div>
          <h2>Dashboard Overview</h2>
          <p>Live overview of your banking operations.</p>
        </div>

        <button
          className="report-button"
          onClick={fetchDashboardData}
        >
          <RefreshCw size={16} />
          Refresh Data
        </button>
      </div>

      <div className="summary-grid">
        {summaryCards.map((card) => {
          const Icon = card.icon;

          return (
            <div className="summary-card" key={card.title}>
              <div className="summary-card-top">
                <div className="summary-icon">
                  <Icon size={21} />
                </div>
              </div>

              <p className="summary-title">{card.title}</p>
              <h3>{card.value}</h3>
            </div>
          );
        })}
      </div>

      <div className="dashboard-panels">
        <section className="panel activity-panel">
          <div className="panel-heading">
            <div>
              <h3>Transaction Summary</h3>
              <p>Actual transaction status from database</p>
            </div>
          </div>

          <div className="activity-stat">
            <span className="activity-dot success-dot"></span>

            <div>
              <strong>Successful</strong>
              <p>Transactions completed</p>
            </div>

            <strong>{successPercentage.toFixed(2)}%</strong>
          </div>

          <div className="activity-stat">
            <span className="activity-dot failed-dot"></span>

            <div>
              <strong>Failed</strong>
              <p>Transactions unsuccessful</p>
            </div>

            <strong>{failurePercentage.toFixed(2)}%</strong>
          </div>

          <div className="success-progress">
            <div
              style={{
                width: `${successPercentage}%`
              }}
            ></div>
          </div>

          <p className="activity-note">
            Total transactions: {totalTransactions.toLocaleString("en-IN")}
          </p>
        </section>
      </div>

{/*       <section className="panel recent-transactions-panel"> */}
{/*         <div className="panel-heading"> */}
{/*           <div> */}
{/*             <h3>Recent Transactions</h3> */}
{/*             <p>Latest 10 transactions from the database</p> */}
{/*           </div> */}
{/*         </div> */}

{/*         {recentTransactions.length === 0 ? ( */}
{/*           <p className="activity-note">No transactions found.</p> */}
{/*         ) : ( */}
{/*           <div className="transactions-table-wrapper"> */}
{/*             <table className="transactions-table"> */}
{/*               <thead> */}
{/*                 <tr> */}
{/*                   <th>Transaction ID</th> */}
{/*                   <th>Type</th> */}
{/*                   <th>Source Account</th> */}
{/*                   <th>Destination Account</th> */}
{/*                   <th>Amount</th> */}
{/*                   <th>Status</th> */}
{/*                   <th>Date & Time</th> */}
{/*                 </tr> */}
{/*               </thead> */}

{/*               <tbody> */}
{/*                 {recentTransactions.map((transaction) => ( */}
{/*                   <tr key={transaction.transactionId}> */}
{/*                     <td>{transaction.transactionId}</td> */}
{/*                     <td>{transaction.type}</td> */}
{/*                     <td>{transaction.sourceAccountNumber || "—"}</td> */}
{/*                     <td>{transaction.destinationAccountNumber || "—"}</td> */}
{/*                     <td> */}
{/*                       ₹{Number(transaction.amount).toLocaleString("en-IN", { */}
{/*                         minimumFractionDigits: 2, */}
{/*                         maximumFractionDigits: 2 */}
{/*                       })} */}
{/*                     </td> */}
{/*                     <td> */}
{/*                       <span */}
{/*                         className={`transaction-status ${ */}
{/*                           transaction.status === "SUCCESS" */}
{/*                             ? "status-success" */}
{/*                             : "status-failed" */}
{/*                         }`} */}
{/*                       > */}
{/*                         {transaction.status} */}
{/*                       </span> */}
{/*                     </td> */}
{/*                     <td> */}
{/*                       {transaction.createdAt */}
{/*                         ? new Date(transaction.createdAt).toLocaleString("en-IN") */}
{/*                         : "—"} */}
{/*                     </td> */}
{/*                   </tr> */}
{/*                 ))} */}
{/*               </tbody> */}
{/*             </table> */}
{/*           </div> */}
{/*         )} */}
{/*       </section> */}

    </div>
  );
}

export default Dashboard;
