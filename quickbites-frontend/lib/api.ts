const API_URL = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080'

function getToken(): string | null {
  if (typeof window === 'undefined') return null
  return localStorage.getItem('token')
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getToken()
  const res = await fetch(`${API_URL}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  })

  if (!res.ok) {
    const err = await res.json().catch(() => ({ error: 'Request failed' }))
    throw new Error(err.error || 'Something went wrong')
  }

  return res.json()
}

export const api = {
  register: (body: { name: string; email: string; password: string; role?: string }) =>
    request<{ token: string; role: string; name: string; userId: number }>('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify(body),
    }),

  login: (body: { email: string; password: string }) =>
    request<{ token: string; role: string; name: string; userId: number }>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify(body),
    }),

  getMenu: () => request<MenuItem[]>('/api/menu'),

  placeOrder: (body: { menuItemId: number; quantity: number }) =>
    request<Order>('/api/orders', { method: 'POST', body: JSON.stringify(body) }),

  getMyOrders: () => request<Order[]>('/api/orders/my'),

  getAllOrders: () => request<Order[]>('/api/orders'),

  updateStatus: (orderId: number, status: string) =>
    request<Order>(`/api/orders/${orderId}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),

  subscribeToOrder: (orderId: number, onUpdate: (data: Order) => void): EventSource => {
    const es = new EventSource(`${API_URL}/api/orders/stream/${orderId}`)
    es.addEventListener('order-update', (e) => {
      onUpdate(JSON.parse(e.data))
    })
    return es
  },

  subscribeAdmin: (onUpdate: (data: Order) => void): EventSource => {
    const token = getToken()
    const es = new EventSource(`${API_URL}/api/orders/stream/admin`, {
      withCredentials: false,
    })
    es.addEventListener('order-update', (e) => {
      onUpdate(JSON.parse(e.data))
    })
    return es
  },
}

export interface MenuItem {
  id: number
  name: string
  category: string
  price: number
  stock: number
}

export interface Order {
  id: number
  userId: number
  customerName: string
  itemName: string
  category: string
  quantity: number
  totalPrice: number
  status: 'CREATED' | 'ACCEPTED' | 'PREPARING' | 'READY' | 'COMPLETED' | 'CANCELLED'
  createdAt: string
  updatedAt: string
}
