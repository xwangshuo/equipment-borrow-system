import { h } from 'vue';
import { BasicColumn } from '/@/components/Table';
import { FormSchema } from '/@/components/Table';
import {
  applyInfo,
  formatDateTime,
  loadApplyOptions,
  loadUserOptions,
  renderStatus,
} from '../equipment/equipmentLookup';

const READ_STATUS: Record<string, { label: string; tone: 'blue' | 'gray' }> = {
  '0': { label: '未读', tone: 'blue' },
  '1': { label: '已读', tone: 'gray' },
};

export const readStatusOptions = Object.keys(READ_STATUS).map((key) => ({
  label: READ_STATUS[key].label,
  value: key,
}));

//列表数据
export const columns: BasicColumn[] = [
  {
    title: '通知标题',
    align: 'left',
    dataIndex: 'title',
    width: 190,
    ellipsis: true,
    customRender: ({ text, record }) => {
      const applyNo = applyInfo(record.applyId)?.applyNo;
      return h('span', { title: applyNo ? `关联借用单：${applyNo}` : text }, text);
    },
  },
  { title: '通知内容', align: 'left', dataIndex: 'content', width: 200, ellipsis: true },
  {
    title: '阅读状态',
    align: 'center',
    dataIndex: 'isRead',
    width: 85,
    customRender: ({ text }) => {
      const item = READ_STATUS[String(text)] || { label: '未知', tone: 'gray' as const };
      return renderStatus(item.label, item.tone);
    },
  },
  {
    title: '发送时间',
    align: 'center',
    dataIndex: 'createTime',
    width: 140,
    customRender: ({ text }) => formatDateTime(text),
  },
];

//查询数据
export const searchFormSchema: FormSchema[] = [
  { label: '通知标题', field: 'title', component: 'Input', colProps: { span: 8 } },
  {
    label: '阅读状态',
    field: 'isRead',
    component: 'Select',
    componentProps: { options: readStatusOptions, allowClear: true, placeholder: '全部状态' },
    colProps: { span: 8 },
  },
];

//表单数据
export const formSchema: FormSchema[] = [
  {
    label: '通知标题',
    field: 'title',
    component: 'Input',
    componentProps: { maxlength: 100, showCount: true },
    dynamicRules: () => [{ required: true, message: '请输入通知标题' }],
  },
  {
    label: '通知内容',
    field: 'content',
    component: 'InputTextArea',
    componentProps: { rows: 4, maxlength: 500, showCount: true },
    dynamicRules: () => [{ required: true, message: '请输入通知内容' }],
  },
  {
    label: '关联借用单',
    field: 'applyId',
    component: 'ApiSelect',
    componentProps: {
      api: loadApplyOptions,
      showSearch: true,
      allowClear: true,
      placeholder: '可不关联，作为系统公告发送',
      getPopupContainer: (node: any) => document.body,
    },
  },
  {
    label: '接收人',
    field: 'userId',
    component: 'ApiSelect',
    componentProps: {
      api: loadUserOptions,
      showSearch: true,
      allowClear: true,
      placeholder: '不选则发送给全体用户',
      getPopupContainer: (node: any) => document.body,
    },
  },
  {
    label: '阅读状态',
    field: 'isRead',
    component: 'Select',
    defaultValue: '0',
    componentProps: { options: readStatusOptions },
  },
  { label: '', field: 'id', component: 'Input', show: false },
];

// 高级查询数据
export const superQuerySchema = {
  title: { title: '通知标题', order: 0, view: 'text', type: 'string' },
  content: { title: '通知内容', order: 1, view: 'text', type: 'string' },
  applyId: { title: '关联借用单', order: 2, view: 'text', type: 'string' },
  userId: { title: '接收人', order: 3, view: 'text', type: 'string' },
  isRead: { title: '阅读状态', order: 4, view: 'text', type: 'string' },
};

/**
* 流程表单调用这个方法获取formSchema
* @param param
*/
export function getBpmFormSchema(_formData): FormSchema[] {
  return formSchema;
}
