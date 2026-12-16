
import axios from "axios";

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ||
  `${window.location.protocol}//${window.location.hostname}:8080/api/v1`;

const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    "Content-Type": "application/json",
  },
});

let refreshPromise = null;

api.interceptors.request.use((config) => {
  const accessToken = sessionStorage.getItem("homiqAccessToken");
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    if (error.response?.status === 401
        && !originalRequest?._retry
        && !originalRequest?.url?.includes("/auth/register")
        && !originalRequest?.url?.includes("/auth/provider/register")
        && !originalRequest?.url?.includes("/auth/login")
        && !originalRequest?.url?.includes("/auth/provider/login")
        && !originalRequest?.url?.includes("/auth/admin/login")
        && !originalRequest?.url?.includes("/auth/refresh")) {
      originalRequest._retry = true;
        try {
          if (!refreshPromise) {
            refreshPromise = api.post("/auth/refresh")
              .then((refreshResponse) => {
          sessionStorage.setItem(
            "homiqAccessToken",
            refreshResponse.data.accessToken
          );
          sessionStorage.setItem(
            "homiqRoles",
            JSON.stringify(refreshResponse.data.roles)
          );
              sessionStorage.setItem(
                "homiqAccountStatus",
                refreshResponse.data.accountStatus
              );
              return refreshResponse.data.accessToken;
            })
            .catch((refreshError) => {
              sessionStorage.removeItem("homiqAccessToken");
              sessionStorage.removeItem("homiqRoles");
              sessionStorage.removeItem("homiqAccountStatus");
              return Promise.reject(refreshError);
            })
            .finally(() => {
              refreshPromise = null;
            });
        }
        const accessToken = await refreshPromise;
        originalRequest.headers.Authorization = `Bearer ${accessToken}`;
        return api(originalRequest);
      } catch {
        return Promise.reject(error);
      }
    }
    return Promise.reject(error);
  }
);

export default api;
