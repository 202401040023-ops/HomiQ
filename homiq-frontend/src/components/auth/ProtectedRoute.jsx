import { Navigate, useLocation } from "react-router-dom";

export default function ProtectedRoute({ children, allowedRoles }) {
  const location = useLocation();
  const accessToken = sessionStorage.getItem("homiqAccessToken");

  let roles = [];
  try {
    roles = JSON.parse(
      sessionStorage.getItem("homiqRoles") || "[]"
    );
  } catch {
    roles = [];
  }

  if (!accessToken) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  const allowed = allowedRoles.some((role) => roles.includes(role));
  if (!allowed) {
    return <Navigate to="/" replace />;
  }

  return children;
}
