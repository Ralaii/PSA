import { BrowserRouter, Routes, Route, Navigate } from "react-router";
import MainLayout from "./components/layout/MainLayout";
import Login from "./pages/Login";
import Register from "./pages/Register";
import AuthLayout from "./components/layout/AuthLayout";
import Dashboard from "./pages/Dashboard";
import Employee from "./pages/Employee";
import Inbox from "./pages/Inbox";
import NotFound from "./pages/NotFound";
import InboxDetail from "./pages/InboxDetail";
import Settings from "./pages/Settings";
import EmployeeDetail from "./pages/EmployeeDetail";
import ProtectedRoute from "./components/layout/ProtectedRoute";
import GuestRoute from "./components/layout/GuestRoute";
import Project from "./pages/Project";
import ProjectDetails from "./pages/ProjectDetails";
import RoleRedirect from "./config/RoleRedirect";
import UserDashboard from "./pages/user/UserDashboard";
import UserApplication from "./pages/user/UserApplication";
import UserProfile from "./pages/user/UserProfile";
import { ROLE } from "./config/constant/role";
import JobPosting from "./pages/hr/JobPosting";
import JobPostingDetail from "./pages/hr/JobPostingDetail";
import ApplicantForm from "./pages/applicant/ApplicantForm";
import EmployeeEdit from "./pages/EmployeeEdit";

const STAFF = ['HR', 'ADMIN'];

function App() {
  return(
    <BrowserRouter>
      <Routes>

        {/* ROUTES FOR AUTH */}
        <Route element={<GuestRoute/>}>
          <Route element={<AuthLayout/>}>
            <Route path="/login" element={<Login/>}/>
            <Route path="/register" element={<Register/>}/>
          </Route>
        </Route>

        {/* SENDS EACH ROLE TO THEIR RESPECTIVE PORTAL */}
        <Route element={<ProtectedRoute/>}>
          <Route path="/" element={<RoleRedirect />} />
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
            <Route path="/employee/:id" element={<EmployeeDetail />} />
            <Route path="/employee/:id/edit" element={<EmployeeEdit />} />

            <Route path="/files" />
          </Route>
        </Route>

        {/* ADMIN ONLY */}
        <Route element={<ProtectedRoute roles={[ROLE.ADMIN]} />}>
          <Route element={<MainLayout />}>
            <Route path="/settings" element={<Settings />} />
            <Route path="/trash" />
          </Route>
        </Route>
        
        {/* NOT FOUND ROUTE STILL DECIDING WHAT TO DO */}
        <Route path="*" element={<NotFound/>}/>
      </Routes>
    </BrowserRouter>
    
  );
}

export default App;