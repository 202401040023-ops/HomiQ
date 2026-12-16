
import api from '../../../services/api'

export async function getServiceCategories() {
  const response = await api.get('/service-categories')
  return response.data
}
