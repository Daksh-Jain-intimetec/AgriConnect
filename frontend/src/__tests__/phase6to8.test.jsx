import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { ApiClient } from '../api/ApiClient.js';
import { AuthContext } from '../auth/AuthContext.jsx';
import { weightTotal } from '../pages/admin/RuleSetsPage.jsx';
import { validateReadiness } from '../pages/farmer/ReadinessPage.jsx';
import { newRequestKey } from '../pages/manager/PaymentSummaryPage.jsx';
import ProcurementPanel from '../pages/procurement/ProcurementPanel.jsx';
import { BandBadge } from '../pages/advisor/advisorFormat.jsx';

afterEach(cleanup);

const OPTIONS = { moistureMin: 5, moistureMax: 40, maxDaysSinceHarvest: 365 };
const GOOD = { centreId: '1', moisturePercent: '12.5', daysSinceHarvest: '10', storageCondition: 'Covered shed', quantity: '20' };

describe('readiness form checks', () => {
  it('accepts a complete entry', () => {
    expect(validateReadiness(GOOD, OPTIONS)).toEqual({});
  });

  it('flags missing and out-of-range values', () => {
    const errors = validateReadiness({ ...GOOD, moisturePercent: '55', daysSinceHarvest: '1.5', storageCondition: '', quantity: '0' }, OPTIONS);
    expect(errors.moisturePercent).toMatch(/between 5 and 40/);
    expect(errors.daysSinceHarvest).toMatch(/whole days/);
    expect(errors.storageCondition).toBeTruthy();
    expect(errors.quantity).toBeTruthy();
  });
});

describe('advisor labels', () => {
  it('always says the band is an estimate', () => {
    render(<BandBadge band="LIKELY" />);
    expect(screen.getByText(/Likely to be accepted \(estimate\)/)).toBeTruthy();
  });
});

describe('rule set weights', () => {
  it('adds the four weights', () => {
    expect(weightTotal({ weightMoisture: '40', weightFreshness: '20', weightStorage: '15', weightEvidence: '25' })).toBe(100);
    expect(weightTotal({ weightMoisture: '40', weightFreshness: '', weightStorage: '15', weightEvidence: '25' })).toBe(80);
  });
});

describe('payment request keys', () => {
  it('are unique and match the server pattern', () => {
    const a = newRequestKey();
    const b = newRequestKey();
    expect(a).not.toBe(b);
    expect(a).toMatch(/^[A-Za-z0-9_-]{8,64}$/);
  });
});

describe('CSV download', () => {
  it('reads the file name and the truncated flag', async () => {
    const fetchImpl = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Map([
        ['Content-Disposition', 'attachment; filename="agriconnect-bookings-2026-11-01-to-2026-12-01.csv"'],
        ['X-Report-Truncated', 'true'],
      ]),
      blob: async () => 'csv',
    });
    const client = new ApiClient({ getToken: () => 't', fetchImpl });
    const result = await client.download('/api/reports/bookings/export', { from: '2026-11-01' });
    expect(fetchImpl.mock.calls[0][0]).toBe('/api/reports/bookings/export?from=2026-11-01');
    expect(fetchImpl.mock.calls[0][1].headers.Authorization).toBe('Bearer t');
    expect(result.fileName).toBe('agriconnect-bookings-2026-11-01-to-2026-12-01.csv');
    expect(result.truncated).toBe(true);
  });
});

const PENDING = {
  procurement: {
    id: 7, bookingId: 3, status: 'PENDING_APPROVAL', procurementDate: '2026-12-21', acceptedQuantity: 45, approvedQuantity: 45,
    adjustmentReason: null, ratePerUnit: 2275, rateConfigId: 1, grossAmount: 102375, totalDeductions: 0, netAmount: 102375,
    deductions: [], preparedAt: '2026-12-21T04:00:00Z', decidedAt: null, decisionReason: null,
  },
  payment: null,
  canPrepare: false,
  canDecide: true,
};

function renderPanel(api) {
  return render(
    <AuthContext.Provider value={{ api, user: { id: 2, roles: ['CENTRE_MANAGER'] } }}>
      <MemoryRouter>
        <ProcurementPanel bookingId="3" unit="quintal" />
      </MemoryRouter>
    </AuthContext.Provider>,
  );
}

describe('ProcurementPanel', () => {
  it('shows the amount and lets a manager approve', async () => {
    const api = {
      get: vi.fn().mockResolvedValue(PENDING),
      post: vi.fn().mockResolvedValue({ procurement: { ...PENDING.procurement, status: 'APPROVED' }, payment: { reference: 'PAY-ABCDEFGHJK', amount: 102375 } }),
    };
    renderPanel(api);
    expect(await screen.findByText(/Waiting for the centre manager/)).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: /Approve at today/ }));
    expect(await screen.findByText(/Payment PAY-ABCDEFGHJK/)).toBeTruthy();
    expect(api.post).toHaveBeenCalledWith('/api/procurements/7/approve', {});
  });

  it('hides itself when there is nothing to show', async () => {
    const api = { get: vi.fn().mockResolvedValue({ procurement: null, payment: null, canPrepare: false, canDecide: false }) };
    const { container } = renderPanel(api);
    await vi.waitFor(() => expect(api.get).toHaveBeenCalled());
    expect(container.textContent).toBe('');
  });
});
