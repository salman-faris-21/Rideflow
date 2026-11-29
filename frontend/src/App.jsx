import { BrowserRouter, Route, Routes } from 'react-router-dom'
import AppLayout from './layouts/AppLayout'
import BookPage from './pages/BookPage'
import LiveMapPage from './pages/LiveMapPage'
import OverviewPage from './pages/OverviewPage'
import RideDetailPage from './pages/RideDetailPage'
import RidesPage from './pages/RidesPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<AppLayout />}>
          <Route index element={<BookPage />} />
          <Route path="rides" element={<RidesPage />} />
          <Route path="rides/:rideId" element={<RideDetailPage />} />
          <Route path="overview" element={<OverviewPage />} />
          <Route path="live" element={<LiveMapPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
