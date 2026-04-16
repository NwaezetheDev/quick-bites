import Link from 'next/link'

export default function Home() {
  return (
    <main className="min-h-screen flex flex-col items-center justify-center bg-gray-50">
      <div className="text-center">
        <h1 className="text-5xl font-bold text-orange-500 mb-2">QuickBites</h1>
        <p className="text-gray-500 text-lg mb-10">Real-Time Ordering & Notifications Platform</p>
        <div className="flex gap-4 justify-center">
          <Link
            href="/login"
            className="bg-orange-500 hover:bg-orange-600 text-white font-semibold px-8 py-3 rounded-lg transition"
          >
            Login
          </Link>
          <Link
            href="/register"
            className="border border-orange-500 text-orange-500 hover:bg-orange-50 font-semibold px-8 py-3 rounded-lg transition"
          >
            Register
          </Link>
        </div>
      </div>
    </main>
  )
}
