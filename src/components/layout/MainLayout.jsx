import { Outlet, useOutletContext } from "react-router";
import Sidebar from "../layout/Sidebar";
import Topbar from "../layout/Topbar";
import EmailVerifyBanner from "./EmailVerifyBanner";
import { useSidebarState } from "../../hooks/useSidebarState";

function MainLayout({ children }) {
  const { user } = useOutletContext();
  const { collapsed, setCollapsed, mobileOpen, setMobileOpen } = useSidebarState();

  return (
    <div className="flex h-screen overflow-hidden bg-[#F4F6FA] text-zinc-900 dark:bg-zinc-950 dark:text-white">
      <Sidebar
        role={user.role}
        collapsed={collapsed}
        setCollapsed={setCollapsed}
        mobileOpen={mobileOpen}
        onCloseMobile={() => setMobileOpen(false)}
      />

      <div className="flex min-w-0 flex-1 flex-col">
        <Topbar user={user} onMenuClick={() => setMobileOpen(true)} />
        <EmailVerifyBanner />
        {/* relative: absolutely positioned bits (sr-only text, hidden picker inputs) stay inside this
            scroller instead of stretching the whole page and giving it a second scrollbar */}
        <main className="relative flex-1 overflow-y-auto p-3 sm:p-6">
          {children ?? <Outlet context={{ user }} />}
        </main>
      </div>

      {/* Dims the page behind the phone drawer */}
      {mobileOpen && (
        <div
          aria-hidden="true"
          onClick={() => setMobileOpen(false)}
          className="fixed inset-0 z-30 bg-black/40 md:hidden"
        />
      )}
    </div>
  );
}

export default MainLayout;