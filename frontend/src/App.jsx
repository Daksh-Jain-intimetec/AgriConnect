import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth/AuthContext.jsx';
import { plannedPages } from './auth/navigation.js';
import RequireRole from './auth/RequireRole.jsx';
import { Roles, homePathFor } from './auth/roles.js';
import AppLayout from './layout/AppLayout.jsx';
import AuthLayout from './layout/AuthLayout.jsx';
import ForgotPasswordPage from './pages/auth/ForgotPasswordPage.jsx';
import LoginPage from './pages/auth/LoginPage.jsx';
import RegisterPage from './pages/auth/RegisterPage.jsx';
import AdminDashboard from './pages/admin/AdminDashboard.jsx';
import CentreDetailPage from './pages/admin/CentreDetailPage.jsx';
import CentreMasterPage from './pages/admin/CentreMasterPage.jsx';
import CropMasterPage from './pages/admin/CropMasterPage.jsx';
import SettingsPage from './pages/admin/SettingsPage.jsx';
import UserManagementPage from './pages/admin/UserManagementPage.jsx';
import NotFound from './pages/common/NotFound.jsx';
import PlannedPage from './pages/common/PlannedPage.jsx';
import FarmerDashboard from './pages/farmer/FarmerDashboard.jsx';
import LandAndCropsPage from './pages/farmer/LandAndCropsPage.jsx';
import ProfilePage from './pages/farmer/ProfilePage.jsx';
import CropAcceptancePage from './pages/manager/CropAcceptancePage.jsx';
import ManagerDashboard from './pages/manager/ManagerDashboard.jsx';
import StaffAssignmentPage from './pages/manager/StaffAssignmentPage.jsx';
import OfficerDashboard from './pages/officer/OfficerDashboard.jsx';

const guarded = (roles, element) => <RequireRole roles={roles}>{element}</RequireRole>;

function Home() {
  const { user } = useAuth();
  return <Navigate to={user ? homePathFor(user) : '/login'} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route element={<AuthLayout />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      </Route>

      <Route element={guarded(null, <AppLayout />)}>
        <Route path="/" element={<Home />} />
        <Route path="/farmer" element={guarded([Roles.FARMER], <FarmerDashboard />)} />
        <Route path="/farmer/profile" element={guarded([Roles.FARMER], <ProfilePage />)} />
        <Route path="/farmer/land-and-crops" element={guarded([Roles.FARMER], <LandAndCropsPage />)} />
        <Route path="/officer" element={guarded([Roles.OFFICER], <OfficerDashboard />)} />
        <Route path="/manager" element={guarded([Roles.MANAGER], <ManagerDashboard />)} />
        <Route path="/manager/crops" element={guarded([Roles.MANAGER], <CropAcceptancePage />)} />
        <Route path="/manager/staff" element={guarded([Roles.MANAGER], <StaffAssignmentPage />)} />
        <Route path="/admin" element={guarded([Roles.ADMIN], <AdminDashboard />)} />
        <Route path="/admin/users" element={guarded([Roles.ADMIN], <UserManagementPage />)} />
        <Route path="/admin/crops" element={guarded([Roles.ADMIN], <CropMasterPage />)} />
        <Route path="/admin/centres" element={guarded([Roles.ADMIN], <CentreMasterPage />)} />
        <Route path="/admin/centres/:centreId" element={guarded([Roles.ADMIN], <CentreDetailPage />)} />
        <Route path="/admin/settings" element={guarded([Roles.ADMIN], <SettingsPage />)} />
        {plannedPages().map((page) => (
          <Route
            key={page.to}
            path={page.to}
            element={guarded([page.role], <PlannedPage title={page.label} phase={page.phase} />)}
          />
        ))}
        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  );
}
