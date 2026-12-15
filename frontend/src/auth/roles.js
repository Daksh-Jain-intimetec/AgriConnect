export const Roles = Object.freeze({
  FARMER: 'FARMER',
  OFFICER: 'PROCUREMENT_OFFICER',
  MANAGER: 'CENTRE_MANAGER',
  ADMIN: 'ADMIN',
});

export const RoleLabels = Object.freeze({
  FARMER: 'Farmer',
  PROCUREMENT_OFFICER: 'Procurement officer',
  CENTRE_MANAGER: 'Centre manager',
  ADMIN: 'Administrator',
});

/** Where each role lands after login, in priority order for users holding several roles. */
const HOME_BY_ROLE = [
  [Roles.ADMIN, '/admin'],
  [Roles.MANAGER, '/manager'],
  [Roles.OFFICER, '/officer'],
  [Roles.FARMER, '/farmer'],
];

export function homePathFor(user) {
  const match = HOME_BY_ROLE.find(([role]) => user?.roles?.includes(role));
  return match ? match[1] : '/login';
}

export function hasAnyRole(user, allowed) {
  return Boolean(user?.roles?.some((role) => allowed.includes(role)));
}
