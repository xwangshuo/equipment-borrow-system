import { BasicColumn } from '/@/components/Table';
import { FormSchema } from '/@/components/Table';
import {
  applyInfo,
  equipmentName,
  formatDateTime,
  loadEquipmentOptions,
  renderStatus,
} from '../equipment/equipmentLookup';

//列表数据
export const columns: BasicColumn[] = [
  {
    title: '借用单号',
    align: 'left',
    dataIndex: 'applyId',
    width: 190,
    customRender: ({ record }) => applyInfo(record.applyId)?.applyNo || '—',
  },
  {
    title: '设备名称',
    align: 'left',
    dataIndex: 'equipmentId',
    width: 170,
    customRender: ({ record }) => equipmentName(record.equipmentId),
  },
  {
    title: '借用人',
    align: 'center',
    dataIndex: 'applicantName',
    width: 100,
    customRender: ({ record }) => applyInfo(record.applyId)?.applicantName || '—',
  },
  {
    title: '借还状态',
    align: 'center',
    dataIndex: 'returnTime',
    width: 120,
    customRender: ({ record }) => {
      const returned = !!record.returnTime;
      const overdue = String(record.isOverdue) === '1';
      if (!returned && overdue) return renderStatus('已超期', 'red');
      if (!returned) return renderStatus('借用中', 'blue');
      if (overdue) return renderStatus('已归还·超期', 'orange');
      return renderStatus('已归还', 'green');
    },
  },
  {
    title: '数量',
    align: 'center',
    dataIndex: 'num',
    width: 70,
    customRender: ({ record }) => applyInfo(record.applyId)?.num ?? '—',
  },
  {
    title: '实际借出时间',
    align: 'center',
    dataIndex: 'borrowTime',
    width: 160,
    customRender: ({ text }) => formatDateTime(text),
  },
  {
    title: '实际归还时间',
    align: 'center',
    dataIndex: 'returnTime',
    width: 160,
    customRender: ({ text }) => formatDateTime(text),
  },
  { title: '经办人', align: 'center', dataIndex: 'operator', width: 100 },
  { title: '损坏说明', align: 'left', dataIndex: 'damageDesc', width: 220, ellipsis: true },
];

//查询数据
export const searchFormSchema: FormSchema[] = [
  {
    label: '设备',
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
  { label: '经办人', field: 'operator', component: 'Input', colProps: { span: 8 } },
  {
    label: '是否超期',
    field: 'isOverdue',
    component: 'Select',
    componentProps: {
      options: [
        { label: '未超期', value: '0' },
        { label: '已超期', value: '1' },
      ],
      allowClear: true,
      placeholder: '全部',
    },
    colProps: { span: 8 },
  },
];

// 保留表单结构以兼容详情弹窗；借还记录由借出/归还业务自动生成，不提供手工新增。
export const formSchema: FormSchema[] = [
  { label: '申请ID', field: 'applyId', component: 'Input' },
  { label: '设备ID', field: 'equipmentId', component: 'Input' },
  { label: '实际借出时间', field: 'borrowTime', component: 'DatePicker' },
  { label: '实际归还时间', field: 'returnTime', component: 'DatePicker' },
  { label: '是否超期', field: 'isOverdue', component: 'Input' },
  { label: '损坏说明', field: 'damageDesc', component: 'Input' },
  { label: '经办人', field: 'operator', component: 'Input' },
  { label: '', field: 'id', component: 'Input', show: false },
];

// 高级查询数据
export const superQuerySchema = {
  applyId: { title: '借用单号', order: 0, view: 'text', type: 'string' },
  equipmentId: { title: '设备', order: 1, view: 'text', type: 'string' },
  borrowTime: { title: '实际借出时间', order: 2, view: 'datetime', type: 'string' },
  returnTime: { title: '实际归还时间', order: 3, view: 'datetime', type: 'string' },
  isOverdue: { title: '是否超期', order: 4, view: 'text', type: 'string' },
  operator: { title: '经办人', order: 5, view: 'text', type: 'string' },
};

/**
* 流程表单调用这个方法获取formSchema
* @param param
*/
export function getBpmFormSchema(_formData): FormSchema[] {
  return formSchema;
}
