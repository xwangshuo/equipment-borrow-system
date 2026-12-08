import { render } from '@/common/renderUtils';
//列表数据
export const columns = [
    {
    title: '申请ID',
    align:"center",
    dataIndex: 'applyId'
   },
   {
    title: '设备ID',
    align:"center",
    dataIndex: 'equipmentId'
   },
   {
    title: '实际借出时间',
    align:"center",
    dataIndex: 'borrowTime'
   },
   {
    title: '实际归还时间',
    align:"center",
    dataIndex: 'returnTime'
   },
   {
    title: '是否超期(0否 1是)',
    align:"center",
    dataIndex: 'isOverdue'
   },
   {
    title: '损坏说明',
    align:"center",
    dataIndex: 'damageDesc'
   },
   {
    title: '经办人',
    align:"center",
    dataIndex: 'operator'
   },
];