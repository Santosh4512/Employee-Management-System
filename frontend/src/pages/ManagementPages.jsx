import { useEffect, useState } from 'react'
import { ArrowLeft, Pencil, Plus, Search, Save, Trash2 } from 'lucide-react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import api, { getErrorMessage } from '../api/client'
import Feedback from '../components/Feedback'

export function EmployeesPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const [employees, setEmployees] = useState([])
  const [departments, setDepartments] = useState([])
  const [search, setSearch] = useState(searchParams.get('search') || '')
  const [appliedSearch, setAppliedSearch] = useState(searchParams.get('search') || '')
  const [departmentId, setDepartmentId] = useState(searchParams.get('departmentId') || '')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([
      api.get('/employees', { params: { search: appliedSearch || undefined, departmentId: departmentId || undefined, page: 0, size: 100, sort: 'lastName,asc' } }),
      api.get('/departments'),
    ]).then(([{ data: page }, { data: departmentList }]) => {
      if (!active) return
      setEmployees(page.content || [])
      setDepartments(departmentList)
      setSearchParams(Object.fromEntries(Object.entries({ search: appliedSearch, departmentId }).filter(([, value]) => value)))
    }).catch((requestError) => {
      if (active) setError(getErrorMessage(requestError))
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [appliedSearch, departmentId, setSearchParams])

  async function removeEmployee(employee) {
    if (!window.confirm(`Delete ${employee.firstName} ${employee.lastName}? Linked accounts or attendance history prevent deletion.`)) return
    try {
      await api.delete(`/employees/${employee.id}`)
      setEmployees((current) => current.filter((item) => item.id !== employee.id))
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    }
  }

  function submitSearch(event) {
    event.preventDefault()
    setLoading(true)
    setError('')
    setAppliedSearch(search)
  }

  return <div className="page-stack page-enter"><div className="page-heading-row"><div><div className="eyebrow">PEOPLE DIRECTORY</div><h1>Employees</h1><p className="page-subtitle">Keep employee details and department assignments up to date.</p></div><Link to="/employees/new" className="primary-button"><Plus size={17} /> Add employee</Link></div><Feedback message={error} /><form className="filter-bar" onSubmit={submitSearch}><label className="search-field"><Search size={17} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search name or email" aria-label="Search employees" /></label><select className="form-select department-filter" value={departmentId} onChange={(event) => setDepartmentId(event.target.value)} aria-label="Filter by department"><option value="">All departments</option>{departments.map((department) => <option value={department.id} key={department.id}>{department.name}</option>)}</select><button className="secondary-button" type="submit">Search</button><span className="result-count">{employees.length} records</span></form>
    <div className="table-scroll"><table className="data-table"><thead><tr><th>EMPLOYEE</th><th>ROLE</th><th>DEPARTMENT</th><th>HIRE DATE</th><th>STATUS</th><th aria-label="Actions" /></tr></thead><tbody>{loading ? <tr><td colSpan="6" className="table-state"><span className="spinner-border spinner-border-sm" /> Loading employees…</td></tr> : employees.length === 0 ? <tr><td colSpan="6" className="table-state">No employees match these filters.</td></tr> : employees.map((employee) => <tr key={employee.id}><td><div className="table-person"><span className="person-avatar">{`${employee.firstName[0]}${employee.lastName[0]}`.toUpperCase()}</span><span><strong>{employee.firstName} {employee.lastName}</strong><small>{employee.email}</small></span></div></td><td>{employee.jobTitle}</td><td>{employee.departmentName}</td><td>{employee.hireDate}</td><td><span className={`status-pill ${employee.active ? 'status-active' : 'status-inactive'}`}>{employee.active ? 'Active' : 'Inactive'}</span></td><td><div className="row-actions"><Link className="icon-button" title="Edit employee" aria-label="Edit employee" to={`/employees/${employee.id}/edit`}><Pencil size={16} /></Link><button className="icon-button danger-icon" title="Delete employee" aria-label="Delete employee" onClick={() => removeEmployee(employee)}><Trash2 size={16} /></button></div></td></tr>)}</tbody></table></div>
  </div>
}

const emptyEmployee = { firstName: '', lastName: '', email: '', phone: '', jobTitle: '', hireDate: '', departmentId: '' }

export function EmployeeFormPage() {
  const { employeeId } = useParams()
  const navigate = useNavigate()
  const [form, setForm] = useState(emptyEmployee)
  const [departments, setDepartments] = useState([])
  const [loading, setLoading] = useState(Boolean(employeeId))
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const editing = Boolean(employeeId)

  useEffect(() => {
    Promise.all([api.get('/departments'), editing ? api.get(`/employees/${employeeId}`) : Promise.resolve({ data: null })]).then(([{ data: departmentList }, { data: employee }]) => {
      setDepartments(departmentList)
      if (employee) setForm({ firstName: employee.firstName, lastName: employee.lastName, email: employee.email, phone: employee.phone || '', jobTitle: employee.jobTitle, hireDate: employee.hireDate, departmentId: String(employee.departmentId) })
    }).catch((requestError) => setError(getErrorMessage(requestError))).finally(() => setLoading(false))
  }, [editing, employeeId])

  async function submit(event) {
    event.preventDefault(); setSaving(true); setError('')
    try {
      const payload = { ...form, departmentId: Number(form.departmentId), phone: form.phone || null }
      if (editing) await api.put(`/employees/${employeeId}`, payload)
      else await api.post('/employees', payload)
      navigate('/employees', { replace: true })
    } catch (requestError) { setError(getErrorMessage(requestError)) } finally { setSaving(false) }
  }

  return <div className="page-stack page-enter"><Link to="/employees" className="back-link"><ArrowLeft size={16} /> Employees</Link><div className="page-heading-row"><div><div className="eyebrow">EMPLOYEE RECORD</div><h1>{editing ? 'Edit employee' : 'Add employee'}</h1><p className="page-subtitle">Required details are needed to save this profile.</p></div></div><Feedback message={error} />{loading ? <div className="loading-line"><span className="spinner-border spinner-border-sm" /> Loading employee…</div> : <form className="form-surface" onSubmit={submit}><div className="form-grid">
    <div><label className="field-label" htmlFor="first-name">First name *</label><input id="first-name" className="form-control" maxLength="60" required value={form.firstName} onChange={(event) => setForm({ ...form, firstName: event.target.value })} /></div><div><label className="field-label" htmlFor="last-name">Last name *</label><input id="last-name" className="form-control" maxLength="60" required value={form.lastName} onChange={(event) => setForm({ ...form, lastName: event.target.value })} /></div><div><label className="field-label" htmlFor="employee-email">Work email *</label><input id="employee-email" className="form-control" type="email" maxLength="160" required value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} /></div><div><label className="field-label" htmlFor="employee-phone">Phone</label><input id="employee-phone" className="form-control" type="tel" maxLength="30" value={form.phone} onChange={(event) => setForm({ ...form, phone: event.target.value })} /></div><div><label className="field-label" htmlFor="job-title">Job title *</label><input id="job-title" className="form-control" maxLength="100" required value={form.jobTitle} onChange={(event) => setForm({ ...form, jobTitle: event.target.value })} /></div><div><label className="field-label" htmlFor="hire-date">Hire date *</label><input id="hire-date" className="form-control" type="date" required value={form.hireDate} onChange={(event) => setForm({ ...form, hireDate: event.target.value })} /></div><div><label className="field-label" htmlFor="department">Department *</label><select id="department" className="form-select" required value={form.departmentId} onChange={(event) => setForm({ ...form, departmentId: event.target.value })}><option value="">Choose a department</option>{departments.map((department) => <option value={department.id} key={department.id}>{department.name}</option>)}</select></div>
    </div><div className="form-actions"><Link to="/employees" className="secondary-button">Cancel</Link><button className="primary-button" disabled={saving || departments.length === 0}><Save size={16} /> {saving ? 'Saving…' : 'Save employee'}</button></div>{departments.length === 0 && <p className="form-hint">Create a department before adding an employee.</p>}</form>}</div>
}

export function DepartmentsPage() {
  const [departments, setDepartments] = useState([])
  const [counts, setCounts] = useState({})
  const [form, setForm] = useState({ name: '', description: '' })
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  async function load() {
    setLoading(true)
    try {
      const [{ data: departmentList }, { data: dashboard }] = await Promise.all([api.get('/departments'), api.get('/dashboard')])
      setDepartments(departmentList)
      setCounts(Object.fromEntries(dashboard.departments.map((item) => [item.departmentId, item.employeeCount])))
    } catch (requestError) { setError(getErrorMessage(requestError)) } finally { setLoading(false) }
  }

  useEffect(() => {
    let active = true
    Promise.all([api.get('/departments'), api.get('/dashboard')]).then(([{ data: departmentList }, { data: dashboard }]) => {
      if (!active) return
      setDepartments(departmentList)
      setCounts(Object.fromEntries(dashboard.departments.map((item) => [item.departmentId, item.employeeCount])))
    }).catch((requestError) => {
      if (active) setError(getErrorMessage(requestError))
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [])

  async function submit(event) {
    event.preventDefault(); setError('')
    try {
      if (editingId) await api.put(`/departments/${editingId}`, form)
      else await api.post('/departments', form)
      setForm({ name: '', description: '' }); setEditingId(null); await load()
    } catch (requestError) { setError(getErrorMessage(requestError)) }
  }

  async function removeDepartment(department) {
    if (!window.confirm(`Delete ${department.name}? Departments with employees cannot be deleted.`)) return
    try { await api.delete(`/departments/${department.id}`); await load() } catch (requestError) { setError(getErrorMessage(requestError)) }
  }

  return <div className="page-stack page-enter"><div className="page-heading-row"><div><div className="eyebrow">TEAM STRUCTURE</div><h1>Departments</h1><p className="page-subtitle">Organize people into clear, accountable teams.</p></div></div><Feedback message={error} />
    <section className="content-panel department-management"><div className="section-heading"><div><div className="eyebrow">{editingId ? 'UPDATE' : 'NEW TEAM'}</div><h2>{editingId ? 'Edit department' : 'Create department'}</h2></div></div><form className="department-form" onSubmit={submit}><div><label className="field-label" htmlFor="department-name">Department name *</label><input id="department-name" className="form-control" maxLength="100" required value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} /></div><div><label className="field-label" htmlFor="department-description">Description</label><input id="department-description" className="form-control" maxLength="500" value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} /></div><div className="department-form-actions"><button className="primary-button"><Plus size={16} /> {editingId ? 'Save changes' : 'Add department'}</button>{editingId && <button type="button" className="secondary-button" onClick={() => { setEditingId(null); setForm({ name: '', description: '' }) }}>Cancel</button>}</div></form></section>
    <div className="table-scroll"><table className="data-table"><thead><tr><th>DEPARTMENT</th><th>DESCRIPTION</th><th>EMPLOYEES</th><th aria-label="Actions" /></tr></thead><tbody>{loading ? <tr><td colSpan="4" className="table-state">Loading departments…</td></tr> : departments.length === 0 ? <tr><td colSpan="4" className="table-state">No departments yet. Create the first one above.</td></tr> : departments.map((department) => <tr key={department.id}><td><strong>{department.name}</strong></td><td>{department.description || '—'}</td><td>{counts[department.id] || 0}</td><td><div className="row-actions"><button className="icon-button" title="Edit department" aria-label="Edit department" onClick={() => { setEditingId(department.id); setForm({ name: department.name, description: department.description || '' }) }}><Pencil size={16} /></button><button className="icon-button danger-icon" title="Delete department" aria-label="Delete department" onClick={() => removeDepartment(department)}><Trash2 size={16} /></button></div></td></tr>)}</tbody></table></div>
  </div>
}