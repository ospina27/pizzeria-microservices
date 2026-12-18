import React, { useEffect, useRef, useState } from 'react';
import { api } from './api';

const FORMAT_COP = new Intl.NumberFormat('es-CO', {
  style: 'currency',
  currency: 'COP',
  maximumFractionDigits: 0,
});

const DEFAULT_PIZZA_IMG =
  'https://images.unsplash.com/photo-1513104890138-7c749659a591?w=600';

const ESTADOS_PEDIDO = ['PENDIENTE', 'EN_HORNO', 'EN_CAMINO', 'ENTREGADO', 'CANCELADO'];

const VALID_TABS = ['pizzas', 'pedidos', 'ingredientes', 'usuarios'];
const ADMIN_TABS = new Set(['ingredientes', 'usuarios']);
const TAB_TITLES = {
  pizzas: 'Menú de Pizzas',
  pedidos: 'Pedidos',
  ingredientes: 'Ingredientes',
  usuarios: 'Usuarios',
};

// Carga sesión guardada si existe en el navegador.
function loadStoredUser() {
  try {
    const token = localStorage.getItem('pizzeria_token');
    if (!token) {
      localStorage.removeItem('pizzeria_user');
      return null;
    }
    const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    if (!payload.exp || payload.exp * 1000 <= Date.now()) {
      localStorage.removeItem('pizzeria_token');
      localStorage.removeItem('pizzeria_user');
      return null;
    }
    const raw = localStorage.getItem('pizzeria_user');
    const user = raw ? JSON.parse(raw) : null;
    if (user && ['ADMIN', 'CLIENTE'].includes(user.rol)) return user;
    localStorage.removeItem('pizzeria_token');
    localStorage.removeItem('pizzeria_user');
    return null;
  } catch {
    localStorage.removeItem('pizzeria_token');
    localStorage.removeItem('pizzeria_user');
    return null;
  }
}

// Resuelve la sección activa a partir de la ruta del navegador.
function resolveTabFromPath(pathname, user) {
  const segment = pathname.replace(/^\/+|\/+$/g, '').toLowerCase();
  if (!VALID_TABS.includes(segment)) return 'pizzas';
  if (ADMIN_TABS.has(segment) && user?.rol !== 'ADMIN') return 'pizzas';
  return segment;
}

export default function App() {
  const [currentUser, setCurrentUser] = useState(loadStoredUser);
  const [tab, setTab] = useState(() => resolveTabFromPath(window.location.pathname, loadStoredUser()));
  const [pizzas, setPizzas] = useState([]);
  const [ingredientes, setIngredientes] = useState([]);
  const [usuarios, setUsuarios] = useState([]);
  const [pedidos, setPedidos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [toast, setToast] = useState(null);
  const [confirmDialog, setConfirmDialog] = useState(null);
  const [confirmBusy, setConfirmBusy] = useState(false);
  const toastTimerRef = useRef(null);

  // Estado del modal de acceso y registro.
  const [showAuthModal, setShowAuthModal] = useState(false);
  const [authSubmitting, setAuthSubmitting] = useState(false);
  const [orderSubmitting, setOrderSubmitting] = useState(false);
  const [authMode, setAuthMode] = useState('login');
  const [loginForm, setLoginForm] = useState({
    email: '',
    password: '',
  });
  const [registerForm, setRegisterForm] = useState({
    nombre: '',
    email: '',
    telefono: '',
    direccion: '',
    password: '',
  });

  const isAdmin = currentUser?.rol === 'ADMIN';
  const isCliente = currentUser?.rol === 'CLIENTE';

  // Formularios CRUD de administración.
  const [editingPizzaId, setEditingPizzaId] = useState(null);
  const [pizzaForm, setPizzaForm] = useState({
    nombre: '',
    descripcion: '',
    tamano: 'MEDIANA',
    precio: '',
    disponible: true,
    imagenUrl: '',
  });

  const [editingIngId, setEditingIngId] = useState(null);
  const [ingForm, setIngForm] = useState({
    nombre: '',
    esExtra: false,
    costoAdicional: '0',
    disponible: true,
    pizzaId: '',
  });

  const [editingUserId, setEditingUserId] = useState(null);
  const [userForm, setUserForm] = useState({
    nombre: '',
    email: '',
    telefono: '',
    direccion: '',
    password: '',
    rol: 'CLIENTE',
  });

  // Formulario de creación de pedido.
  const [pedidoForm, setPedidoForm] = useState({
    usuarioId: '',
    pizzaId: '',
    cantidad: 1,
    direccionEntrega: '',
    notas: '',
  });

  const notify = (type, message) => {
    setToast({ type, message });
    if (toastTimerRef.current) clearTimeout(toastTimerRef.current);
    toastTimerRef.current = setTimeout(() => setToast(null), 4500);
  };

  // Abre un diálogo propio en React (evita que el navegador bloquee window.confirm repetidos).
  const askConfirm = (title, message, onConfirm) => {
    setConfirmDialog({ title, message, onConfirm });
  };

  const handleConfirmAction = async () => {
    if (!confirmDialog || confirmBusy) return;
    setConfirmBusy(true);
    try {
      await confirmDialog.onConfirm();
      setConfirmDialog(null);
    } finally {
      setConfirmBusy(false);
    }
  };

  // Carga los datos permitidos según el rol autenticado.
  const loadData = async (user = currentUser, showLoader = false) => {
    if (showLoader) setLoading(true);
    try {
      const pData = user?.rol === 'ADMIN' ? await api.getPizzasAdmin() : await api.getPizzas();
      setPizzas(pData);

      const firstAvailable = pData.find((p) => p.disponible) || pData[0];
      if (firstAvailable) {
        setIngForm((prev) => ({ ...prev, pizzaId: prev.pizzaId || String(firstAvailable.id) }));
        setPedidoForm((prev) => ({ ...prev, pizzaId: prev.pizzaId || String(firstAvailable.id) }));
      }

      if (user?.rol === 'ADMIN') {
        const [iData, uData, oData] = await Promise.all([
          api.getIngredientes(),
          api.getUsuarios(),
          api.getPedidos(),
        ]);
        setIngredientes(iData);
        setUsuarios(uData);
        setPedidos(oData);
        if (uData.length > 0) {
          setPedidoForm((prev) => ({
            ...prev,
            usuarioId: prev.usuarioId || String(uData[0].id),
            direccionEntrega: prev.direccionEntrega || uData[0].direccion,
          }));
        }
      } else if (user?.rol === 'CLIENTE') {
        const myOrders = await api.getPedidosByUsuario(user.id);
        setPedidos(myOrders);
        setIngredientes([]);
        setUsuarios([]);
        setPedidoForm((prev) => ({
          ...prev,
          usuarioId: String(user.id),
          direccionEntrega: prev.direccionEntrega || user.direccion,
        }));
      } else {
        setPedidos([]);
        setIngredientes([]);
        setUsuarios([]);
      }
    } catch (err) {
      notify('error', `Error conectando con el API Gateway: ${err.message}`);
    } finally {
      setLoading(false);
    }
  };

  // Navega entre secciones actualizando la URL del navegador.
  const navigate = (nextTab, replace = false) => {
    const target = ADMIN_TABS.has(nextTab) && currentUser?.rol !== 'ADMIN' ? 'pizzas' : nextTab;
    setTab(target);
    const nextPath = `/${target}`;
    if (window.location.pathname !== nextPath) {
      if (replace) {
        window.history.replaceState(null, '', nextPath);
      } else {
        window.history.pushState(null, '', nextPath);
      }
    }
  };

  useEffect(() => {
    const expectedPath = `/${tab}`;
    if (window.location.pathname !== expectedPath) {
      window.history.replaceState(null, '', expectedPath);
    }
    const label = tab === 'pedidos' && !isAdmin ? 'Mis Pedidos' : TAB_TITLES[tab];
    document.title = `${label} · La Bella Napoli`;
  }, [tab, isAdmin]);

  useEffect(() => {
    const onPopState = () => {
      const next = resolveTabFromPath(window.location.pathname, currentUser);
      setTab(next);
      if (window.location.pathname !== `/${next}`) {
        window.history.replaceState(null, '', `/${next}`);
      }
    };
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, [currentUser]);

  useEffect(() => {
    loadData(currentUser, true);
  }, [currentUser]);

  useEffect(() => {
    const clearExpiredSession = () => applySession(null);
    window.addEventListener('pizzeria:unauthorized', clearExpiredSession);
    return () => window.removeEventListener('pizzeria:unauthorized', clearExpiredSession);
  }, []);

  // Guarda o limpia la sesión y restringe pestañas al cambiar de rol.
  const applySession = (user) => {
    setCurrentUser(user);
    if (user) {
      localStorage.setItem('pizzeria_user', JSON.stringify(user));
    } else {
      localStorage.removeItem('pizzeria_token');
      localStorage.removeItem('pizzeria_user');
    }
    if (user?.rol !== 'ADMIN' && ADMIN_TABS.has(tab)) {
      setTab('pizzas');
      window.history.replaceState(null, '', '/pizzas');
    }
  };

  const handleLogin = async (e) => {
    e.preventDefault();
    if (authSubmitting) return;
    setAuthSubmitting(true);
    try {
      const res = await api.login(loginForm);
      applySession(res.usuario);
      setShowAuthModal(false);
      notify('success', `Bienvenido, ${res.usuario.nombre} (${res.usuario.rol})`);
    } catch (err) {
      notify('error', err.message);
    } finally {
      setAuthSubmitting(false);
    }
  };

  const handleRegisterCliente = async (e) => {
    e.preventDefault();
    if (authSubmitting) return;
    setAuthSubmitting(true);
    try {
      await api.registerUsuario({ ...registerForm, rol: 'CLIENTE' });
      const session = await api.login({ email: registerForm.email, password: registerForm.password });
      applySession(session.usuario);
      setShowAuthModal(false);
      setRegisterForm({ nombre: '', email: '', telefono: '', direccion: '', password: '' });
      notify('success', `Cuenta creada. ¡Bienvenido, ${session.usuario.nombre}!`);
    } catch (err) {
      notify('error', err.message);
    } finally {
      setAuthSubmitting(false);
    }
  };

  const handleLogout = () => {
    applySession(null);
    setPedidoForm((prev) => ({ ...prev, usuarioId: '', direccionEntrega: '' }));
    notify('success', 'Sesión cerrada');
  };

  // Acciones CRUD de Pizzas (solo ADMIN).
  const handleSavePizza = async (e) => {
    e.preventDefault();
    try {
      const payload = { ...pizzaForm, precio: Number(pizzaForm.precio) };
      if (editingPizzaId) {
        await api.updatePizza(editingPizzaId, payload);
        notify('success', 'Pizza actualizada correctamente');
      } else {
        await api.createPizza(payload);
        notify('success', 'Pizza registrada en el menú');
      }
      setEditingPizzaId(null);
      setPizzaForm({
        nombre: '',
        descripcion: '',
        tamano: 'MEDIANA',
        precio: '',
        disponible: true,
        imagenUrl: '',
      });
      loadData();
    } catch (err) {
      notify('error', err.message);
    }
  };

  const handleEditPizza = (p) => {
    setEditingPizzaId(p.id);
    setPizzaForm({
      nombre: p.nombre,
      descripcion: p.descripcion,
      tamano: p.tamano,
      precio: String(p.precio),
      disponible: p.disponible,
      imagenUrl: p.imagenUrl || '',
    });
  };

  const handleDeletePizza = (id) => {
    askConfirm('Eliminar pizza', '¿Eliminar esta pizza del menú?', async () => {
      try {
        await api.deletePizza(id);
        setPizzas((prev) => prev.filter((p) => p.id !== id));
        notify('success', 'Pizza eliminada');
        loadData();
      } catch (err) {
        notify('error', err.message);
      }
    });
  };

  // Preselecciona una pizza para hacer pedido rápido.
  const handleQuickOrder = (pizza) => {
    if (!currentUser) {
      setPedidoForm((prev) => ({ ...prev, pizzaId: String(pizza.id), cantidad: 1 }));
      setAuthMode('login');
      setShowAuthModal(true);
      notify('error', 'Inicia sesión como cliente para completar tu pedido');
      return;
    }

    const targetUser = isAdmin
      ? usuarios.find((u) => String(u.id) === String(pedidoForm.usuarioId)) || currentUser
      : currentUser;

    setPedidoForm({
      usuarioId: String(targetUser.id),
      pizzaId: String(pizza.id),
      cantidad: 1,
      direccionEntrega: targetUser.direccion,
      notas: '',
    });
    navigate('pedidos');
  };

  // Acciones CRUD de Ingredientes (solo ADMIN).
  const handleSaveIngrediente = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        ...ingForm,
        costoAdicional: Number(ingForm.costoAdicional || 0),
        pizzaId: Number(ingForm.pizzaId),
      };
      if (editingIngId) {
        await api.updateIngrediente(editingIngId, payload);
        notify('success', 'Ingrediente actualizado');
      } else {
        await api.createIngrediente(payload);
        notify('success', 'Ingrediente agregado a la pizza');
      }
      setEditingIngId(null);
      setIngForm({
        nombre: '',
        esExtra: false,
        costoAdicional: '0',
        disponible: true,
        pizzaId: pizzas[0] ? String(pizzas[0].id) : '',
      });
      loadData();
    } catch (err) {
      notify('error', err.message);
    }
  };

  const handleDeleteIngrediente = (id) => {
    askConfirm('Eliminar ingrediente', '¿Eliminar este ingrediente?', async () => {
      try {
        await api.deleteIngrediente(id);
        setIngredientes((prev) => prev.filter((i) => i.id !== id));
        notify('success', 'Ingrediente eliminado');
        loadData();
      } catch (err) {
        notify('error', err.message);
      }
    });
  };

  // Acciones CRUD de Usuarios (solo ADMIN).
  const handleSaveUsuario = async (e) => {
    e.preventDefault();
    try {
      if (editingUserId) {
        await api.updateUsuario(editingUserId, userForm);
        notify('success', 'Usuario actualizado');
      } else {
        await api.createUsuario(userForm);
        notify('success', 'Usuario registrado exitosamente');
      }
      setEditingUserId(null);
      setUserForm({
        nombre: '',
        email: '',
        telefono: '',
        direccion: '',
        password: '',
        rol: 'CLIENTE',
      });
      loadData();
    } catch (err) {
      notify('error', err.message);
    }
  };

  const handleDeleteUsuario = (id) => {
    askConfirm('Eliminar usuario', '¿Eliminar este usuario?', async () => {
      try {
        await api.deleteUsuario(id);
        setUsuarios((prev) => prev.filter((u) => u.id !== id));
        notify('success', 'Usuario eliminado');
        loadData();
      } catch (err) {
        notify('error', err.message);
      }
    });
  };

  // Acciones de Pedidos (CLIENTE solo crea y consulta los suyos; ADMIN gestiona todos).
  const handleCreatePedido = async (e) => {
    e.preventDefault();
    if (orderSubmitting) return;
    if (!currentUser) {
      setShowAuthModal(true);
      return;
    }
    setOrderSubmitting(true);
    try {
      await api.createPedido({
        usuarioId: isAdmin ? Number(pedidoForm.usuarioId) : currentUser.id,
        pizzaId: Number(pedidoForm.pizzaId),
        cantidad: Number(pedidoForm.cantidad),
        direccionEntrega: pedidoForm.direccionEntrega,
        notas: pedidoForm.notas,
      });
      notify('success', '¡Pedido creado y enviado a cocina!');
      setPedidoForm((prev) => ({ ...prev, cantidad: 1, notas: '' }));
      loadData();
    } catch (err) {
      notify('error', err.message);
    } finally {
      setOrderSubmitting(false);
    }
  };

  const handleEstadoChange = async (id, estado) => {
    try {
      await api.updatePedidoEstado(id, estado);
      notify('success', `Pedido #${id} actualizado a ${estado}`);
      loadData();
    } catch (err) {
      notify('error', err.message);
    }
  };

  const handleDeletePedido = (id) => {
    askConfirm('Eliminar pedido', `¿Eliminar el pedido #${id}?`, async () => {
      try {
        await api.deletePedido(id);
        setPedidos((prev) => prev.filter((o) => o.id !== id));
        notify('success', `Pedido #${id} eliminado`);
        loadData();
      } catch (err) {
        notify('error', err.message);
      }
    });
  };

  const visiblePizzas = isAdmin ? pizzas : pizzas.filter((p) => p.disponible);
  const selectedPizzaForOrder = pizzas.find((p) => String(p.id) === String(pedidoForm.pizzaId));
  const estimatedTotal = selectedPizzaForOrder
    ? Number(selectedPizzaForOrder.precio) * Number(pedidoForm.cantidad || 1)
    : 0;

  return (
    <div>
      <header className="navbar">
        <div className="navbar-inner">
          <div className="brand">
            <span className="brand-icon" aria-hidden="true">🍕</span>
            <div>
              <h1>La Bella Napoli</h1>
              <span>
                {isAdmin ? 'Panel Administrador' : 'Pizzería Artesanal · Pedidos en línea'}
              </span>
            </div>
          </div>

          <nav className="nav-links" aria-label="Menú principal">
            <button
              className={`nav-btn ${tab === 'pizzas' ? 'active' : ''}`}
              onClick={() => navigate('pizzas')}
            >
              Menú de Pizzas
            </button>
            <button
              className={`nav-btn ${tab === 'pedidos' ? 'active' : ''}`}
              onClick={() => navigate('pedidos')}
            >
              {isAdmin ? `Pedidos (${pedidos.length})` : `Mis Pedidos (${pedidos.length})`}
            </button>
            {isAdmin && (
              <>
                <button
                  className={`nav-btn ${tab === 'ingredientes' ? 'active' : ''}`}
                  onClick={() => navigate('ingredientes')}
                >
                  Ingredientes
                </button>
                <button
                  className={`nav-btn ${tab === 'usuarios' ? 'active' : ''}`}
                  onClick={() => navigate('usuarios')}
                >
                  Usuarios
                </button>
              </>
            )}
          </nav>

          <div className="auth-pill">
            {currentUser ? (
              <>
                <span>
                  👤 {currentUser.nombre} · <strong>{currentUser.rol}</strong>
                </span>
                <button className="btn btn-sm btn-secondary" onClick={handleLogout}>
                  Salir
                </button>
              </>
            ) : (
              <button
                className="btn btn-sm btn-primary"
                onClick={() => {
                  setAuthMode('login');
                  setShowAuthModal(true);
                }}
              >
                Iniciar sesión
              </button>
            )}
          </div>
        </div>
      </header>

      <main className="container">
        <section className="stats-grid">
          <div className="stat-card">
            <div className="label">{isAdmin ? 'Pizzas en Menú' : 'Pizzas Disponibles'}</div>
            <div className="value">{visiblePizzas.length}</div>
          </div>
          <div className="stat-card">
            <div className="label">{isAdmin ? 'Pedidos Registrados' : 'Mis Pedidos'}</div>
            <div className="value">{pedidos.length}</div>
          </div>
          {isAdmin && (
            <>
              <div className="stat-card">
                <div className="label">Ingredientes / Extras</div>
                <div className="value">{ingredientes.length}</div>
              </div>
              <div className="stat-card">
                <div className="label">Clientes y Admins</div>
                <div className="value">{usuarios.length}</div>
              </div>
            </>
          )}
        </section>

        {toast && (
          <div className={`toast ${toast.type}`}>
            <span>{toast.message}</span>
            <button className="btn btn-sm btn-secondary" onClick={() => setToast(null)}>
              ✕
            </button>
          </div>
        )}

        {loading && <p>Cargando información desde el API Gateway...</p>}

        {/* Vista de Menú de Pizzas: catálogo para clientes, CRUD completo para ADMIN */}
        {!loading && tab === 'pizzas' && (
          <div className={isAdmin ? 'layout-split' : ''}>
            {isAdmin && (
              <div className="panel">
                <h2>{editingPizzaId ? 'Editar Pizza' : 'Registrar Nueva Pizza'}</h2>
                <form onSubmit={handleSavePizza}>
                  <div className="form-group">
                    <label>Nombre</label>
                    <input
                      required
                      value={pizzaForm.nombre}
                      onChange={(e) => setPizzaForm({ ...pizzaForm, nombre: e.target.value })}
                      placeholder="Ej. Napolitana Especial"
                    />
                  </div>
                  <div className="form-group">
                    <label>Descripción</label>
                    <textarea
                      required
                      rows={3}
                      value={pizzaForm.descripcion}
                      onChange={(e) => setPizzaForm({ ...pizzaForm, descripcion: e.target.value })}
                      placeholder="Salsa artesanal, mozzarella, tomate cherry..."
                    />
                  </div>
                  <div className="form-group">
                    <label>Tamaño</label>
                    <select
                      value={pizzaForm.tamano}
                      onChange={(e) => setPizzaForm({ ...pizzaForm, tamano: e.target.value })}
                    >
                      <option value="PERSONAL">PERSONAL</option>
                      <option value="MEDIANA">MEDIANA</option>
                      <option value="GRANDE">GRANDE</option>
                      <option value="FAMILIAR">FAMILIAR</option>
                    </select>
                  </div>
                  <div className="form-group">
                    <label>Precio (COP)</label>
                    <input
                      required
                      type="number"
                      min="1000"
                      step="500"
                      value={pizzaForm.precio}
                      onChange={(e) => setPizzaForm({ ...pizzaForm, precio: e.target.value })}
                      placeholder="35000"
                    />
                  </div>
                  <div className="form-group">
                    <label>URL de imagen (opcional)</label>
                    <input
                      value={pizzaForm.imagenUrl}
                      onChange={(e) => setPizzaForm({ ...pizzaForm, imagenUrl: e.target.value })}
                      placeholder="https://..."
                    />
                  </div>
                  <label className="checkbox-row">
                    <input
                      type="checkbox"
                      checked={pizzaForm.disponible}
                      onChange={(e) => setPizzaForm({ ...pizzaForm, disponible: e.target.checked })}
                    />
                    Disponible para pedidos
                  </label>
                  <div className="btn-row">
                    <button type="submit" className="btn btn-primary">
                      {editingPizzaId ? 'Guardar cambios' : 'Agregar al menú'}
                    </button>
                    {editingPizzaId && (
                      <button
                        type="button"
                        className="btn btn-secondary"
                        onClick={() => {
                          setEditingPizzaId(null);
                          setPizzaForm({
                            nombre: '',
                            descripcion: '',
                            tamano: 'MEDIANA',
                            precio: '',
                            disponible: true,
                            imagenUrl: '',
                          });
                        }}
                      >
                        Cancelar
                      </button>
                    )}
                  </div>
                </form>
              </div>
            )}

            <div>
              <div className="pizza-grid">
                {visiblePizzas.map((p) => (
                  <article key={p.id} className="pizza-card">
                    <img
                      src={p.imagenUrl || DEFAULT_PIZZA_IMG}
                      alt={p.nombre}
                      onError={(e) => {
                        e.currentTarget.src = DEFAULT_PIZZA_IMG;
                      }}
                    />
                    <div className="pizza-body">
                      <div className="pizza-header">
                        <span className="pizza-title">{p.nombre}</span>
                        <span className="price">{FORMAT_COP.format(p.precio)}</span>
                      </div>
                      <div className="tag-list">
                        <span className="tag">{p.tamano}</span>
                        {isAdmin && (
                          <span className="tag">{p.disponible ? 'Disponible' : 'Agotada'}</span>
                        )}
                      </div>
                      <p className="pizza-desc">{p.descripcion}</p>
                      {p.ingredientes?.length > 0 && (
                        <div className="tag-list">
                          {p.ingredientes.map((ing) => (
                            <span key={ing.id} className={`tag ${ing.esExtra ? 'extra' : ''}`}>
                              {ing.nombre}
                              {ing.esExtra ? ` (+${FORMAT_COP.format(ing.costoAdicional)})` : ''}
                            </span>
                          ))}
                        </div>
                      )}
                      <div className="btn-row" style={{ marginTop: 'auto', paddingTop: '0.6rem' }}>
                        <button
                          className="btn btn-sm btn-accent"
                          onClick={() => handleQuickOrder(p)}
                          disabled={!p.disponible}
                        >
                          Ordenar
                        </button>
                        {isAdmin && (
                          <>
                            <button
                              className="btn btn-sm btn-secondary"
                              onClick={() => handleEditPizza(p)}
                            >
                              Editar
                            </button>
                            <button
                              className="btn btn-sm btn-danger"
                              onClick={() => handleDeletePizza(p.id)}
                            >
                              Eliminar
                            </button>
                          </>
                        )}
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            </div>
          </div>
        )}

        {/* Vista de Pedidos: cliente hace y consulta sus órdenes; ADMIN gestiona todo */}
        {!loading && tab === 'pedidos' && (
          !currentUser ? (
            <div className="panel" style={{ maxWidth: '520px', margin: '0 auto', textAlign: 'center' }}>
              <h2 style={{ justifyContent: 'center' }}>Inicia sesión para ordenar</h2>
              <p style={{ color: '#6b5e54', marginBottom: '1.1rem' }}>
                Ingresa con tu cuenta de cliente para realizar pedidos y consultar su estado en tiempo real.
              </p>
              <div className="btn-row" style={{ justifyContent: 'center' }}>
                <button
                  className="btn btn-primary"
                  onClick={() => {
                    setAuthMode('login');
                    setShowAuthModal(true);
                  }}
                >
                  Iniciar sesión
                </button>
                <button
                  className="btn btn-secondary"
                  onClick={() => {
                    setAuthMode('register');
                    setShowAuthModal(true);
                  }}
                >
                  Crear cuenta cliente
                </button>
              </div>
            </div>
          ) : (
            <div className="layout-split">
              <div className="panel">
                <h2>{isAdmin ? 'Registrar Pedido' : 'Hacer un Pedido'}</h2>
                <form onSubmit={handleCreatePedido}>
                  {isAdmin ? (
                    <div className="form-group">
                      <label>Cliente</label>
                      <select
                        required
                        value={pedidoForm.usuarioId}
                        onChange={(e) => {
                          const u = usuarios.find((x) => String(x.id) === e.target.value);
                          setPedidoForm({
                            ...pedidoForm,
                            usuarioId: e.target.value,
                            direccionEntrega: u ? u.direccion : pedidoForm.direccionEntrega,
                          });
                        }}
                      >
                        {usuarios.map((u) => (
                          <option key={u.id} value={u.id}>
                            {u.nombre} ({u.email})
                          </option>
                        ))}
                      </select>
                    </div>
                  ) : (
                    <div className="form-group">
                      <label>Cliente</label>
                      <input disabled value={`${currentUser.nombre} (${currentUser.email})`} />
                    </div>
                  )}

                  <div className="form-group">
                    <label>Pizza</label>
                    <select
                      required
                      value={pedidoForm.pizzaId}
                      onChange={(e) => setPedidoForm({ ...pedidoForm, pizzaId: e.target.value })}
                    >
                      {pizzas
                        .filter((p) => p.disponible)
                        .map((p) => (
                          <option key={p.id} value={p.id}>
                            {p.nombre} ({p.tamano}) — {FORMAT_COP.format(p.precio)}
                          </option>
                        ))}
                    </select>
                  </div>
                  <div className="form-group">
                    <label>Cantidad</label>
                    <input
                      required
                      type="number"
                      min="1"
                      max="20"
                      value={pedidoForm.cantidad}
                      onChange={(e) => setPedidoForm({ ...pedidoForm, cantidad: e.target.value })}
                    />
                  </div>
                  <div className="form-group">
                    <label>Dirección de entrega</label>
                    <input
                      required
                      value={pedidoForm.direccionEntrega}
                      onChange={(e) =>
                        setPedidoForm({ ...pedidoForm, direccionEntrega: e.target.value })
                      }
                      placeholder="Calle 27 # 25-10, Tuluá"
                    />
                  </div>
                  <div className="form-group">
                    <label>Notas para cocina</label>
                    <input
                      value={pedidoForm.notas}
                      onChange={(e) => setPedidoForm({ ...pedidoForm, notas: e.target.value })}
                      placeholder="Ej. Sin cebolla, bien crocante"
                    />
                  </div>
                  <div className="summary-box">
                    <span>Total estimado:</span>
                    <span>{FORMAT_COP.format(estimatedTotal)}</span>
                  </div>
                  <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={orderSubmitting}>
                    {orderSubmitting ? 'Enviando pedido...' : 'Confirmar Pedido'}
                  </button>
                </form>
              </div>

              <div className="panel">
                <h2>{isAdmin ? 'Todos los Pedidos' : 'Historial de Mis Pedidos'}</h2>
                {pedidos.length === 0 ? (
                  <p style={{ color: '#6b5e54' }}>Aún no tienes pedidos registrados.</p>
                ) : (
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>#</th>
                          {isAdmin && <th>Cliente</th>}
                          <th>Pizza</th>
                          <th>Cant.</th>
                          <th>Total</th>
                          <th>Estado</th>
                          <th>Entrega</th>
                          {isAdmin && <th>Acciones</th>}
                        </tr>
                      </thead>
                      <tbody>
                        {pedidos.map((o) => (
                          <tr key={o.id}>
                            <td>#{o.id}</td>
                            {isAdmin && <td>{o.usuarioNombre}</td>}
                            <td>
                              <strong>{o.pizzaNombre}</strong>
                              <div style={{ fontSize: '0.75rem', color: '#6b5e54' }}>
                                {o.pizzaTamano}
                              </div>
                            </td>
                            <td>{o.cantidad}</td>
                            <td>{FORMAT_COP.format(o.total)}</td>
                            <td>
                              {isAdmin ? (
                                <select
                                  className={`badge badge-${o.estado}`}
                                  value={o.estado}
                                  onChange={(e) => handleEstadoChange(o.id, e.target.value)}
                                  style={{ border: 'none', cursor: 'pointer' }}
                                >
                                  {ESTADOS_PEDIDO.map((st) => (
                                    <option key={st} value={st}>
                                      {st}
                                    </option>
                                  ))}
                                </select>
                              ) : (
                                <span className={`badge badge-${o.estado}`}>{o.estado}</span>
                              )}
                            </td>
                            <td>{o.direccionEntrega}</td>
                            {isAdmin && (
                              <td>
                                <button
                                  className="btn btn-sm btn-danger"
                                  onClick={() => handleDeletePedido(o.id)}
                                >
                                  Eliminar
                                </button>
                              </td>
                            )}
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </div>
          )
        )}

        {/* Vista de Ingredientes (exclusiva ADMIN) */}
        {!loading && isAdmin && tab === 'ingredientes' && (
          <div className="layout-split">
            <div className="panel">
              <h2>{editingIngId ? 'Editar Ingrediente' : 'Registrar Ingrediente'}</h2>
              <form onSubmit={handleSaveIngrediente}>
                <div className="form-group">
                  <label>Nombre del ingrediente</label>
                  <input
                    required
                    value={ingForm.nombre}
                    onChange={(e) => setIngForm({ ...ingForm, nombre: e.target.value })}
                    placeholder="Ej. Queso Burrata"
                  />
                </div>
                <div className="form-group">
                  <label>Pizza asociada (FK)</label>
                  <select
                    required
                    value={ingForm.pizzaId}
                    onChange={(e) => setIngForm({ ...ingForm, pizzaId: e.target.value })}
                  >
                    {pizzas.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.nombre}
                      </option>
                    ))}
                  </select>
                </div>
                <label className="checkbox-row">
                  <input
                    type="checkbox"
                    checked={ingForm.esExtra}
                    onChange={(e) => setIngForm({ ...ingForm, esExtra: e.target.checked })}
                  />
                  Es ingrediente adicional (Extra)
                </label>
                <div className="form-group">
                  <label>Costo adicional (COP)</label>
                  <input
                    type="number"
                    min="0"
                    step="500"
                    value={ingForm.costoAdicional}
                    onChange={(e) => setIngForm({ ...ingForm, costoAdicional: e.target.value })}
                  />
                </div>
                <div className="btn-row">
                  <button type="submit" className="btn btn-primary">
                    {editingIngId ? 'Actualizar' : 'Guardar ingrediente'}
                  </button>
                  {editingIngId && (
                    <button
                      type="button"
                      className="btn btn-secondary"
                      onClick={() => {
                        setEditingIngId(null);
                        setIngForm({
                          nombre: '',
                          esExtra: false,
                          costoAdicional: '0',
                          disponible: true,
                          pizzaId: pizzas[0] ? String(pizzas[0].id) : '',
                        });
                      }}
                    >
                      Cancelar
                    </button>
                  )}
                </div>
              </form>
            </div>

            <div className="panel">
              <h2>Listado de Ingredientes</h2>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>Ingrediente</th>
                      <th>Pizza Asociada</th>
                      <th>Tipo</th>
                      <th>Costo Extra</th>
                      <th>Acciones</th>
                    </tr>
                  </thead>
                  <tbody>
                    {ingredientes.map((ing) => (
                      <tr key={ing.id}>
                        <td>{ing.id}</td>
                        <td><strong>{ing.nombre}</strong></td>
                        <td>{ing.pizzaNombre}</td>
                        <td>
                          <span className={`tag ${ing.esExtra ? 'extra' : ''}`}>
                            {ing.esExtra ? 'EXTRA' : 'BASE'}
                          </span>
                        </td>
                        <td>{FORMAT_COP.format(ing.costoAdicional)}</td>
                        <td className="btn-row">
                          <button
                            className="btn btn-sm btn-secondary"
                            onClick={() => {
                              setEditingIngId(ing.id);
                              setIngForm({
                                nombre: ing.nombre,
                                esExtra: ing.esExtra,
                                costoAdicional: String(ing.costoAdicional),
                                disponible: ing.disponible,
                                pizzaId: String(ing.pizzaId),
                              });
                            }}
                          >
                            Editar
                          </button>
                          <button
                            className="btn btn-sm btn-danger"
                            onClick={() => handleDeleteIngrediente(ing.id)}
                          >
                            Eliminar
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {/* Vista de Usuarios (exclusiva ADMIN) */}
        {!loading && isAdmin && tab === 'usuarios' && (
          <div className="layout-split">
            <div className="panel">
              <h2>{editingUserId ? 'Editar Usuario' : 'Registrar Usuario'}</h2>
              <form onSubmit={handleSaveUsuario}>
                <div className="form-group">
                  <label>Nombre completo</label>
                  <input
                    required
                    value={userForm.nombre}
                    onChange={(e) => setUserForm({ ...userForm, nombre: e.target.value })}
                    placeholder="Ej. Andrés Felipe"
                  />
                </div>
                <div className="form-group">
                  <label>Correo electrónico</label>
                  <input
                    required
                    type="email"
                    value={userForm.email}
                    onChange={(e) => setUserForm({ ...userForm, email: e.target.value })}
                    placeholder="andres@correo.com"
                  />
                </div>
                <div className="form-group">
                  <label>Teléfono</label>
                  <input
                    required
                    value={userForm.telefono}
                    onChange={(e) => setUserForm({ ...userForm, telefono: e.target.value })}
                    placeholder="3150001122"
                  />
                </div>
                <div className="form-group">
                  <label>Dirección</label>
                  <input
                    required
                    value={userForm.direccion}
                    onChange={(e) => setUserForm({ ...userForm, direccion: e.target.value })}
                    placeholder="Carrera 26 # 15-30, Tuluá"
                  />
                </div>
                <div className="form-group">
                  <label>Contraseña {editingUserId ? '(dejar vacío para mantener)' : ''}</label>
                  <input
                    type="password"
                    required={!editingUserId}
                    value={userForm.password}
                    onChange={(e) => setUserForm({ ...userForm, password: e.target.value })}
                    placeholder="••••••"
                  />
                </div>
                <div className="form-group">
                  <label>Rol</label>
                  <select
                    value={userForm.rol}
                    onChange={(e) => setUserForm({ ...userForm, rol: e.target.value })}
                  >
                    <option value="CLIENTE">CLIENTE</option>
                    <option value="ADMIN">ADMIN</option>
                  </select>
                </div>
                <div className="btn-row">
                  <button type="submit" className="btn btn-primary">
                    {editingUserId ? 'Guardar cambios' : 'Registrar usuario'}
                  </button>
                  {editingUserId && (
                    <button
                      type="button"
                      className="btn btn-secondary"
                      onClick={() => {
                        setEditingUserId(null);
                        setUserForm({
                          nombre: '',
                          email: '',
                          telefono: '',
                          direccion: '',
                          password: '',
                          rol: 'CLIENTE',
                        });
                      }}
                    >
                      Cancelar
                    </button>
                  )}
                </div>
              </form>
            </div>

            <div className="panel">
              <h2>Usuarios Registrados</h2>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>Nombre</th>
                      <th>Email</th>
                      <th>Teléfono</th>
                      <th>Rol</th>
                      <th>Acciones</th>
                    </tr>
                  </thead>
                  <tbody>
                    {usuarios.map((u) => (
                      <tr key={u.id}>
                        <td>{u.id}</td>
                        <td>
                          <strong>{u.nombre}</strong>
                          <div style={{ fontSize: '0.75rem', color: '#6b5e54' }}>{u.direccion}</div>
                        </td>
                        <td>{u.email}</td>
                        <td>{u.telefono}</td>
                        <td><span className="tag">{u.rol}</span></td>
                        <td className="btn-row">
                          <button
                            className="btn btn-sm btn-secondary"
                            onClick={() => {
                              setEditingUserId(u.id);
                              setUserForm({
                                nombre: u.nombre,
                                email: u.email,
                                telefono: u.telefono,
                                direccion: u.direccion,
                                password: '',
                                rol: u.rol,
                              });
                            }}
                          >
                            Editar
                          </button>
                          <button
                            className="btn btn-sm btn-danger"
                            onClick={() => handleDeleteUsuario(u.id)}
                          >
                            Eliminar
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}
      </main>

      {/* Modal de inicio de sesión y registro de cliente */}
      {showAuthModal && (
        <div className="modal-backdrop" onClick={() => setShowAuthModal(false)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <div className="btn-row" style={{ marginBottom: '1rem' }}>
              <button
                type="button"
                className={`btn btn-sm ${authMode === 'login' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setAuthMode('login')}
              >
                Iniciar Sesión
              </button>
              <button
                type="button"
                className={`btn btn-sm ${authMode === 'register' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setAuthMode('register')}
              >
                Registrarme (Cliente)
              </button>
            </div>

            {authMode === 'login' ? (
              <form onSubmit={handleLogin}>
                <div className="form-group">
                  <label>Correo electrónico</label>
                  <input
                    required
                    type="email"
                    maxLength={120}
                    value={loginForm.email}
                    onChange={(e) => setLoginForm({ ...loginForm, email: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label>Contraseña</label>
                  <input
                    required
                    type="password"
                    maxLength={72}
                    value={loginForm.password}
                    onChange={(e) => setLoginForm({ ...loginForm, password: e.target.value })}
                  />
                </div>
                <div className="btn-row">
                  <button type="submit" className="btn btn-primary" disabled={authSubmitting}>
                    {authSubmitting ? 'Ingresando...' : 'Ingresar'}
                  </button>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={() => setShowAuthModal(false)}
                  >
                    Cerrar
                  </button>
                </div>
              </form>
            ) : (
              <form onSubmit={handleRegisterCliente}>
                <div className="form-group">
                  <label>Nombre completo</label>
                  <input
                    required
                    maxLength={100}
                    value={registerForm.nombre}
                    onChange={(e) => setRegisterForm({ ...registerForm, nombre: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label>Correo electrónico</label>
                  <input
                    required
                    type="email"
                    maxLength={120}
                    value={registerForm.email}
                    onChange={(e) => setRegisterForm({ ...registerForm, email: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label>Teléfono</label>
                  <input
                    required
                    minLength={7}
                    maxLength={25}
                    pattern="[+0-9() .-]{7,25}"
                    value={registerForm.telefono}
                    onChange={(e) => setRegisterForm({ ...registerForm, telefono: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label>Dirección de entrega</label>
                  <input
                    required
                    maxLength={200}
                    value={registerForm.direccion}
                    onChange={(e) =>
                      setRegisterForm({ ...registerForm, direccion: e.target.value })
                    }
                  />
                </div>
                <div className="form-group">
                  <label>Contraseña</label>
                  <input
                    required
                    type="password"
                    minLength={8}
                    maxLength={72}
                    value={registerForm.password}
                    onChange={(e) => setRegisterForm({ ...registerForm, password: e.target.value })}
                  />
                </div>
                <div className="btn-row">
                  <button type="submit" className="btn btn-primary" disabled={authSubmitting}>
                    {authSubmitting ? 'Creando cuenta...' : 'Crear cuenta'}
                  </button>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={() => setShowAuthModal(false)}
                  >
                    Cerrar
                  </button>
                </div>
              </form>
            )}
          </div>
        </div>
      )}
      {/* Modal de confirmación para eliminaciones */}
      {confirmDialog && (
        <div
          className="modal-backdrop"
          onClick={() => {
            if (!confirmBusy) setConfirmDialog(null);
          }}
        >
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ marginBottom: '0.6rem' }}>{confirmDialog.title}</h2>
            <p style={{ color: '#6b5e54', marginBottom: '1.2rem' }}>{confirmDialog.message}</p>
            <div className="btn-row">
              <button
                type="button"
                className="btn btn-primary"
                disabled={confirmBusy}
                onClick={handleConfirmAction}
              >
                {confirmBusy ? 'Eliminando...' : 'Sí, eliminar'}
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                disabled={confirmBusy}
                onClick={() => setConfirmDialog(null)}
              >
                Cancelar
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
