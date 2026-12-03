
import {
  LayoutDashboard,
  Users,
  Wallet,
  ArrowLeftRight,
  AlertCircle,
  FileBarChart
} from "lucide-react";

import { NavLink } from "react-router-dom";

const navigation = [
  { name: "Overview", icon: LayoutDashboard, path: "/" },
  { name: "Customers", icon: Users, path: "/customers" },
  { name: "Accounts", icon: Wallet, path: "/accounts" },
  { name: "Transactions", icon: ArrowLeftRight, path: "/transactions" },
  { name: "Failed Transactions", icon: AlertCircle, path: "/failed-transactions" },
  { name: "Reports", icon: FileBarChart, path: "/reports" },
];

function Sidebar() {
  return (
    <aside className="sidebar">
      <div className="sidebar-brand">
        <div className="brand-icon">
          <Wallet size={22} />
        </div>
        <span>FINORA BANK</span>
      </div>

      <nav className="sidebar-navigation">
        {navigation.map((item) => {
          const Icon = item.icon;

          return (
            <NavLink
              key={item.name}
              to={item.path}
              end={item.path === "/"}
              className={({ isActive }) =>
                `sidebar-link ${isActive ? "active" : ""}`
              }
            >
              <Icon size={19} />
              <span>{item.name}</span>
            </NavLink>
          );
        })}
      </nav>
    </aside>
  );
}

export default Sidebar;
