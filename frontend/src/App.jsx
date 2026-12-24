import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth/AuthContext.jsx';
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
import NotificationsPage from './pages/common/NotificationsPage.jsx';
import AiEnablementPage from './pages/admin/AiEnablementPage.jsx';
import AuditLogPage from './pages/admin/AuditLogPage.jsx';
import HealthPage from './pages/admin/HealthPage.jsx';
import RuleSetsPage from './pages/admin/RuleSetsPage.jsx';
import PaymentsPage from './pages/farmer/PaymentsPage.jsx';
import ReadinessPage from './pages/farmer/ReadinessPage.jsx';
import ReadinessResultPage from './pages/farmer/ReadinessResultPage.jsx';
import ResultsPage from './pages/farmer/ResultsPage.jsx';
import AdvisorAccuracyPage from './pages/manager/AdvisorAccuracyPage.jsx';
import ApprovalsPage from './pages/manager/ApprovalsPage.jsx';
import ForecastPage from './pages/manager/ForecastPage.jsx';
import PaymentSummaryPage from './pages/manager/PaymentSummaryPage.jsx';
import ReportsPage from './pages/reports/ReportsPage.jsx';
import FarmerDashboard from './pages/farmer/FarmerDashboard.jsx';
import LandAndCropsPage from './pages/farmer/LandAndCropsPage.jsx';
import ProfilePage from './pages/farmer/ProfilePage.jsx';
import CropAcceptancePage from './pages/manager/CropAcceptancePage.jsx';
import ManagerDashboard from './pages/manager/ManagerDashboard.jsx';
import StaffAssignmentPage from './pages/manager/StaffAssignmentPage.jsx';
import OfficerDashboard from './pages/officer/OfficerDashboard.jsx';
import ArrivalsPage from './pages/officer/ArrivalsPage.jsx';
import CheckInPage from './pages/officer/CheckInPage.jsx';
import InspectionFormPage from './pages/officer/InspectionFormPage.jsx';
import PendingInspectionsPage from './pages/officer/PendingInspectionsPage.jsx';
import QueuePage from './pages/officer/QueuePage.jsx';
import BookSlotPage from './pages/farmer/BookSlotPage.jsx';
import CentreDirectoryPage from './pages/farmer/CentreDirectoryPage.jsx';
import FarmerBookingPage from './pages/farmer/FarmerBookingPage.jsx';
import MyBookingsPage from './pages/farmer/MyBookingsPage.jsx';
import BookingsPage from './pages/manager/BookingsPage.jsx';
import SlotPlannerPage from './pages/manager/SlotPlannerPage.jsx';
import StaffBookingPage from './pages/centre/StaffBookingPage.jsx';
import VerifyMobilePage from './pages/farmer/VerifyMobilePage.jsx';
import FarmerRequirementsPage from './pages/farmer/FarmerRequirementsPage.jsx';
import LandVerificationPage from './pages/admin/LandVerificationPage.jsx';
import LocationsPage from './pages/admin/LocationsPage.jsx';
import CropRequirementsPage from './pages/requirements/CropRequirementsPage.jsx';

const guarded = (roles, element) => <RequireRole roles={roles}>{element}</RequireRole>;
// Managers can run the counter at their own centres too; the server checks the assignment either way.
const CENTRE_STAFF = [Roles.OFFICER, Roles.MANAGER];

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
        <Route path="/farmer/verify-mobile" element={guarded([Roles.FARMER], <VerifyMobilePage />)} />
        <Route path="/farmer/requirements" element={guarded([Roles.FARMER], <FarmerRequirementsPage />)} />
        <Route path="/farmer/land-and-crops" element={guarded([Roles.FARMER], <LandAndCropsPage />)} />
        <Route path="/farmer/centres" element={guarded([Roles.FARMER], <CentreDirectoryPage />)} />
        <Route path="/farmer/book" element={guarded([Roles.FARMER], <BookSlotPage />)} />
        <Route path="/farmer/bookings" element={guarded([Roles.FARMER], <MyBookingsPage />)} />
        <Route path="/farmer/bookings/:bookingId" element={guarded([Roles.FARMER], <FarmerBookingPage />)} />
        <Route path="/officer" element={guarded([Roles.OFFICER], <OfficerDashboard />)} />
        <Route path="/officer/arrivals" element={guarded(CENTRE_STAFF, <ArrivalsPage />)} />
        <Route path="/officer/check-in" element={guarded(CENTRE_STAFF, <CheckInPage />)} />
        <Route path="/officer/queue" element={guarded(CENTRE_STAFF, <QueuePage />)} />
        <Route path="/officer/inspections" element={guarded(CENTRE_STAFF, <PendingInspectionsPage />)} />
        <Route path="/officer/inspections/:bookingId" element={guarded(CENTRE_STAFF, <InspectionFormPage />)} />
        <Route path="/centre/bookings/:bookingId" element={guarded([...CENTRE_STAFF, Roles.ADMIN], <StaffBookingPage />)} />
        <Route path="/manager/slots" element={guarded([Roles.MANAGER], <SlotPlannerPage />)} />
        <Route path="/manager/bookings" element={guarded([Roles.MANAGER], <BookingsPage />)} />
        <Route path="/manager" element={guarded([Roles.MANAGER], <ManagerDashboard />)} />
        <Route path="/manager/crops" element={guarded([Roles.MANAGER], <CropAcceptancePage />)} />
        <Route path="/manager/staff" element={guarded([Roles.MANAGER], <StaffAssignmentPage />)} />
        <Route path="/manager/requirements" element={guarded([Roles.MANAGER], <CropRequirementsPage />)} />
        <Route path="/admin" element={guarded([Roles.ADMIN], <AdminDashboard />)} />
        <Route path="/admin/users" element={guarded([Roles.ADMIN], <UserManagementPage />)} />
        <Route path="/admin/land-verification" element={guarded([Roles.ADMIN], <LandVerificationPage />)} />
        <Route path="/admin/locations" element={guarded([Roles.ADMIN], <LocationsPage />)} />
        <Route path="/admin/requirements" element={guarded([Roles.ADMIN], <CropRequirementsPage />)} />
        <Route path="/admin/crops" element={guarded([Roles.ADMIN], <CropMasterPage />)} />
        <Route path="/admin/centres" element={guarded([Roles.ADMIN], <CentreMasterPage />)} />
        <Route path="/admin/centres/:centreId" element={guarded([Roles.ADMIN], <CentreDetailPage />)} />
        <Route path="/admin/settings" element={guarded([Roles.ADMIN], <SettingsPage />)} />
        <Route path="/notifications" element={<NotificationsPage />} />
        <Route path="/farmer/readiness" element={guarded([Roles.FARMER], <ReadinessPage />)} />
        <Route path="/farmer/readiness/:assessmentId" element={guarded([Roles.FARMER], <ReadinessResultPage />)} />
        <Route path="/farmer/results" element={guarded([Roles.FARMER], <ResultsPage />)} />
        <Route path="/farmer/payments" element={guarded([Roles.FARMER], <PaymentsPage />)} />
        <Route path="/manager/approvals" element={guarded([Roles.MANAGER], <ApprovalsPage />)} />
        <Route path="/manager/payments" element={guarded([Roles.MANAGER], <PaymentSummaryPage />)} />
        <Route path="/manager/reports" element={guarded([Roles.MANAGER], <ReportsPage />)} />
        <Route path="/manager/advisor-accuracy" element={guarded([Roles.MANAGER], <AdvisorAccuracyPage />)} />
        <Route path="/manager/forecast" element={guarded([Roles.MANAGER], <ForecastPage />)} />
        <Route path="/admin/reports" element={guarded([Roles.ADMIN], <ReportsPage />)} />
        <Route path="/admin/rule-sets" element={guarded([Roles.ADMIN], <RuleSetsPage />)} />
        <Route path="/admin/advisor-accuracy" element={guarded([Roles.ADMIN], <AdvisorAccuracyPage />)} />
        <Route path="/admin/ai" element={guarded([Roles.ADMIN], <AiEnablementPage />)} />
        <Route path="/admin/audit" element={guarded([Roles.ADMIN], <AuditLogPage />)} />
        <Route path="/admin/health" element={guarded([Roles.ADMIN], <HealthPage />)} />
        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  );
}
