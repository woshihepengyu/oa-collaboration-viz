'use client';

import React, { useEffect, useState, useRef } from 'react';
import ReactECharts from 'echarts-for-react';
import { collaborationApi } from '@/lib/api';
import { Network, Loader2, RefreshCw, Filter } from 'lucide-react';

interface Node {
  id: string;
  name: string;
  department: string;
  category: string;
  symbolSize: number;
  collaborationScore: number;
  status: string;
  workCode?: string;
  mobile?: string;
  email?: string;
}

interface Link {
  source: string;
  target: string;
  value: number;
  label?: string;
  lineStyle?: string;
}

interface GraphData {
  nodes: Node[];
  links: Link[];
}

export default function CollaborationGraph() {
  const [loading, setLoading] = useState(true);
  const [graphData, setGraphData] = useState<GraphData>({ nodes: [], links: [] });
  const [minStrength, setMinStrength] = useState(5);
  const chartRef = useRef<ReactECharts>(null);

  const loadGraphData = async () => {
    setLoading(true);
    try {
      const response = await collaborationApi.getCollaborationGraph(undefined, minStrength);
      setGraphData(response.data.data);
    } catch (error) {
      console.error('Failed to load collaboration graph:', error);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadGraphData();
  }, [minStrength]);

  // 获取唯一部门（用于分组）
  const categories = Array.from(
    new Set(graphData.nodes.map((node) => node.department))
  );

  const getChartOption = () => ({
    title: {
      text: '部门协作关系图谱',
      subtext: `节点: ${graphData.nodes.length} | 边: ${graphData.links.length}`,
      left: 'center',
      top: 10,
    },
    tooltip: {
      formatter: (params: any) => {
        if (params.dataType === 'node') {
          const node = graphData.nodes.find((n) => n.id === params.data.id);
          if (!node) return '';
          return `
            <div style="padding: 8px;">
              <strong>${node.name}</strong><br/>
              工号: ${node.workCode || '-'}<br/>
              部门: ${node.department}<br/>
              状态: ${node.status}<br/>
              协作分数: ${node.collaborationScore}<br/>
              ${node.mobile ? `手机: ${node.mobile}<br/>` : ''}
              ${node.email ? `邮箱: ${node.email}` : ''}
            </div>
          `;
        } else if (params.dataType === 'edge') {
          return `
            <div style="padding: 8px;">
              <strong>协作强度: ${params.data.value}</strong><br/>
              ${graphData.nodes.find((n) => n.id === params.data.source)?.name} ↔
              ${graphData.nodes.find((n) => n.id === params.data.target)?.name}
            </div>
          `;
        }
        return '';
      },
    },
    legend: {
      data: categories,
      top: 60,
      left: 'center',
    },
    toolbox: {
      show: true,
      feature: {
        restore: { show: true },
        saveAsImage: { show: true },
      },
    },
    series: [
      {
        name: '协作关系',
        type: 'graph',
        layout: 'force',
        data: graphData.nodes.map((node) => ({
          ...node,
          name: node.name,
          symbolSize: node.symbolSize,
          category: node.department,
        })),
        links: graphData.links.map((link) => ({
          source: link.source,
          target: link.target,
          value: link.value,
          lineStyle: {
            width: Math.max(0.5, Math.log(link.value + 1) * 0.5),
            opacity: 0.4,
            curveness: 0.1,
          },
          label: {
            show: false,
            formatter: link.value.toString(),
          },
        })),
        categories: categories.map((cat) => ({ name: cat })),
        roam: true,
        label: {
          show: true,
          position: 'right',
          formatter: '{b}',
        },
        lineStyle: {
          color: 'source',
          curveness: 0.1,
        },
        emphasis: {
          focus: 'adjacency',
          lineStyle: {
            width: 2,
          },
        },
        force: {
          repulsion: 300,
          edgeLength: [50, 200],
          gravity: 0.1,
        },
        itemStyle: {
          shadowColor: 'rgba(0, 0, 0, 0.1)',
          shadowBlur: 4,
        },
      },
    ],
    color: [
      '#c5e8b5',
      '#f0a0a0',
      '#b5d9ea',
      '#9db7e8',
      '#f7e3a5',
      '#d4b8d9',
      '#f5d5e8',
      '#a8d4c2',
      '#f5c9a8',
      '#d0c4c4',
    ],
  });

  return (
    <div className="space-y-4">
      {/* 控制栏 */}
      <div className="flex items-center justify-between gap-4 bg-white dark:bg-gray-800 p-4 rounded-lg shadow">
        <div className="flex items-center gap-2">
          <Network className="w-5 h-5 text-primary-600" />
          <h2 className="text-lg font-semibold">协作关系图</h2>
        </div>

        <div className="flex items-center gap-4">
          <div className="flex items-center gap-2">
            <Filter className="w-4 h-4 text-gray-500" />
            <label className="text-sm text-gray-600 dark:text-gray-400">
              最小协作强度:
            </label>
            <input
              type="range"
              min="0"
              max="20"
              value={minStrength}
              onChange={(e) => setMinStrength(parseInt(e.target.value))}
              className="w-32"
            />
            <span className="text-sm font-medium text-primary-600">{minStrength}</span>
          </div>

          <button
            onClick={loadGraphData}
            disabled={loading}
            className="flex items-center gap-2 px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition disabled:opacity-50"
          >
            {loading ? (
              <Loader2 className="w-4 h-4 animate-spin" />
            ) : (
              <RefreshCw className="w-4 h-4" />
            )}
            刷新
          </button>
        </div>
      </div>

      {/* 图表 */}
      <div className="bg-white dark:bg-gray-800 rounded-lg shadow-lg p-4">
        {loading ? (
          <div className="flex items-center justify-center h-[600px]">
            <div className="text-center">
              <Loader2 className="w-12 h-12 animate-spin text-primary-600 mx-auto mb-4" />
              <p className="text-gray-600 dark:text-gray-400">加载中...</p>
            </div>
          </div>
        ) : (
          <ReactECharts
            ref={chartRef}
            option={getChartOption()}
            style={{ height: '600px' }}
            opts={{ renderer: 'canvas' }}
          />
        )}
      </div>

      {/* 统计信息 */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="bg-white dark:bg-gray-800 p-6 rounded-lg shadow">
          <div className="text-3xl font-bold text-primary-600">
            {graphData.nodes.length}
          </div>
          <div className="text-sm text-gray-600 dark:text-gray-400">员工总数</div>
        </div>
        <div className="bg-white dark:bg-gray-800 p-6 rounded-lg shadow">
          <div className="text-3xl font-bold text-green-600">
            {graphData.links.length}
          </div>
          <div className="text-sm text-gray-600 dark:text-gray-400">协作关系数</div>
        </div>
        <div className="bg-white dark:bg-gray-800 p-6 rounded-lg shadow">
          <div className="text-3xl font-bold text-blue-600">
            {categories.length}
          </div>
          <div className="text-sm text-gray-600 dark:text-gray-400">部门数量</div>
        </div>
      </div>
    </div>
  );
}
