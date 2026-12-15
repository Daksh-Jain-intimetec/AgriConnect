import { afterEach, describe, expect, it } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthContext } from '../auth/AuthContext.jsx';
import RequireRole from '../auth/RequireRole.jsx';

afterEach(cleanup);

function renderAs(user) {
  return render(
    <AuthContext.Provider value={{ user }}>
      <MemoryRouter initialEntries={['/admin']}>
        <Routes>
          <Route path="/login" element={<p>Login page</p>} />
          <Route
            path="/admin"
            element={
              <RequireRole roles={['ADMIN']}>
                <p>Admin area</p>
              </RequireRole>
            }
          />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  );
}

describe('RequireRole', () => {
  it('redirects a visitor who is not logged in to the login page', () => {
    renderAs(null);
    expect(screen.getByText('Login page')).toBeTruthy();
  });

  it('shows an access message to a logged-in user without the role', () => {
    renderAs({ fullName: 'Ravi', roles: ['FARMER'] });
    expect(screen.getByRole('heading', { name: /access denied/i })).toBeTruthy();
    expect(screen.queryByText('Admin area')).toBeNull();
  });

  it('lets a user with the role through', () => {
    renderAs({ fullName: 'Asha', roles: ['ADMIN'] });
    expect(screen.getByText('Admin area')).toBeTruthy();
  });
});
