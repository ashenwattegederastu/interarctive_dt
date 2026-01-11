/**
 * Interactive Decision Tree System - User Runner
 * Step-by-step wizard for navigating decision trees
 * Pure Vanilla JavaScript
 */

// =====================================================
// State Management
// =====================================================

const state = {
    currentTreeId: null,
    treeData: null,
    currentNode: null,
    history: [],  // Stack for back navigation
    depth: 0
};

// =====================================================
// DOM Elements
// =====================================================

const elements = {
    // Tree Selector
    treeSelector: document.getElementById('treeSelector'),
    loadingTrees: document.getElementById('loadingTrees'),
    treeList: document.getElementById('treeList'),
    noTreesMessage: document.getElementById('noTreesMessage'),

    // Question View
    questionView: document.getElementById('questionView'),
    btnBack: document.getElementById('btnBack'),
    btnRestart: document.getElementById('btnRestart'),
    progressDots: document.getElementById('progressDots'),
    loadingQuestion: document.getElementById('loadingQuestion'),
    questionContent: document.getElementById('questionContent'),
    questionText: document.getElementById('questionText'),
    optionsContainer: document.getElementById('optionsContainer'),

    // Result View
    resultView: document.getElementById('resultView'),
    resultText: document.getElementById('resultText'),
    btnBackFromResult: document.getElementById('btnBackFromResult'),
    btnRestartFromResult: document.getElementById('btnRestartFromResult'),

    // Footer
    adminLink: document.getElementById('adminLink')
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
    }
};

// =====================================================
// View Management
// =====================================================

function showView(viewName) {
    elements.treeSelector.classList.add('hidden');
    elements.questionView.classList.add('hidden');
    elements.resultView.classList.add('hidden');

    switch (viewName) {
        case 'selector':
            elements.treeSelector.classList.remove('hidden');
            elements.adminLink.classList.remove('hidden');
            break;
        case 'question':
            elements.questionView.classList.remove('hidden');
            elements.adminLink.classList.add('hidden');
            break;
        case 'result':
            elements.resultView.classList.remove('hidden');
            elements.adminLink.classList.add('hidden');
            break;
    }
}

// =====================================================
// Tree Selection
// =====================================================

async function loadTreeList() {
    elements.loadingTrees.classList.remove('hidden');
    elements.treeList.classList.add('hidden');
    elements.noTreesMessage.classList.add('hidden');

    try {
        const result = await API.getTreeList();

        elements.loadingTrees.classList.add('hidden');

        if (result.success && result.trees && result.trees.length > 0) {
            renderTreeList(result.trees);
            elements.treeList.classList.remove('hidden');
        } else {
            elements.noTreesMessage.classList.remove('hidden');
        }
    } catch (error) {
        console.error('Error loading tree list:', error);
        elements.loadingTrees.classList.add('hidden');
        elements.noTreesMessage.classList.remove('hidden');
    }
}

function renderTreeList(trees) {
    elements.treeList.innerHTML = '';

    trees.forEach(tree => {
        const item = document.createElement('div');
        item.className = 'tree-list-item';
        item.innerHTML = `
            <h3>${escapeHtml(tree.rootText.substring(0, 60))}${tree.rootText.length > 60 ? '...' : ''}</h3>
            <p>${tree.nodeCount} nodes</p>
        `;
        item.addEventListener('click', () => selectTree(tree.treeId));
        elements.treeList.appendChild(item);
    });
}

async function selectTree(treeId) {
    state.currentTreeId = treeId;
    state.history = [];
    state.depth = 0;

    showView('question');
    elements.questionContent.classList.add('hidden');
    elements.loadingQuestion.classList.remove('hidden');

    try {
        const result = await API.getTree(treeId);

        if (result.success && result.tree) {
            state.treeData = result.tree;
            state.currentNode = result.tree;

            elements.loadingQuestion.classList.add('hidden');
            elements.questionContent.classList.remove('hidden');

            renderCurrentNode();
        } else {
            console.error('Failed to load tree:', result.error);
            showView('selector');
        }
    } catch (error) {
        console.error('Error loading tree:', error);
        showView('selector');
    }
}

// =====================================================
// Navigation
// =====================================================

function renderCurrentNode() {
    const node = state.currentNode;

    // Update progress dots
    updateProgressDots();

    // Update back button visibility
    if (state.history.length > 0) {
        elements.btnBack.classList.remove('hidden');
    } else {
        elements.btnBack.classList.add('hidden');
    }

    // Check if this is a result node or question with no children
    if (node.nodeType === 'RESULT' || !node.children || node.children.length === 0) {
        showResult(node);
        return;
    }

    // Show question
    showView('question');

    // Animate question text
    elements.questionText.style.opacity = '0';
    elements.questionText.textContent = node.nodeText;

    requestAnimationFrame(() => {
        elements.questionText.style.transition = 'opacity 0.3s ease';
        elements.questionText.style.opacity = '1';
    });

    // Render options
    elements.optionsContainer.innerHTML = '';

    node.children.forEach((child, index) => {
        const button = document.createElement('button');
        button.className = 'option-button';
        button.textContent = child.optionLabel || `Option ${index + 1}`;
        button.style.opacity = '0';
        button.style.transform = 'translateX(-20px)';

        button.addEventListener('click', () => navigateToChild(child));

        elements.optionsContainer.appendChild(button);

        // Staggered animation
        setTimeout(() => {
            button.style.transition = 'all 0.3s ease';
            button.style.opacity = '1';
            button.style.transform = 'translateX(0)';
        }, 100 + (index * 100));
    });
}

function navigateToChild(childNode) {
    // Push current node to history
    state.history.push(state.currentNode);
    state.depth++;

    // Set new current node
    state.currentNode = childNode;

    // Render the new node
    renderCurrentNode();
}

function goBack() {
    if (state.history.length > 0) {
        state.currentNode = state.history.pop();
        state.depth--;
        renderCurrentNode();
    }
}

function restart() {
    state.history = [];
    state.depth = 0;
    state.currentNode = state.treeData;
    showView('question');
    renderCurrentNode();
}

function goToSelector() {
    state.currentTreeId = null;
    state.treeData = null;
    state.currentNode = null;
    state.history = [];
    state.depth = 0;
    showView('selector');
    loadTreeList();
}

// =====================================================
// Result Display
// =====================================================

function showResult(node) {
    showView('result');

    elements.resultText.style.opacity = '0';
    elements.resultText.textContent = node.nodeText;

    requestAnimationFrame(() => {
        elements.resultText.style.transition = 'opacity 0.5s ease';
        elements.resultText.style.opacity = '1';
    });
}

// =====================================================
// Progress Indicator
// =====================================================

function updateProgressDots() {
    elements.progressDots.innerHTML = '';

    const maxDots = 10;
    const totalDepth = Math.min(state.depth + 1, maxDots);

    for (let i = 0; i < totalDepth; i++) {
        const dot = document.createElement('span');
        dot.className = 'progress-dot';

        if (i < state.depth) {
            dot.classList.add('completed');
        } else if (i === state.depth) {
            dot.classList.add('active');
        }

        elements.progressDots.appendChild(dot);
    }
}

// =====================================================
// Utility Functions
// =====================================================

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// =====================================================
// Event Listeners
// =====================================================

function initEventListeners() {
    // Back button
    elements.btnBack.addEventListener('click', goBack);

    // Restart buttons
    elements.btnRestart.addEventListener('click', restart);
    elements.btnRestartFromResult.addEventListener('click', restart);

    // Back from result
    elements.btnBackFromResult.addEventListener('click', () => {
        goBack();
        showView('question');
        renderCurrentNode();
    });

    // Keyboard navigation
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            if (state.history.length > 0) {
                goBack();
            }
        }

        // Number keys for options
        if (e.key >= '1' && e.key <= '9') {
            const index = parseInt(e.key) - 1;
            const buttons = elements.optionsContainer.querySelectorAll('.option-button');
            if (buttons[index]) {
                buttons[index].click();
            }
        }
    });
}

// =====================================================
// Initialization
// =====================================================

document.addEventListener('DOMContentLoaded', async () => {
    initEventListeners();

    // Check URL params for tree ID
    const urlParams = new URLSearchParams(window.location.search);
    const treeId = urlParams.get('tree');

    if (treeId) {
        await selectTree(treeId);
    } else {
        showView('selector');
        await loadTreeList();
    }
});
