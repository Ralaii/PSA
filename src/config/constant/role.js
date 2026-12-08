export const ROLE = {
  ADMIN: "ADMIN",
  HR: "HR",
  USER: "USER",
  APPLICANT: "APPLICANT"
}

// Home page per role, only for portals that have routes in App.jsx.
// USER ("/user/dashboard") and APPLICANT ("/applicant/dashboard") are switched off for now;
// add them back here when their routes in App.jsx are uncommented.
export const ROLE_HOME = {
  HR: "/dashboard",
  ADMIN: "/dashboard",
};

// Signed in, but the role has no portal: explains why and offers a logout.
export const NO_ACCESS_PATH = "/no-access";

export const homeFor = (role) => ROLE_HOME[role] ?? NO_ACCESS_PATH;
