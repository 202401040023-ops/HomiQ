import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";

import HomePage from "../features/home/pages/HomePage";
import BookingPage from "../features/bookings/pages/BookingPage";
import AccountChoicePage from "../features/auth/pages/AccountChoicePage";
import CustomerRegisterPage from "../features/auth/pages/CustomerRegisterPage";
import CustomerLoginPage from "../features/auth/pages/CustomerLoginPage";
import CustomerDashboard from "../features/customer/CustomerDashboard";
import CustomerProfilePage from "../features/customer/CustomerProfilePage";
import ProtectedRoute from "../components/auth/ProtectedRoute";
import ProviderLoginPage from "../features/auth/pages/ProviderLoginPage";
import ProviderRegisterPage from "../features/auth/pages/ProviderRegisterPage";
import ProviderDashboard from "../features/provider/ProviderDashboard";
import AdminLoginPage from "../features/auth/pages/AdminLoginPage";
import AdminDashboard from "../features/admin/AdminDashboard";
import AdminInvitationAcceptPage from "../features/admin/AdminInvitationAcceptPage";
import ForgotPasswordPage from "../features/auth/pages/ForgotPasswordPage";

function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route path="/booking" element={<BookingPage />} />
      <Route path="/register" element={<AccountChoicePage mode="register" />} />
      <Route path="/register/customer" element={<CustomerRegisterPage />} />
      <Route path="/login" element={<AccountChoicePage mode="login" />} />
      <Route path="/login/customer" element={<CustomerLoginPage />} />
      <Route path="/provider/login" element={<ProviderLoginPage />} />
      <Route path="/provider/register" element={<ProviderRegisterPage />} />
      <Route path="/admin/login" element={<AdminLoginPage />} />
      <Route path="/admin/invitation/:token" element={<AdminInvitationAcceptPage />} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      <Route
        path="/customer/dashboard"
        element={
          <ProtectedRoute allowedRoles={["CUSTOMER"]}>
            <CustomerDashboard />
          </ProtectedRoute>
        }
      />
      <Route
        path="/customer/profile"
        element={
          <ProtectedRoute allowedRoles={["CUSTOMER"]}>
            <CustomerProfilePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/provider/dashboard"
        element={
          <ProtectedRoute allowedRoles={["SERVICE_PROVIDER"]}>
            <ProviderDashboard />
          </ProtectedRoute>
        }
      />
      <Route
        path="/admin/dashboard"
        element={
          <ProtectedRoute allowedRoles={["ADMIN"]}>
            <AdminDashboard />
          </ProtectedRoute>
        }
      />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <AppRoutes />
    </BrowserRouter>
  );
}