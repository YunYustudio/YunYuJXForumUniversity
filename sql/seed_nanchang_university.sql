-- ============================================================================
-- 南昌大学 学校/校区/院系/专业 初始化数据
-- 目标库：YunYu_compus_core（core-service 数据库）
-- 数据来源：南昌大学官网 / 教务处《本科专业设置》(2025年4月) / 2026年招生章程
--   （见仓库根目录 南昌大学真实资料.txt.md）
-- 说明：
--   1. 四层结构：学校 → 校区 / 院系 → 专业（与 yunyu_compus_core_* 表结构一致）
--   2. 使用显式 ID，方便重复执行与关联引用；已存在同名数据时按唯一键忽略
--   3. created_at / updated_at 取当前时间戳（毫秒）
--   4. 校区经纬度资料未公开，留空可后续补充
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. 学校：南昌大学（id=2，id=1 已存在南京大学）
-- ----------------------------------------------------------------------------
INSERT INTO `yunyu_compus_core_school`
  (`id`, `name`, `code`, `sort`, `enabled`, `created_at`, `updated_at`, `deleted_at`)
VALUES
  (2, '南昌大学', 'NCU', 1, 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- ----------------------------------------------------------------------------
-- 2. 校区（4 个：前湖主校区 / 青山湖 / 东湖 / 鄱阳湖）
--    前湖为主校区（绝大多数学院所在地），青山湖为软件学院办学地，
--    东湖为医学高年级教育/科研基地，鄱阳湖为章程列名的第 4 校区。
-- ----------------------------------------------------------------------------
INSERT INTO `yunyu_compus_core_campus`
  (`id`, `school_id`, `name`, `location`, `latitude`, `longitude`,
   `runner_service_qr`, `sort`, `enabled`, `created_at`, `updated_at`, `deleted_at`)
VALUES
  (1, 2, '前湖校区（主校区）', '江西省南昌市红谷滩区学府大道999号', NULL, NULL, NULL, 1, 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (2, 2, '青山湖校区',           '江西省南昌市青山湖区南京东路235号',  NULL, NULL, NULL, 2, 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (3, 2, '东湖校区',             '江西省南昌市东湖区八一大道461号',     NULL, NULL, NULL, 3, 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (4, 2, '鄱阳湖校区',           '江西省九江市共青城市南湖大道465号',  NULL, NULL, NULL, 4, 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- ----------------------------------------------------------------------------
-- 3. 院系（承担本科专业教学的 21 个学院）
--    注：医学院办公区位于前湖南院（学府大道1299号）+ 东湖校区双址运行，
--        表结构院系只挂学校不挂校区，故 school_id 均为 2。
-- ----------------------------------------------------------------------------
INSERT INTO `yunyu_compus_core_college`
  (`id`, `school_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`)
VALUES
  (1,  2, '人文学院',             1,  UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (2,  2, '新闻与传播学院',       2,  UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (3,  2, '外国语学院',           3,  UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (4,  2, '艺术学院',             4,  UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (5,  2, '建筑与设计学院',       5,  UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (6,  2, '法学院',               6,  UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (7,  2, '公共政策与管理学院',   7,  UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (8,  2, '经济管理学院',         8,  UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (9,  2, '旅游学院',             9,  UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (10, 2, '体育学院',             10, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (11, 2, '物理与材料学院',       11, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (12, 2, '化学化工学院',         12, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (13, 2, '生命科学学院',         13, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (14, 2, '食品学院',             14, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (15, 2, '资源与环境学院',       15, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (16, 2, '先进制造学院',         16, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (17, 2, '工程建设学院',         17, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (18, 2, '信息工程学院',         18, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (19, 2, '数学与计算机学院',     19, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (20, 2, '软件学院',             20, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
  (21, 2, '江西医学院',           21, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- ----------------------------------------------------------------------------
-- 4. 专业（137 个条目，按教务处 2025 年 4 月数据；id 不指定，交给自增）
--    唯一键 (college_id, name)，重复执行自动跳过
-- ----------------------------------------------------------------------------
-- 4.1 人文学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(1, '哲学', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(1, '汉语言文学', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(1, '汉语国际教育', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(1, '历史学', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(1, '档案学', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.2 新闻与传播学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(2, '新闻学', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(2, '广播电视学', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(2, '广告学', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(2, '播音与主持艺术', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(2, '戏剧影视文学', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(2, '广播电视编导', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.3 外国语学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(3, '英语', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(3, '俄语', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(3, '德语', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(3, '法语', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(3, '日语', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(3, '西班牙语', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(3, '翻译', 7, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.4 艺术学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(4, '音乐学', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(4, '舞蹈学', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(4, '表演', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(4, '绘画', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(4, '动画', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.5 建筑与设计学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(5, '工业设计', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(5, '环境设计', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(5, '建筑学（五年制）', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(5, '城乡规划（五年制）', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(5, '视觉传达设计', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(5, '产品设计', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(5, '服装与服饰设计', 7, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(5, '艺术设计学', 8, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(5, '工程管理', 9, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.6 法学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(6, '法学', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(6, '知识产权', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.7 公共政策与管理学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(7, '社会学', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '行政管理', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '人力资源管理', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '应用心理学', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '管理科学', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '电子商务', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '信息管理与信息系统', 7, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '社会工作', 8, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '公共事业管理', 9, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '公共关系学', 10, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '劳动与社会保障', 11, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(7, '物流管理', 12, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.8 经济管理学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(8, '经济学', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(8, '金融学', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(8, '工商管理', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(8, '会计学', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(8, '工业工程', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(8, '数字经济', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(8, '经济统计学', 7, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(8, '国际经济与贸易', 8, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(8, '国际商务', 9, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(8, '市场营销', 10, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(8, '财务管理', 11, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.9 旅游学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(9, '旅游管理', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(9, '会展经济与管理', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(9, '文化产业管理', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.10 体育学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(10, '体育教育', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(10, '运动训练', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(10, '教育学', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.11 物理与材料学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(11, '物理学', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(11, '应用物理学', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(11, '材料科学与工程', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(11, '高分子材料与工程', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(11, '光电信息科学与工程', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(11, '材料物理', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(11, '新能源材料与器件', 7, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.12 化学化工学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(12, '化学', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(12, '应用化学', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(12, '化学工程与工艺', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(12, '制药工程', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.13 生命科学学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(13, '生物科学', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(13, '生物技术', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(13, '生态学', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(13, '水产养殖学', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.14 食品学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(14, '食品科学与工程', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(14, '食品质量与安全', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(14, '生物工程', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(14, '食品营养与健康', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.15 资源与环境学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(15, '过程装备与控制工程', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(15, '环境工程', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(15, '给排水科学与工程', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(15, '资源循环科学与工程', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(15, '环境科学与工程', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(15, '环境科学', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(15, '安全工程', 7, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.16 先进制造学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(16, '机械设计制造及其自动化', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(16, '材料成型及控制工程', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(16, '能源与动力工程', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(16, '智能制造工程', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(16, '测控技术与仪器', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(16, '车辆工程', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.17 工程建设学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(17, '土木工程', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(17, '建筑环境与能源应用工程', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(17, '水利水电工程', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(17, '工程力学', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(17, '智能建造', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.18 信息工程学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(18, '电气工程及其自动化', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(18, '电子信息工程', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(18, '通信工程', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(18, '自动化', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(18, '人工智能', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(18, '生物医学工程', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.19 数学与计算机学院（前湖）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(19, '计算机科学与技术', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(19, '数据科学与大数据技术', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(19, '数学与应用数学', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(19, '信息与计算科学', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(19, '金融数学', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(19, '物联网工程', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(19, '网络工程', 7, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(19, '数字媒体技术', 8, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.20 软件学院（青山湖校区）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(20, '软件工程', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(20, '网络空间安全', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(20, '信息安全', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 4.21 江西医学院（前湖南院理论学习 + 东湖校区临床阶段）
INSERT INTO `yunyu_compus_core_major` (`college_id`, `name`, `sort`, `created_at`, `updated_at`, `deleted_at`) VALUES
(21, '基础医学（五年）', 1, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '临床医学（五年）', 2, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '麻醉学（五年）', 3, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '医学影像学（五年）', 4, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '眼视光医学（五年）', 5, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '口腔医学（五年）', 6, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '预防医学（五年）', 7, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '药学', 8, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '医学检验技术', 9, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '护理学', 10, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '康复治疗学', 11, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '临床药学（五年）', 12, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '智能医学工程', 13, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '老年医学与健康', 14, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '儿科学（五年）', 15, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '医学影像技术', 16, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '眼视光学', 17, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '卫生检验与检疫', 18, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '临床医学精准医学方向（五年）', 19, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL),
(21, '生物医药数据科学', 20, UNIX_TIMESTAMP()*1000, UNIX_TIMESTAMP()*1000, NULL)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);
