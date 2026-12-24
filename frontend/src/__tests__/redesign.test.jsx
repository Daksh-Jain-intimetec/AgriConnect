import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ApiClient } from '../api/ApiClient.js';
import { AuthContext } from '../auth/AuthContext.jsx';
import { groupNavigation, navigationFor, titleFor } from '../auth/navigation.js';
import { Roles } from '../auth/roles.js';
import AppLayout, { initials } from '../layout/AppLayout.jsx';
import FarmerDashboard from '../pages/farmer/FarmerDashboard.jsx';
import { checkFiles } from '../pages/farmer/LandAndCropsPage.jsx';

afterEach(cleanup);

describe('side panel navigation', () => {
  it('groups items under their headings in order', () => {
    const sections = groupNavigation(navigationFor({ roles: [Roles.FARMER] }));
    expect(sections.map((s) => s.heading)).toEqual([null, 'Getting started', 'Sell my crop', null]);
  });

  it('names the page in the header from the deepest matching item', () => {
    const items = navigationFor({ roles: [Roles.FARMER] });
    expect(titleFor(items, '/farmer')).toBe('Dashboard');
    expect(titleFor(items, '/farmer/bookings/12')).toBe('My bookings');
  });

  it('makes avatar initials from the first and last name', () => {
    expect(initials('Ravi Kumar Reddy')).toBe('RR');
    expect(initials('Lakshmi')).toBe('L');
    expect(initials('')).toBe('?');
  });
});

describe('AppLayout', () => {
  beforeEach(() => {
    window.localStorage.clear();
    window.matchMedia = vi.fn(() => ({ matches: false, addEventListener() {}, removeEventListener() {} }));
  });

  const renderLayout = () =>
    render(
      <AuthContext.Provider
        value={{
          user: { fullName: 'Asha Patil', roles: [Roles.OFFICER] },
          logout: vi.fn(),
          api: { get: vi.fn(async () => ({ unread: 2 })) },
        }}
      >
        <MemoryRouter initialEntries={['/officer/queue']}>
          <Routes>
            <Route element={<AppLayout />}>
              <Route path="/officer/queue" element={<p>queue page</p>} />
            </Route>
          </Routes>
        </MemoryRouter>
      </AuthContext.Provider>,
    );

  it('hides and shows the side panel and remembers the choice', () => {
    renderLayout();
    const toggle = screen.getByRole('button', { name: 'Hide side panel' });
    expect(toggle.getAttribute('aria-expanded')).toBe('true');
    expect(screen.getByRole('link', { name: 'Queue' })).toBeTruthy();

    fireEvent.click(toggle);
    expect(screen.getByRole('button', { name: 'Show side panel' }).getAttribute('aria-expanded')).toBe('false');
    expect(window.localStorage.getItem('agriconnect.sidebar')).toBe('closed');

    cleanup();
    renderLayout();
    expect(screen.getByRole('button', { name: 'Show side panel' })).toBeTruthy();
  });

  it('shows the page title, initials and role in the header', () => {
    renderLayout();
    expect(screen.getByText('AP')).toBeTruthy();
    expect(screen.getByText('Procurement officer')).toBeTruthy();
    expect(screen.getByText('Queue', { selector: 'strong' })).toBeTruthy();
  });
});

describe('farmer dashboard', () => {
  const DATA = {
    '/api/farmer/profile': {
      farmerCode: 'KIS-00007',
      fullName: 'Ravi Kumar',
      mobile: '9876543210',
      place: { label: 'Nandyal, Kurnool, Andhra Pradesh' },
      verificationStatus: 'PENDING',
      onboarding: { mobileVerified: false, landVerified: false, canBook: false, nextStep: 'VERIFY_MOBILE' },
    },
    '/api/farmer/land-records': [],
    '/api/farmer/crops': [],
    '/api/dashboard/farmer': { bookingsByStatus: {}, unreadNotifications: 0 },
    '/api/payments/my': { items: [], totalItems: 0 },
    '/api/bookings/my': { items: [], totalItems: 0 },
    '/api/farmer/crop-requirements': [
      { id: 1, cropName: 'Paddy', centreName: 'Nandyal Market', quantity: 50, unit: 'QUINTAL', neededFrom: '2026-12-20', neededTo: null, place: 'Nandyal' },
    ],
  };

  it('shows the farmer ID, one next step and no list of links', async () => {
    const api = { get: vi.fn(async (path) => DATA[path]) };
    render(
      <AuthContext.Provider value={{ api, user: { fullName: 'Ravi Kumar', roles: [Roles.FARMER] } }}>
        <MemoryRouter>
          <FarmerDashboard />
        </MemoryRouter>
      </AuthContext.Provider>,
    );

    expect(await screen.findByText('Welcome back, Ravi')).toBeTruthy();
    expect(await screen.findAllByText('KIS-00007')).toHaveLength(2);
    expect(screen.getByText('Verify your mobile number')).toBeTruthy();
    expect(await screen.findByText('Paddy')).toBeTruthy();
    expect(screen.getAllByRole('link')).toHaveLength(1);
  });
});

describe('land document checks', () => {
  const file = (name, size = 1000) => ({ name, size });

  it('needs at least one PDF, JPG or PNG under 5 MB', () => {
    expect(checkFiles([])).toMatch(/at least one/);
    expect(checkFiles([file('deed.docx')])).toMatch(/not a PDF/);
    expect(checkFiles([file('scan.jpg', 6 * 1024 * 1024)])).toMatch(/larger than 5 MB/);
    expect(checkFiles(Array.from({ length: 6 }, (_, i) => file(`p${i}.png`)))).toMatch(/at most 5/);
    expect(checkFiles([file('patta.PDF'), file('photo.jpeg')])).toBeUndefined();
    expect(checkFiles([], { required: false })).toBeUndefined();
  });
});

describe('file uploads', () => {
  it('sends FormData as is, without a JSON content type', async () => {
    const fetchImpl = vi.fn().mockResolvedValue({ status: 201, ok: true, text: async () => '{"id":1}' });
    const client = new ApiClient({ getToken: () => 't', fetchImpl });
    const data = new FormData();
    data.append('surveyNumber', '12/A');

    await client.postForm('/api/farmer/land-records', data);

    const [, options] = fetchImpl.mock.calls[0];
    expect(options.body).toBe(data);
    expect(options.headers['Content-Type']).toBeUndefined();
    expect(options.headers.Authorization).toBe('Bearer t');
  });
});
