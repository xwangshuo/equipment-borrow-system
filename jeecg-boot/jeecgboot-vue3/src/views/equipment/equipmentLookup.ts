import { h, reactive } from 'vue';
import { defHttp } from '/@/utils/http/axios';
import { list as listCategory } from './EqCategory.api';
import { list as listEquipment } from '../eqequipment/EqEquipment.api';
import { list as listApply } from '../eqapply/EqApply.api';

/** 业务字典：状态颜色统一在这里维护，页面只负责传 label 与 tone */
export type StatusTone = 'blue' | 'green' | 'orange' | 'red' | 'gray' | 'purple';

export function renderStatus(label: string, tone: StatusTone = 'gray') {
  return h(
    'span',
    { class: ['eq-status', `eq-status--${tone}`] },
    [h('i', { class: 'eq-status__dot' }), label]
  );
}

export function formatDateTime(value?: string) {
  if (!value) return '—';
  return String(value).replace('T', ' ').slice(0, 16);
}

export function formatDate(value?: string) {
  if (!value) return '—';
  return String(value).slice(0, 10);
}

// ---------- 分类 ----------
export const categoryNameMap = reactive<Record<string, string>>({});
let categoryLoaded = false;
let categoryLoading: Promise<void> | null = null;

export async function ensureCategories() {
  if (categoryLoaded) return;
  if (categoryLoading) return categoryLoading;
  categoryLoading = (async () => {
    try {
      const res: any = await listCategory({ pageNo: 1, pageSize: 500 });
      (res?.records || []).forEach((item: any) => {
        categoryNameMap[item.id] = item.categoryName;
      });
    } catch {
      // 权限不足时保持空映射，页面回退为占位符
    } finally {
      categoryLoaded = true;
      categoryLoading = null;
    }
  })();
  return categoryLoading;
}

export function categoryName(id?: string) {
  if (!id) return '—';
  ensureCategories();
  return categoryNameMap[id] || '—';
}

/** 分类增删改后调用：否则首页/台账/下拉里一直用旧分类名 */
export function invalidateCategories() {
  categoryLoaded = false;
  categoryLoading = null;
  Object.keys(categoryNameMap).forEach((k) => delete categoryNameMap[k]);
}

export async function loadCategoryOptions() {
  await ensureCategories();
  return Object.keys(categoryNameMap).map((id) => ({ label: categoryNameMap[id], value: id }));
}

// ---------- 设备 ----------
export const equipmentInfoMap = reactive<Record<string, { name: string; code: string }>>({});
let equipmentLoaded = false;
let equipmentLoading: Promise<void> | null = null;

export async function ensureEquipments() {
  if (equipmentLoaded) return;
  if (equipmentLoading) return equipmentLoading;
  equipmentLoading = (async () => {
    try {
      const res: any = await listEquipment({ pageNo: 1, pageSize: 500 });
      (res?.records || []).forEach((item: any) => {
        equipmentInfoMap[item.id] = { name: item.equipmentName, code: item.equipmentCode };
      });
    } catch {
      // 忽略权限不足，表格显示占位符
    } finally {
      equipmentLoaded = true;
      equipmentLoading = null;
    }
  })();
  return equipmentLoading;
}

export function equipmentName(id?: string) {
  if (!id) return '—';
  ensureEquipments();
  return equipmentInfoMap[id]?.name || '—';
}

/**
 * 设备增删改后调用。原实现只加载一次，新增设备后维修记录会显示“—”，
 * 维修/借还页的下拉里也选不到这台新设备。
 */
export function invalidateEquipments() {
  equipmentLoaded = false;
  equipmentLoading = null;
  Object.keys(equipmentInfoMap).forEach((k) => delete equipmentInfoMap[k]);
}

export async function loadEquipmentOptions() {
  await ensureEquipments();
  return Object.keys(equipmentInfoMap).map((id) => {
    const item = equipmentInfoMap[id];
    return { label: `${item.name}（${item.code}）`, value: id };
  });
}

// ---------- 借用申请 ----------
export const applyInfoMap = reactive<
  Record<string, { applyNo: string; applicantName: string; equipmentName: string; num: number }>
>({});
let applyLoaded = false;
let applyLoading: Promise<void> | null = null;

export async function ensureApplies() {
  if (applyLoaded) return;
  if (applyLoading) return applyLoading;
  applyLoading = (async () => {
    try {
      const res: any = await listApply({ pageNo: 1, pageSize: 1000 });
      (res?.records || []).forEach((item: any) => {
        applyInfoMap[item.id] = {
          applyNo: item.applyNo,
          applicantName: item.applicantName,
          equipmentName: item.equipmentName,
          num: item.num,
        };
      });
    } catch {
      // 学生账号只能看到自己的申请，查不到时显示占位符即可
    } finally {
      applyLoaded = true;
      applyLoading = null;
    }
  })();
  return applyLoading;
}

export function applyInfo(id?: string) {
  if (!id) return null;
  ensureApplies();
  return applyInfoMap[id] || null;
}

/** 新提交申请后调用：否则借还记录/通知里新单号显示“—” */
export function invalidateApplies() {
  applyLoaded = false;
  applyLoading = null;
  Object.keys(applyInfoMap).forEach((k) => delete applyInfoMap[k]);
}

export async function loadApplyOptions() {
  await ensureApplies();
  return Object.keys(applyInfoMap).map((id) => {
    const item = applyInfoMap[id];
    return {
      label: `${item.applyNo}｜${item.applicantName}｜${item.equipmentName}`,
      value: id,
    };
  });
}

// ---------- 用户 ----------
export const userNameMap = reactive<Record<string, string>>({});
let userLoaded = false;
let userLoading: Promise<void> | null = null;

export async function ensureUsers() {
  if (userLoaded) return;
  if (userLoading) return userLoading;
  userLoading = (async () => {
    try {
      const res: any = await defHttp.get(
        { url: '/sys/user/list', params: { pageNo: 1, pageSize: 500 } },
        { errorMessageMode: 'none' }
      );
      (res?.records || []).forEach((item: any) => {
        userNameMap[item.id] = item.realname || item.username;
      });
    } catch {
      // 非管理员可能没有用户列表权限，静默回退
    } finally {
      userLoaded = true;
      userLoading = null;
    }
  })();
  return userLoading;
}

export function userName(id?: string) {
  if (!id) return '全体用户';
  ensureUsers();
  return userNameMap[id] || '—';
}

export async function loadUserOptions() {
  await ensureUsers();
  return Object.keys(userNameMap).map((id) => ({ label: userNameMap[id], value: id }));
}
