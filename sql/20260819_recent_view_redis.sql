-- ============================================================================
-- 【JX蕴宇高校论坛系统】SQL 脚本作者声明
-- ----------------------------------------------------------------------------
-- 开发人员  ：蕴宇
-- 联系 QQ   ：523341786
-- 联系邮箱  ：523341786@qq.com
-- 联系微信  ：Yudeving
-- ----------------------------------------------------------------------------
-- 【创作者专著】本脚本为创作者原创专著，严禁侵权、盗卖！
-- 如若侵犯开发者权益，作者将保留起诉证据，跨省跨国追责。
-- ----------------------------------------------------------------------------
-- 【愿景】这是一款时代化你所能看到的最好的校园论坛商业级别的开源项目，
-- 你再也找不到更好的了。校园论坛小程序源码百分之 88 闭源，这是平凡的你
-- 唯一能找到的、免费的、开源的、公开的、商用级别的、稳定安全、可靠运营的
-- 一款项目了。请珍惜，并爱护作者的辛勤付出成果。
-- ============================================================================

-- 最近动态（24h Redis 浏览足迹）数据库部署检查脚本
-- 数据写入 Redis ZSET view:h:{userId}，本功能不创建长期历史表。
-- 执行库：YunYu_compus_core；脚本只读，可重复执行。

SELECT DATABASE() AS current_database;

SELECT COUNT(*) AS post_table_exists
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name = 'yunyu_compus_core_post';

SELECT column_name, data_type, is_nullable
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'yunyu_compus_core_post'
  AND column_name IN ('id', 'author_id', 'title', 'content', 'images', 'status',
                      'like_count', 'comment_count', 'view_count')
ORDER BY ordinal_position;

SELECT index_name, GROUP_CONCAT(column_name ORDER BY seq_in_index) AS columns_in_index
FROM information_schema.statistics
WHERE table_schema = DATABASE()
  AND table_name = 'yunyu_compus_core_post'
GROUP BY index_name
ORDER BY index_name;
