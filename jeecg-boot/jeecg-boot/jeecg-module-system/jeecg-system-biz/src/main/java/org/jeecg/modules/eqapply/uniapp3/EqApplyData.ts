import { render } from '@/common/renderUtils';
//列表数据
export const columns = [
    {
    title: '申请单号',
    align:"center",
    dataIndex: 'applyNo'
   },
   {
    title: '申请人ID',
    align:"center",
    dataIndex: 'applicantId'
   },
   {
    title: '申请人姓名',
    align:"center",
    dataIndex: 'applicantName'
   },
   {
    title: '设备ID',
    align:"center",
    dataIndex: 'equipmentId'
   },
   {
    title: '设备名称(冗余)',
    align:"center",
    dataIndex: 'equipmentName'
   },
   {
    title: '借用数量',
    align:"center",
    dataIndex: 'num'
   },
   {
    title: '借用开始时间',
    align:"center",
    dataIndex: 'startTime'
   },
   {
    title: '借用结束时间',
    align:"center",
    dataIndex: 'endTime'
   },
   {
    title: '用途说明',
    align:"center",
    dataIndex: 'purpose'
   },
   {
    title: '状态(0待审批 1已通过 2已驳回 3已借出 4已归还 5已超期)',
    align:"center",
    dataIndex: 'status'
   },
   {
    title: '审批人',
    align:"center",
    dataIndex: 'approver'
   },
   {
    title: '审批时间',
    align:"center",
    dataIndex: 'approveTime'
   },
   {
    title: '审批意见',
    align:"center",
    dataIndex: 'approveRemark'
   },
];