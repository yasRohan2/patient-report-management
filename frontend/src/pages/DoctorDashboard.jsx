import { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { doctorAPI } from '../services/api';
import { toast } from 'react-toastify';

export default function DoctorDashboard() {
  const { user, logout } = useAuth();
  const [reports, setReports] = useState([]);
  const [patients, setPatients] = useState([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [activeTab, setActiveTab] = useState('reports'); // 'reports' | 'upload'
  const [loading, setLoading] = useState(false);
  const [uploadForm, setUploadForm] = useState({
    patientId: '', reportName: '', reportType: 'Blood Test', description: '',
  });
  const [file, setFile] = useState(null);
  const [viewingId, setViewingId] = useState(null);

  const reportTypes = ['Blood Test', 'MRI Scan', 'X-Ray', 'CT Scan', 'ECG', 'Ultrasound', 'Prescription', 'Other'];

  useEffect(() => {
    fetchReports();
  }, []);

  const fetchReports = async () => {
    try {
      const res = await doctorAPI.getMyReports(user.userId);
      setReports(res.data.data || []);
    } catch {
      toast.error('Failed to load reports');
    }
  };

  const searchPatients = async () => {
    if (!searchQuery.trim()) return;
    try {
      const res = await doctorAPI.searchPatients(searchQuery);
      setPatients(res.data.data || []);
    } catch {
      toast.error('Failed to search patients');
    }
  };

  const handleUpload = async (e) => {
    e.preventDefault();
    if (!file) { toast.error('Please select a file'); return; }
    if (!uploadForm.patientId) { toast.error('Please select a patient'); return; }

    setLoading(true);
    const formData = new FormData();
    formData.append('file', file);

    try {
      await doctorAPI.uploadReport(
        formData, user.userId, uploadForm.patientId,
        uploadForm.reportName, uploadForm.reportType, uploadForm.description
      );
      toast.success('Report uploaded successfully!');
      setUploadForm({ patientId: '', reportName: '', reportType: 'Blood Test', description: '' });
      setFile(null);
      fetchReports();
      setActiveTab('reports');
    } catch (err) {
      toast.error(err.response?.data?.message || 'Upload failed');
    } finally {
      setLoading(false);
    }
  };

  const handleDelete = async (reportId) => {
    if (!window.confirm('Delete this report?')) return;
    try {
      await doctorAPI.deleteReport(reportId, user.userId);
      toast.success('Report deleted');
      fetchReports();
    } catch {
      toast.error('Delete failed');
    }
  };

  const handleViewReport = async (reportId) => {
    setViewingId(reportId);
    try {
      const res = await doctorAPI.downloadReport(reportId);
      const blob = new Blob([res.data], { type: res.headers['content-type'] });
      const url = window.URL.createObjectURL(blob);
      window.open(url, '_blank');
    } catch {
      toast.error('Failed to open report');
    } finally {
      setViewingId(null);
    }
  };

  return (
    <div className="min-h-screen bg-gray-50">
      {/* Navbar */}
      <nav className="bg-indigo-700 text-white px-6 py-4 flex justify-between items-center shadow">
        <div className="flex items-center gap-3">
          <span className="text-2xl">🏥</span>
          <div>
            <h1 className="font-bold text-lg">Doctor Dashboard</h1>
            <p className="text-indigo-200 text-xs">Dr. {user?.name}</p>
          </div>
        </div>
        <button onClick={logout} className="bg-indigo-800 hover:bg-indigo-900 px-4 py-2 rounded-lg text-sm transition">
          Logout
        </button>
      </nav>

      <div className="max-w-5xl mx-auto p-6">
        {/* Stats */}
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
          <div className="bg-white rounded-xl p-5 shadow-sm border">
            <p className="text-gray-500 text-sm">Total Reports Uploaded</p>
            <p className="text-3xl font-bold text-indigo-600 mt-1">{reports.length}</p>
          </div>
          <div className="bg-white rounded-xl p-5 shadow-sm border">
            <p className="text-gray-500 text-sm">Unique Patients</p>
            <p className="text-3xl font-bold text-green-600 mt-1">
              {new Set(reports.map(r => r.patientId)).size}
            </p>
          </div>
          <div className="bg-white rounded-xl p-5 shadow-sm border">
            <p className="text-gray-500 text-sm">Specialization</p>
            <p className="text-lg font-semibold text-gray-700 mt-1">{user?.specialization || '—'}</p>
          </div>
        </div>

        {/* Tabs */}
        <div className="flex gap-2 mb-6">
          {['reports', 'upload'].map((tab) => (
            <button key={tab} onClick={() => setActiveTab(tab)}
              className={`px-5 py-2.5 rounded-lg font-medium capitalize transition ${
                activeTab === tab
                  ? 'bg-indigo-600 text-white shadow'
                  : 'bg-white text-gray-600 border hover:bg-gray-50'
              }`}
            >
              {tab === 'upload' ? '+ Upload Report' : '📋 My Reports'}
            </button>
          ))}
        </div>

        {/* Upload Report Tab */}
        {activeTab === 'upload' && (
          <div className="bg-white rounded-2xl shadow-sm border p-6">
            <h2 className="text-xl font-semibold mb-5 text-gray-800">Upload Medical Report</h2>

            {/* Patient search */}
            <div className="mb-5">
              <label className="block text-sm font-medium text-gray-700 mb-1">Search Patient</label>
              <div className="flex gap-2">
                <input
                  value={searchQuery} onChange={(e) => setSearchQuery(e.target.value)}
                  onKeyDown={(e) => e.key === 'Enter' && searchPatients()}
                  className="flex-1 px-4 py-2.5 border rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-400"
                  placeholder="Search by name or email..."
                />
                <button onClick={searchPatients}
                  className="px-4 py-2.5 bg-indigo-100 text-indigo-700 rounded-lg hover:bg-indigo-200 font-medium">
                  Search
                </button>
              </div>
              {patients.length > 0 && (
                <div className="mt-2 border rounded-lg divide-y bg-white shadow-sm">
                  {patients.map((p) => (
                    <div key={p.id}
                      onClick={() => { setUploadForm({ ...uploadForm, patientId: p.id }); setPatients([]); setSearchQuery(p.name); }}
                      className={`px-4 py-2.5 cursor-pointer hover:bg-indigo-50 flex justify-between items-center ${
                        uploadForm.patientId === p.id ? 'bg-indigo-50 font-semibold' : ''
                      }`}
                    >
                      <span>{p.name}</span>
                      <span className="text-gray-400 text-sm">{p.email}</span>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <form onSubmit={handleUpload} className="space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Report Name</label>
                  <input
                    value={uploadForm.reportName}
                    onChange={(e) => setUploadForm({ ...uploadForm, reportName: e.target.value })}
                    required className="w-full px-4 py-2.5 border rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-400"
                    placeholder="e.g. Blood Test - March 2025"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Report Type</label>
                  <select
                    value={uploadForm.reportType}
                    onChange={(e) => setUploadForm({ ...uploadForm, reportType: e.target.value })}
                    className="w-full px-4 py-2.5 border rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-400"
                  >
                    {reportTypes.map((t) => <option key={t}>{t}</option>)}
                  </select>
                </div>
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Description (optional)</label>
                <textarea
                  value={uploadForm.description}
                  onChange={(e) => setUploadForm({ ...uploadForm, description: e.target.value })}
                  className="w-full px-4 py-2.5 border rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-400"
                  rows={2} placeholder="Brief description..."
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">File (PDF, image)</label>
                <div className="border-2 border-dashed border-gray-200 rounded-xl p-6 text-center hover:border-indigo-400 transition cursor-pointer"
                  onClick={() => document.getElementById('fileInput').click()}>
                  {file ? (
                    <p className="text-indigo-600 font-medium">📄 {file.name}</p>
                  ) : (
                    <p className="text-gray-400">Click to choose file or drag & drop here</p>
                  )}
                  <input id="fileInput" type="file" accept=".pdf,.jpg,.jpeg,.png" className="hidden"
                    onChange={(e) => setFile(e.target.files[0])} />
                </div>
              </div>
              <button type="submit" disabled={loading}
                className="w-full bg-indigo-600 text-white py-3 rounded-lg font-semibold hover:bg-indigo-700 transition disabled:opacity-50">
                {loading ? 'Uploading...' : '⬆ Upload to DriveHQ'}
              </button>
            </form>
          </div>
        )}

        {/* Reports List Tab */}
        {activeTab === 'reports' && (
          <div className="bg-white rounded-2xl shadow-sm border overflow-hidden">
            <div className="p-5 border-b">
              <h2 className="text-xl font-semibold text-gray-800">Uploaded Reports</h2>
            </div>
            {reports.length === 0 ? (
              <div className="p-12 text-center text-gray-400">
                <p className="text-5xl mb-3">📂</p>
                <p>No reports uploaded yet</p>
              </div>
            ) : (
              <div className="divide-y">
                {reports.map((r) => (
                  <div key={r.id} className="px-5 py-4 flex items-center justify-between hover:bg-gray-50">
                    <div>
                      <p className="font-medium text-gray-800">{r.reportName}</p>
                      <p className="text-sm text-gray-500 mt-0.5">
                        Patient: {r.patientName} &nbsp;·&nbsp;
                        {r.reportType} &nbsp;·&nbsp;
                        {new Date(r.uploadedAt).toLocaleDateString()}
                      </p>
                    </div>
                    <div className="flex gap-2">
                      <button onClick={() => handleViewReport(r.id)}
                        disabled={viewingId === r.id}
                        className={`px-3 py-1.5 rounded-lg text-sm font-medium ${
                          viewingId === r.id
                            ? 'bg-indigo-100 text-indigo-400 cursor-wait'
                            : 'bg-indigo-50 text-indigo-600 hover:bg-indigo-100 cursor-pointer'
                        }`}>
                        {viewingId === r.id ? (
                          <span className="inline-flex items-center gap-1">
                            <svg className="animate-spin h-4 w-4" viewBox="0 0 24 24">
                              <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" fill="none" />
                              <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v4a4 4 0 00-4 4H4z" />
                            </svg>
                            Opening…
                          </span>
                        ) : 'View'}
                      </button>
                      <button onClick={() => handleDelete(r.id)}
                        className="px-3 py-1.5 bg-red-50 text-red-500 rounded-lg text-sm hover:bg-red-100 font-medium">
                        Delete
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
