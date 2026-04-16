'use client'

import { useEffect, useState, useRef } from 'react'
import { useRouter } from 'next/navigation'
import { api, Order } from '../../lib/api'

const STATUS_COLORS: Record<string, string> = {
  CREATED: 'bg-blue-100 text-blue-700',
  ACCEPTED: 'bg-yellow-100 text-yellow-700',
  PREPARING: 'bg-orange-100 text-orange-700',
  READY: 'bg-green-100 text-green-700',
  COMPLETED: 'bg-gray-100 text-gray-600',
  CANCELLED: 'bg-red-100 text-red-600',
}

const NEXT_STATUS: Record<string, string> = {
  CREATED: 'ACCEPTED',
  ACCEPTED: 'PREPARING',
  PREPARING: 'READY',
  READY: 'COMPLETED',
}

export default function AdminDashboard() {
  const router = useRouter()
  const [orders, setOrders] = useState<Order[]>([])
  const [filter, setFilter] = useState<string>('ALL')
  const [updating, setUpdating] = useState<number | null>(null)
  const esRef = useRef<EventSource | null>(null)

  useEffect(() => {
    const role = localStorage.getItem('role')
    if (!role) { router.push('/login'); return }
    if (role !== 'ADMIN') { router.push('/dashboard'); return }

    api.getAllOrders().then(setOrders)

    esRef.current = api.subscribeAdmin((updated) => {
      setOrders(prev => {
        const exists = prev.find(o => o.id === updated.id)
        if (exists) return prev.map(o => o.id === updated.id ? updated : o)
        return [updated, ...prev]
      })
    })

    return () => { esRef.current?.close() }
  }, [])

  const handleAdvance = async (order: Order) => {
    const next = NEXT_STATUS[order.status]
    if (!next) return
    setUpdating(order.id)
    try {
      const updated = await api.updateStatus(order.id, next)
      setOrders(prev => prev.map(o => o.id === updated.id ? updated : o))
    } finally {
      setUpdating(null)
    }
  }

  const handleCancel = async (order: Order) => {
    setUpdating(order.id)
    try {
      const updated = await api.updateStatus(order.id, 'CANCELLED')
      setOrders(prev => prev.map(o => o.id === updated.id ? updated : o))
    } finally {
      setUpdating(null)
    }
  }

  const filtered = filter === 'ALL' ? orders : orders.filter(o => o.status === filter)
  const statusCounts = orders.reduce((acc, o) => {
    acc[o.status] = (acc[o.status] || 0) + 1
    return acc
  }, {} as Record<string, number>)

  return (
    <main className="min-h-screen bg-gray-50 p-6">
      <div className="max-w-6xl mx-auto">
        <div className="flex justify-between items-center mb-6">
          <h1 className="text-3xl font-bold text-orange-500">Admin Dashboard</h1>
          <div className="flex items-center gap-3">
            <span className="text-gray-500 text-sm">Live updates active</span>
            <span className="w-2 h-2 bg-green-400 rounded-full animate-pulse" />
            <button
              onClick={() => { localStorage.clear(); router.push('/login') }}
              className="text-sm text-gray-400 hover:text-gray-600"
            >Logout</button>
          </div>
        </div>

        {/* Stats */}
        <div className="grid grid-cols-3 md:grid-cols-6 gap-3 mb-6">
          {['CREATED', 'ACCEPTED', 'PREPARING', 'READY', 'COMPLETED', 'CANCELLED'].map(s => (
            <div
              key={s}
              onClick={() => setFilter(filter === s ? 'ALL' : s)}
              className={`rounded-lg p-3 text-center cursor-pointer transition border-2
                ${filter === s ? 'border-orange-400' : 'border-transparent'}
                ${STATUS_COLORS[s] || 'bg-gray-100'}`}
            >
              <p className="text-2xl font-bold">{statusCounts[s] || 0}</p>
              <p className="text-xs font-medium">{s}</p>
            </div>
          ))}
        </div>

        {/* Orders Table */}
        <div className="bg-white rounded-xl shadow overflow-hidden">
          <div className="p-4 border-b flex items-center justify-between">
            <h2 className="font-semibold text-gray-700">
              {filter === 'ALL' ? 'All Orders' : filter} ({filtered.length})
            </h2>
            {filter !== 'ALL' && (
              <button onClick={() => setFilter('ALL')} className="text-sm text-orange-500 hover:underline">
                Show all
              </button>
            )}
          </div>
          {filtered.length === 0 && (
            <p className="text-center text-gray-400 py-10">No orders found</p>
          )}
          <div className="divide-y">
            {filtered.map(order => (
              <div key={order.id} className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2 mb-1">
                    <span className="font-semibold">#{order.id}</span>
                    <span className={`text-xs font-semibold px-2 py-0.5 rounded-full ${STATUS_COLORS[order.status]}`}>
                      {order.status}
                    </span>
                  </div>
                  <p className="text-sm text-gray-700">{order.customerName} — {order.itemName} x{order.quantity}</p>
                  <p className="text-sm text-orange-500 font-semibold">${order.totalPrice.toFixed(2)}</p>
                </div>
                <div className="flex gap-2">
                  {NEXT_STATUS[order.status] && (
                    <button
                      onClick={() => handleAdvance(order)}
                      disabled={updating === order.id}
                      className="bg-orange-500 hover:bg-orange-600 text-white text-sm font-medium px-3 py-1.5 rounded-lg transition disabled:opacity-50"
                    >
                      {updating === order.id ? '...' : `Mark ${NEXT_STATUS[order.status]}`}
                    </button>
                  )}
                  {order.status !== 'CANCELLED' && order.status !== 'COMPLETED' && (
                    <button
                      onClick={() => handleCancel(order)}
                      disabled={updating === order.id}
                      className="bg-red-100 hover:bg-red-200 text-red-600 text-sm font-medium px-3 py-1.5 rounded-lg transition disabled:opacity-50"
                    >
                      Cancel
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </main>
  )
}
