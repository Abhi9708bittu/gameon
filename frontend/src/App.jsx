import { NavLink, Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom';
import { useAuth } from './auth.jsx';
import Login from './pages/Login.jsx';
import Explore from './pages/Explore.jsx';
import CreateGame from './pages/CreateGame.jsx';
import GameDetail from './pages/GameDetail.jsx';
import MyBookings from './pages/MyBookings.jsx';

function Shell() {
  const { user, logout } = useAuth();
  const location = useLocation();
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;

  return (
    <>
      <header className="topbar">
        <div className="topbar-inner">
          <NavLink to="/" className="brand">
            Game<span>On</span>
          </NavLink>
          <nav className="nav">
            <NavLink to="/" end>
              Explore
            </NavLink>
            <NavLink to="/create">Create game</NavLink>
            <NavLink to="/bookings">My bookings</NavLink>
          </nav>
          <div className="user-chip">
            <span className="avatar">{user.name[0]}</span>
            <span className="user-name">{user.name}</span>
            <button className="btn btn-ghost btn-sm" onClick={logout}>
              Log out
            </button>
          </div>
        </div>
      </header>
      <main className="page">
        <Outlet />
      </main>
    </>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route element={<Shell />}>
        <Route path="/" element={<Explore />} />
        <Route path="/create" element={<CreateGame />} />
        <Route path="/games/:id" element={<GameDetail />} />
        <Route path="/bookings" element={<MyBookings />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
