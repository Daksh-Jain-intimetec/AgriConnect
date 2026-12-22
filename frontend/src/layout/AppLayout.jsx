import { useState } from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';
import { navigationFor } from '../auth/navigation.js';
import { RoleLabels } from '../auth/roles.js';
import NotificationBell from '../components/NotificationBell.jsx';

export default function AppLayout() {
  const { user, logout } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  const items = navigationFor(user);

  return (
    <div className="app">
      <a className="skip-link" href="#main">
        Skip to content
      </a>
      <header className="topbar">
        <button
          type="button"
          className="topbar__menu"
          aria-expanded={menuOpen}
          aria-controls="sidebar"
          onClick={() => setMenuOpen((open) => !open)}
        >
          <span aria-hidden="true">☰</span>
          <span className="visually-hidden">Menu</span>
        </button>
        <span className="brand">
          <span aria-hidden="true">🌾</span> AgriConnect
        </span>
        <div className="topbar__user">
          <NotificationBell />
          <span>
            {user.fullName}
            <small>{user.roles.map((r) => RoleLabels[r]).join(', ')}</small>
          </span>
          <button type="button" className="button button--secondary" onClick={logout}>
            Log out
          </button>
        </div>
      </header>
      <nav id="sidebar" className={`sidebar${menuOpen ? ' sidebar--open' : ''}`} aria-label="Main">
        <ul>
          {items.map((item) => (
            <li key={item.to}>
              <NavLink to={item.to} end={item.end} onClick={() => setMenuOpen(false)}>
                {item.label}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>
      <main id="main" className="content" tabIndex={-1}>
        <Outlet />
      </main>
    </div>
  );
}
