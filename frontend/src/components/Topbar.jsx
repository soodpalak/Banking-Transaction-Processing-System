
import { useEffect, useRef, useState } from "react";
import {
  ChevronDown,
  CalendarDays,
  UserRound,
  LogOut
} from "lucide-react";

function Topbar({ onLogout }) {
  const [dropdownOpen, setDropdownOpen] = useState(false);
  const dropdownRef = useRef(null);

  useEffect(() => {
    function handleOutsideClick(event) {
      if (
        dropdownRef.current &&
        !dropdownRef.current.contains(event.target)
      ) {
        setDropdownOpen(false);
      }
    }

    document.addEventListener("mousedown", handleOutsideClick);

    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
    };
  }, []);

  return (
    <header className="topbar">
      <div className="topbar-heading">
        <h1>Overview</h1>
        <p>Welcome back! Here's what's happening with your bank today.</p>
      </div>

      <div className="topbar-actions">
        <div className="topbar-date">
          <CalendarDays size={17} />
         <span>
           {new Date().toLocaleDateString("en-IN", {
             day: "2-digit",
             month: "long",
             year: "numeric",
           })}
         </span>
        </div>

        <div className="topbar-profile-wrapper" ref={dropdownRef}>
          <button
            type="button"
            className="topbar-profile"
            onClick={() => setDropdownOpen((prev) => !prev)}
            aria-expanded={dropdownOpen}
            aria-label="Admin profile menu"
          >
            <div className="profile-avatar">AD</div>
            <ChevronDown
              size={15}
              className={dropdownOpen ? "profile-chevron open" : "profile-chevron"}
            />
          </button>

          {dropdownOpen && (
            <div className="topbar-dropdown">
              <div className="topbar-dropdown-admin">
                <UserRound size={18} />
                <span>Administrator</span>
              </div>

              <div className="topbar-dropdown-divider"></div>

              <button
                type="button"
                className="topbar-dropdown-logout"
                onClick={() => {
                  setDropdownOpen(false);
                  onLogout?.();
                }}
              >
                <LogOut size={17} />
                <span>Logout</span>
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}

export default Topbar;
