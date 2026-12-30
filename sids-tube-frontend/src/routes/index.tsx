import { BrowserRouter, Routes, Route, Navigate, Outlet } from "react-router-dom";
import { lazy, ReactNode, Suspense } from "react";

import { Layout } from "../components/Layout";
import { useAuth } from "../contexts/AuthContext";

import PublicVideosPage from "../pages/PublicVideos";
const Login = lazy(() => import("../pages/Login"));
const Register = lazy(() => import("../pages/Register"));
const ForgotPassword = lazy(() => import("../pages/ForgotPassword"));
const ResetPassword = lazy(() => import("../pages/ResetPassword"));

const Catalogo = lazy(() => import("../pages/Catalogo"));
const Curtidas = lazy(() => import("../pages/Curtidas"));
const Historico = lazy(() => import("../pages/Historico"));
const UploadPage = lazy(() => import("../pages/UploadPage"));
const Dashboard = lazy(() => import("../pages/Dashboard"));
const VideoDetailPage = lazy(() => import("../pages/VideoDetailPage"));
const ComentariosPendentesPage = lazy(() => import("../pages/ComentariosPendentesPage"));
const Relatorio = lazy(() => import("../pages/Relatorio"));

function PrivateRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated, isLoading } = useAuth();

  if (isLoading) return null;

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return <>{children}</>;
}

function GestorRoute() {
  const { isGestor } = useAuth();
  return isGestor ? <Outlet /> : <Navigate to="/catalogo" replace />;
}

export default function AppRoutes() {
  return (
    <BrowserRouter>
      <Suspense fallback={<div className="min-h-screen bg-emerald-950" />}>
      <Routes>
        <Route path="/" element={<PublicVideosPage />} />

        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/forgot-password" element={<ForgotPassword />} />
        <Route path="/resetar-senha" element={<ResetPassword />} />

        <Route
          element={
            <PrivateRoute>
              <Layout />
            </PrivateRoute>
          }
        >
          <Route path="/catalogo" element={<Catalogo />} />
          <Route path="/curtidas" element={<Curtidas />} />
          <Route path="/historico" element={<Historico />} />
          <Route path="/videos/:id" element={<VideoDetailPage />} />
          <Route element={<GestorRoute />}>
          <Route path="/upload" element={<UploadPage />} />
          <Route path="/dashboard" element={<Dashboard />} />
          <Route
            path="/comentarios/pendentes"
            element={<ComentariosPendentesPage />}
          />
          <Route path="/relatorios" element={<Relatorio />} />
          </Route>
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
      </Suspense>
    </BrowserRouter>
  );
}
