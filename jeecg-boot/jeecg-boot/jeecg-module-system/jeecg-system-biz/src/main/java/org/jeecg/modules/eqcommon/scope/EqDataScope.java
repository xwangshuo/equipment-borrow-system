package org.jeecg.modules.eqcommon.scope;

import org.apache.shiro.subject.Subject;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;

/**
 * 资产类单据的数据范围：全校 / 本院系 / 仅本人。
 *
 * 调拨、报废、盘点原先没有数据范围，任何拿到菜单的角色都能看全校单据。
 * 这里用角色判定“全校”角色，其余按 org_code 前两级（学院/校级部门）近似本院系；
 * 精确到实验室需要给单据补实验室归属字段，列入已知限制。
 */
public final class EqDataScope {

    private static final int DEPT_PREFIX_LENGTH = 6;

    private EqDataScope() {
    }

    /** 是否全校范围角色（admin 为超管） */
    public static boolean isAll(Subject subject, String... roleCodes) {
        if (subject == null) {
            return false;
        }
        if (subject.hasRole("admin")) {
            return true;
        }
        for (String role : roleCodes) {
            if (subject.hasRole(role)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 导出等“一次拿走全量”的操作必须显式校验全校范围，避免只靠权限位误配兜底。
     */
    public static void assertAll(Subject subject, String... roleCodes) {
        if (!isAll(subject, roleCodes)) {
            throw new JeecgBootException("当前账号没有全校数据权限，不能导出全量数据");
        }
    }

    /** 本院系编码前缀：org_code 每 3 位一级，取前 6 位 */
    public static String deptPrefix(LoginUser user) {
        String org = user == null ? null : user.getOrgCode();
        if (org == null || org.isEmpty()) {
            return null;
        }
        return org.length() <= DEPT_PREFIX_LENGTH ? org : org.substring(0, DEPT_PREFIX_LENGTH);
    }

    /**
     * 给列表查询追加数据范围。
     *
     * @param wrapper 查询条件
     * @param user    当前登录人
     * @param all     是否全校可见
     * @param dept    是否本院系可见（false 时仅本人）
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void restrict(QueryWrapper wrapper, LoginUser user, boolean all, boolean dept) {
        if (all) {
            return;
        }
        // 拿不到登录人时必须 fail-closed：宁可查不到，也不能把全校数据放出去
        if (user == null) {
            wrapper.apply("1 = 0");
            return;
        }
        String username = user.getUsername();
        String prefix = deptPrefix(user);
        if (!dept || prefix == null) {
            wrapper.eq("create_by", username);
            return;
        }
        wrapper.and(w -> ((QueryWrapper<Object>) w).likeRight("sys_org_code", prefix).or().eq("create_by", username));
    }
}
