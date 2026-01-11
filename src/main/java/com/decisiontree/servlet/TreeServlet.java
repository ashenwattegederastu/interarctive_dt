package com.decisiontree.servlet;

import com.decisiontree.model.TreeNode;
import com.decisiontree.model.TreeNode.NodeType;
import com.decisiontree.util.DatabaseConnection;

import jakarta.json.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.util.*;

/**
 * REST API Servlet for Decision Tree CRUD operations.
 * Uses Jakarta JSON-P for JSON handling - no external libraries.
 * 
 * Endpoints:
 * - GET /api/tree?id={treeId} : Get full hierarchical tree
 * - GET /api/tree/list : Get list of all trees
 * - GET /api/node?id={nodeId} : Get single node
 * - POST /api/node : Create new node
 * - PUT /api/node : Update existing node
 * - DELETE /api/node?id={nodeId} : Delete node and children (cascade)
 */
@WebServlet(urlPatterns = { "/api/tree", "/api/tree/*", "/api/node", "/api/node/*" })
public class TreeServlet extends HttpServlet {

    private static final String CONTENT_TYPE_JSON = "application/json";
    private static final String CHARSET_UTF8 = "UTF-8";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType(CONTENT_TYPE_JSON);
        response.setCharacterEncoding(CHARSET_UTF8);

        String pathInfo = request.getServletPath();

        try {
            if (pathInfo.equals("/api/tree")) {
                String subPath = request.getPathInfo();
                if (subPath != null && subPath.equals("/list")) {
                    // GET /api/tree/list - List all trees
                    handleGetTreeList(request, response);
                } else {
                    // GET /api/tree?id={treeId} - Get full tree
                    handleGetTree(request, response);
                }
            } else if (pathInfo.equals("/api/node")) {
                // GET /api/node?id={nodeId} - Get single node
                handleGetNode(request, response);
            } else {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found");
            }
        } catch (SQLException e) {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Database error: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType(CONTENT_TYPE_JSON);
        response.setCharacterEncoding(CHARSET_UTF8);

        String pathInfo = request.getServletPath();

        try {
            if (pathInfo.equals("/api/node")) {
                handleCreateNode(request, response);
            } else if (pathInfo.equals("/api/tree")) {
                handleCreateTree(request, response);
            } else {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found");
            }
        } catch (SQLException e) {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Database error: " + e.getMessage());
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType(CONTENT_TYPE_JSON);
        response.setCharacterEncoding(CHARSET_UTF8);

        try {
            handleUpdateNode(request, response);
        } catch (SQLException e) {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Database error: " + e.getMessage());
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType(CONTENT_TYPE_JSON);
        response.setCharacterEncoding(CHARSET_UTF8);

        try {
            handleDeleteNode(request, response);
        } catch (SQLException e) {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Database error: " + e.getMessage());
        }
    }

    // ==================== Handler Methods ====================

    /**
     * GET /api/tree/list - Returns list of all available trees
     */
    private void handleGetTreeList(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {

        String sql = "SELECT DISTINCT tree_id, " +
                "(SELECT node_text FROM decision_nodes dn2 WHERE dn2.tree_id = dn.tree_id AND dn2.parent_id IS NULL LIMIT 1) as root_text, "
                +
                "COUNT(*) as node_count " +
                "FROM decision_nodes dn GROUP BY tree_id";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {

            JsonArrayBuilder arrayBuilder = Json.createArrayBuilder();

            while (rs.next()) {
                JsonObjectBuilder treeObj = Json.createObjectBuilder()
                        .add("treeId", rs.getString("tree_id"))
                        .add("rootText", rs.getString("root_text") != null ? rs.getString("root_text") : "")
                        .add("nodeCount", rs.getInt("node_count"));
                arrayBuilder.add(treeObj);
            }

            JsonObject result = Json.createObjectBuilder()
                    .add("success", true)
                    .add("trees", arrayBuilder)
                    .build();

            writeJson(response, result);
        }
    }

    /**
     * GET /api/tree?id={treeId} - Returns full hierarchical tree structure
     */
    private void handleGetTree(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {

        String treeId = request.getParameter("id");

        if (treeId == null || treeId.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Tree ID is required");
            return;
        }

        // Fetch all nodes for this tree
        List<TreeNode> allNodes = fetchNodesByTreeId(treeId);

        if (allNodes.isEmpty()) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Tree not found");
            return;
        }

        // Build hierarchical structure
        TreeNode rootNode = buildTreeHierarchy(allNodes);

        if (rootNode == null) {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "No root node found");
            return;
        }

        // Convert to JSON
        JsonObject treeJson = Json.createObjectBuilder()
                .add("success", true)
                .add("treeId", treeId)
                .add("tree", nodeToJson(rootNode))
                .build();

        writeJson(response, treeJson);
    }

    /**
     * GET /api/node?id={nodeId} - Returns single node details
     */
    private void handleGetNode(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {

        String nodeIdStr = request.getParameter("id");

        if (nodeIdStr == null || nodeIdStr.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Node ID is required");
            return;
        }

        int nodeId;
        try {
            nodeId = Integer.parseInt(nodeIdStr);
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid node ID format");
            return;
        }

        TreeNode node = fetchNodeById(nodeId);

        if (node == null) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Node not found");
            return;
        }

        JsonObject result = Json.createObjectBuilder()
                .add("success", true)
                .add("node", nodeToJson(node))
                .build();

        writeJson(response, result);
    }

    /**
     * POST /api/tree - Creates a new tree with root node
     */
    private void handleCreateTree(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {

        JsonObject requestJson = parseJsonRequest(request);

        if (requestJson == null) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON body");
            return;
        }

        String nodeText = requestJson.getString("nodeText", null);

        if (nodeText == null || nodeText.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "nodeText is required");
            return;
        }

        // Generate new UUID for tree
        String treeId = UUID.randomUUID().toString();

        String sql = "INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type) " +
                "VALUES (?, NULL, ?, NULL, 'QUESTION')";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, treeId);
            stmt.setString(2, nodeText);

            int affected = stmt.executeUpdate();

            if (affected > 0) {
                ResultSet keys = stmt.getGeneratedKeys();
                int newId = 0;
                if (keys.next()) {
                    newId = keys.getInt(1);
                }

                JsonObject result = Json.createObjectBuilder()
                        .add("success", true)
                        .add("message", "Tree created successfully")
                        .add("treeId", treeId)
                        .add("nodeId", newId)
                        .build();

                response.setStatus(HttpServletResponse.SC_CREATED);
                writeJson(response, result);
            } else {
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to create tree");
            }
        }
    }

    /**
     * POST /api/node - Creates a new child node
     */
    private void handleCreateNode(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {

        JsonObject requestJson = parseJsonRequest(request);

        if (requestJson == null) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON body");
            return;
        }

        // Validate required fields
        String treeId = requestJson.getString("treeId", null);
        int parentId = requestJson.getInt("parentId", -1);
        String nodeText = requestJson.getString("nodeText", null);
        String optionLabel = requestJson.getString("optionLabel", null);
        String nodeTypeStr = requestJson.getString("nodeType", "QUESTION");

        if (treeId == null || parentId < 0 || nodeText == null || optionLabel == null) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Required fields: treeId, parentId, nodeText, optionLabel");
            return;
        }

        NodeType nodeType;
        try {
            nodeType = NodeType.valueOf(nodeTypeStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid nodeType. Must be QUESTION or RESULT");
            return;
        }

        // Verify parent exists
        TreeNode parent = fetchNodeById(parentId);
        if (parent == null) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Parent node not found");
            return;
        }

        String sql = "INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, treeId);
            stmt.setInt(2, parentId);
            stmt.setString(3, nodeText);
            stmt.setString(4, optionLabel);
            stmt.setString(5, nodeType.name());

            int affected = stmt.executeUpdate();

            if (affected > 0) {
                ResultSet keys = stmt.getGeneratedKeys();
                int newId = 0;
                if (keys.next()) {
                    newId = keys.getInt(1);
                }

                JsonObject result = Json.createObjectBuilder()
                        .add("success", true)
                        .add("message", "Node created successfully")
                        .add("nodeId", newId)
                        .build();

                response.setStatus(HttpServletResponse.SC_CREATED);
                writeJson(response, result);
            } else {
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to create node");
            }
        }
    }

    /**
     * PUT /api/node - Updates an existing node
     */
    private void handleUpdateNode(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {

        JsonObject requestJson = parseJsonRequest(request);

        if (requestJson == null) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON body");
            return;
        }

        int nodeId = requestJson.getInt("id", -1);

        if (nodeId < 0) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Node ID is required");
            return;
        }

        // Build dynamic update query based on provided fields
        StringBuilder sqlBuilder = new StringBuilder("UPDATE decision_nodes SET ");
        List<Object> params = new ArrayList<>();
        List<String> setClauses = new ArrayList<>();

        if (requestJson.containsKey("nodeText")) {
            setClauses.add("node_text = ?");
            params.add(requestJson.getString("nodeText"));
        }

        if (requestJson.containsKey("optionLabel")) {
            setClauses.add("option_label = ?");
            params.add(requestJson.getString("optionLabel"));
        }

        if (requestJson.containsKey("nodeType")) {
            String nodeTypeStr = requestJson.getString("nodeType");
            try {
                NodeType.valueOf(nodeTypeStr.toUpperCase());
                setClauses.add("node_type = ?");
                params.add(nodeTypeStr.toUpperCase());
            } catch (IllegalArgumentException e) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                        "Invalid nodeType. Must be QUESTION or RESULT");
                return;
            }
        }

        if (setClauses.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "No fields to update");
            return;
        }

        sqlBuilder.append(String.join(", ", setClauses));
        sqlBuilder.append(" WHERE id = ?");
        params.add(nodeId);

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sqlBuilder.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object param = params.get(i);
                if (param instanceof String) {
                    stmt.setString(i + 1, (String) param);
                } else if (param instanceof Integer) {
                    stmt.setInt(i + 1, (Integer) param);
                }
            }

            int affected = stmt.executeUpdate();

            if (affected > 0) {
                JsonObject result = Json.createObjectBuilder()
                        .add("success", true)
                        .add("message", "Node updated successfully")
                        .build();

                writeJson(response, result);
            } else {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Node not found");
            }
        }
    }

    /**
     * DELETE /api/node?id={nodeId} - Deletes node and all children (cascade)
     */
    private void handleDeleteNode(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {

        String nodeIdStr = request.getParameter("id");

        if (nodeIdStr == null || nodeIdStr.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Node ID is required");
            return;
        }

        int nodeId;
        try {
            nodeId = Integer.parseInt(nodeIdStr);
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid node ID format");
            return;
        }

        // Check if trying to delete root node
        TreeNode node = fetchNodeById(nodeId);
        if (node == null) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Node not found");
            return;
        }

        if (node.isRoot()) {
            // Deleting root = deleting entire tree
            String deleteSql = "DELETE FROM decision_nodes WHERE tree_id = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                    PreparedStatement stmt = conn.prepareStatement(deleteSql)) {

                stmt.setString(1, node.getTreeId());
                int affected = stmt.executeUpdate();

                JsonObject result = Json.createObjectBuilder()
                        .add("success", true)
                        .add("message", "Tree deleted successfully")
                        .add("nodesDeleted", affected)
                        .build();

                writeJson(response, result);
            }
        } else {
            // Delete node (children cascade due to FK constraint)
            String deleteSql = "DELETE FROM decision_nodes WHERE id = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                    PreparedStatement stmt = conn.prepareStatement(deleteSql)) {

                stmt.setInt(1, nodeId);
                int affected = stmt.executeUpdate();

                if (affected > 0) {
                    JsonObject result = Json.createObjectBuilder()
                            .add("success", true)
                            .add("message", "Node deleted successfully")
                            .build();

                    writeJson(response, result);
                } else {
                    sendError(response, HttpServletResponse.SC_NOT_FOUND, "Node not found");
                }
            }
        }
    }

    // ==================== Helper Methods ====================

    /**
     * Fetch all nodes belonging to a tree
     */
    private List<TreeNode> fetchNodesByTreeId(String treeId) throws SQLException {
        String sql = "SELECT id, tree_id, parent_id, node_text, option_label, node_type, " +
                "created_at, updated_at FROM decision_nodes WHERE tree_id = ?";

        List<TreeNode> nodes = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, treeId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    nodes.add(mapResultSetToNode(rs));
                }
            }
        }

        return nodes;
    }

    /**
     * Fetch a single node by ID
     */
    private TreeNode fetchNodeById(int nodeId) throws SQLException {
        String sql = "SELECT id, tree_id, parent_id, node_text, option_label, node_type, " +
                "created_at, updated_at FROM decision_nodes WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, nodeId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToNode(rs);
                }
            }
        }

        return null;
    }

    /**
     * Map ResultSet row to TreeNode object
     */
    private TreeNode mapResultSetToNode(ResultSet rs) throws SQLException {
        TreeNode node = new TreeNode();
        node.setId(rs.getInt("id"));
        node.setTreeId(rs.getString("tree_id"));

        int parentId = rs.getInt("parent_id");
        node.setParentId(rs.wasNull() ? null : parentId);

        node.setNodeText(rs.getString("node_text"));
        node.setOptionLabel(rs.getString("option_label"));
        node.setNodeType(NodeType.valueOf(rs.getString("node_type")));
        node.setCreatedAt(rs.getTimestamp("created_at"));
        node.setUpdatedAt(rs.getTimestamp("updated_at"));

        return node;
    }

    /**
     * Build hierarchical tree structure from flat list
     */
    private TreeNode buildTreeHierarchy(List<TreeNode> nodes) {
        Map<Integer, TreeNode> nodeMap = new HashMap<>();
        TreeNode root = null;

        // First pass: index all nodes by ID
        for (TreeNode node : nodes) {
            nodeMap.put(node.getId(), node);
            if (node.isRoot()) {
                root = node;
            }
        }

        // Second pass: link children to parents
        for (TreeNode node : nodes) {
            if (!node.isRoot() && node.getParentId() != null) {
                TreeNode parent = nodeMap.get(node.getParentId());
                if (parent != null) {
                    parent.addChild(node);
                }
            }
        }

        return root;
    }

    /**
     * Convert TreeNode to JSON (recursive)
     */
    private JsonObject nodeToJson(TreeNode node) {
        JsonObjectBuilder builder = Json.createObjectBuilder()
                .add("id", node.getId())
                .add("treeId", node.getTreeId())
                .add("nodeText", node.getNodeText())
                .add("nodeType", node.getNodeType().name());

        if (node.getParentId() != null) {
            builder.add("parentId", node.getParentId());
        } else {
            builder.addNull("parentId");
        }

        if (node.getOptionLabel() != null) {
            builder.add("optionLabel", node.getOptionLabel());
        } else {
            builder.addNull("optionLabel");
        }

        // Recursively add children
        JsonArrayBuilder childrenBuilder = Json.createArrayBuilder();
        for (TreeNode child : node.getChildren()) {
            childrenBuilder.add(nodeToJson(child));
        }
        builder.add("children", childrenBuilder);

        return builder.build();
    }

    /**
     * Parse JSON from request body
     */
    private JsonObject parseJsonRequest(HttpServletRequest request) {
        try (JsonReader reader = Json.createReader(request.getInputStream())) {
            return reader.readObject();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Write JSON response
     */
    private void writeJson(HttpServletResponse response, JsonObject json) throws IOException {
        try (PrintWriter out = response.getWriter();
                JsonWriter writer = Json.createWriter(out)) {
            writer.writeObject(json);
        }
    }

    /**
     * Send error response
     */
    private void sendError(HttpServletResponse response, int statusCode, String message)
            throws IOException {
        response.setStatus(statusCode);

        JsonObject error = Json.createObjectBuilder()
                .add("success", false)
                .add("error", message)
                .build();

        writeJson(response, error);
    }
}
