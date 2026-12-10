import { useState } from 'react'
import { ArrowRight, UsersRound } from 'lucide-react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { getErrorMessage } from '../api/client'
import Feedback from '../components/Feedback'

function AuthFrame({ children }) {
  return <main className="auth-page"><section className="auth-aside"><div className="auth-brand"><span className="brand-mark"><UsersRound size={20} /></span> people<span>desk</span></div><div className="auth-aside-copy"><div className="eyebrow">PEOPLE OPERATIONS</div><h1>Good work starts with a clear view of your team.</h1><p>One place for your people, departments, and daily attendance.</p></div><div className="auth-aside-foot">Employee management workspace</div></section><section className="auth-panel">{children}</section></main>
}

export function LoginPage() {
  const [form, setForm] = useState({ email: '', password: '' })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  async function submit(event) {
    event.preventDefault()
    setError('')
    setLoading(true)
    try {
      const user = await login(form)
      navigate(user.role === 'ADMIN' ? '/dashboard' : '/attendance', { replace: true })
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  return <AuthFrame><form className="auth-form" onSubmit={submit}><div className="eyebrow">WELCOME BACK</div><h2>Sign in</h2><p className="form-intro">Use your work account to continue.</p><Feedback message={location.state?.registered ? 'Account created. Sign in to continue.' : error} tone={location.state?.registered ? 'success' : 'error'} /><label className="field-label" htmlFor="login-email">Work email</label><input id="login-email" className="form-control" type="email" autoComplete="username" required value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} /><label className="field-label" htmlFor="login-password">Password</label><input id="login-password" className="form-control" type="password" autoComplete="current-password" required value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} /><button className="primary-button auth-submit" type="submit" disabled={loading}>{loading ? 'Signing in…' : 'Sign in'} <ArrowRight size={17} /></button><p className="auth-switch">New to PeopleDesk? <Link to="/register">Create an account</Link></p></form></AuthFrame>
}

export function RegisterPage() {
  const [form, setForm] = useState({ email: '', password: '' })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const { register } = useAuth()
  const navigate = useNavigate()

  async function submit(event) {
    event.preventDefault()
    setError('')
    setLoading(true)
    try {
      await register(form)
      navigate('/login', { replace: true, state: { registered: true } })
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  return <AuthFrame><form className="auth-form" onSubmit={submit}><div className="eyebrow">GET STARTED</div><h2>Create account</h2><p className="form-intro">Registration creates an EMPLOYEE account.</p><Feedback message={error} /><label className="field-label" htmlFor="register-email">Work email</label><input id="register-email" className="form-control" type="email" autoComplete="username" maxLength="160" required value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} /><label className="field-label" htmlFor="register-password">Password</label><input id="register-password" className="form-control" type="password" autoComplete="new-password" minLength="8" maxLength="72" required value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} /><button className="primary-button auth-submit" type="submit" disabled={loading}>{loading ? 'Creating account…' : 'Create account'} <ArrowRight size={17} /></button><p className="auth-switch">Already registered? <Link to="/login">Sign in</Link></p></form></AuthFrame>
}