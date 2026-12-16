// Cliente HTTP centralizado hacia el API Gateway.
const API_BASE = '/api';

async function request(path, options = {}) {
  const token = localStorage.getItem('pizzeria_token');
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${API_BASE}${path}`, {
    headers,
    ...options,
  });

  if (res.status === 204) return null;

  const data = await res.json().catch(() => null);
  if (!res.ok) {
    if (res.status === 401) {
      localStorage.removeItem('pizzeria_token');
      localStorage.removeItem('pizzeria_user');
      window.dispatchEvent(new Event('pizzeria:unauthorized'));
    }
    throw new Error(data?.error || `Error HTTP ${res.status}`);
  }
  return data;
}

export const api = {
  // Pizzas
  getPizzas: () => request('/pizzas'),
  createPizza: (body) => request('/pizzas', { method: 'POST', body: JSON.stringify(body) }),
  updatePizza: (id, body) => request(`/pizzas/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  deletePizza: (id) => request(`/pizzas/${id}`, { method: 'DELETE' }),

  // Ingredientes
  getIngredientes: () => request('/ingredientes'),
  createIngrediente: (body) => request('/ingredientes', { method: 'POST', body: JSON.stringify(body) }),
  updateIngrediente: (id, body) => request(`/ingredientes/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  deleteIngrediente: (id) => request(`/ingredientes/${id}`, { method: 'DELETE' }),

  // Usuarios y autenticación
  getUsuarios: () => request('/usuarios'),
  createUsuario: (body) => request('/usuarios', { method: 'POST', body: JSON.stringify(body) }),
  updateUsuario: (id, body) => request(`/usuarios/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  deleteUsuario: (id) => request(`/usuarios/${id}`, { method: 'DELETE' }),
  login: async (body) => {
    const result = await request('/auth/login', { method: 'POST', body: JSON.stringify(body) });
    if (result.token) localStorage.setItem('pizzeria_token', result.token);
    return result;
  },

  // Pedidos
  getPedidos: () => request('/pedidos'),
  getPedidosByUsuario: (usuarioId) => request(`/pedidos/usuario/${usuarioId}`),
  createPedido: (body) => request('/pedidos', { method: 'POST', body: JSON.stringify(body) }),
  updatePedidoEstado: (id, estado) =>
    request(`/pedidos/${id}/estado`, { method: 'PATCH', body: JSON.stringify({ estado }) }),
  deletePedido: (id) => request(`/pedidos/${id}`, { method: 'DELETE' }),
};
