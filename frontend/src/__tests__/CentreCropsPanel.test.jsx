import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { AuthContext } from '../auth/AuthContext.jsx';
import CentreCropsPanel from '../pages/centre/CentreCropsPanel.jsx';

afterEach(cleanup);

const ROWS = [
  { cropId: 1, code: 'WHEAT', name: 'Wheat', unit: 'QUINTAL', cropStatus: 'ACTIVE', accepting: true,
    currentRate: { id: 9, ratePerUnit: 2275, effectiveFrom: '2026-12-01', status: 'CURRENT', deductions: [] } },
  { cropId: 2, code: 'PADDY', name: 'Paddy', unit: 'QUINTAL', cropStatus: 'ACTIVE', accepting: false },
];

function renderPanel(centre, api) {
  return render(
    <AuthContext.Provider value={{ api, user: { id: 5, roles: ['CENTRE_MANAGER'] } }}>
      <CentreCropsPanel centre={centre} />
    </AuthContext.Provider>,
  );
}

const centre = { id: 3, name: 'Kurnool', status: 'ACTIVE', canManage: true, canManageRates: false };

describe('CentreCropsPanel', () => {
  it('shows acceptance with a text label and today\'s rate', async () => {
    const api = { get: vi.fn().mockResolvedValue(ROWS), put: vi.fn() };
    renderPanel(centre, api);

    expect(await screen.findByRole('cell', { name: 'Wheat' })).toBeTruthy();
    expect(screen.getByText('Accepting')).toBeTruthy();
    expect(screen.getByText('Not accepting')).toBeTruthy();
    expect(screen.getByText(/2,275\.00 \/ quintal/)).toBeTruthy();
    expect(screen.getByText(/needs rate permission/)).toBeTruthy();
  });

  it('lets a manager switch acceptance and reloads the list', async () => {
    const api = { get: vi.fn().mockResolvedValue(ROWS), put: vi.fn().mockResolvedValue({}) };
    renderPanel(centre, api);

    fireEvent.click(await screen.findByRole('button', { name: /accept paddy/i }));

    await screen.findByText(/Paddy is now accepted/);
    expect(api.put).toHaveBeenCalledWith('/api/centres/3/crops/2/acceptance', { accepting: true });
    expect(api.get).toHaveBeenCalledTimes(2);
  });

  it('hides acceptance controls from officers', async () => {
    const api = { get: vi.fn().mockResolvedValue(ROWS) };
    renderPanel({ ...centre, canManage: false }, api);

    await screen.findByRole('cell', { name: 'Wheat' });
    expect(screen.queryByRole('button', { name: /accept paddy/i })).toBeNull();
  });
});
