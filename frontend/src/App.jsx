import { createContext, useContext, useState, useEffect, useMemo, useCallback } from 'react'
import { Routes, Route, Navigate } from 'react-router-dom'
import { isLoggedIn, isGuest, isFakeMode, isAdmin, setFakeMode as storeFakeMode, fetchRealSensorRoomIds } from './services/api'
import LoginPage from './pages/LoginPage'
import VerifyEmailPage from './pages/VerifyEmailPage'
import Layout from './components/Layout'
import Dashboard from './pages/Dashboard'
import BuildingDetail from './pages/BuildingDetail'
import RoomDetail from './pages/RoomDetail'
import Search from './pages/Search'
import UserManagement from './pages/UserManagement'
import MaintenanceManagement from './pages/MaintenanceManagement'
import MaintenanceBanner from './components/MaintenanceBanner'

export const FakeDataContext = createContext({ fakeMode: false, setFakeMode: () => {}, realRoomIds: null })
export const useFakeData = () => useContext(FakeDataContext)

function FakeDataProvider({ children }) {
    const [fakeMode, setFakeModeState] = useState(() => isFakeMode())
    const [realRoomIds, setRealRoomIds] = useState(null)

    const setFakeMode = useCallback((val) => {
        storeFakeMode(val)
        setFakeModeState(isGuest() ? true : val)
    }, [])

    useEffect(() => {
        const syncFromSession = () => setFakeModeState(isFakeMode())
        window.addEventListener('occupi-auth-change', syncFromSession)
        return () => window.removeEventListener('occupi-auth-change', syncFromSession)
    }, [])

    useEffect(() => {
        if (isGuest() || fakeMode) {
            setRealRoomIds(null)
            return
        }
        fetchRealSensorRoomIds()
            .then(ids => setRealRoomIds(new Set(ids)))
            .catch(() => setRealRoomIds(new Set()))
    }, [fakeMode])

    const contextValue = useMemo(() => ({ fakeMode, setFakeMode, realRoomIds }), [fakeMode, setFakeMode, realRoomIds])

    return (
        <FakeDataContext.Provider value={contextValue}>
            {children}
        </FakeDataContext.Provider>
    )
}

function PrivateRoute({ children }) {
    return isLoggedIn() ? children : <Navigate to="/login" replace />
}

function AdminRoute({ children }) {
    return isLoggedIn() && isAdmin() ? children : <Navigate to="/" replace />
}

function AdminOrSuperAdminRoute({ children }) {
    return isLoggedIn() && isAdmin() ? children : <Navigate to="/" replace />
}

function App() {
    return (
        <FakeDataProvider>
            <MaintenanceBanner />
            <Routes>
                <Route path="/login" element={<LoginPage />} />
                <Route path="/verify" element={<VerifyEmailPage />} />
                <Route path="/" element={<PrivateRoute><Layout /></PrivateRoute>}>
                    <Route index element={<Dashboard />} />
                    <Route path="search" element={<Search />} />
                    <Route path="admin/users" element={<AdminRoute><UserManagement /></AdminRoute>} />
                    <Route path="admin/maintenance" element={<AdminOrSuperAdminRoute><MaintenanceManagement /></AdminOrSuperAdminRoute>} />
                    <Route path="buildings/:buildingName" element={<BuildingDetail />} />
                    <Route path="buildings/:buildingName/rooms/:roomName" element={<RoomDetail />} />
                </Route>
            </Routes>
        </FakeDataProvider>
    )
}

export default App
