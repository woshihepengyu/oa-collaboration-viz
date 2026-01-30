import axios from 'axios';

const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// 员工相关API
export const employeeApi = {
  // 获取所有员工
  getAllEmployees: () => api.get('/employees/list'),
  // 根据部门获取员工
  getEmployeesByDepartment: (departmentId: number) =>
    api.get(`/employees/department/${departmentId}`),
  // 搜索员工
  searchEmployees: (keyword: string) =>
    api.get('/employees/search', { params: { keyword } }),
  // 获取Top协作者
  getTopCollaborators: (limit = 10) =>
    api.get('/employees/top-collaborators', { params: { limit } }),
};

// 协作关系相关API
export const collaborationApi = {
  // 获取协作关系图
  getCollaborationGraph: (departmentId?: number, minStrength?: number) =>
    api.get('/collaboration/graph', {
      params: { departmentId, minStrength },
    }),
  // 获取员工协作关系
  getEmployeeCollaboration: (employeeId: number) =>
    api.get(`/collaboration/employee/${employeeId}`),
  // 获取协作关系列表
  getCollaborationList: (limit = 50) =>
    api.get('/collaboration/list', { params: { limit } }),
};

// 数据同步相关API
export const syncApi = {
  // 触发全量同步
  triggerFullSync: () => api.post('/sync/full'),
  // 触发增量同步
  triggerIncrementalSync: () => api.post('/sync/incremental'),
  // 同步部门
  syncDepartments: () => api.post('/sync/departments'),
  // 同步员工
  syncEmployees: () => api.post('/sync/employees'),
  // 同步工作流
  syncWorkflowLogs: () => api.post('/sync/workflow-logs'),
  // 计算协作关系
  calculateCollaborations: () => api.post('/sync/calculate-collaborations'),
};

export default api;
