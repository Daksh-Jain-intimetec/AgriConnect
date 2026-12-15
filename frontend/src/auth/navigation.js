import { Roles } from './roles.js';

/**
 * The page map from requirements section 5. `phase` marks pages that are not built yet;
 * they open a placeholder that says which delivery phase brings them.
 */
export const NAVIGATION = {
  [Roles.FARMER]: [
    { to: '/farmer', label: 'Dashboard', end: true },
    { to: '/farmer/centres', label: 'Centre directory', phase: 4 },
    { to: '/farmer/profile', label: 'My profile' },
    { to: '/farmer/land-and-crops', label: 'My land and crops' },
    { to: '/farmer/readiness', label: 'Readiness check', phase: 7 },
    { to: '/farmer/book', label: 'Book a slot', phase: 4 },
    { to: '/farmer/bookings', label: 'My bookings', phase: 4 },
    { to: '/farmer/results', label: 'Inspection and procurement', phase: 6 },
    { to: '/farmer/payments', label: 'Payments', phase: 6 },
    { to: '/farmer/notifications', label: 'Notifications', phase: 7 },
  ],
  [Roles.OFFICER]: [
    { to: '/officer', label: 'Dashboard', end: true },
    { to: '/officer/arrivals', label: 'Arrivals today', phase: 5 },
    { to: '/officer/check-in', label: 'Check in by reference', phase: 5 },
    { to: '/officer/queue', label: 'Queue', phase: 5 },
    { to: '/officer/inspections', label: 'Pending inspections', phase: 5 },
    { to: '/officer/notifications', label: 'Notifications', phase: 7 },
  ],
  [Roles.MANAGER]: [
    { to: '/manager', label: 'Centre dashboard', end: true },
    { to: '/manager/slots', label: 'Slot and capacity planner', phase: 4 },
    { to: '/manager/crops', label: 'Crop acceptance', phase: 3 },
    { to: '/manager/bookings', label: 'Bookings', phase: 4 },
    { to: '/manager/approvals', label: 'Procurement approvals', phase: 6 },
    { to: '/manager/payments', label: 'Payment summary', phase: 6 },
    { to: '/manager/advisor-accuracy', label: 'Advisor accuracy', phase: 7 },
    { to: '/manager/staff', label: 'Staff assignment', phase: 3 },
  ],
  [Roles.ADMIN]: [
    { to: '/admin', label: 'Dashboard', end: true },
    { to: '/admin/users', label: 'Users and roles' },
    { to: '/admin/crops', label: 'Crop master', phase: 3 },
    { to: '/admin/centres', label: 'Centre master', phase: 3 },
    { to: '/admin/rule-sets', label: 'Advisor rule sets', phase: 7 },
    { to: '/admin/settings', label: 'Shared configuration', phase: 3 },
    { to: '/admin/audit', label: 'Audit log', phase: 7 },
    { to: '/admin/health', label: 'System health', phase: 8 },
  ],
};

export function navigationFor(user) {
  const seen = new Set();
  return (user?.roles ?? [])
    .flatMap((role) => NAVIGATION[role] ?? [])
    .filter((item) => (seen.has(item.to) ? false : seen.add(item.to)));
}

export function plannedPages() {
  return Object.entries(NAVIGATION).flatMap(([role, items]) =>
    items.filter((item) => item.phase).map((item) => ({ ...item, role })),
  );
}
