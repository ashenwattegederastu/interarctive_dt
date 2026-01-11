package com.decisiontree.model;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * POJO representing a node in the decision tree.
 * Supports hierarchical structure with children list for tree representation.
 */
public class TreeNode {
    
    private int id;
    private String treeId;
    private Integer parentId;  // Nullable - NULL for root nodes
    private String nodeText;
    private String optionLabel;
    private NodeType nodeType;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    
    // For hierarchical tree representation
    private List<TreeNode> children;
    
    public enum NodeType {
        QUESTION,
        RESULT
    }
    
    public TreeNode() {
        this.children = new ArrayList<>();
        this.nodeType = NodeType.QUESTION;
    }
    
    public TreeNode(int id, String treeId, Integer parentId, String nodeText, 
                    String optionLabel, NodeType nodeType) {
        this();
        this.id = id;
        this.treeId = treeId;
        this.parentId = parentId;
        this.nodeText = nodeText;
        this.optionLabel = optionLabel;
        this.nodeType = nodeType;
    }
    
    // Getters and Setters
    
    public int getId() {
        return id;
    }
    
    public void setId(int id) {
        this.id = id;
    }
    
    public String getTreeId() {
        return treeId;
    }
    
    public void setTreeId(String treeId) {
        this.treeId = treeId;
    }
    
    public Integer getParentId() {
        return parentId;
    }
    
    public void setParentId(Integer parentId) {
        this.parentId = parentId;
    }
    
    public String getNodeText() {
        return nodeText;
    }
    
    public void setNodeText(String nodeText) {
        this.nodeText = nodeText;
    }
    
    public String getOptionLabel() {
        return optionLabel;
    }
    
    public void setOptionLabel(String optionLabel) {
        this.optionLabel = optionLabel;
    }
    
    public NodeType getNodeType() {
        return nodeType;
    }
    
    public void setNodeType(NodeType nodeType) {
        this.nodeType = nodeType;
    }
    
    public Timestamp getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
    
    public Timestamp getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    public List<TreeNode> getChildren() {
        return children;
    }
    
    public void setChildren(List<TreeNode> children) {
        this.children = children;
    }
    
    public void addChild(TreeNode child) {
        this.children.add(child);
    }
    
    public boolean isRoot() {
        return parentId == null;
    }
    
    public boolean isLeaf() {
        return children.isEmpty();
    }
    
    public boolean isQuestion() {
        return nodeType == NodeType.QUESTION;
    }
    
    public boolean isResult() {
        return nodeType == NodeType.RESULT;
    }
    
    @Override
    public String toString() {
        return "TreeNode{" +
                "id=" + id +
                ", treeId='" + treeId + '\'' +
                ", parentId=" + parentId +
                ", nodeText='" + nodeText + '\'' +
                ", optionLabel='" + optionLabel + '\'' +
                ", nodeType=" + nodeType +
                ", childrenCount=" + children.size() +
                '}';
    }
}
