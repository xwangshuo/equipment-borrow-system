import { BasicColumn } from '/@/components/Table';
import { FormSchema } from '/@/components/Table';

export const BOOKING_STATUS: Record<string, string> = {
  '0': '待审核',
  '1': '已通过',
  '2': '已驳回',
  '3': '使用中',
  '4': '已完成',
  '5': '已取消',
  '6': '已爽约',
};

export const BOOKING_STATUS_STYLE: Record<string, string> = {
  '0': 'orange',
  '1': 'green',
  '2': 'red',
  '3': 'blue',
  '4': 'gray',
  '5': 'gray',
  '6': 'red',
};

//列表数据
export const columns: BasicColumn[] = [
  { title: '预约单号', align: 'left', dataIndex: 'bookingNo', width: 170 },
  { title: '场地', align: 'left', dataIndex: 'roomName', width: 200 },
  { title: '申请人', align: 'center', dataIndex: 'applicantName', width: 100 },
  {
    title: '预约日期',
    align: 'center',
    dataIndex: 'bookingDate',
    width: 120,
    customRender: ({ text }) => (text ? String(text).substring(0, 10) : '-'),
  },
  {
    title: '时段',
    align: 'center',
    dataIndex: 'startTime',
    width: 150,
    customRender: ({ record }) => {
      const start = record.startTime ? String(record.startTime).substring(11, 16) : '';
      const end = record.endTime ? String(record.endTime).substring(11, 16) : '';
      return `${start} - ${end}`;
    },
  },
  { title: '人数', align: 'center', dataIndex: 'numPeople', width: 70 },
  { title: '用途', align: 'left', dataIndex: 'purpose', ellipsis: true },
  {
    title: '状态',
    align: 'center',
    dataIndex: 'status',
    width: 100,
    customRender: ({ text }) => BOOKING_STATUS[text] || text,
  },
  { title: '审核意见', align: 'left', dataIndex: 'approveRemark', ellipsis: true },
];

//查询数据
export const searchFormSchema: FormSchema[] = [
  { label: '预约单号', field: 'bookingNo', component: 'Input', colProps: { span: 8 } },
  { label: '场地名称', field: 'roomName', component: 'Input', colProps: { span: 8 } },
  { label: '申请人', field: 'applicantName', component: 'Input', colProps: { span: 8 } },
];

// 高级查询数据
export const superQuerySchema = {
  bookingNo: { title: '预约单号', order: 0, view: 'text', type: 'string' },
  roomName: { title: '场地名称', order: 1, view: 'text', type: 'string' },
  applicantName: { title: '申请人', order: 2, view: 'text', type: 'string' },
  status: { title: '状态', order: 3, view: 'text', type: 'string' },
};
