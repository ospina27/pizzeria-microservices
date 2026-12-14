// Cliente HTTP centralizado hacia el API Gateway.
const API_BASE = '/api';

async function request(path, options = {}) {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
    ...options,
  });

  if (res.status === 204) return null;

  const data = await res.json().catch(() => null);
  if (!res.ok) {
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
  login: (body) => request('/auth/login', { method: 'POST', body: JSON.stringify(body) }),

  // Pedidos
  getPedidos: () => request('/pedidos'),
  getPedidosByUsuario: (usuarioId) => request(`/pedidos/usuario/${usuarioId}`),
  createPedido: (body) => request('/pedidos', { method: 'POST', body: JSON.stringify(body) }),
  updatePedidoEstado: (id, estado) =>
    request(`/pedidos/${id}/estado`, { method: 'PATCH', body: JSON.stringify({ estado }) }),
  deletePedido: (id) => request(`/pedidos/${id}`, { method: 'DELETE' }),
};
