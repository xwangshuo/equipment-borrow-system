import { render } from '@/common/renderUtils';
//列表数据
export const columns = [
    {
    title: '设备编号',
    align:"center",
    dataIndex: 'equipmentCode'
   },
   {
    title: '设备名称',
    align:"center",
    dataIndex: 'equipmentName'
   },
   {
    title: '所属分类',
    align:"center",
    dataIndex: 'categoryId'
   },
   {
    title: '型号',
    align:"center",
    dataIndex: 'model'
   },
   {
    title: '规格',
    align:"center",
    dataIndex: 'spec'
   },
   {
    title: '存放位置',
    align:"center",
    dataIndex: 'location'
   },
   {
    title: '总数量',
    align:"center",
    dataIndex: 'totalNum'
   },
   {
    title: '可借数量',
    align:"center",
    dataIndex: 'availableNum'
   },
   {
    title: '状态(字典 equipment_status)',
    align:"center",
    dataIndex: 'status'
   },
   {
    title: '购置日期',
    align:"center",
    dataIndex: 'purchaseDate',
   },
   {
    title: '保管人',
    align:"center",
    dataIndex: 'keeper'
   },
   {
    title: '设备图片',
    align:"center",
    dataIndex: 'imageUrl'
   },
   {
    title: '备注',
    align:"center",
    dataIndex: 'remark'
   },
];