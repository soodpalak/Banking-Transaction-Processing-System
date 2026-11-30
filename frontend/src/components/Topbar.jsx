
import { ChevronDown, CalendarDays } from "lucide-react";

function Topbar() {
  return (
    <header className="topbar">
      <div className="topbar-heading">
        <h1>Overview</h1>
        <p>Welcome back! Here's what's happening with your bank today.</p>
      </div>

      <div className="topbar-actions">
        <div className="topbar-date">
          <CalendarDays size={17} />
          <span>November 30, 2026</span>
        </div>

        <button className="topbar-profile">
          <div className="profile-avatar">AD</div>
          <ChevronDown size={15} />
        </button>
      </div>
    </header>
  );
}

export default Topbar;
