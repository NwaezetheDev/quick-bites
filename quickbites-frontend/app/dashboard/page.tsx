'use client'

import { useEffect, useState, useRef } from 'react'
import { useRouter } from 'next/navigation'
import { api, MenuItem, Order } from '../../lib/api'

const STATUS_COLORS: Record<string, string> = {
  CREATED: 'bg-blue-100 text-blue-700',
  ACCEPTED: 'bg-yellow-100 text-yellow-700',
  PREPARING: 'bg-orange-100 text-orange-700',
  READY: 'bg-green-100 text-green-700',
  COMPLETED: 'bg-gray-100 text-gray-600',
  CANCELLED: 'bg-red-100 text-red-600',
}

export default function CustomerDashboard() {
  const router = useRouter()
  const [menu, setMenu] = useState<MenuItem[]>([])
  const [orders, setOrders] = useState<Order[]>([])
  const [selectedItem, setSelectedItem] = useState<MenuItem | null>(null)
  const [quantity, setQuantity] = useState(1)
  const [placing, setPlacing] = useState(false)
  const [msg, setMsg] = useState('')
  const emittersRef = useRef<Map<number, EventSource>>(new Map())

  useEffect(() => {
    const role = localStorage.getItem('role')
    if (!role) { router.push('/login'); return }
    if (role === 'ADMIN') { router.push('/admin'); return }

    api.getMenu().then(setMenu)
    api.getMyOrders().then(loaded => {
      setOrders(loaded)
      loaded.forEach(o => subscribeToOrder(o.id))
    })

    return () => {
      emittersRef.current.forEach(es => es.close())
    }
  }, [])

  const subscribeToOrder = (orderId: number) => {
    if (emittersRef.current.has(orderId)) return
    const es = api.subscribeToOrder(orderId, (updated) => {
      setOrders(prev => prev.map(o => o.id === updated.id ? updated : o))
    })
    emittersRef.current.set(orderId, es)
  }

  const handlePlaceOrder = async () => {
    if (!selectedItem) return
    setPlacing(true)
    setMsg('')
    try {
      const order = await api.placeOrder({ menuItemId: selectedItem.id, quantity })
      setOrders(prev => [order, ...prev])
      subscribeToOrder(order.id)
      setMsg(`Order placed! Order #${order.id}`)
      setSelectedItem(null)
      setQuantity(1)
    } catch (e: any) {
      setMsg(e.message)
    } finally {
      setPlacing(false)
    }
  }

  const grouped = menu.reduce((acc, item) => {
    if (!acc[item.category]) acc[item.category] = []
    acc[item.category].push(item)
    return acc
  }, {} as Record<string, MenuItem[]>)

  return (
    <main className="min-h-screen bg-gray-50 p-6">
      <div className="max-w-5xl mx-auto">
        <div className="flex justify-between items-center mb-6">
          <h1 className="text-3xl font-bold text-orange-500">QuickBites</h1>
          <div className="flex items-center gap-3">
            <span className="text-gray-600">Hi, {localStorage.getItem('name')}</span>
            <button
              onClick={() => { localStorage.clear(); router.push('/login') }}
              className="text-sm text-gray-400 hover:text-gray-600"
            >Logout</button>
          </div>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          {/* Menu */}
          <div className="bg-white rounded-xl shadow p-5">
            <h2 className="text-xl font-semibold mb-4">Menu</h2>
            {Object.entries(grouped).map(([category, items]) => (
              <div key={category} className="mb-4">
                <h3 className="text-sm font-semibold text-gray-400 uppercase tracking-wide mb-2">{category}</h3>
                <div className="space-y-2">
                  {items.map(item => (
                    <div
                      key={item.id}
                      onClick={() => item.stock > 0 && setSelectedItem(item)}
                      className={`flex justify-between items-center p-3 rounded-lg border cursor-pointer transition
                        ${selectedItem?.id === item.id ? 'border-orange-400 bg-orange-50' : 'border-gray-100 hover:border-orange-200'}
                        ${item.stock === 0 ? 'opacity-40 cursor-not-allowed' : ''}`}
                    >
                      <span className="font-medium">{item.name}</span>
                      <div className="text-right">
                        <p className="text-orange-500 font-semibold">${item.price.toFixed(2)}</p>
                        <p className="text-xs text-gray-400">{item.stock} left</p>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            ))}

            {selectedItem && (
              <div className="mt-4 p-4 bg-orange-50 rounded-lg">
                <p className="font-medium mb-2">Order: {selectedItem.name}</p>
                <div className="flex items-center gap-3 mb-3">
                  <label className="text-sm text-gray-600">Qty:</label>
                  <input
                    type="number"
                    min={1}
                    max={selectedItem.stock}
                    value={quantity}
                    onChange={e => setQuantity(Number(e.target.value))}
                    className="border rounded px-2 py-1 w-20"
                  />
                  <span className="text-orange-500 font-semibold">
                    ${(selectedItem.price * quantity).toFixed(2)}
                  </span>
                </div>
                <button
                  onClick={handlePlaceOrder}
                  disabled={placing}
                  className="w-full bg-orange-500 hover:bg-orange-600 text-white font-semibold py-2 rounded-lg transition disabled:opacity-50"
                >
                  {placing ? 'Placing...' : 'Place Order'}
                </button>
              </div>
            )}
            {msg && <p className="text-center text-sm mt-2 text-green-600">{msg}</p>}
          </div>

          {/* Orders */}
          <div className="bg-white rounded-xl shadow p-5">
            <h2 className="text-xl font-semibold mb-4">My Orders</h2>
            {orders.length === 0 && (
              <p className="text-gray-400 text-center py-8">No orders yet. Place your first order!</p>
            )}
            <div className="space-y-3">
              {orders.map(order => (
                <div key={order.id} className="border rounded-lg p-3">
                  <div className="flex justify-between items-start">
                    <div>
                      <p className="font-medium">{order.itemName}</p>
                      <p className="text-sm text-gray-500">Qty: {order.quantity} · ${order.totalPrice.toFixed(2)}</p>
                      <p className="text-xs text-gray-400">Order #{order.id}</p>
                    </div>
                    <span className={`text-xs font-semibold px-2 py-1 rounded-full ${STATUS_COLORS[order.status]}`}>
                      {order.status}
                    </span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </main>
  )
}
