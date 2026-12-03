
import { useEffect, useRef, useState } from "react";
import { UserRound, ChevronDown, LogOut } from "lucide-react";

function CustomerTopbar({ customer, onProfileClick, onLogout }) {
  const [menuOpen, setMenuOpen] = useState(false);
  const menuRef = useRef(null);

  useEffect(() => {
    const handleClickOutside = (event) => {
      if (menuRef.current && !menuRef.current.contains(event.target)) {
        setMenuOpen(false);
      }
    };

    document.addEventListener("mousedown", handleClickOutside);

    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
    };
  }, []);

  return (
    <header className="topbar customer-topbar">
      <div className="topbar-left">
        <h2>Customer Portal</h2>
      </div>

      <div className="topbar-right" ref={menuRef}>
        <button
          type="button"
          className="customer-topbar-profile"
          onClick={() => setMenuOpen((previous) => !previous)}
          aria-label="Open profile menu"
        >
          <span className="customer-topbar-avatar">
            <UserRound size={19} />
          </span>

          <span className="customer-topbar-name">
            {customer?.fullName || "Customer"}
          </span>

          <ChevronDown size={16} />
        </button>

        {menuOpen && (
          <div className="customer-profile-dropdown">
            <button
              type="button"
              onClick={() => {
                setMenuOpen(false);
                onProfileClick();
              }}
            >
              <UserRound size={17} />
              My Profile
            </button>

            <button
              type="button"
              onClick={() => {
                setMenuOpen(false);
                onLogout();
              }}
            >
              <LogOut size={17} />
              Logout
            </button>
          </div>
        )}
      </div>
    </header>
  );
}

export default CustomerTopbar;
