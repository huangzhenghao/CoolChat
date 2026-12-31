-- 为已有数据库补充好友申请附言字段
USE coolchat;

ALTER TABLE friend_relation
    ADD COLUMN apply_message VARCHAR(200) NULL AFTER remark;
