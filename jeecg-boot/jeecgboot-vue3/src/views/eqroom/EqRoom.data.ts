import { BasicColumn } from '/@/components/Table';
import { FormSchema } from '/@/components/Table';

export const ROOM_TYPE: Record<string, string> = { '1': '实验室', '2': '机房', '3': '会议室', '4': '研讨室' };
export const ROOM_STATUS: Record<string, string> = { '1': '开放', '2': '停用', '3': '维护中' };

//列表数据
export const columns: BasicColumn[] = [
  { title: '场地编号', align: 'left', dataIndex: 'roomCode', width: 130 },
  { title: '场地名称', align: 'left', dataIndex: 'roomName', width: 200 },
  {
    title: '类型',
    align: 'center',
    dataIndex: 'roomType',
    width: 100,
    customRender: ({ text }) => ROOM_TYPE[text] || text,
  },
  {
    title: '位置',
    align: 'left',
    dataIndex: 'building',
    width: 160,
    customRender: ({ record }) => [record.building, record.floorNo].filter(Boolean).join(' ') || '-',
  },
  { title: '容量', align: 'center', dataIndex: 'capacity', width: 90 },
  {
    title: '开放时段',
    align: 'center',
    dataIndex: 'openStart',
    width: 130,
    customRender: ({ record }) => `${record.openStart || '08:00'} - ${record.openEnd || '22:00'}`,
  },
  {
    title: '状态',
    align: 'center',
    dataIndex: 'status',
    width: 100,
    customRender: ({ text }) => ROOM_STATUS[text] || text,
  },
  { title: '负责人', align: 'center', dataIndex: 'manager', width: 110 },
  { title: '配套设施', align: 'left', dataIndex: 'facilityDesc', ellipsis: true },
];

//查询数据
export const searchFormSchema: FormSchema[] = [
  { label: '场地编号', field: 'roomCode', component: 'Input', colProps: { span: 8 } },
  { label: '场地名称', field: 'roomName', component: 'Input', colProps: { span: 8 } },
  {
    label: '状态',
    field: 'status',
    component: 'Select',
    componentProps: {
      options: Object.entries(ROOM_STATUS).map(([value, label]) => ({ label, value })),
    },
    colProps: { span: 8 },
  },
];

//表单数据
export const formSchema: FormSchema[] = [
  { label: '场地编号', field: 'roomCode', component: 'Input', required: true, componentProps: { placeholder: '如 CD-A301' } },
  { label: '场地名称', field: 'roomName', component: 'Input', required: true, componentProps: { placeholder: '如 计算机实验室 A301' } },
  {
    label: '场地类型',
    field: 'roomType',
    component: 'Select',
    defaultValue: '1',
    componentProps: { options: Object.entries(ROOM_TYPE).map(([value, label]) => ({ label, value })) },
  },
  { label: '所在楼栋', field: 'building', component: 'Input', componentProps: { placeholder: '如 实验楼' } },
  { label: '楼层', field: 'floorNo', component: 'Input', componentProps: { placeholder: '如 3' } },
  { label: '容纳人数', field: 'capacity', component: 'InputNumber', defaultValue: 30, componentProps: { min: 0, style: { width: '100%' } } },
  { label: '开放开始', field: 'openStart', component: 'Input', defaultValue: '08:00', componentProps: { placeholder: 'HH:mm' } },
  { label: '开放结束', field: 'openEnd', component: 'Input', defaultValue: '22:00', componentProps: { placeholder: 'HH:mm' } },
  {
    label: '状态',
    field: 'status',
    component: 'Select',
    defaultValue: '1',
    componentProps: { options: Object.entries(ROOM_STATUS).map(([value, label]) => ({ label, value })) },
  },
  { label: '负责人', field: 'manager', component: 'Input' },
  { label: '负责人电话', field: 'managerPhone', component: 'Input' },
  {
    label: '配套设施',
    field: 'facilityDesc',
    component: 'InputTextArea',
    componentProps: { rows: 3, maxlength: 500, showCount: true },
  },
  { label: '备注', field: 'remark', component: 'InputTextArea', componentProps: { rows: 2, maxlength: 200 } },
  { label: '', field: 'id', component: 'Input', show: false },
];

// 高级查询数据
export const superQuerySchema = {
  roomCode: { title: '场地编号', order: 0, view: 'text', type: 'string' },
  roomName: { title: '场地名称', order: 1, view: 'text', type: 'string' },
  status: { title: '状态', order: 2, view: 'text', type: 'string' },
};
