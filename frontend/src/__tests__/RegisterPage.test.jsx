import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { AuthContext } from '../auth/AuthContext.jsx';
import RegisterPage from '../pages/auth/RegisterPage.jsx';

afterEach(cleanup);

describe('RegisterPage', () => {
  it('shows a message next to each missing required field and does not submit', async () => {
    const api = { post: vi.fn() };
    render(
      <AuthContext.Provider value={{ api }}>
        <MemoryRouter>
          <RegisterPage />
        </MemoryRouter>
      </AuthContext.Provider>,
    );

    fireEvent.click(screen.getByRole('button', { name: /create account/i }));

    expect(await screen.findByText('Full name is required.')).toBeTruthy();
    expect(screen.getByText('District is required.')).toBeTruthy();
    expect(screen.getByLabelText('Full name').getAttribute('aria-invalid')).toBe('true');
    expect(api.post).not.toHaveBeenCalled();
  });
});
