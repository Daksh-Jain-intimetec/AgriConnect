import { Outlet } from 'react-router-dom';
import Brand from '../components/Brand.jsx';

export default function AuthLayout() {
  return (
    <div className="auth">
      <main className="auth__card">
        <Brand large />
        <p className="auth__tagline">Book procurement slots, track inspections and payments in one place.</p>
        <Outlet />
      </main>
    </div>
  );
}
