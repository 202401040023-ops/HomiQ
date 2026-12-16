
import api from "../../../services/api";

export async function createBooking(booking) {
  const response = await api.post("/bookings", {
    ...booking,
    serviceCategoryId: Number(booking.serviceCategoryId),
  });
  return response.data;
}

export async function getAvailableServices() {
  const response = await api.get("/service-availability/categories");
  return response.data;
}

export async function getAvailableProviders(categoryId) {
  const response = await api.get(
    `/service-availability/categories/${categoryId}/providers`
  );
  return response.data;
}
