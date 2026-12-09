import {
  BsPeople,
  BsGear,
  BsTrash,
  BsFolder,
  BsPersonCircle,
} from "react-icons/bs";
import { BiTask } from "react-icons/bi";
import { FiHome } from "react-icons/fi";
import { FaFileWaveform } from "react-icons/fa6";
import { IoDocumentText } from "react-icons/io5";
import { ROLE } from "../../config/constant/role";
import { FaRegBell } from "react-icons/fa";
import { LuBriefcase } from "react-icons/lu";

// SHARED BY HR AND ADMIN
const staff = [
  { to: "/dashboard", label: "Dashboard", icon: FiHome },
  // { to: "/job-postings", label: "Job Postings", icon: LuBriefcase },
  { to: "/project",   label: "Project",   icon: BiTask },
  // { to: "/inbox",     label: "Inbox",     icon: FaRegBell, badge: "unread" },
  { to: "/employee",  label: "Employee",  icon: BsPeople },
  { to: "/files",     label: "Files",     icon: BsFolder },
  { to: "/settings",   label: "Settings",   icon: BsGear },
];

export const sidebarItems = {
  // [ROLE.APPLICANT]: [
  //   { to: "/applicant/dashboard",        label: "Dashboard",        icon: FiHome },
  //   { to: "/inbox",     label: "Inbox",     icon: FaRegBell, badge: "unread" },
  //   { to: "/applicant/application-form", label: "Application Form", icon: FaFileWaveform },
  //   { to: "/applicant/documents",        label: "Documents",        icon: IoDocumentText },
  // ],

  // [ROLE.USER]: [
  //   { to: "/user/dashboard",   label: "Dashboard",   icon: FiHome },
  //   { to: "/user/application", label: "Application", icon: IoDocumentText },
  //   { to: "/user/profile",     label: "My Profile",  icon: BsPersonCircle },
  // ],

  [ROLE.HR]: staff,

  [ROLE.ADMIN]: [
    ...staff,
    { to: "/trash",    label: "Trash",    icon: BsTrash },
  ],
};
// the Super Admin sees what an Admin sees
sidebarItems[ROLE.SUPERADMIN] = sidebarItems[ROLE.ADMIN];