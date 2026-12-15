import { Outlet } from 'react-router-dom';

export default function AuthLayout() {
  return (
    <div className="auth">
      <main className="auth__card">
        <p className="brand brand--large">
          <span aria-hidden="true">🌾</span> AgriConnect
        </p>
        <p className="auth__tagline">Book procurement slots, track inspections and payments in one place.</p>
        <Outlet />
      </main>
    </div>
  );
}
