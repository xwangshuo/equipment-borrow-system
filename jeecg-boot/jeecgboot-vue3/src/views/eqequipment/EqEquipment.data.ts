import { h } from 'vue';
import { BasicColumn } from '/@/components/Table';
import { FormSchema } from '/@/components/Table';
import { categoryName, loadCategoryOptions, renderStatus } from '../equipment/equipmentLookup';

const EQUIPMENT_STATUS: Record<string, { label: string; tone: 'green' | 'orange' | 'gray' | 'red' }> = {
  '1': { label: '正常', tone: 'green' },
  '2': { label: '维修中', tone: 'orange' },
  '3': { label: '停用', tone: 'gray' },
  '4': { label: '报废', tone: 'red' },
};

export const equipmentStatusOptions = Object.keys(EQUIPMENT_STATUS).map((key) => ({
  label: EQUIPMENT_STATUS[key].label,
  value: key,
}));

//列表数据
export const columns: BasicColumn[] = [
  { title: '设备编号', align: 'center', dataIndex: 'equipmentCode', width: 120 },
  {
    title: '设备名称',
    align: 'left',
    dataIndex: 'equipmentName',
    width: 190,
    customRender: ({ record }) =>
      h('div', { class: 'eq-equip-name' }, [
        h('b', { class: 'eq-equip-name__title' }, record.equipmentName || '—'),
        record.model ? h('small', { class: 'eq-equip-name__sub' }, record.model) : null,
      ]),
  },
  {
    title: '所属分类',
    align: 'center',
    dataIndex: 'categoryId',
    width: 110,
    customRender: ({ record }) => categoryName(record.categoryId),
  },
  {
    title: '状态',
    align: 'center',
    dataIndex: 'status',
    width: 100,
    customRender: ({ text }) => {
      const item = EQUIPMENT_STATUS[String(text)] || { label: '未知', tone: 'gray' as const };
      return renderStatus(item.label, item.tone);
    },
  },
  {
    title: '可借 / 总数',
    align: 'left',
    dataIndex: 'availableNum',
    width: 170,
    customRender: ({ record }) => {
      const available = Number(record.availableNum || 0);
      const total = Number(record.totalNum || 0);
      const ratio = total > 0 ? Math.min(100, Math.round((available / total) * 100)) : 0;
      const barColor = String(record.status) === '2' ? '#C2760A' : available === 0 ? '#8A9199' : '#1E8E5A';
      return h('div', { class: 'eq-stock' }, [
        h('span', { class: 'eq-stock__num' }, `${available} / ${total}`),
        h('span', { class: 'eq-stock__bar' }, [
          h('i', { class: 'eq-stock__fill', style: { width: `${ratio}%`, background: barColor } }),
        ]),
      ]);
    },
  },
  { title: '存放位置', align: 'left', dataIndex: 'location', width: 140, ellipsis: true },
  { title: '型号', align: 'left', dataIndex: 'model', width: 150, ellipsis: true, defaultHidden: true },
  { title: '规格', align: 'left', dataIndex: 'spec', width: 130, ellipsis: true, defaultHidden: true },
  {
    title: '购置日期',
    align: 'center',
    dataIndex: 'purchaseDate',
    width: 110,
    defaultHidden: true,
    customRender: ({ text }) => (text ? String(text).slice(0, 10) : '—'),
  },
  { title: '保管人', align: 'center', dataIndex: 'keeper', width: 90, defaultHidden: true },
  {
    title: '设备图片',
    align: 'center',
    dataIndex: 'imageUrl',
    width: 90,
    defaultHidden: true,
    customRender: ({ text }) => {
      if (!text) return '—';
      return h('img', {
        src: text,
        style: 'width:48px;height:34px;object-fit:cover;border-radius:6px;border:1px solid #e6ecf5;',
      });
    },
  },
  { title: '备注', align: 'left', dataIndex: 'remark', width: 160, ellipsis: true, defaultHidden: true },
];

//查询数据
export const searchFormSchema: FormSchema[] = [
  { label: '设备编号', field: 'equipmentCode', component: 'Input', colProps: { span: 6 } },
  { label: '设备名称', field: 'equipmentName', component: 'Input', colProps: { span: 6 } },
  {
    label: '所属分类',
    field: 'categoryId',
    component: 'ApiSelect',
    componentProps: {
      api: loadCategoryOptions,
      showSearch: true,
      allowClear: true,
      placeholder: '全部分类',
      getPopupContainer: (node: any) => document.body,
    },
    colProps: { span: 6 },
  },
  {
    label: '状态',
    field: 'status',
    component: 'Select',
    componentProps: { options: equipmentStatusOptions, allowClear: true, placeholder: '全部状态' },
    colProps: { span: 6 },
  },
];

//表单数据
export const formSchema: FormSchema[] = [
  {
    label: '设备编号',
    field: 'equipmentCode',
    component: 'Input',
    dynamicRules: () => [{ required: true, message: '请输入设备编号' }],
  },
  {
    label: '设备名称',
    field: 'equipmentName',
    component: 'Input',
    dynamicRules: () => [{ required: true, message: '请输入设备名称' }],
  },
  {
    label: '所属分类',
    field: 'categoryId',
    component: 'ApiSelect',
    componentProps: {
      api: loadCategoryOptions,
      showSearch: true,
      placeholder: '请选择设备分类',
      getPopupContainer: (node: any) => document.body,
    },
    dynamicRules: () => [{ required: true, message: '请选择设备分类' }],
  },
  {
    label: '型号',
    field: 'model',
    component: 'Input',
    componentProps: { placeholder: '如 ThinkCentre M720' },
  },
  { label: '规格', field: 'spec', component: 'Input' },
  {
    label: '存放位置',
    field: 'location',
    component: 'Input',
    componentProps: { placeholder: '如 实验楼 A301' },
  },
  {
    label: '总数量',
    field: 'totalNum',
    component: 'InputNumber',
    defaultValue: 1,
    componentProps: { min: 1, style: { width: '100%' } },
    dynamicRules: () => [{ required: true, message: '请输入总数量' }],
  },
  {
    label: '状态',
    field: 'status',
    component: 'Select',
    defaultValue: '1',
    componentProps: { options: equipmentStatusOptions },
    dynamicRules: () => [{ required: true, message: '请选择设备状态' }],
  },
  {
    label: '购置日期',
    field: 'purchaseDate',
    component: 'DatePicker',
    componentProps: { valueFormat: 'YYYY-MM-DD', style: { width: '100%' } },
  },
  { label: '保管人', field: 'keeper', component: 'Input' },
  {
    label: '设备图片',
    field: 'imageUrl',
    component: 'Input',
    componentProps: { placeholder: '图片地址，可留空' },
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
  equipmentCode: { title: '设备编号', order: 0, view: 'text', type: 'string' },
  equipmentName: { title: '设备名称', order: 1, view: 'text', type: 'string' },
  categoryId: { title: '所属分类', order: 2, view: 'text', type: 'string' },
  model: { title: '型号', order: 3, view: 'text', type: 'string' },
  spec: { title: '规格', order: 4, view: 'text', type: 'string' },
  location: { title: '存放位置', order: 5, view: 'text', type: 'string' },
  totalNum: { title: '总数量', order: 6, view: 'number', type: 'number' },
  availableNum: { title: '可借数量', order: 7, view: 'number', type: 'number' },
  status: { title: '状态', order: 8, view: 'text', type: 'string' },
  keeper: { title: '保管人', order: 9, view: 'text', type: 'string' },
};

/**
* 流程表单调用这个方法获取formSchema
* @param param
*/
export function getBpmFormSchema(_formData): FormSchema[] {
  return formSchema;
}
