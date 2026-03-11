import { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { patientAPI } from '../services/api';
import { toast } from 'react-toastify';

const TYPE_ICONS = {
  'Blood Test': '🩸',
  'MRI Scan': '🧠',
  'X-Ray': '🦴',
  'CT Scan': '🔬',
  'ECG': '❤️',
  'Ultrasound': '📡',
  'Prescription': '💊',
  'Other': '📄',
};

export default function PatientDashboard() {
  const { user, logout } = useAuth();
  const [reports, setReports] = useState([]);
  const [filterType, setFilterType] = useState('All');
  const [loading, setLoading] = useState(true);
  const [viewingId, setViewingId] = useState(null);

  const reportTypes = ['All', ...Object.keys(TYPE_ICONS)];

  useEffect(() => {
    fetchReports();
  }, []);

  const fetchReports = async () => {
    setLoading(true);
    try {
      const res = await patientAPI.getMyReports(user.userId);
      setReports(res.data.data || []);
    } catch {
      toast.error('Failed to load reports');
    } finally {
      setLoading(false);
    }
  };

  const handleViewReport = async (reportId) => {
    setViewingId(reportId);
    try {
      const res = await patientAPI.downloadReport(reportId);
      const blob = new Blob([res.data], { type: res.headers['content-type'] });
      const url = window.URL.createObjectURL(blob);
      window.open(url, '_blank');
    } catch {
      toast.error('Failed to open report');
    } finally {
      setViewingId(null);
    }
  };

  const filtered = filterType === 'All'
    ? reports
    : reports.filter((r) => r.reportType === filterType);

  const formatFileSize = (bytes) => {
    if (!bytes) return '—';
    if (bytes < 1024) return bytes + ' B';
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
    return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
  };

  return (
    <div className="min-h-screen bg-gray-50">
      {/* Navbar */}
      <nav className="bg-teal-700 text-white px-6 py-4 flex justify-between items-center shadow">
        <div className="flex items-center gap-3">
          <span className="text-2xl">🏥</span>
          <div>
            <h1 className="font-bold text-lg">My Health Reports</h1>
            <p className="text-teal-200 text-xs">{user?.name}</p>
          </div>
        </div>
        <button onClick={logout} className="bg-teal-800 hover:bg-teal-900 px-4 py-2 rounded-lg text-sm transition">
          Logout
        </button>
      </nav>

      <div className="max-w-5xl mx-auto p-6">
        {/* Welcome card */}
        <div className="bg-gradient-to-r from-teal-500 to-teal-700 rounded-2xl text-white p-6 mb-6 shadow">
          <h2 className="text-2xl font-bold">Welcome, {user?.name} 👋</h2>
          <p className="text-teal-100 mt-1">
            You have <strong>{reports.length}</strong> medical report{reports.length !== 1 ? 's' : ''} stored securely.
          </p>
        </div>

        {/* Stats row */}
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mb-6">
          {['Blood Test', 'MRI Scan', 'X-Ray', 'Prescription'].map((t) => (
            <div key={t} className="bg-white rounded-xl p-4 shadow-sm border text-center">
              <p className="text-2xl">{TYPE_ICONS[t]}</p>
              <p className="text-2xl font-bold text-gray-800 mt-1">
                {reports.filter((r) => r.reportType === t).length}
              </p>
              <p className="text-xs text-gray-500 mt-0.5">{t}</p>
            </div>
          ))}
        </div>

        {/* Filter tabs */}
        <div className="flex gap-2 flex-wrap mb-4">
          {reportTypes.map((t) => (
            <button key={t} onClick={() => setFilterType(t)}
              className={`px-3 py-1.5 rounded-full text-sm font-medium transition ${
                filterType === t
                  ? 'bg-teal-600 text-white'
                  : 'bg-white text-gray-600 border hover:bg-gray-50'
              }`}
            >
              {TYPE_ICONS[t] || '📋'} {t}
            </button>
          ))}
        </div>

        {/* Reports */}
        {loading ? (
          <div className="text-center py-16 text-gray-400">Loading reports...</div>
        ) : filtered.length === 0 ? (
          <div className="bg-white rounded-2xl p-12 text-center shadow-sm border text-gray-400">
            <p className="text-5xl mb-3">📭</p>
            <p className="font-medium">No reports found</p>
            <p className="text-sm mt-1">Your doctor hasn't uploaded any reports yet.</p>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {filtered.map((r) => (
              <div key={r.id} className="bg-white rounded-2xl shadow-sm border p-5 hover:shadow-md transition">
                <div className="flex items-start justify-between mb-3">
                  <div className="flex items-center gap-2">
                    <span className="text-2xl">{TYPE_ICONS[r.reportType] || '📄'}</span>
                    <div>
                      <h3 className="font-semibold text-gray-800">{r.reportName}</h3>
                      <span className="text-xs bg-teal-50 text-teal-700 px-2 py-0.5 rounded-full">
                        {r.reportType}
                      </span>
                    </div>
                  </div>
                </div>

                <div className="space-y-1 text-sm text-gray-500 mb-4">
                  <p>👨‍⚕️ Dr. {r.doctorName}</p>
                  <p>📅 {new Date(r.uploadedAt).toLocaleDateString('en-IN', {
                    day: 'numeric', month: 'long', year: 'numeric'
                  })}</p>
                  <p>📦 {formatFileSize(r.fileSize)}</p>
                  {r.description && <p>📝 {r.description}</p>}
                </div>

                <button
                  onClick={() => handleViewReport(r.id)}
                  disabled={viewingId === r.id}
                  className={`block w-full text-center py-2.5 rounded-xl transition font-medium text-sm ${
                    viewingId === r.id
                      ? 'bg-teal-400 cursor-wait'
                      : 'bg-teal-600 hover:bg-teal-700 cursor-pointer'
                  } text-white`}
                >
                  {viewingId === r.id ? (
                    <span className="inline-flex items-center gap-2">
                      <svg className="animate-spin h-4 w-4" viewBox="0 0 24 24">
                        <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" fill="none" />
                        <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v4a4 4 0 00-4 4H4z" />
                      </svg>
                      Opening…
                    </span>
                  ) : 'View Report →'}
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
