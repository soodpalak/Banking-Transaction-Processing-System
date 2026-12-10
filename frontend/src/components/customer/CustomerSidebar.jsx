
import {
  Wallet,
  LayoutDashboard,
  ArrowDownToLine,
  ArrowUpFromLine,
  Send,
  History,
   Users
} from "lucide-react";
import { NavLink } from "react-router-dom";

const navigation = [
  {
    name: "Dashboard",
    icon: LayoutDashboard,
    path: "/customer",
    end: true
  },
  {
    name: "Deposit",
    icon: ArrowDownToLine,
    path: "/customer/deposit"
  },
  {
    name: "Withdraw",
    icon: ArrowUpFromLine,
    path: "/customer/withdraw"
  },
  {
    name: "Transfer",
    icon: Send,
    path: "/customer/transfer"
  },
  {
    name: "Beneficiaries",
    icon: Users,
    path: "/customer/beneficiaries"
  },
  {
    name: "Transaction History",
    icon: History,
    path: "/customer/history"
  }
];

function CustomerSidebar() {
  return (
    <aside className="sidebar customer-sidebar">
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
              end={item.end || false}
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

export default CustomerSidebar;
