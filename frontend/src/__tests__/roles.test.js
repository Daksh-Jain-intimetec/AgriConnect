import { describe, expect, it } from 'vitest';
import { homePathFor, hasAnyRole } from '../auth/roles.js';
import { navigationFor } from '../auth/navigation.js';

describe('role routing', () => {
  it('sends each role to its own dashboard', () => {
    expect(homePathFor({ roles: ['FARMER'] })).toBe('/farmer');
    expect(homePathFor({ roles: ['PROCUREMENT_OFFICER'] })).toBe('/officer');
    expect(homePathFor({ roles: ['CENTRE_MANAGER', 'PROCUREMENT_OFFICER'] })).toBe('/manager');
    expect(homePathFor({ roles: ['ADMIN'] })).toBe('/admin');
  });

  it('shows a farmer only farmer pages', () => {
    const paths = navigationFor({ roles: ['FARMER'] }).map((i) => i.to);
    expect(paths.every((p) => p.startsWith('/farmer') || p === '/notifications')).toBe(true);
    expect(paths).not.toContain('/admin/audit');
  });

  it('checks role membership', () => {
    expect(hasAnyRole({ roles: ['FARMER'] }, ['ADMIN'])).toBe(false);
    expect(hasAnyRole(null, ['ADMIN'])).toBe(false);
  });
});
