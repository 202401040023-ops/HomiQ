
import api from "../../../services/api";

const authService = {
  // Step 1: Send registration details and request an email OTP
  register: async (customerData) => {
    const response = await api.post("/auth/register", customerData);
    return response.data;
  },

  // Step 2: Verify the OTP sent to the customer's email
  verifyEmail: async ({ email, otp }) => {
    const response = await api.post("/auth/verify-email", {
      email,
      otp,
    });
    return response.data;
  },

  // Existing customer login
  login: async (credentials) => {
    const response = await api.post("/auth/login", credentials);
    sessionStorage.setItem("homiqAccessToken", response.data.accessToken);
    sessionStorage.setItem("homiqRoles", JSON.stringify(response.data.roles));
    sessionStorage.setItem("homiqAccountStatus", response.data.accountStatus);
    return response.data;
  },

  providerLogin: async (credentials) => {
    const response = await api.post("/auth/provider/login", credentials);
    sessionStorage.setItem("homiqAccessToken", response.data.accessToken);
    sessionStorage.setItem("homiqRoles", JSON.stringify(response.data.roles));
    sessionStorage.setItem("homiqAccountStatus", response.data.accountStatus);
    return response.data;
  },

  adminLogin: async (credentials) => {
    const response = await api.post("/auth/admin/login", credentials);
    sessionStorage.setItem("homiqAccessToken", response.data.accessToken);
    sessionStorage.setItem("homiqRoles", JSON.stringify(response.data.roles));
    sessionStorage.setItem("homiqAccountStatus", response.data.accountStatus);
    return response.data;
  },

  getCurrentCustomer: async () => {
    const response = await api.get("/auth/me");
    return response.data;
  },

  logout: async () => {
    try {
      const response = await api.post("/auth/logout");
      return response.data;
    } finally {
      sessionStorage.removeItem("homiqAccessToken");
      sessionStorage.removeItem("homiqRoles");
      sessionStorage.removeItem("homiqAccountStatus");
    }
  },

  updateProfile: async (profileData) => {
    const response = await api.put("/auth/profile", profileData);
    return response.data;
  },

  resendOtp: async (email) => {
    const response = await api.post("/auth/resend-otp", { email });
    return response.data;
  },

  forgotPassword: async (email) => {
    const response = await api.post("/auth/forgot-password", { email });
    return response.data;
  },

  resetPassword: async ({ email, otp, newPassword }) => {
    const response = await api.post("/auth/reset-password", {
      email,
      otp,
      newPassword,
    });
    return response.data;
  },

  providerRegister: async (providerData) => {
    const response = await api.post(
      "/auth/provider/register",
      providerData
    );
    return response.data;
  },

  verifyProviderEmail: async ({ email, otp }) => {
    const response = await api.post(
      "/auth/provider/verify-email",
      { email, otp }
    );
    return response.data;
  },
};

export default authService;
