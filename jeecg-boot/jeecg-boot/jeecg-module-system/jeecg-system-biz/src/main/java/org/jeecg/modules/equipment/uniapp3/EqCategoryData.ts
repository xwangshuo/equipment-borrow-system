import { render } from '@/common/renderUtils';
//列表数据
export const columns = [
    {
    title: '分类名称',
    align:"center",
    dataIndex: 'categoryName'
   },
   {
    title: '分类编码',
    align:"center",
    dataIndex: 'categoryCode'
   },
   {
    title: '排序号',
    align:"center",
    dataIndex: 'sortNo'
   },
   {
    title: '备注',
    align:"center",
    dataIndex: 'remark'
   },
];