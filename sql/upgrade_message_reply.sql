-- 为已有数据库补充消息引用回复字段
USE coolchat;

ALTER TABLE message
    ADD COLUMN reply_to_id BIGINT NULL AFTER client_msg_id,
    ADD COLUMN reply_to_sender_id BIGINT NULL AFTER reply_to_id,
    ADD COLUMN reply_to_sender_name VARCHAR(50) NULL AFTER reply_to_sender_id,
    ADD COLUMN reply_to_content VARCHAR(200) NULL AFTER reply_to_sender_name;
