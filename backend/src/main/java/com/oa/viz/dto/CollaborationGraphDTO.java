package com.oa.viz.dto;

import lombok.Data;

import java.util.List;

/**
 * 协作关系图 DTO
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Data
public class CollaborationGraphDTO {

    /**
     * 图谱节点（员工）
     */
    private List<Node> nodes;

    /**
     * 图谱边（协作关系）
     */
    private List<Link> links;

    /**
     * 节点
     */
    @Data
    public static class Node {
        private String id;
        private String name;
        private String department;
        private String category; // 用于分组
        private Integer symbolSize; // 节点大小
        private Integer collaborationScore;
        private String status;
        private String workCode;
        private String mobile;
        private String email;
    }

    /**
     * 边
     */
    @Data
    public static class Link {
        private String source;
        private String target;
        private Integer value; // 协作强度
        private String label; // 显示标签
        private String lineStyle; // 线条样式
    }
}
