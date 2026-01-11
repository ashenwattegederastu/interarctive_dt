/**
 * Interactive Decision Tree System - Admin Dashboard
 * Pure Vanilla JavaScript with Fetch API
 * No external libraries or frameworks
 */

// =====================================================
// State Management
// =====================================================

const state = {
    currentTreeId: null,
    currentTree: null,
    selectedNodeId: null,
    deleteCallback: null
};

// =====================================================
// DOM Elements
// =====================================================

const elements = {
    treeSelect: document.getElementById('treeSelect'),
    btnNewTree: document.getElementById('btnNewTree'),
    btnRefresh: document.getElementById('btnRefresh'),
    btnDeleteTree: document.getElementById('btnDeleteTree'),
    treeWrapper: document.getElementById('treeWrapper'),
    emptyState: document.getElementById('emptyState'),
    loadingState: document.getElementById('loadingState'),
    treeContent: document.getElementById('treeContent'),
    
    // Node Dialog
    nodeDialog: document.getElementById('nodeDialog'),
    dialogTitle: document.getElementById('dialogTitle'),
    dialogClose: document.getElementById('dialogClose'),
    nodeForm: document.getElementById('nodeForm'),
    nodeId: document.getElementById('nodeId'),
    nodeTreeId: document.getElementById('nodeTreeId'),
    nodeParentId: document.getElementById('nodeParentId'),
    dialogMode: document.getElementById('dialogMode'),
    optionLabel: document.getElementById('optionLabel'),
    optionLabelGroup: document.getElementById('optionLabelGroup'),
    nodeText: document.getElementById('nodeText'),
    btnCancelDialog: document.getElementById('btnCancelDialog'),
    btnSaveNode: document.getElementById('btnSaveNode'),
    
    // New Tree Dialog
    newTreeDialog: document.getElementById('newTreeDialog'),
    newTreeDialogClose: document.getElementById('newTreeDialogClose'),
    newTreeForm: document.getElementById('newTreeForm'),
    rootNodeText: document.getElementById('rootNodeText'),
    btnCancelNewTree: document.getElementById('btnCancelNewTree'),
    
    // Confirm Dialog
    confirmDialog: document.getElementById('confirmDialog'),
    confirmDialogClose: document.getElementById('confirmDialogClose'),
    confirmMessage: document.getElementById('confirmMessage'),
    btnConfirmCancel: document.getElementById('btnConfirmCancel'),
    btnConfirmDelete: document.getElementById('btnConfirmDelete'),
    
    // Toast
    toastContainer: document.getElementById('toastContainer')
};

// =====================================================
// API Functions
// =====================================================

const API = {
    baseUrl: 'api',
    
    async getTreeList() {
        const response = await fetch(`${this.baseUrl}/tree/list`);
        return response.json();
    },
    
    async getTree(treeId) {
        const response = await fetch(`${this.baseUrl}/tree?id=${encodeURIComponent(treeId)}`);
        return response.json();
    },
    
    async createTree(nodeText) {
        const response = await fetch(`${this.baseUrl}/tree`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ nodeText })
        });
        return response.json();
    },
    
    async createNode(data) {
        const response = await fetch(`${this.baseUrl}/node`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(data)
        });
        return response.json();
    },
    
    async updateNode(data) {
        const response = await fetch(`${this.baseUrl}/node`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(data)
        });
        return response.json();
    },
    
    async deleteNode(nodeId) {
        const response = await fetch(`${this.baseUrl}/node?id=${nodeId}`, {
            method: 'DELETE'
        });
        return response.json();
    }
};

// =====================================================
// UI Functions
// =====================================================

/**
 * Show toast notification
 */
function showToast(message, type = 'success') {
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.innerHTML = `
        <span>${type === 'success' ? '✓' : type === 'error' ? '✕' : '⚠'}</span>
        <span>${message}</span>
    `;
    
    elements.toastContainer.appendChild(toast);
    
    setTimeout(() => {
        toast.style.animation = 'slideOut 0.3s ease forwards';
        setTimeout(() => toast.remove(), 300);
    }, 3000);
}

/**
 * Show loading state
 */
function showLoading() {
    elements.emptyState.classList.add('hidden');
    elements.treeContent.innerHTML = '';
    elements.loadingState.classList.remove('hidden');
}

/**
 * Hide loading state
 */
function hideLoading() {
    elements.loadingState.classList.add('hidden');
}

/**
 * Show empty state
 */
function showEmptyState() {
    hideLoading();
    elements.treeContent.innerHTML = '';
    elements.emptyState.classList.remove('hidden');
    elements.btnDeleteTree.classList.add('hidden');
}

/**
 * Populate tree select dropdown
 */
async function loadTreeList() {
    try {
        const result = await API.getTreeList();
        
        if (result.success && result.trees) {
            // Clear existing options except the first
            elements.treeSelect.innerHTML = '<option value="">Select a Decision Tree...</option>';
            
            result.trees.forEach(tree => {
                const option = document.createElement('option');
                option.value = tree.treeId;
                option.textContent = `${tree.rootText.substring(0, 50)}${tree.rootText.length > 50 ? '...' : ''} (${tree.nodeCount} nodes)`;
                elements.treeSelect.appendChild(option);
            });
        }
    } catch (error) {
        console.error('Error loading tree list:', error);
        showToast('Failed to load tree list', 'error');
    }
}

/**
 * Load and render a tree
 */
async function loadTree(treeId) {
    if (!treeId) {
        showEmptyState();
        state.currentTreeId = null;
        state.currentTree = null;
        return;
    }
    
    showLoading();
    
    try {
        const result = await API.getTree(treeId);
        
        if (result.success && result.tree) {
            state.currentTreeId = treeId;
            state.currentTree = result.tree;
            
            hideLoading();
            elements.emptyState.classList.add('hidden');
            elements.btnDeleteTree.classList.remove('hidden');
            
            renderTree(result.tree);
        } else {
            showToast(result.error || 'Failed to load tree', 'error');
            showEmptyState();
        }
    } catch (error) {
        console.error('Error loading tree:', error);
        showToast('Failed to load tree', 'error');
        showEmptyState();
    }
}

// =====================================================
// Tree Rendering (Recursive)
// =====================================================

/**
 * Render the entire tree
 */
function renderTree(rootNode) {
    elements.treeContent.innerHTML = '';
    const treeElement = renderNode(rootNode, true);
    elements.treeContent.appendChild(treeElement);
}

/**
 * Recursively render a node and its children
 * @param {Object} node - The node data
 * @param {boolean} isRoot - Whether this is the root node
 * @returns {HTMLElement} The rendered node element
 */
function renderNode(node, isRoot = false) {
    // Create main container
    const container = document.createElement('div');
    container.className = `tree-node${isRoot ? ' root' : ''}`;
    container.dataset.nodeId = node.id;
    
    // Create node card
    const card = document.createElement('div');
    card.className = `node-card${node.nodeType === 'RESULT' ? ' result' : ''}`;
    
    // Node header with type badge and actions
    const header = document.createElement('div');
    header.className = 'node-header';
    
    const badge = document.createElement('span');
    badge.className = `node-type-badge ${node.nodeType.toLowerCase()}`;
    badge.textContent = node.nodeType;
    
    const actions = document.createElement('div');
    actions.className = 'node-actions';
    
    // Edit button
    const editBtn = document.createElement('button');
    editBtn.className = 'node-action-btn edit';
    editBtn.innerHTML = '✎';
    editBtn.title = 'Edit Node';
    editBtn.onclick = (e) => {
        e.stopPropagation();
        openEditDialog(node);
    };
    
    // Add child button (only for QUESTION nodes)
    if (node.nodeType === 'QUESTION') {
        const addBtn = document.createElement('button');
        addBtn.className = 'node-action-btn add';
        addBtn.innerHTML = '+';
        addBtn.title = 'Add Child Node';
        addBtn.onclick = (e) => {
            e.stopPropagation();
            openAddDialog(node);
        };
        actions.appendChild(addBtn);
    }
    
    actions.appendChild(editBtn);
    
    // Delete button (not for root node)
    if (!isRoot) {
        const deleteBtn = document.createElement('button');
        deleteBtn.className = 'node-action-btn delete';
        deleteBtn.innerHTML = '🗑';
        deleteBtn.title = 'Delete Node';
        deleteBtn.onclick = (e) => {
            e.stopPropagation();
            confirmDeleteNode(node);
        };
        actions.appendChild(deleteBtn);
    }
    
    header.appendChild(badge);
    header.appendChild(actions);
    
    // Node content (the question/result text)
    const content = document.createElement('div');
    content.className = 'node-content';
    content.textContent = node.nodeText;
    
    card.appendChild(header);
    card.appendChild(content);
    
    // Option label (if not root)
    if (node.optionLabel) {
        const optionLabelEl = document.createElement('div');
        optionLabelEl.className = 'node-option-label';
        optionLabelEl.textContent = node.optionLabel;
        card.appendChild(optionLabelEl);
    }
    
    container.appendChild(card);
    
    // Render children if any
    if (node.children && node.children.length > 0) {
        const childrenContainer = document.createElement('div');
        childrenContainer.className = 'children-container';
        
        node.children.forEach(child => {
            const childElement = renderNode(child, false);
            childrenContainer.appendChild(childElement);
        });
        
        container.appendChild(childrenContainer);
    }
    
    return container;
}

// =====================================================
// Dialog Functions
// =====================================================

/**
 * Open dialog to edit a node
 */
function openEditDialog(node) {
    elements.dialogTitle.textContent = 'Edit Node';
    elements.dialogMode.value = 'edit';
    elements.nodeId.value = node.id;
    elements.nodeTreeId.value = node.treeId;
    elements.nodeParentId.value = node.parentId || '';
    elements.nodeText.value = node.nodeText;
    elements.optionLabel.value = node.optionLabel || '';
    
    // Hide option label for root node
    if (!node.parentId) {
        elements.optionLabelGroup.classList.add('hidden');
    } else {
        elements.optionLabelGroup.classList.remove('hidden');
    }
    
    // Set node type radio
    document.querySelector(`input[name="nodeType"][value="${node.nodeType}"]`).checked = true;
    
    elements.nodeDialog.showModal();
}

/**
 * Open dialog to add a child node
 */
function openAddDialog(parentNode) {
    elements.dialogTitle.textContent = 'Add Child Node';
    elements.dialogMode.value = 'add';
    elements.nodeId.value = '';
    elements.nodeTreeId.value = parentNode.treeId;
    elements.nodeParentId.value = parentNode.id;
    elements.nodeText.value = '';
    elements.optionLabel.value = '';
    
    elements.optionLabelGroup.classList.remove('hidden');
    
    // Default to QUESTION type
    document.querySelector('input[name="nodeType"][value="QUESTION"]').checked = true;
    
    elements.nodeDialog.showModal();
}

/**
 * Close node dialog
 */
function closeNodeDialog() {
    elements.nodeDialog.close();
    elements.nodeForm.reset();
}

/**
 * Close new tree dialog
 */
function closeNewTreeDialog() {
    elements.newTreeDialog.close();
    elements.newTreeForm.reset();
}

/**
 * Close confirm dialog
 */
function closeConfirmDialog() {
    elements.confirmDialog.close();
    state.deleteCallback = null;
}

/**
 * Confirm delete node
 */
function confirmDeleteNode(node) {
    elements.confirmMessage.textContent = 
        node.children && node.children.length > 0 
            ? `Are you sure you want to delete this node and all its ${node.children.length} child(ren)?`
            : 'Are you sure you want to delete this node?';
    
    state.deleteCallback = async () => {
        try {
            const result = await API.deleteNode(node.id);
            
            if (result.success) {
                showToast('Node deleted successfully');
                await loadTree(state.currentTreeId);
            } else {
                showToast(result.error || 'Failed to delete node', 'error');
            }
        } catch (error) {
            console.error('Error deleting node:', error);
            showToast('Failed to delete node', 'error');
        }
        closeConfirmDialog();
    };
    
    elements.confirmDialog.showModal();
}

/**
 * Confirm delete tree
 */
function confirmDeleteTree() {
    elements.confirmMessage.textContent = 
        'Are you sure you want to delete this entire decision tree? This action cannot be undone.';
    
    state.deleteCallback = async () => {
        try {
            // Delete root node (cascades to all children)
            const result = await API.deleteNode(state.currentTree.id);
            
            if (result.success) {
                showToast('Tree deleted successfully');
                state.currentTreeId = null;
                state.currentTree = null;
                showEmptyState();
                await loadTreeList();
                elements.treeSelect.value = '';
            } else {
                showToast(result.error || 'Failed to delete tree', 'error');
            }
        } catch (error) {
            console.error('Error deleting tree:', error);
            showToast('Failed to delete tree', 'error');
        }
        closeConfirmDialog();
    };
    
    elements.confirmDialog.showModal();
}

// =====================================================
// Form Handlers
// =====================================================

/**
 * Handle node form submission
 */
async function handleNodeFormSubmit(event) {
    event.preventDefault();
    
    const mode = elements.dialogMode.value;
    const formData = new FormData(elements.nodeForm);
    
    const data = {
        nodeText: formData.get('nodeText'),
        nodeType: formData.get('nodeType'),
        optionLabel: formData.get('optionLabel') || null
    };
    
    try {
        let result;
        
        if (mode === 'edit') {
            data.id = parseInt(formData.get('nodeId'));
            result = await API.updateNode(data);
        } else {
            data.treeId = formData.get('treeId');
            data.parentId = parseInt(formData.get('parentId'));
            result = await API.createNode(data);
        }
        
        if (result.success) {
            showToast(mode === 'edit' ? 'Node updated successfully' : 'Node created successfully');
            closeNodeDialog();
            await loadTree(state.currentTreeId);
        } else {
            showToast(result.error || 'Operation failed', 'error');
        }
    } catch (error) {
        console.error('Error saving node:', error);
        showToast('Failed to save node', 'error');
    }
}

/**
 * Handle new tree form submission
 */
async function handleNewTreeFormSubmit(event) {
    event.preventDefault();
    
    const rootNodeText = elements.rootNodeText.value.trim();
    
    if (!rootNodeText) {
        showToast('Please enter a root question', 'warning');
        return;
    }
    
    try {
        const result = await API.createTree(rootNodeText);
        
        if (result.success) {
            showToast('Tree created successfully');
            closeNewTreeDialog();
            await loadTreeList();
            
            // Select the new tree
            elements.treeSelect.value = result.treeId;
            await loadTree(result.treeId);
        } else {
            showToast(result.error || 'Failed to create tree', 'error');
        }
    } catch (error) {
        console.error('Error creating tree:', error);
        showToast('Failed to create tree', 'error');
    }
}

// =====================================================
// Event Listeners
// =====================================================

function initEventListeners() {
    // Tree selection change
    elements.treeSelect.addEventListener('change', (e) => {
        loadTree(e.target.value);
    });
    
    // New tree button
    elements.btnNewTree.addEventListener('click', () => {
        elements.newTreeDialog.showModal();
    });
    
    // Refresh button
    elements.btnRefresh.addEventListener('click', async () => {
        await loadTreeList();
        if (state.currentTreeId) {
            await loadTree(state.currentTreeId);
        }
        showToast('Refreshed');
    });
    
    // Delete tree button
    elements.btnDeleteTree.addEventListener('click', () => {
        confirmDeleteTree();
    });
    
    // Node dialog
    elements.dialogClose.addEventListener('click', closeNodeDialog);
    elements.btnCancelDialog.addEventListener('click', closeNodeDialog);
    elements.nodeForm.addEventListener('submit', handleNodeFormSubmit);
    
    // New tree dialog
    elements.newTreeDialogClose.addEventListener('click', closeNewTreeDialog);
    elements.btnCancelNewTree.addEventListener('click', closeNewTreeDialog);
    elements.newTreeForm.addEventListener('submit', handleNewTreeFormSubmit);
    
    // Confirm dialog
    elements.confirmDialogClose.addEventListener('click', closeConfirmDialog);
    elements.btnConfirmCancel.addEventListener('click', closeConfirmDialog);
    elements.btnConfirmDelete.addEventListener('click', () => {
        if (state.deleteCallback) {
            state.deleteCallback();
        }
    });
    
    // Close dialogs on backdrop click
    elements.nodeDialog.addEventListener('click', (e) => {
        if (e.target === elements.nodeDialog) closeNodeDialog();
    });
    elements.newTreeDialog.addEventListener('click', (e) => {
        if (e.target === elements.newTreeDialog) closeNewTreeDialog();
    });
    elements.confirmDialog.addEventListener('click', (e) => {
        if (e.target === elements.confirmDialog) closeConfirmDialog();
    });
    
    // Keyboard shortcuts
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            closeNodeDialog();
            closeNewTreeDialog();
            closeConfirmDialog();
        }
    });
}

// =====================================================
// Initialization
// =====================================================

document.addEventListener('DOMContentLoaded', async () => {
    initEventListeners();
    await loadTreeList();
    
    // Check URL params for tree ID
    const urlParams = new URLSearchParams(window.location.search);
    const treeId = urlParams.get('tree');
    if (treeId) {
        elements.treeSelect.value = treeId;
        await loadTree(treeId);
    }
});
