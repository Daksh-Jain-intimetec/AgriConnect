import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthContext } from '../auth/AuthContext.jsx';
import RegisterPage from '../pages/auth/RegisterPage.jsx';

afterEach(cleanup);

const PLACES = {
  '/api/locations/states': [
    { id: 1, name: 'Andhra Pradesh', active: true },
    { id: 2, name: 'Karnataka', active: true },
  ],
  '/api/locations/states/1/districts': [{ id: 10, name: 'Kurnool', active: true }],
  '/api/locations/states/2/districts': [{ id: 20, name: 'Bellary', active: true }],
  '/api/locations/districts/10/villages': [{ id: 100, name: 'Nandyal', active: true }],
};

const fakeApi = () => ({ get: vi.fn(async (path) => PLACES[path] ?? []), post: vi.fn(async () => ({ farmerCode: 'KIS-00001' })) });

function renderPage(api, login = vi.fn()) {
  render(
    <AuthContext.Provider value={{ api, login }}>
      <MemoryRouter initialEntries={['/register']}>
        <Routes>
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/farmer/verify-mobile" element={<p>verify page</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  );
}

const choose = (label, value) => fireEvent.change(screen.getByLabelText(label), { target: { value } });

describe('RegisterPage', () => {
  it('shows a message next to each missing required field and does not submit', async () => {
    const api = fakeApi();
    renderPage(api);

    fireEvent.click(screen.getByRole('button', { name: /create account/i }));

    expect(await screen.findByText('Full name is required.')).toBeTruthy();
    expect(screen.getByText('Choose a state.')).toBeTruthy();
    expect(screen.getByText('Choose a district.')).toBeTruthy();
    expect(screen.getByLabelText('Full name').getAttribute('aria-invalid')).toBe('true');
    expect(api.post).not.toHaveBeenCalled();
  });

  it('loads districts for the chosen state and clears them when the state changes', async () => {
    const api = fakeApi();
    renderPage(api);
    await screen.findByRole('option', { name: 'Andhra Pradesh' });

    choose('State', '1');
    await screen.findByRole('option', { name: 'Kurnool' });
    choose('District', '10');
    await screen.findByRole('option', { name: 'Nandyal' });

    choose('State', '2');
    await screen.findByRole('option', { name: 'Bellary' });
    expect(screen.getByLabelText('District').value).toBe('');
    expect(screen.queryByRole('option', { name: 'Kurnool' })).toBeNull();
    expect(screen.getByLabelText('Village').disabled).toBe(true);
  });

  it('sends picklist ids, signs in and goes to mobile verification', async () => {
    const api = fakeApi();
    const login = vi.fn(async () => ({}));
    renderPage(api, login);
    await screen.findByRole('option', { name: 'Andhra Pradesh' });

    fireEvent.change(screen.getByLabelText('Full name'), { target: { value: 'Ravi Kumar' } });
    fireEvent.change(screen.getByLabelText('Mobile number'), { target: { value: '9876543210' } });
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'ravi@example.com' } });
    choose('State', '1');
    await screen.findByRole('option', { name: 'Kurnool' });
    choose('District', '10');
    await screen.findByRole('option', { name: 'Nandyal' });
    choose('Village', '100');
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'secret123' } });
    fireEvent.change(screen.getByLabelText('Confirm password'), { target: { value: 'secret123' } });
    fireEvent.click(screen.getByRole('button', { name: /create account/i }));

    await screen.findByText('verify page');
    expect(api.post).toHaveBeenCalledWith(
      '/api/auth/register',
      expect.objectContaining({ fullName: 'Ravi Kumar', stateId: 1, districtId: 10, villageId: 100 }),
    );
    await waitFor(() => expect(login).toHaveBeenCalledWith('9876543210', 'secret123'));
  });
});
