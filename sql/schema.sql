-- Decision Tree Database Schema
-- MySQL 8.0+ Compatible

-- Create database if not exists
CREATE DATABASE IF NOT EXISTS decision_tree_db;
USE decision_tree_db;

-- Drop table if exists for clean setup
DROP TABLE IF EXISTS decision_nodes;

-- Main decision nodes table with self-referencing structure
CREATE TABLE decision_nodes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    tree_id VARCHAR(36) NOT NULL COMMENT 'UUID to group nodes into logical trees',
    parent_id INT NULL COMMENT 'NULL indicates root node',
    node_text TEXT NOT NULL COMMENT 'The question or result text displayed',
    option_label VARCHAR(255) NULL COMMENT 'Button text that leads to this node (NULL for root)',
    node_type ENUM('QUESTION', 'RESULT') NOT NULL DEFAULT 'QUESTION',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Self-referencing foreign key with cascade delete
    CONSTRAINT fk_parent_node 
        FOREIGN KEY (parent_id) 
        REFERENCES decision_nodes(id) 
        ON DELETE CASCADE,
    
    -- Index for faster tree lookups
    INDEX idx_tree_id (tree_id),
    INDEX idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- SAMPLE SEED DATA: Tech Support Decision Tree
-- =====================================================

-- Insert root node (parent_id is NULL)
INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', NULL, 
        'What type of issue are you experiencing?', 
        NULL, 'QUESTION');

SET @root_id = LAST_INSERT_ID();

-- Level 1: Main categories
INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @root_id, 
        'Is your computer turning on?', 
        'Hardware Issue', 'QUESTION');
SET @hardware_id = LAST_INSERT_ID();

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @root_id, 
        'Which application is causing the problem?', 
        'Software Issue', 'QUESTION');
SET @software_id = LAST_INSERT_ID();

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @root_id, 
        'Can you access any websites?', 
        'Network Issue', 'QUESTION');
SET @network_id = LAST_INSERT_ID();

-- Level 2: Hardware branch
INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @hardware_id, 
        'Check power cable connection and try a different outlet. If the issue persists, the power supply may need replacement.', 
        'No, it won''t turn on', 'RESULT');

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @hardware_id, 
        'Do you hear any unusual sounds (beeping, clicking)?', 
        'Yes, but having issues', 'QUESTION');
SET @sounds_id = LAST_INSERT_ID();

-- Level 3: Sounds branch
INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @sounds_id, 
        'Beeping sounds indicate a POST error. Count the beeps and refer to your motherboard manual for the specific error code.', 
        'Yes, beeping sounds', 'RESULT');

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @sounds_id, 
        'Clicking sounds from the hard drive indicate potential drive failure. Back up data immediately and consider replacing the drive.', 
        'Yes, clicking sounds', 'RESULT');

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @sounds_id, 
        'Try reseating RAM modules and checking all internal connections. Run hardware diagnostics from BIOS if available.', 
        'No unusual sounds', 'RESULT');

-- Level 2: Software branch
INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @software_id, 
        'Try restarting your browser and clearing cache. If the issue persists, try reinstalling the browser.', 
        'Web Browser', 'RESULT');

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @software_id, 
        'Run the application as Administrator. Check for updates and verify system requirements are met.', 
        'Other Application', 'RESULT');

-- Level 2: Network branch
INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @network_id, 
        'The issue may be with a specific website. Try accessing it later or check if others report the same problem.', 
        'Yes, some websites work', 'RESULT');

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('550e8400-e29b-41d4-a716-446655440000', @network_id, 
        'Restart your router and modem. Wait 30 seconds between unplugging each device. If the issue persists, contact your ISP.', 
        'No, nothing loads', 'RESULT');

-- =====================================================
-- SAMPLE SEED DATA: Simple Product Recommendation Tree
-- =====================================================

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('660e8400-e29b-41d4-a716-446655440001', NULL, 
        'What is your primary use case for a laptop?', 
        NULL, 'QUESTION');
SET @laptop_root = LAST_INSERT_ID();

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('660e8400-e29b-41d4-a716-446655440001', @laptop_root, 
        'What is your budget range?', 
        'Gaming', 'QUESTION');
SET @gaming_id = LAST_INSERT_ID();

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('660e8400-e29b-41d4-a716-446655440001', @laptop_root, 
        'We recommend the MacBook Air M3 or Dell XPS 13 for excellent portability and battery life.', 
        'Business/Productivity', 'RESULT');

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('660e8400-e29b-41d4-a716-446655440001', @laptop_root, 
        'Consider the Acer Aspire series or Lenovo IdeaPad - great value for everyday tasks.', 
        'Basic/Casual Use', 'RESULT');

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('660e8400-e29b-41d4-a716-446655440001', @gaming_id, 
        'Look at the ASUS TUF Gaming or Acer Nitro 5 - solid performance at an accessible price.', 
        'Under $1000', 'RESULT');

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('660e8400-e29b-41d4-a716-446655440001', @gaming_id, 
        'The ASUS ROG Strix or Razer Blade 15 offer premium gaming experiences with powerful GPUs.', 
        '$1000 - $2000', 'RESULT');

INSERT INTO decision_nodes (tree_id, parent_id, node_text, option_label, node_type)
VALUES ('660e8400-e29b-41d4-a716-446655440001', @gaming_id, 
        'Go for the Alienware x17 or ASUS ROG Zephyrus - top-tier performance and build quality.', 
        'Over $2000', 'RESULT');

-- View to get tree summary
CREATE OR REPLACE VIEW tree_summary AS
SELECT 
    tree_id,
    MIN(node_text) as root_question,
    COUNT(*) as total_nodes,
    SUM(CASE WHEN node_type = 'QUESTION' THEN 1 ELSE 0 END) as question_count,
    SUM(CASE WHEN node_type = 'RESULT' THEN 1 ELSE 0 END) as result_count
FROM decision_nodes
WHERE parent_id IS NULL OR parent_id IS NOT NULL
GROUP BY tree_id;
