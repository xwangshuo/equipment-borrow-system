-- 修复目录型菜单缺少 redirect 导致的“查看组件引用是否正确”错误页
-- 现象：点击一级菜单“运营看板”落到 /board-center（父路径），子路由未匹配，Jeecg 渲染组件引用错误页
-- 处理：为每个目录菜单补默认子页面地址，访问父路径时自动跳转

UPDATE sys_permission SET redirect = '/board-center/eqBoard'      WHERE id = 'PM_EQ_BOARD';
UPDATE sys_permission SET redirect = '/borrow-center/eqApplyList'  WHERE id = 'PM_EQ_BORROW';
UPDATE sys_permission SET redirect = '/service-center/eqRepairList' WHERE id = 'PM_EQ_SERVICE';

-- 校验
SELECT id, name, url, component, menu_type, redirect
FROM sys_permission
WHERE id IN ('PM_EQ', 'PM_EQ_BOARD', 'PM_EQ_BORROW', 'PM_EQ_SERVICE');
