import test from 'node:test';
import assert from 'node:assert/strict';
import { api } from './api.js';

function installBrowserStorage(initial = {}) {
  const entries = new Map(Object.entries(initial));
  globalThis.localStorage = {
    getItem: (key) => entries.get(key) ?? null,
    setItem: (key, value) => entries.set(key, String(value)),
    removeItem: (key) => entries.delete(key),
  };
  const dispatched = [];
  globalThis.window = { dispatchEvent: (event) => dispatched.push(event.type) };
  return { entries, dispatched };
}

test('sends the saved JWT for authenticated API calls', async () => {
  installBrowserStorage({ pizzeria_token: 'valid.jwt.token' });
  let request;
  globalThis.fetch = async (_url, options) => {
    request = options;
    return new Response('[{"id":1}]', { status: 200, headers: { 'Content-Type': 'application/json' } });
  };

  const pizzas = await api.getPizzas();

  assert.equal(request.headers.Authorization, 'Bearer valid.jwt.token');
  assert.equal(pizzas[0].id, 1);
});

test('login does not forward an old token and stores the new one', async () => {
  const { entries } = installBrowserStorage({ pizzeria_token: 'expired.jwt.token' });
  let request;
  globalThis.fetch = async (_url, options) => {
    request = options;
    return new Response(JSON.stringify({ token: 'new.jwt.token', usuario: { id: 5, rol: 'CLIENTE' } }), {
      status: 200,
      headers: { 'Content-Type': 'application/json' },
    });
  };

  await api.login({ email: 'client@example.com', password: 'password123' });

  assert.equal(request.headers.Authorization, undefined);
  assert.equal(entries.get('pizzeria_token'), 'new.jwt.token');
});

test('401 clears stored credentials and notifies the application', async () => {
  const { entries, dispatched } = installBrowserStorage({
    pizzeria_token: 'expired.jwt.token',
    pizzeria_user: '{"id":5}',
  });
  globalThis.fetch = async () => new Response(JSON.stringify({ message: 'Token vencido' }), {
    status: 401,
    headers: { 'Content-Type': 'application/json' },
  });

  await assert.rejects(api.getPedidos(), /Token vencido/);

  assert.equal(entries.has('pizzeria_token'), false);
  assert.equal(entries.has('pizzeria_user'), false);
  assert.deepEqual(dispatched, ['pizzeria:unauthorized']);
});
