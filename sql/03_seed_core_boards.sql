-- JX YunYu forum built-in boards.
-- INSERT IGNORE makes this seed safe to rerun and preserves administrator edits.
SET NAMES utf8mb4;
USE `YunYu_compus_core`;

INSERT IGNORE INTO `yunyu_compus_core_board`
  (`title`, `description`, `board_key`, `icon`, `color`, `cover`, `sort`, `enabled`, `created_at`, `updated_at`)
VALUES
  ('新鲜事',   '分享校园里的新消息与日常见闻', 'fresh_news',       'fresh-news.svg',       '#2B7A8F', NULL, 10, 1, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000),
  ('吐槽产品', '交流产品体验、建议与改进意见', 'product_feedback',  'product-feedback.svg', '#D97706', NULL, 20, 1, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000),
  ('失物招领', '发布失物信息，帮助物品回到主人身边', 'lost_and_found', 'lost-and-found.svg',    '#2563EB', NULL, 30, 1, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000),
  ('二手交易', '校内闲置物品发布与交易交流', 'secondhand_market', 'secondhand-market.svg', '#059669', NULL, 40, 1, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000),
  ('表白墙',   '记录心意、感谢与校园里的温暖瞬间', 'confession_wall', 'confession-wall.svg',   '#DB2777', NULL, 50, 1, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000),
  ('打听求助', '面向同学发布问题、求助与经验咨询', 'help_and_advice',  'help-and-advice.svg',   '#7C3AED', NULL, 60, 1, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000, UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000);
