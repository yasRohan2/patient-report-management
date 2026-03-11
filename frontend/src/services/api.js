import axios from 'axios';

const API_BASE = 'http://localhost:8080/api';

const api = axios.create({
  baseURL: API_BASE,
  headers: { 'Content-Type': 'application/json' },
});

// Attach JWT token to every request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

// Redirect to login on 401
api.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.clear();
      window.location.href = '/login';
    }
    return Promise.reject(err);
  }
);

// ── AUTH ──────────────────────────────────────────────────
export const authAPI = {
  register: (data) => api.post('/auth/register', data),
  login: (data) => api.post('/auth/login', data),
  sendOtp: (email) => api.post('/auth/send-otp', { email }),
  verifyOtp: (email, otp) => api.post('/auth/verify-otp', { email, otp }),
};

// ── DOCTOR ───────────────────────────────────────────────
export const doctorAPI = {
  uploadReport: (formData, doctorId, patientId, reportName, reportType, description) => {
    const params = new URLSearchParams({ doctorId, patientId, reportName, reportType });
    if (description) params.append('description', description);
    return api.post(`/doctor/upload-report?${params}`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  getMyReports: (doctorId) => api.get(`/doctor/${doctorId}/reports`),
  searchPatients: (query) => api.get(`/doctor/patients/search?query=${query}`),
  deleteReport: (reportId, doctorId) =>
    api.delete(`/doctor/reports/${reportId}?doctorId=${doctorId}`),
  downloadReport: (reportId) => api.get(`/doctor/reports/${reportId}/download`, { responseType: 'blob' }),
};

// ── PATIENT ──────────────────────────────────────────────
export const patientAPI = {
  getMyReports: (patientId) => api.get(`/patient/${patientId}/reports`),
  getReport: (reportId) => api.get(`/patient/reports/${reportId}`),
  downloadReport: (reportId) => api.get(`/patient/reports/${reportId}/download`, { responseType: 'blob' }),
};

export default api;
