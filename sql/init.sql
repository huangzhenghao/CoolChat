# MySQL 数据库脚本
CREATE DATABASE IF NOT EXISTS coolchat DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE coolchat;

-- 用户表
CREATE TABLE IF NOT EXISTS user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) UNIQUE NOT NULL,
    nickname VARCHAR(64),
    avatar_url VARCHAR(256),
    password_hash VARCHAR(128),
    status TINYINT DEFAULT 1,
    last_seen_at DATETIME NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 会话表
CREATE TABLE IF NOT EXISTS conversation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    type TINYINT NOT NULL,
    owner_id BIGINT,
    peer_id BIGINT,
    owner_last_read_msg_id BIGINT DEFAULT 0,
    peer_last_read_msg_id BIGINT DEFAULT 0,
    last_msg_id BIGINT,
    last_msg_preview VARCHAR(256),
    last_msg_time DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_single_pair (type, owner_id, peer_id)
);

-- 消息表
CREATE TABLE IF NOT EXISTS message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    conversation_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    content_type TINYINT DEFAULT 1,
    content TEXT,
    duration INT NULL,
    status TINYINT DEFAULT 1,
    client_msg_id VARCHAR(64),
    reply_to_id BIGINT NULL,
    reply_to_sender_id BIGINT NULL,
    reply_to_sender_name VARCHAR(50) NULL,
    reply_to_content VARCHAR(200) NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_conversation_time (conversation_id, created_at),
    UNIQUE KEY uk_sender_client_msg (sender_id, client_msg_id)
);

-- 好友关系表
CREATE TABLE IF NOT EXISTS friend_relation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    friend_id BIGINT NOT NULL,
    status TINYINT DEFAULT 2,
    remark VARCHAR(50) NULL,
    apply_message VARCHAR(200) NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_friend (user_id, friend_id)
);

-- 会话用户设置表
CREATE TABLE IF NOT EXISTS conversation_setting (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    conversation_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    pinned TINYINT DEFAULT 0,
    muted TINYINT DEFAULT 0,
    cleared_before_msg_id BIGINT DEFAULT 0,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_conv_user (conversation_id, user_id),
    KEY idx_setting_user (user_id)
);

-- 用户黑名单表
CREATE TABLE IF NOT EXISTS user_block (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    blocked_user_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_blocked (user_id, blocked_user_id)
);

-- 群表
CREATE TABLE IF NOT EXISTS group_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    group_name VARCHAR(128),
    owner_id BIGINT NOT NULL,
    avatar_url VARCHAR(256),
    member_count INT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 群成员表
CREATE TABLE IF NOT EXISTS group_member (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    group_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role TINYINT DEFAULT 1,
    joined_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_group_user (group_id, user_id)
);
