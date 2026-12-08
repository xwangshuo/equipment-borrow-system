import { BasicColumn } from '/@/components/Table';
import { FormSchema } from '/@/components/Table';

//列表数据
export const columns: BasicColumn[] = [
  { title: '分类名称', align: 'left', dataIndex: 'categoryName', width: 180 },
  { title: '编码', align: 'center', dataIndex: 'categoryCode', width: 140 },
  { title: '排序', align: 'center', dataIndex: 'sortNo', width: 90 },
  { title: '备注', align: 'left', dataIndex: 'remark', ellipsis: true },
];

//查询数据
export const searchFormSchema: FormSchema[] = [
  { label: '分类名称', field: 'categoryName', component: 'Input', colProps: { span: 8 } },
  { label: '分类编码', field: 'categoryCode', component: 'Input', colProps: { span: 8 } },
];

//表单数据
export const formSchema: FormSchema[] = [
  {
    label: '分类名称',
    field: 'categoryName',
    component: 'Input',
    componentProps: { placeholder: '如 计算机类' },
    dynamicRules: () => [{ required: true, message: '请输入分类名称' }],
  },
  {
    label: '分类编码',
    field: 'categoryCode',
    component: 'Input',
    componentProps: { placeholder: '如 COMP' },
    dynamicRules: () => [{ required: true, message: '请输入分类编码' }],
  },
  {
    label: '排序号',
    field: 'sortNo',
    component: 'InputNumber',
    defaultValue: 1,
    componentProps: { min: 1, style: { width: '100%' } },
  },
  {
    label: '备注',
    field: 'remark',
    component: 'InputTextArea',
    componentProps: { rows: 3, maxlength: 200, showCount: true },
  },
  { label: '', field: 'id', component: 'Input', show: false },
];

// 高级查询数据
export const superQuerySchema = {
  categoryName: { title: '分类名称', order: 0, view: 'text', type: 'string' },
  categoryCode: { title: '分类编码', order: 1, view: 'text', type: 'string' },
  sortNo: { title: '排序号', order: 2, view: 'number', type: 'number' },
  remark: { title: '备注', order: 3, view: 'text', type: 'string' },
};

/**
* 流程表单调用这个方法获取formSchema
* @param param
*/
export function getBpmFormSchema(_formData): FormSchema[] {
  return formSchema;
}
