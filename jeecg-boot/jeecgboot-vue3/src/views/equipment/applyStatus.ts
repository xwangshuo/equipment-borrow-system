import type { StatusTone } from './equipmentLookup';

/**
 * 借用申请状态字典（单一来源）
 * 与后端 EqApplyServiceImpl 的状态机保持一致：0待审批 1已通过 2已驳回 3已借出
 * 4已归还 5已超期 6待二级审批 7已取消。
 * 申请列表、运营首页、导出与筛选都从这里取，避免“后端加了状态、前端还是旧映射”。
 */
export const APPLY_STATUS: Record<string, { label: string; tone: StatusTone }> = {
  '0': { label: '待审批', tone: 'orange' },
  '1': { label: '已通过', tone: 'green' },
  '2': { label: '已驳回', tone: 'red' },
  '3': { label: '已借出', tone: 'blue' },
  '4': { label: '已归还', tone: 'gray' },
  '5': { label: '已超期', tone: 'red' },
  '6': { label: '待二级审批', tone: 'orange' },
  '7': { label: '已取消', tone: 'gray' },
};

export function applyStatusMeta(status?: string | number) {
  return APPLY_STATUS[String(status ?? '')] || { label: '—', tone: 'gray' as StatusTone };
}

/** 审批/归还等入口的动作文案，仅用于首页待处理列表 */
export function applyActionLabel(status?: string | number) {
  const map: Record<string, string> = { '0': '审批', '6': '二级审批', '3': '归还', '5': '催还' };
  return map[String(status ?? '')] || '详情';
}
