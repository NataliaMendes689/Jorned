import { Route, Routes } from 'react-router'
import { Layout } from '../components/Layout'
import { RequireAuth } from '../features/auth/RequireAuth'
import { AccountPage } from '../pages/AccountPage'
import { HomePage } from '../pages/HomePage'
import { NotFoundPage } from '../pages/NotFoundPage'

export const App = () => (
  <Layout>
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route
        path="/conta"
        element={
          <RequireAuth>
            <AccountPage />
          </RequireAuth>
        }
      />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  </Layout>
)
