import { h } from 'vue';
import { BasicColumn } from '/@/components/Table';
import {FormSchema} from '/@/components/Table';
import { list as listEquipment } from '../eqequipment/EqEquipment.api';
import { renderStatus } from '../equipment/equipmentLookup';
import { applyStatusMeta } from '../equipment/applyStatus';

//列表数据
export const columns: BasicColumn[] = [
  { title: '申请单号', align: 'left', dataIndex: 'applyNo', width: 170 },
  { title: '申请人', align: 'center', dataIndex: 'applicantName', width: 100 },
  { title: '设备', align: 'left', dataIndex: 'equipmentName', width: 150 },
  // 状态紧跟设备：窄屏表格横向滚动时，状态是判断进度最关键的一列，不能压在操作列后面
  {
    title: '状态',
    align: 'center',
    dataIndex: 'status',
    width: 120,
    customRender: ({ text }) => {
      const item = applyStatusMeta(text);
      return renderStatus(item.label, item.tone);
    },
  },
  { title: '数量', align: 'center', dataIndex: 'num', width: 70 },
  {
    title: '借用时段',
    align: 'left',
    dataIndex: 'startTime',
    width: 180,
    customRender: ({ record }) => {
      const start = String(record.startTime || '').replace('T', ' ');
      const end = String(record.endTime || '').replace('T', ' ');
      const startYear = start.slice(0, 4);
      const endYear = end.slice(0, 4);
      const showYear = !!start && !!end && startYear !== endYear;
      const fmt = (v: string) => {
        if (!v) return '—';
        const datePart = v.slice(0, 10);
        const timePart = v.slice(11, 16);
        const [y, m, d] = datePart.split('-');
        return showYear ? `${y}-${m}-${d} ${timePart}` : `${m}-${d} ${timePart}`;
      };
      return h('span', { class: 'eq-range' }, `${fmt(start)} → ${fmt(end)}`);
    },
  },
  { title: '用途', align: 'left', dataIndex: 'purpose', width: 180, ellipsis: true, defaultHidden: true },
  { title: '担保人', align: 'center', dataIndex: 'guarantorName', width: 100, defaultHidden: true },
  { title: '担保人手机号', align: 'center', dataIndex: 'guarantorPhone', width: 130, defaultHidden: true },
  { title: '担保人单位', align: 'left', dataIndex: 'guarantorDept', width: 150, ellipsis: true, defaultHidden: true },
  { title: '审批人', align: 'center', dataIndex: 'approver', width: 100, defaultHidden: true },
  { title: '审批意见', align: 'left', dataIndex: 'approveRemark', width: 180, ellipsis: true, defaultHidden: true },
];

//查询数据
// 注：状态筛选统一由页头胶囊控制，这里不再放状态下拉，避免两个入口互相覆盖
export const searchFormSchema: FormSchema[] = [
  { label: '申请单号', field: 'applyNo', component: 'Input', colProps: { span: 8 } },
  { label: '申请人', field: 'applicantName', component: 'Input', colProps: { span: 8 } },
  { label: '设备名称', field: 'equipmentName', component: 'Input', colProps: { span: 8 } },
];

const loadEquipment = async () => {
  const res: any = await listEquipment({ pageSize: 100, status: '1' });
  const records = res?.records || [];
  return records.map((item: any) => ({
    label: `${item.equipmentName}（可借 ${item.availableNum}）`,
    value: item.id,
  }));
};

//表单数据
export const formSchema: FormSchema[] = [
  {
    label: '借用设备',
    field: 'equipmentId',
    component: 'ApiSelect',
    componentProps: {
      api: loadEquipment,
      showSearch: true,
      placeholder: '请选择要借用的设备',
      getPopupContainer: (node: any) => document.body,
    },
    dynamicRules: () => [{ required: true, message: '请选择设备' }],
  },
  {
    label: '借用数量',
    field: 'num',
    component: 'InputNumber',
    defaultValue: 1,
    componentProps: { min: 1, style: { width: '100%' } },
    dynamicRules: () => [{ required: true, message: '请输入借用数量' }],
  },
  {
    label: '借用开始时间',
    field: 'startTime',
    component: 'DatePicker',
    componentProps: {
      showTime: true,
      valueFormat: 'YYYY-MM-DD HH:mm:ss',
      style: { width: '100%' },
    },
    dynamicRules: () => [{ required: true, message: '请选择借用开始时间' }],
  },
  {
    label: '借用结束时间',
    field: 'endTime',
    component: 'DatePicker',
    componentProps: {
      showTime: true,
      valueFormat: 'YYYY-MM-DD HH:mm:ss',
      style: { width: '100%' },
    },
    dynamicRules: () => [{ required: true, message: '请选择借用结束时间' }],
  },
  {
    label: '用途说明',
    field: 'purpose',
    component: 'InputTextArea',
    componentProps: { rows: 3, maxlength: 500, showCount: true },
    dynamicRules: () => [{ required: true, message: '请填写用途，审批时要用' }],
  },
  {
    label: '担保人姓名',
    field: 'guarantorName',
    component: 'Input',
    componentProps: { placeholder: '校外人员/校友必填，须为校内教职工', maxlength: 50 },
    helpMessage: '学生、研究生、教师、科研人员可留空；校外人员/校友借用必须填写校内担保人。',
  },
  {
    label: '担保人手机号',
    field: 'guarantorPhone',
    component: 'Input',
    componentProps: { placeholder: '校外人员/校友必填', maxlength: 11 },
    dynamicRules: ({ values }) => {
      if (!values.guarantorPhone) return [];
      return [{ pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号' }];
    },
  },
  {
    label: '担保人单位',
    field: 'guarantorDept',
    component: 'Input',
    componentProps: { placeholder: '如：计算机学院 网络工程系', maxlength: 100 },
  },
  // 主键隐藏字段
  { label: '', field: 'id', component: 'Input', show: false },
];

// 高级查询数据（状态筛选统一由页头胶囊控制）
export const superQuerySchema = {
  applyNo: { title: '申请单号', order: 0, view: 'text', type: 'string' },
  applicantName: { title: '申请人', order: 1, view: 'text', type: 'string' },
  equipmentName: { title: '设备名称', order: 2, view: 'text', type: 'string' },
  num: { title: '借用数量', order: 3, view: 'number', type: 'number' },
  startTime: { title: '借用开始时间', order: 4, view: 'datetime', type: 'string' },
  endTime: { title: '借用结束时间', order: 5, view: 'datetime', type: 'string' },
};

/**
* 流程表单调用这个方法获取formSchema
* @param param
*/
export function getBpmFormSchema(_formData): FormSchema[]{
  return formSchema;
}
