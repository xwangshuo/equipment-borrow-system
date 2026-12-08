-- 停用「AI 能力」一级菜单（PM_AI）
-- 背景：用户要求把有用的 AI 功能统一收进「智能助手」，不再单列 AI 能力板块。
-- 说明：只停父目录，10 个子菜单保留在库里；以后要恢复，把 del_flag 改回 0 即可。
-- 有用的那部分（实验室制度问答）已通过应用 id 直接接到 /eqai/assistant 的「制度问答」模式。

UPDATE sys_permission SET del_flag = 1 WHERE id = 'PM_AI';

-- 恢复语句（备用，需要时执行）：
-- UPDATE sys_permission SET del_flag = 0 WHERE id = 'PM_AI';
