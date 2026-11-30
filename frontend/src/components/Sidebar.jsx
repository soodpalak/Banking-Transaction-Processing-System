
import {
  LayoutDashboard,
  Users,
  Wallet,
  ArrowLeftRight,
  AlertCircle,
  FileBarChart,
  ClipboardList,
  Landmark,
  LogOut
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
          <Landmark size={25} />
        </div>
        <div>
<h2>NovaBank</h2>
          <span>Banking Management</span>
        </div>
      </div>

      <div className="sidebar-section-label">MAIN MENU</div>

      <nav className="sidebar-navigation">
        {navigation.map((item) => {
          const Icon = item.icon;

          return (
            <NavLink
              to={item.path}
              key={item.name}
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

      <div className="sidebar-bottom">
        <a
          href="#"
          className="sidebar-link"
          onClick={(event) => event.preventDefault()}
        >
          <LogOut size={19} />
          <span>Logout</span>
        </a>

        <div className="sidebar-footer">
          <div className="admin-avatar">AD</div>
          <div>
            <strong>Administrator</strong>
            <span>System Admin</span>
          </div>
        </div>
      </div>
    </aside>
  );
}

export default Sidebar;
