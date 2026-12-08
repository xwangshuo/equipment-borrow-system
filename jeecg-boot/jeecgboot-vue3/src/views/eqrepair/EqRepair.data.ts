import { BasicColumn } from '/@/components/Table';
import { FormSchema } from '/@/components/Table';
import {
  equipmentName,
  formatDateTime,
  loadEquipmentOptions,
  renderStatus,
} from '../equipment/equipmentLookup';
import type { StatusTone } from '../equipment/equipmentLookup';

/**
 * 维修状态：与后端 EqRepairController 保持一致
 * 0 待维修（未派单显示“待派单”，派单后显示“维修中”）
 * 1 已完工待验收
 * 2 已验收
 */
const REPAIR_STATUS: Record<string, { label: string; tone: StatusTone }> = {
  '0': { label: '待派单', tone: 'orange' },
  '1': { label: '已完工待验收', tone: 'blue' },
  '2': { label: '已验收', tone: 'green' },
};

/** 0 状态按是否已派单细分文案，避免“还没派单也叫维修中” */
export function repairStatusLabel(status?: string, handler?: string) {
  if (String(status) === '0' && handler) return '维修中';
  return (REPAIR_STATUS[String(status)] || { label: '—' }).label;
}

export const repairStatusOptions = [
  { label: '待派单 / 维修中', value: '0' },
  { label: '已完工待验收', value: '1' },
  { label: '已验收', value: '2' },
];

//列表数据
export const columns: BasicColumn[] = [
  {
    title: '设备名称',
    align: 'left',
    dataIndex: 'equipmentId',
    width: 170,
    customRender: ({ record }) => equipmentName(record.equipmentId),
  },
  // 状态紧跟在设备后面：窄屏时不会被固定的操作列压住，长文案（已完工待验收）也能完整显示
  {
    title: '状态',
    align: 'center',
    dataIndex: 'status',
    width: 130,
    customRender: ({ text, record }) => {
      const label = repairStatusLabel(text, record.handler);
      const tone = REPAIR_STATUS[String(text)]?.tone || 'gray';
      return renderStatus(label, tone);
    },
  },
  { title: '故障描述', align: 'left', dataIndex: 'faultDesc', width: 180, ellipsis: true },
  {
    title: '维修日期',
    align: 'center',
    dataIndex: 'repairDate',
    width: 110,
    customRender: ({ text }) => (text ? String(text).slice(0, 10) : '—'),
  },
  {
    title: '费用',
    align: 'right',
    dataIndex: 'cost',
    width: 90,
    customRender: ({ text }) => (text === null || text === undefined || text === '' ? '—' : `¥ ${Number(text).toFixed(2)}`),
  },
  { title: '维修人', align: 'center', dataIndex: 'handler', width: 100 },
  {
    title: '完成时间',
    align: 'center',
    dataIndex: 'finishTime',
    width: 150,
    defaultHidden: true,
    customRender: ({ text }) => formatDateTime(text),
  },
];

//查询数据
export const searchFormSchema: FormSchema[] = [
  {
    label: '维修设备',
    field: 'equipmentId',
    component: 'ApiSelect',
    componentProps: {
      api: loadEquipmentOptions,
      showSearch: true,
      allowClear: true,
      placeholder: '全部设备',
      getPopupContainer: (node: any) => document.body,
    },
    colProps: { span: 8 },
  },
  {
    label: '状态',
    field: 'status',
    component: 'Select',
    componentProps: { options: repairStatusOptions, allowClear: true, placeholder: '全部状态' },
    colProps: { span: 8 },
  },
];

//表单数据
export const formSchema: FormSchema[] = [
  {
    label: '维修设备',
    field: 'equipmentId',
    component: 'ApiSelect',
    componentProps: {
      api: loadEquipmentOptions,
      showSearch: true,
      placeholder: '请选择需要维修的设备',
      getPopupContainer: (node: any) => document.body,
    },
    dynamicRules: () => [{ required: true, message: '请选择维修设备' }],
  },
  {
    label: '维修日期',
    field: 'repairDate',
    component: 'DatePicker',
    componentProps: { valueFormat: 'YYYY-MM-DD', style: { width: '100%' } },
    dynamicRules: () => [{ required: true, message: '请选择维修日期' }],
  },
  {
    label: '故障描述',
    field: 'faultDesc',
    component: 'InputTextArea',
    componentProps: { rows: 3, maxlength: 300, showCount: true, placeholder: '请描述故障现象与处理方式' },
    colProps: { span: 24 },
    dynamicRules: () => [{ required: true, message: '请填写故障描述' }],
  },
  {
    label: '维修费用',
    field: 'cost',
    component: 'InputNumber',
    defaultValue: 0,
    componentProps: { min: 0, precision: 2, addonAfter: '元', style: { width: '100%' } },
  },
  {
    label: '状态',
    field: 'status',
    component: 'Select',
    defaultValue: '0',
    // 状态由“完成维修/验收”两个动作推进，表单里只读展示，避免绕过验收直接改成已验收
    componentProps: { options: repairStatusOptions, disabled: true },
  },
  { label: '维修人', field: 'handler', component: 'Input', componentProps: { placeholder: '如 维修技术员' } },
  {
    label: '完成时间',
    field: 'finishTime',
    component: 'DatePicker',
    componentProps: {
      showTime: true,
      valueFormat: 'YYYY-MM-DD HH:mm:ss',
      style: { width: '100%' },
      disabled: true,
    },
  },
  { label: '', field: 'id', component: 'Input', show: false },
];

// 高级查询数据
export const superQuerySchema = {
  equipmentId: { title: '维修设备', order: 0, view: 'text', type: 'string' },
  repairDate: { title: '维修日期', order: 1, view: 'date', type: 'string' },
  faultDesc: { title: '故障描述', order: 2, view: 'text', type: 'string' },
  cost: { title: '维修费用', order: 3, view: 'number', type: 'number' },
  status: { title: '状态', order: 4, view: 'text', type: 'string' },
  handler: { title: '维修人', order: 5, view: 'text', type: 'string' },
  finishTime: { title: '完成时间', order: 6, view: 'datetime', type: 'string' },
};

/**
* 流程表单调用这个方法获取formSchema
* @param param
*/
export function getBpmFormSchema(_formData): FormSchema[] {
  return formSchema;
}
