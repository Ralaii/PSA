import { FiLogOut } from "react-icons/fi";
import { CgProfile } from "react-icons/cg";
import { Link } from "react-router";

const menuClass = "flex items-center gap-3 w-full px-3 py-2 text-left text-sm semi-bold hover:bg-zinc-300 dark:hover-black cursor-pointer border-b border-zinc-200 dark:border-zinc-700"

function UserMenuDropdown({ onClose, onLogout, isLoggingOut }) {
  return(
    <div role="menu">
      <Link to="/profile" role="menuitem" onClick={onClose} className={menuClass}>
        <CgProfile/>Profile
      </Link>
      <button
        type="button"
        role="menuitem"
        disabled={isLoggingOut}
        onClick={() => {
          onClose();
          onLogout();
        }}
        className={menuClass}
      >
        <FiLogOut/>{isLoggingOut ? "Signing out…" : "Logout"}
      </button>
    </div>
  );
} 

export default UserMenuDropdown;