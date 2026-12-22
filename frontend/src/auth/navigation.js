import { Roles } from './roles.js';

/** The page map from requirements section 5, per role. */
export const NAVIGATION = {
  [Roles.FARMER]: [
    { to: '/farmer', label: 'Dashboard', end: true },
    { to: '/farmer/centres', label: 'Centre directory' },
    { to: '/farmer/profile', label: 'My profile' },
    { to: '/farmer/land-and-crops', label: 'My land and crops' },
    { to: '/farmer/readiness', label: 'Readiness check' },
    { to: '/farmer/book', label: 'Book a slot' },
    { to: '/farmer/bookings', label: 'My bookings' },
    { to: '/farmer/results', label: 'Inspection and procurement' },
    { to: '/farmer/payments', label: 'Payments' },
    { to: '/notifications', label: 'Notifications' },
  ],
  [Roles.OFFICER]: [
    { to: '/officer', label: 'Dashboard', end: true },
    { to: '/officer/arrivals', label: 'Arrivals today' },
    { to: '/officer/check-in', label: 'Check in by reference' },
    { to: '/officer/queue', label: 'Queue' },
    { to: '/officer/inspections', label: 'Pending inspections' },
    { to: '/notifications', label: 'Notifications' },
  ],
  [Roles.MANAGER]: [
    { to: '/manager', label: 'Centre dashboard', end: true },
    { to: '/manager/slots', label: 'Slot and capacity planner' },
    { to: '/manager/crops', label: 'Crop acceptance' },
    { to: '/manager/bookings', label: 'Bookings' },
    { to: '/manager/approvals', label: 'Procurement approvals' },
    { to: '/manager/payments', label: 'Payment summary' },
    { to: '/manager/reports', label: 'Reports' },
    { to: '/manager/advisor-accuracy', label: 'Advisor accuracy' },
    { to: '/manager/forecast', label: 'Demand forecast' },
    { to: '/manager/staff', label: 'Staff assignment' },
    { to: '/notifications', label: 'Notifications' },
  ],
  [Roles.ADMIN]: [
    { to: '/admin', label: 'Dashboard', end: true },
    { to: '/admin/users', label: 'Users and roles' },
    { to: '/admin/crops', label: 'Crop master' },
    { to: '/admin/centres', label: 'Centre master' },
    { to: '/admin/reports', label: 'Reports' },
    { to: '/admin/rule-sets', label: 'Advisor rule sets' },
    { to: '/admin/advisor-accuracy', label: 'Advisor accuracy' },
    { to: '/admin/ai', label: 'AI enablement' },
    { to: '/admin/settings', label: 'Shared configuration' },
    { to: '/admin/audit', label: 'Audit log' },
    { to: '/admin/health', label: 'System health' },
    { to: '/notifications', label: 'Notifications' },
  ],
};

export function navigationFor(user) {
  const seen = new Set();
  return (user?.roles ?? [])
    .flatMap((role) => NAVIGATION[role] ?? [])
    .filter((item) => (seen.has(item.to) ? false : seen.add(item.to)));
}
