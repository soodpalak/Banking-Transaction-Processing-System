import CustomerSidebar from "./CustomerSidebar";
import CustomerTopbar from "./CustomerTopbar";

function CustomerLayout({ customer, onLogout, onProfileClick, children }) {
  return (
    <div className="app-layout customer-app-layout">
      <CustomerSidebar />

      <main className="main-content">
        <CustomerTopbar
          customer={customer}
          onProfileClick={onProfileClick}
          onLogout={onLogout}
        />

        <div className="customer-page-content">
          {children}
        </div>
      </main>
    </div>
  );
}

export default CustomerLayout;