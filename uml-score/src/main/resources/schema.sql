-- DROP TABLE IF EXISTS rubric_item;
-- DROP TABLE IF EXISTS rubric;
-- DROP TABLE IF EXISTS score_record;
-- DROP TABLE IF EXISTS assignment;

CREATE TABLE IF NOT EXISTS assignment ( 
    id BIGINT PRIMARY KEY AUTO_INCREMENT, 
    assignment_name VARCHAR(100) NOT NULL COMMENT '作业名称', 
    assignment_description TEXT NOT NULL COMMENT '作业题目描述', 
    assignment_type ENUM('USE_CASE', 'CLASS', 'SEQUENCE') NOT NULL COMMENT 'UML类型', 
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间', 
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除标志' 
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

-- =============================== 
-- 评分规则表：rubric 
-- =============================== 
CREATE TABLE IF NOT EXISTS rubric ( 
    id BIGINT PRIMARY KEY AUTO_INCREMENT, 
    assignment_id BIGINT NOT NULL COMMENT '关联作业ID', 
    total_score INT NOT NULL COMMENT '作业满分', 
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '规则创建时间', 
    CONSTRAINT fk_rubric_assignment 
        FOREIGN KEY (assignment_id) 
        REFERENCES assignment(id) 
        ON DELETE CASCADE 
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

-- =============================== 
-- 评分维度表：rubric_item 
-- =============================== 
CREATE TABLE IF NOT EXISTS rubric_item ( 
    id BIGINT PRIMARY KEY AUTO_INCREMENT, 
    rubric_id BIGINT NOT NULL COMMENT '所属评分规则ID', 
    item_name VARCHAR(100) NOT NULL COMMENT '评分维度名称', 
    suggested_answer TEXT NOT NULL COMMENT '参考答案', 
    score_rule TEXT NOT NULL COMMENT '扣分规则说明', 
    max_score INT NOT NULL COMMENT '该维度最高分', 
    CONSTRAINT fk_rubric_item_rubric 
        FOREIGN KEY (rubric_id) 
        REFERENCES rubric(id) 
        ON DELETE CASCADE 
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4; 

-- =============================== 
-- 作业评分记录表：score_record 
-- =============================== 
CREATE TABLE IF NOT EXISTS score_record ( 
    id BIGINT PRIMARY KEY AUTO_INCREMENT, 
    assignment_id BIGINT NOT NULL COMMENT '关联作业ID', 
    assignment_name VARCHAR(100) NOT NULL COMMENT '作业名称（冗余字段）', 
    student_id VARCHAR(50) NOT NULL COMMENT '学生学号（文件名解析）', 
    student_name VARCHAR(50) NOT NULL COMMENT '学生姓名（文件名解析）', 
    total_score INT NOT NULL COMMENT '最终得分', 
    score_detail TEXT NOT NULL COMMENT '评分细则（LLM返回结果）', 
    submit_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间', 
    CONSTRAINT fk_score_record_assignment 
        FOREIGN KEY (assignment_id) 
        REFERENCES assignment(id) 
        ON DELETE CASCADE 
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
