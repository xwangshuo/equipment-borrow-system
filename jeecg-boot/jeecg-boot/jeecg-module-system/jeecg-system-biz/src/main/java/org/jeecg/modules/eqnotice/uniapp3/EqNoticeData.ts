import { render } from '@/common/renderUtils';
//列表数据
export const columns = [
    {
    title: '申请ID',
    align:"center",
    dataIndex: 'applyId'
   },
   {
    title: '接收人ID',
    align:"center",
    dataIndex: 'userId'
   },
   {
    title: '标题',
    align:"center",
    dataIndex: 'title'
   },
   {
    title: '内容',
    align:"center",
    dataIndex: 'content'
   },
   {
    title: '是否已读(0否 1是)',
    align:"center",
    dataIndex: 'isRead'
   },
];