import { ShieldCheck, UserRound } from 'lucide-react'
import { useAuth } from '../auth/useAuth'

export default function ProfilePage() {
  const { user } = useAuth()
  return <div className="page-stack page-enter"><div className="page-heading-row"><div><div className="eyebrow">ACCOUNT SETTINGS</div><h1>Profile</h1><p className="page-subtitle">Your signed-in account details and access level.</p></div></div><section className="profile-surface"><div className="profile-portrait"><UserRound size={30} /></div><div className="profile-primary"><span className="eyebrow">SIGNED IN AS</span><h2>{user.email}</h2><p>Employee Management System account</p></div><span className="profile-role"><ShieldCheck size={16} /> {user.role}</span><div className="profile-divider" /><div className="profile-detail"><span>Email address</span><strong>{user.email}</strong></div><div className="profile-detail"><span>Access role</span><strong>{user.role === 'ADMIN' ? 'Administrator' : 'Employee'}</strong></div><div className="profile-footnote">Role permissions are managed by the system administrator.</div></section></div>
}