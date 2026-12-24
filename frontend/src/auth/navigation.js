import { Roles } from './roles.js';

/**
 * The side panel for each role. The side panel is the only way around the app:
 * dashboards show information, not lists of links.
 * Items that share a group are shown under a small heading to keep long menus readable.
 */
export const NAVIGATION = {
  [Roles.FARMER]: [
    { to: '/farmer', label: 'Dashboard', icon: 'home', end: true },
    { to: '/farmer/verify-mobile', label: 'Verify mobile', icon: 'phone', group: 'Getting started' },
    { to: '/farmer/profile', label: 'My profile', icon: 'user', group: 'Getting started' },
    { to: '/farmer/land-and-crops', label: 'Land and crops', icon: 'sprout', group: 'Getting started' },
    { to: '/farmer/requirements', label: 'Crop requirements', icon: 'megaphone', group: 'Sell my crop' },
    { to: '/farmer/centres', label: 'Centre directory', icon: 'building', group: 'Sell my crop' },
    { to: '/farmer/readiness', label: 'Readiness check', icon: 'gauge', group: 'Sell my crop' },
    { to: '/farmer/book', label: 'Book a slot', icon: 'calendar-plus', group: 'Sell my crop' },
    { to: '/farmer/bookings', label: 'My bookings', icon: 'calendar', group: 'Sell my crop' },
    { to: '/farmer/results', label: 'Inspection results', icon: 'clipboard-check', group: 'Sell my crop' },
    { to: '/farmer/payments', label: 'Payments', icon: 'wallet', group: 'Sell my crop' },
    { to: '/notifications', label: 'Notifications', icon: 'bell' },
  ],
  [Roles.OFFICER]: [
    { to: '/officer', label: 'Dashboard', icon: 'home', end: true },
    { to: '/officer/arrivals', label: 'Arrivals today', icon: 'calendar', group: 'Centre counter' },
    { to: '/officer/check-in', label: 'Check in', icon: 'login', group: 'Centre counter' },
    { to: '/officer/queue', label: 'Queue', icon: 'queue', group: 'Centre counter' },
    { to: '/officer/inspections', label: 'Inspections', icon: 'clipboard-check', group: 'Centre counter' },
    { to: '/notifications', label: 'Notifications', icon: 'bell' },
  ],
  [Roles.MANAGER]: [
    { to: '/manager', label: 'Dashboard', icon: 'home', end: true },
    { to: '/manager/slots', label: 'Slot planner', icon: 'calendar-plus', group: 'Plan' },
    { to: '/manager/crops', label: 'Crop acceptance', icon: 'leaf', group: 'Plan' },
    { to: '/manager/requirements', label: 'Crop requirements', icon: 'megaphone', group: 'Plan' },
    { to: '/manager/staff', label: 'Staff', icon: 'users', group: 'Plan' },
    { to: '/manager/bookings', label: 'Bookings', icon: 'calendar', group: 'Operate' },
    { to: '/manager/approvals', label: 'Approvals', icon: 'clipboard-check', group: 'Operate' },
    { to: '/manager/payments', label: 'Payments', icon: 'wallet', group: 'Operate' },
    { to: '/manager/reports', label: 'Reports', icon: 'chart', group: 'Insights' },
    { to: '/manager/advisor-accuracy', label: 'Advisor accuracy', icon: 'gauge', group: 'Insights' },
    { to: '/manager/forecast', label: 'Demand forecast', icon: 'trend', group: 'Insights' },
    { to: '/notifications', label: 'Notifications', icon: 'bell' },
  ],
  [Roles.ADMIN]: [
    { to: '/admin', label: 'Dashboard', icon: 'home', end: true },
    { to: '/admin/users', label: 'Users and roles', icon: 'users', group: 'People' },
    { to: '/admin/land-verification', label: 'Land verification', icon: 'shield', group: 'People' },
    { to: '/admin/centres', label: 'Centre master', icon: 'building', group: 'Masters' },
    { to: '/admin/crops', label: 'Crop master', icon: 'leaf', group: 'Masters' },
    { to: '/admin/locations', label: 'Locations', icon: 'map-pin', group: 'Masters' },
    { to: '/admin/requirements', label: 'Crop requirements', icon: 'megaphone', group: 'Masters' },
    { to: '/admin/reports', label: 'Reports', icon: 'chart', group: 'Insights' },
    { to: '/admin/advisor-accuracy', label: 'Advisor accuracy', icon: 'gauge', group: 'Insights' },
    { to: '/admin/rule-sets', label: 'Advisor rule sets', icon: 'sparkles', group: 'System' },
    { to: '/admin/ai', label: 'AI enablement', icon: 'sparkles', group: 'System' },
    { to: '/admin/settings', label: 'Configuration', icon: 'settings', group: 'System' },
    { to: '/admin/audit', label: 'Audit log', icon: 'history', group: 'System' },
    { to: '/admin/health', label: 'System health', icon: 'activity', group: 'System' },
    { to: '/notifications', label: 'Notifications', icon: 'bell' },
  ],
};

export function navigationFor(user) {
  const seen = new Set();
  return (user?.roles ?? [])
    .flatMap((role) => NAVIGATION[role] ?? [])
    .filter((item) => (seen.has(item.to) ? false : seen.add(item.to)));
}

/** Groups consecutive items that share a heading, keeping their order. */
export function groupNavigation(items) {
  const sections = [];
  items.forEach((item) => {
    const heading = item.group ?? null;
    const last = sections[sections.length - 1];
    if (last && last.heading === heading) last.items.push(item);
    else sections.push({ heading, items: [item] });
  });
  return sections;
}

/** The label of the deepest side-panel item that matches the path, for the page header. */
export function titleFor(items, pathname) {
  const match = items
    .filter((i) => pathname === i.to || (!i.end && pathname.startsWith(i.to + '/')))
    .sort((a, b) => b.to.length - a.to.length)[0];
  return match?.label ?? '';
}
