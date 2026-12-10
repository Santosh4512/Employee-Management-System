import { useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { Building2, CalendarDays, ChartNoAxesCombined, CircleUserRound, LogOut, Menu, UsersRound, X } from 'lucide-react'
import { useAuth } from '../auth/useAuth'

const adminNavigation = [
  { to: '/dashboard', label: 'Overview', icon: ChartNoAxesCombined },
  { to: '/employees', label: 'Employees', icon: UsersRound },
  { to: '/departments', label: 'Departments', icon: Building2 },
  { to: '/attendance', label: 'Attendance', icon: CalendarDays },
]

export default function AppLayout() {
  const [menuOpen, setMenuOpen] = useState(false)
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const navigation = user.role === 'ADMIN' ? adminNavigation : [{ to: '/attendance', label: 'My attendance', icon: CalendarDays }]
  const pageTitle = location.pathname.startsWith('/employees/') ? 'Employee details' : navigation.find((item) => location.pathname.startsWith(item.to))?.label || 'Profile'

  async function handleLogout() {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="app-frame">
      {menuOpen && <button className="mobile-scrim" aria-label="Close navigation" onClick={() => setMenuOpen(false)} />}
      <aside className={`sidebar ${menuOpen ? 'sidebar-open' : ''}`}>
        <div className="brand-lockup"><span className="brand-mark"><UsersRound size={20} /></span><span className="brand-name">people<span>desk</span></span><button className="icon-button mobile-close" aria-label="Close navigation" onClick={() => setMenuOpen(false)}><X size={19} /></button></div>
        <div className="workspace-label">WORKSPACE</div>
        <nav className="side-nav" aria-label="Main navigation">{navigation.map(({ to, label, icon: Icon }) => <NavLink key={to} to={to} onClick={() => setMenuOpen(false)} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}><Icon size={18} strokeWidth={1.8} /><span>{label}</span></NavLink>)}</nav>
        <div className="sidebar-bottom"><div className="sidebar-rule" /><NavLink to="/profile" onClick={() => setMenuOpen(false)} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}><CircleUserRound size={18} strokeWidth={1.8} /><span>Profile</span></NavLink>
          <div className="user-chip"><div className="user-avatar">{user.email?.slice(0, 1).toUpperCase()}</div><div className="user-chip-copy"><strong>{user.email}</strong><span>{user.role}</span></div><button className="icon-button logout-button" title="Sign out" aria-label="Sign out" onClick={handleLogout}><LogOut size={17} /></button></div>
        </div>
      </aside>
      <main className="main-area">
        <header className="topbar"><button className="icon-button menu-toggle" aria-label="Open navigation" onClick={() => setMenuOpen(true)}><Menu size={20} /></button><div className="breadcrumb"><span>Workspace</span><span className="breadcrumb-separator">/</span><strong>{pageTitle}</strong></div><div className="topbar-right"><span className="today-label">People operations</span><div className="topbar-avatar">{user.email?.slice(0, 1).toUpperCase()}</div></div></header>
        <div className="page-content"><Outlet /></div>
      </main>
    </div>
  )
}