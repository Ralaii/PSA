import { BrowserRouter, Routes, Route } from "react-router";
import MainLayout from "./components/layout/MainLayout";
import Login from "./pages/Login";
import AcceptInvite from "./pages/AcceptInvite";
import AuthLayout from "./components/layout/AuthLayout";
import Dashboard from "./pages/Dashboard";
import Employee from "./pages/Employee";
import NotFound from "./pages/NotFound";
import Settings from "./pages/Settings";
import Trash from "./pages/Trash";
import Files from "./pages/Files";
import Contracts from "./pages/Contracts";
import EmployeeDetail from "./pages/EmployeeDetail";
import ProtectedRoute from "./components/layout/ProtectedRoute";
import GuestRoute from "./components/layout/GuestRoute";
import Project from "./pages/Project";
import ProjectDetails from "./pages/ProjectDetails";
import RoleRedirect from "./config/RoleRedirect";
import Profile from "./pages/Profile";
import ForgotPassword from "./pages/ForgotPassword";
import ResetPassword from "./pages/ResetPassword";
import VerifyEmail from "./pages/VerifyEmail";
import ResendVerification from "./pages/ResendVerification";
import EmployeeEdit from "./pages/EmployeeEdit";
import EmployeeCreate from "./pages/EmployeeCreate";
import NoAccess from "./pages/NoAccess";
// Turned-off pages (routes commented out below); bring their imports back with the routes:
// Register, Inbox, InboxDetail (./pages), UserDashboard, UserApplication, UserProfile (./pages/user),
// JobPosting, JobPostingDetail (./pages/hr), ApplicantForm (./pages/applicant), ROLE (./config/constant/role)
import { NO_ACCESS_PATH, ADMIN_ROLES, STAFF_ROLES } from "./config/constant/role";

const STAFF = STAFF_ROLES;

function App() {
  return(
    <BrowserRouter>
      <Routes>

        {/* ROUTES FOR AUTH */}
        <Route element={<GuestRoute/>}>
          <Route element={<AuthLayout/>}>
            <Route path="/login" element={<Login/>}/>
            {/* Self-registration is off: accounts come from invite links */}
            {/* <Route path="/register" element={<Register/>}/> */}
            <Route path="/invite/:token" element={<AcceptInvite/>}/>
            <Route path="/forgot-password" element={<ForgotPassword/>}/>
            <Route path="/reset-password/:token" element={<ResetPassword/>}/>
          </Route>
        </Route>

        {/* email confirmation links work signed in or out */}
        <Route element={<AuthLayout/>}>
          <Route path="/verify-email" element={<ResendVerification/>}/>
          <Route path="/verify-email/:token" element={<VerifyEmail/>}/>
        </Route>

        {/* ANY SIGNED-IN ROLE: "/" SENDS EACH ROLE TO ITS PORTAL; ROLES WITHOUT ONE GET NO-ACCESS */}
        <Route element={<ProtectedRoute/>}>
          <Route path="/" element={<RoleRedirect />} />
          <Route path={NO_ACCESS_PATH} element={<NoAccess />} />
        </Route>

{/* REMOVE FOR NOW AS IT IS NO LONGER REQUIRED IF SCALING IS REQUIRED, DO LOOK AT ApplicantFormService for the API CALLS AND LOOK FOR THE ApplicantForm PAGE FOR THE FORM COMPONENTS AND FLOW, THEN TRACE WHAT API IS CALLED ON THE BACKEND SIDE. SOME THINGS ARE NOT FINISHED IN THE FRONTEND SIDE, ESPECIALLY THE DASHBOARD AND DOCUMENTS PAGE, BUT THE FORM IS WORKING AND SUBMISSION IS WORKING.

        APPLICANT ROUTES 
        <Route element={<ProtectedRoute roles={[ROLE.APPLICANT]}/>}>
          <Route element={<MainLayout/>}>
            <Route path="/applicant/dashboard" />
            <Route path="/applicant/application-form" element={<ApplicantForm/>} />
            <Route path="/applicant/documents" />
          </Route>
        </Route>

        USER/EMPLOYEE ROUTES
        <Route element={<ProtectedRoute roles={[ROLE.USER]}/>}>
          <Route element={<MainLayout/>}>
            <Route path="/user/dashboard" element={<UserDashboard/>}/>
            <Route path="/user/application" element={<UserApplication/>}/>
            <Route path="/user/profile" element={<UserProfile/>}/>
          </Route>
        </Route>
           */}

        {/* HR AND ADMIN */}
        <Route element={<ProtectedRoute roles={STAFF} />}>
          <Route element={<MainLayout />}>
            <Route path="/dashboard" element={<Dashboard />} />
            {/* <Route path="/job-postings" element={<JobPosting />} /> REMOVE JOB POSTINGS AS NO MORE APPLICANT INTERFACE */} 
            {/* <Route path="/job-postings/:id" element={<JobPostingDetail/>} /> REMOVE JOB POSTINGS AS NO MORE APPLICANT INTERFACE */}
            <Route path="/project" element={<Project />} />
            <Route path="/project/:id" element={<ProjectDetails />} />

            <Route path="/employee" element={<Employee />} />
            <Route path="/employee/new" element={<EmployeeCreate />} />
            <Route path="/employee/:id" element={<EmployeeDetail />} />
            <Route path="/employee/:id/edit" element={<EmployeeEdit />} />
            <Route path="/settings" element={<Settings />} />
            <Route path="/profile" element={<Profile />} />

            <Route path="/contracts" element={<Contracts />} />
            <Route path="/files" element={<Files />} />

            {/* ADMIN ONLY: nested in the same layout, so it doesn't remount when moving to /trash */}
            <Route element={<ProtectedRoute roles={ADMIN_ROLES} />}>
              <Route path="/trash" element={<Trash />} />
            </Route>
          </Route>
        </Route>
        
        {/* NOT FOUND ROUTE STILL DECIDING WHAT TO DO */}
        <Route path="*" element={<NotFound/>}/>
      </Routes>
    </BrowserRouter>
    
  );
}

export default App;