import { useEffect, useState } from 'react'
import { CalendarCheck2, Clock3, LogIn, LogOut } from 'lucide-react'
import api, { getErrorMessage } from '../api/client'
import { useAuth } from '../auth/useAuth'
import Feedback from '../components/Feedback'

function businessDate() {
  return new Intl.DateTimeFormat('en-CA', { timeZone: import.meta.env.VITE_ATTENDANCE_ZONE || 'UTC', year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date())
}

async function requestAttendance(isAdmin, date) {
  const now = new Date()
  const historyRequest = isAdmin ? api.get('/attendance/daily', { params: { date, page: 0, size: 100 } }) : api.get('/attendance/me', { params: { page: 0, size: 50 } })
  const reportRequest = isAdmin ? api.get('/attendance/reports/monthly', { params: { year: now.getUTCFullYear(), month: now.getUTCMonth() + 1 } }) : api.get('/attendance/me/monthly', { params: { year: now.getUTCFullYear(), month: now.getUTCMonth() + 1 } })
  const [{ data: page }, { data: monthly }] = await Promise.all([historyRequest, reportRequest])
  return { records: page.content || [], report: monthly }
}

export default function AttendancePage() {
  const { user } = useAuth()
  const isAdmin = user.role === 'ADMIN'
  const [records, setRecords] = useState([])
  const [report, setReport] = useState(null)
  const [date, setDate] = useState(businessDate())
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  async function load() {
    setError('')
    try {
      const result = await requestAttendance(isAdmin, date)
      setRecords(result.records)
      setReport(result.report)
    } catch (requestError) { setError(getErrorMessage(requestError)) } finally { setLoading(false) }
  }

  useEffect(() => {
    let active = true
    requestAttendance(isAdmin, date).then((result) => {
      if (!active) return
      setRecords(result.records)
      setReport(result.report)
    }).catch((requestError) => {
      if (active) setError(getErrorMessage(requestError))
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [isAdmin, date])

  async function mark(action) {
    setSaving(true); setError(''); setSuccess('')
    try {
      const { data } = action === 'check-in' ? await api.post('/attendance/check-in') : await api.patch('/attendance/check-out')
      setSuccess(action === 'check-in' ? `Checked in at ${new Date(data.checkInAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}.` : `Checked out at ${new Date(data.checkOutAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}.`)
      await load()
    } catch (requestError) { setError(getErrorMessage(requestError)) } finally { setSaving(false) }
  }

  const todayRecord = records.find((record) => record.attendanceDate === businessDate())

  return <div className="page-stack page-enter"><div className="page-heading-row"><div><div className="eyebrow">{isAdmin ? 'DAILY OPERATIONS' : 'YOUR WORKDAY'}</div><h1>{isAdmin ? 'Attendance' : 'My attendance'}</h1><p className="page-subtitle">{isAdmin ? 'Review attendance by day and follow open shifts.' : 'Record your workday and review your attendance history.'}</p></div></div><Feedback message={error} /><Feedback message={success} tone="success" />
    {!isAdmin && <section className="attendance-action-panel"><div className="attendance-action-copy"><span className="action-icon"><CalendarCheck2 size={20} /></span><div><div className="eyebrow">TODAY · {businessDate()}</div><h2>{todayRecord?.checkOutAt ? 'Your workday is complete' : todayRecord ? 'You are checked in' : 'Ready to start your day?'}</h2><p>{todayRecord ? `Checked in at ${new Date(todayRecord.checkInAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}${todayRecord.checkOutAt ? ` · Checked out at ${new Date(todayRecord.checkOutAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}` : ''}` : 'Check in when you begin. Check out when you finish.'}</p></div></div><div className="attendance-buttons">{!todayRecord && <button className="primary-button" disabled={saving} onClick={() => mark('check-in')}><LogIn size={17} /> Check in</button>}{todayRecord && !todayRecord.checkOutAt && <button className="primary-button" disabled={saving} onClick={() => mark('check-out')}><LogOut size={17} /> Check out</button>}{saving && <span className="loading-inline">Saving…</span>}</div></section>}
    {report && <div className="summary-strip">{[[isAdmin ? 'Attendance days' : 'Days attended', report.attendanceDays], ['Completed', report.completedDays], ['Open shifts', report.openShifts]].map(([label, value]) => <div className="summary-item" key={label}><span>{label}</span><strong>{value}</strong></div>)}</div>}
    {isAdmin && <div className="filter-bar"><label className="date-filter"><span>Business date</span><input className="form-control" type="date" value={date} onChange={(event) => setDate(event.target.value)} /></label><span className="result-count">{records.length} records</span></div>}
    <div className="table-scroll">
      <table className="data-table">
        <thead><tr>{isAdmin && <th>EMPLOYEE</th>}<th>DATE</th><th>CHECK IN</th><th>CHECK OUT</th><th>STATUS</th></tr></thead>
        <tbody>
          {loading ? <tr><td colSpan={isAdmin ? 5 : 4} className="table-state"><span className="spinner-border spinner-border-sm" /> Loading attendance…</td></tr>
            : records.length === 0 ? <tr><td colSpan={isAdmin ? 5 : 4} className="table-state">No attendance records for this period.</td></tr>
              : records.map((record) => <tr key={record.id}>
                {isAdmin && <td><div className="table-person"><span className="person-avatar">{record.employeeName.split(' ').map((part) => part[0]).join('').slice(0, 2)}</span><strong>{record.employeeName}</strong></div></td>}
                <td>{record.attendanceDate}</td>
                <td>{new Date(record.checkInAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</td>
                <td>{record.checkOutAt ? new Date(record.checkOutAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '—'}</td>
                <td><span className={`status-pill ${record.checkOutAt ? 'status-active' : 'status-pending'}`}>{record.status === 'CHECKED_OUT' ? 'Complete' : 'Open shift'}</span></td>
              </tr>)}
        </tbody>
      </table>
    </div>
    {report?.departments?.length > 0 && <section className="content-panel report-panel"><div className="section-heading"><div><div className="eyebrow">THIS MONTH</div><h2>Department breakdown</h2></div><span className="quiet-label"><Clock3 size={15} /> {report.year}-{String(report.month).padStart(2, '0')}</span></div><div className="department-bars">{report.departments.map((department) => <div className="department-bar-row" key={department.departmentName}><div className="department-bar-label"><span>{department.departmentName}</span><strong>{department.attendanceDays} days</strong></div><div className="department-track"><span className="department-fill fill-0" style={{ width: `${report.attendanceDays ? Math.max(4, department.attendanceDays / report.attendanceDays * 100) : 0}%` }} /></div></div>)}</div></section>}
  </div>
}