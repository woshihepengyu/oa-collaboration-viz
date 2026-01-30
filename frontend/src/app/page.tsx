'use client';

import React from 'react';
import CollaborationGraph from '@/components/CollaborationGraph';
import { Users, Network, TrendingUp, RefreshCw, Database, AlertCircle } from 'lucide-react';
import { employeeApi } from '@/lib/api';
import { useState } from 'react';

interface Employee {
  id: number;
  name: string;
  departmentName: string;
  collaborationScore: number;
  collaborationCount: number;
  statusDesc: string;
}

export default function HomePage() {
  const [topEmployees, setTopEmployees] = useState<Employee[]>([]);
  const [syncing, setSyncing] = useState(false);
  const [syncStatus, setSyncStatus] = useState('');

  const loadTopEmployees = async () => {
    try {
      const response = await employeeApi.getTopCollaborators(10);
      setTopEmployees(response.data.data);
    } catch (error) {
      console.error('Failed to load top employees:', error);
    }
  };

  React.useEffect(() => {
    loadTopEmployees();
  }, []);

  const handleFullSync = async () => {
    setSyncing(true);
    setSyncStatus('正在同步数据...');
    try {
      const response = await fetch('/api/sync/full', { method: 'POST' });
      const result = await response.json();
      setSyncStatus(result.message);
      loadTopEmployees();
      setTimeout(() => setSyncStatus(''), 3000);
    } catch (error) {
      setSyncStatus('同步失败');
      console.error('Sync failed:', error);
    } finally {
      setSyncing(false);
    }
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-gray-50 to-gray-100 dark:from-gray-900 dark:to-gray-800">
      {/* 顶部导航 */}
      <header className="bg-white dark:bg-gray-800 shadow-lg">
        <div className="max-w-7xl mx-auto px-4 py-6">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-4">
              <Network className="w-8 h-8 text-primary-600" />
              <div>
                <h1 className="text-2xl font-bold text-gray-900 dark:text-white">
                  OA 协作关系可视化
                </h1>
                <p className="text-sm text-gray-600 dark:text-gray-400">
                  基于泛微 E9 的智能办公数据分析平台
                </p>
              </div>
            </div>
            <button
              onClick={handleFullSync}
              disabled={syncing}
              className="flex items-center gap-2 px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition disabled:opacity-50"
            >
              {syncing ? (
                <RefreshCw className="w-4 h-4 animate-spin" />
              ) : (
                <Database className="w-4 h-4" />
              )}
              全量同步
            </button>
          </div>
          {syncStatus && (
            <div className={`mt-4 p-3 rounded-lg flex items-center gap-2 ${
              syncStatus.includes('失败')
                ? 'bg-red-50 dark:bg-red-900/20 text-red-700 dark:text-red-400'
                : 'bg-green-50 dark:bg-green-900/20 text-green-700 dark:text-green-400'
            }`}>
              <AlertCircle className="w-4 h-4" />
              {syncStatus}
            </div>
          )}
        </div>
      </header>

      {/* 主内容 */}
      <main className="max-w-7xl mx-auto px-4 py-8">
        {/* 协作关系图 */}
        <section className="mb-12">
          <CollaborationGraph />
        </section>

        {/* Top协作者排行榜 */}
        <section className="mb-12">
          <div className="flex items-center gap-2 mb-6">
            <TrendingUp className="w-6 h-6 text-primary-600" />
            <h2 className="text-2xl font-bold text-gray-900 dark:text-white">
              Top 协作者排行榜
            </h2>
          </div>

          <div className="bg-white dark:bg-gray-800 rounded-lg shadow-lg overflow-hidden">
            <div className="grid grid-cols-12 gap-4 p-4 bg-gray-50 dark:bg-gray-700 font-semibold text-sm text-gray-700 dark:text-gray-300">
              <div className="col-span-1">排名</div>
              <div className="col-span-3">姓名</div>
              <div className="col-span-4">部门</div>
              <div className="col-span-2 text-center">协作人数</div>
              <div className="col-span-2 text-center">协作分数</div>
            </div>

            <div className="divide-y divide-gray-200 dark:divide-gray-700">
              {topEmployees.map((emp, index) => (
                <div
                  key={emp.id}
                  className="grid grid-cols-12 gap-4 p-4 hover:bg-gray-50 dark:hover:bg-gray-700/50 transition"
                >
                  <div className="col-span-1 flex items-center">
                    {index < 3 ? (
                      <span className="text-2xl font-bold text-primary-600">
                        {index === 0 ? '🥇' : index === 1 ? '🥈' : '🥉'}
                      </span>
                    ) : (
                      <span className="font-semibold text-gray-600 dark:text-gray-400">
                        {index + 1}
                      </span>
                    )}
                  </div>
                  <div className="col-span-3 flex items-center">
                    <div className="flex items-center gap-3">
                      <div className="w-8 h-8 rounded-full bg-primary-100 dark:bg-primary-900/30 flex items-center justify-center">
                        <span className="text-sm font-semibold text-primary-600 dark:text-primary-400">
                          {emp.name.charAt(0)}
                        </span>
                      </div>
                      <div>
                        <div className="font-medium text-gray-900 dark:text-white">
                          {emp.name}
                        </div>
                        <div className="text-xs text-gray-500 dark:text-gray-400">
                          {emp.statusDesc}
                        </div>
                      </div>
                    </div>
                  </div>
                  <div className="col-span-4 flex items-center text-gray-700 dark:text-gray-300">
                    {emp.departmentName}
                  </div>
                  <div className="col-span-2 flex items-center justify-center">
                    <span className="px-3 py-1 bg-blue-100 dark:bg-blue-900/30 text-blue-700 dark:text-blue-300 rounded-full text-sm font-medium">
                      {emp.collaborationCount}
                    </span>
                  </div>
                  <div className="col-span-2 flex items-center justify-center">
                    <span className="px-3 py-1 bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-300 rounded-full text-sm font-medium">
                      {emp.collaborationScore}
                    </span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* 功能特性 */}
        <section>
          <div className="flex items-center gap-2 mb-6">
            <Users className="w-6 h-6 text-primary-600" />
            <h2 className="text-2xl font-bold text-gray-900 dark:text-white">
              功能特性
            </h2>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="bg-white dark:bg-gray-800 rounded-lg shadow p-6">
              <div className="w-12 h-12 bg-primary-100 dark:bg-primary-900/30 rounded-lg flex items-center justify-center mb-4">
                <Network className="w-6 h-6 text-primary-600" />
              </div>
              <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-2">
                力导向关系图
              </h3>
              <p className="text-gray-600 dark:text-gray-400 text-sm">
                使用 D3.js 和 ECharts 构建的交互式关系图谱，直观展示员工、部门之间的协作关系
              </p>
            </div>

            <div className="bg-white dark:bg-gray-800 rounded-lg shadow p-6">
              <div className="w-12 h-12 bg-green-100 dark:bg-green-900/30 rounded-lg flex items-center justify-center mb-4">
                <Database className="w-6 h-6 text-green-600" />
              </div>
              <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-2">
                实时数据同步
              </h3>
              <p className="text-gray-600 dark:text-gray-400 text-sm">
                定时同步泛微 OA 系统数据，支持全量和增量同步，确保数据实时性
              </p>
            </div>

            <div className="bg-white dark:bg-gray-800 rounded-lg shadow p-6">
              <div className="w-12 h-12 bg-blue-100 dark:bg-blue-900/30 rounded-lg flex items-center justify-center mb-4">
                <TrendingUp className="w-6 h-6 text-blue-600" />
              </div>
              <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-2">
                协作分析
              </h3>
              <p className="text-gray-600 dark:text-gray-400 text-sm">
                基于工作流日志智能计算协作强度，支持排行榜、热力图等多种分析维度
              </p>
            </div>
          </div>
        </section>
      </main>

      {/* 页脚 */}
      <footer className="bg-white dark:bg-gray-800 border-t border-gray-200 dark:border-gray-700 mt-12">
        <div className="max-w-7xl mx-auto px-4 py-6 text-center text-sm text-gray-600 dark:text-gray-400">
          OA 协作关系可视化系统 © 2024 | 基于 Spring Boot + Next.js
        </div>
      </footer>
    </div>
  );
}
