-- 为已有数据库补充语音消息时长字段
USE coolchat;

ALTER TABLE message
    ADD COLUMN duration INT NULL AFTER content;
