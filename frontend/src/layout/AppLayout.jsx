import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';
import { groupNavigation, navigationFor, titleFor } from '../auth/navigation.js';
import { RoleLabels } from '../auth/roles.js';
import Brand from '../components/Brand.jsx';
import Icon from '../components/Icon.jsx';
import NotificationBell from '../components/NotificationBell.jsx';

const STORAGE_KEY = 'agriconnect.sidebar';
const NARROW = '(max-width: 900px)';

function isNarrow() {
  return typeof window !== 'undefined' && typeof window.matchMedia === 'function' && window.matchMedia(NARROW).matches;
}

/** Opens on wide screens unless the user closed it last time; always starts closed on phones. */
function initialOpen() {
  if (isNarrow()) return false;
  try {
    return window.localStorage.getItem(STORAGE_KEY) !== 'closed';
  } catch {
    return true;
  }
}

export function initials(name = '') {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return '?';
  const first = parts[0][0];
  const last = parts.length > 1 ? parts[parts.length - 1][0] : '';
  return (first + last).toUpperCase();
}

export default function AppLayout() {
  const { user, logout } = useAuth();
  const { pathname } = useLocation();
  const [open, setOpen] = useState(initialOpen);
  const items = navigationFor(user);
  const sections = groupNavigation(items);
  const title = titleFor(items, pathname);
  const roles = user.roles.map((r) => RoleLabels[r]).join(', ');

  const toggle = () =>
    setOpen((was) => {
      const next = !was;
      if (!isNarrow()) {
        try {
          window.localStorage.setItem(STORAGE_KEY, next ? 'open' : 'closed');
        } catch {
          /* storage may be unavailable; the panel still works for this visit */
        }
      }
      return next;
    });

  // On phones the panel covers the page, so close it after choosing a page.
  useEffect(() => {
    if (isNarrow()) setOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (!open || !isNarrow()) return undefined;
    const onKey = (e) => e.key === 'Escape' && setOpen(false);
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open]);

  return (
    <div className={`app${open ? ' app--sidebar-open' : ' app--sidebar-closed'}`}>
      <a className="skip-link" href="#main">
        Skip to content
      </a>
      <aside id="sidebar" className="sidebar" aria-label="Side panel">
        <div className="sidebar__brand">
          <Brand />
          <button type="button" className="icon-button sidebar__close" onClick={toggle} aria-label="Close menu">
            <Icon name="close" />
          </button>
        </div>
        <nav aria-label="Main">
          {sections.map((section, i) => (
            <div className="sidebar__section" key={section.heading ?? `s${i}`}>
              {section.heading && <p className="sidebar__heading">{section.heading}</p>}
              <ul>
                {section.items.map((item) => (
                  <li key={item.to}>
                    <NavLink to={item.to} end={item.end}>
                      <Icon name={item.icon} />
                      <span>{item.label}</span>
                    </NavLink>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </nav>
        <p className="sidebar__footer">AgriConnect · Procurement made simple</p>
      </aside>
      {open && <button type="button" className="sidebar__scrim" aria-label="Close menu" tabIndex={-1} onClick={toggle} />}

      <div className="shell">
        <header className="topbar">
          <button
            type="button"
            className="icon-button"
            aria-expanded={open}
            aria-controls="sidebar"
            aria-label={open ? 'Hide side panel' : 'Show side panel'}
            onClick={toggle}
          >
            <Icon name={open ? 'panel-left' : 'menu'} />
          </button>
          <p className="topbar__crumb">
            <span>AgriConnect</span>
            {title && (
              <>
                <span aria-hidden="true"> / </span>
                <strong>{title}</strong>
              </>
            )}
          </p>
          <div className="topbar__user">
            <NotificationBell />
            <span className="avatar" aria-hidden="true">
              {initials(user.fullName)}
            </span>
            <span className="topbar__who">
              <strong>{user.fullName}</strong>
              <small>{roles}</small>
            </span>
            <button type="button" className="button button--secondary button--small" onClick={logout}>
              <Icon name="logout" size={16} /> Log out
            </button>
          </div>
        </header>
        <main id="main" className="content" tabIndex={-1}>
          <Outlet />
        </main>
      </div>
    </div>
  );
}
