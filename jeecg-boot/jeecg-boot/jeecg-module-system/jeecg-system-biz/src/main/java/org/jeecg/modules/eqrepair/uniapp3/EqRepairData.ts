import { render } from '@/common/renderUtils';
//列表数据
export const columns = [
    {
    title: '设备ID',
    align:"center",
    dataIndex: 'equipmentId'
   },
   {
    title: '维修日期',
    align:"center",
    dataIndex: 'repairDate',
   },
   {
    title: '故障描述',
    align:"center",
    dataIndex: 'faultDesc'
   },
   {
    title: '维修费用',
    align:"center",
    dataIndex: 'cost'
   },
   {
    title: '状态(0维修中 1已完成)',
    align:"center",
    dataIndex: 'status'
   },
   {
    title: '维修人',
    align:"center",
    dataIndex: 'handler'
   },
   {
    title: '完成时间',
    align:"center",
    dataIndex: 'finishTime'
   },
];