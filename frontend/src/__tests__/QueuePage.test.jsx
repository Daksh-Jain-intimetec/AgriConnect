import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { AuthContext } from '../auth/AuthContext.jsx';
import { CentreQueue } from '../pages/officer/QueuePage.jsx';

afterEach(cleanup);

const booking = (id, name) => ({
  id,
  reference: `AC-ABCDEFG${id}`,
  status: 'CHECKED_IN',
  slotDate: '2026-12-21',
  startTime: '09:00:00',
  endTime: '11:00:00',
  declaredQuantity: 10,
  centre: { id: 1, code: 'KNL-01', name: 'Kurnool' },
  crop: { id: 1, name: 'Wheat', unit: 'QUINTAL', qualityParameters: [] },
  farmer: { name, mobile: '9000000005', district: 'Kurnool' },
});

const QUEUE = [
  { entry: { id: 11, number: 1, status: 'CALLED', checkedInAt: '2026-12-21T03:30:00Z' }, booking: booking(1, 'Lakshmi') },
  { entry: { id: 12, number: 2, status: 'WAITING', checkedInAt: '2026-12-21T03:35:00Z' }, booking: booking(2, 'Suresh') },
];

function renderQueue(api, props = {}) {
  return render(
    <AuthContext.Provider value={{ api, user: { id: 3, roles: ['PROCUREMENT_OFFICER'] } }}>
      <MemoryRouter>
        <CentreQueue centre={{ id: 1, name: 'Kurnool' }} {...props} />
      </MemoryRouter>
    </AuthContext.Provider>,
  );
}

describe('CentreQueue', () => {
  it('shows tokens in order with the actions each status allows', async () => {
    renderQueue({ get: vi.fn().mockResolvedValue(QUEUE), post: vi.fn() });

    expect(await screen.findByText('Lakshmi')).toBeTruthy();
    expect(screen.getByText(/waiting$/).textContent).toBe('1 waiting');
    expect(screen.getByRole('link', { name: 'Inspect' }).getAttribute('href')).toBe('/officer/inspections/1');
    expect(screen.getByRole('button', { name: 'Start' })).toBeTruthy();
    expect(screen.getByRole('button', { name: 'Call' })).toBeTruthy();
  });

  it('calls the next token and says who was called', async () => {
    const api = {
      get: vi.fn().mockResolvedValue(QUEUE),
      post: vi.fn().mockResolvedValue({ entry: { number: 2 }, booking: { farmer: { name: 'Suresh' } } }),
    };
    renderQueue(api);

    fireEvent.click(await screen.findByRole('button', { name: 'Call next' }));

    expect(await screen.findByText('Token 2 called: Suresh.')).toBeTruthy();
    expect(api.post).toHaveBeenCalledWith('/api/centres/1/queue/call-next');
  });

  it('asks for a reason before marking a no-show', async () => {
    const api = { get: vi.fn().mockResolvedValue(QUEUE), post: vi.fn().mockResolvedValue({}) };
    renderQueue(api);

    fireEvent.click((await screen.findAllByRole('button', { name: 'No-show' }))[0]);
    fireEvent.click(screen.getByRole('button', { name: 'Mark no-show' }));
    expect(await screen.findByText('Reason is required.')).toBeTruthy();
    expect(api.post).not.toHaveBeenCalled();
  });

  it('can show only farmers at the counter', async () => {
    renderQueue({ get: vi.fn().mockResolvedValue(QUEUE), post: vi.fn() }, { atCounterOnly: true });

    expect(await screen.findByText('Lakshmi')).toBeTruthy();
    expect(screen.queryByText('Suresh')).toBeNull();
    expect(screen.queryByRole('button', { name: 'Call next' })).toBeNull();
  });
});
