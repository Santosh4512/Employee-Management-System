import { useEffect, useState } from 'react'
import { ArrowUpRight, CalendarCheck2, Clock3, UserRoundCheck, UsersRound } from 'lucide-react'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { Link } from 'react-router-dom'
import api, { getErrorMessage } from '../api/client'
import Feedback from '../components/Feedback'

function Metric({ icon: Icon, label, value, detail, tone }) {
  return <section className={`metric metric-${tone}`}><div className="metric-top"><span>{label}</span><span className="metric-icon"><Icon size={18} /></span></div><div className="metric-value">{value}</div><div className="metric-detail">{detail}</div></section>
}

export default function DashboardPage() {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get('/dashboard').then(({ data: dashboard }) => setData(dashboard)).catch((requestError) => setError(getErrorMessage(requestError))).finally(() => setLoading(false))
  }, [])

  const chartData = data ? [
    { name: 'Checked in', count: data.checkInsToday, fill: '#2c9c86' },
    { name: 'Checked out', count: data.completedCheckoutsToday, fill: '#a6c85a' },
    { name: 'Open shifts', count: data.openShiftsToday, fill: '#e47e5d' },
  ] : []

  return <div className="page-stack page-enter">
    <div className="page-heading-row"><div><div className="eyebrow">TEAM PULSE · {data?.attendanceDate || 'TODAY'}</div><h1>Good morning</h1><p className="page-subtitle">Here’s the shape of your team today.</p></div><Link to="/employees" className="quiet-link">View team <ArrowUpRight size={16} /></Link></div>
    <Feedback message={error} />
    {loading ? <div className="loading-line"><span className="spinner-border spinner-border-sm" /> Loading dashboard…</div> : data && <>
      <div className="metric-grid"><Metric icon={UsersRound} label="Total employees" value={data.totalEmployees} detail="People in your workspace" tone="green" /><Metric icon={UserRoundCheck} label="Active employees" value={data.activeEmployees} detail="Currently active" tone="lime" /><Metric icon={CalendarCheck2} label="Checked in today" value={data.checkInsToday} detail={`${data.attendanceRatePercent}% of active team`} tone="coral" /><Metric icon={Clock3} label="Open shifts" value={data.openShiftsToday} detail={`${data.completedCheckoutsToday} checked out`} tone="blue" /></div>
      <div className="dashboard-grid">
        <section className="content-panel"><div className="section-heading"><div><div className="eyebrow">TODAY</div><h2>Attendance activity</h2></div><Link to="/attendance" className="text-link">View records <ArrowUpRight size={15} /></Link></div><div className="chart-wrap"><ResponsiveContainer width="100%" height="100%"><BarChart data={chartData} margin={{ top: 12, right: 12, left: -18, bottom: 0 }}><CartesianGrid vertical={false} stroke="#e8ece7" /><XAxis dataKey="name" axisLine={false} tickLine={false} tick={{ fill: '#78817b', fontSize: 12 }} /><YAxis allowDecimals={false} axisLine={false} tickLine={false} tick={{ fill: '#78817b', fontSize: 12 }} /><Tooltip cursor={{ fill: '#f4f6f1' }} contentStyle={{ border: '1px solid #e4e9e2', borderRadius: 6, fontSize: 12 }} /><Bar dataKey="count" radius={[4, 4, 0, 0]} barSize={34} /></BarChart></ResponsiveContainer></div></section>
        <section className="content-panel"><div className="section-heading"><div><div className="eyebrow">DISTRIBUTION</div><h2>By department</h2></div><Link to="/departments" className="text-link">Manage <ArrowUpRight size={15} /></Link></div><div className="department-bars">{data.departments.length === 0 ? <p className="empty-note">No departments created yet.</p> : data.departments.map((department, index) => { const percent = data.totalEmployees ? Math.max(4, department.employeeCount / data.totalEmployees * 100) : 0; return <div className="department-bar-row" key={department.departmentId}><div className="department-bar-label"><span>{department.departmentName}</span><strong>{department.employeeCount}</strong></div><div className="department-track"><span style={{ width: `${percent}%` }} className={`department-fill fill-${index % 4}`} /></div></div> })}</div></section>
      </div>
      <section className="content-panel recent-panel"><div className="section-heading"><div><div className="eyebrow">LATEST UPDATES</div><h2>Recently added</h2></div><Link to="/employees" className="text-link">All employees <ArrowUpRight size={15} /></Link></div>{data.recentEmployees.length === 0 ? <p className="empty-note">New employee profiles will appear here.</p> : <div className="recent-list">{data.recentEmployees.map((employee) => <div className="recent-row" key={employee.id}><div className="person-avatar">{`${employee.firstName?.[0] || ''}${employee.lastName?.[0] || ''}`.toUpperCase()}</div><div className="recent-person"><strong>{employee.firstName} {employee.lastName}</strong><span>{employee.email}</span></div><span className="recent-department">{employee.departmentName}</span><time dateTime={employee.createdAt}>{new Date(employee.createdAt).toLocaleDateString(undefined, { month: 'short', day: 'numeric' })}</time></div>)}</div>}</section>
    </>}
  </div>
}