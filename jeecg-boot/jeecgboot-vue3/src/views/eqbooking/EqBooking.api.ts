import { defHttp } from '/@/utils/http/axios';
import { useMessage } from '/@/hooks/web/useMessage';

const { createConfirm } = useMessage();

enum Api {
  list = '/eqbooking/eqBooking/list',
  statusCount = '/eqbooking/eqBooking/statusCount',
  dayPlan = '/eqbooking/eqBooking/dayPlan',
  roomAvailable = '/eqroom/eqRoom/availableList',
  save = '/eqbooking/eqBooking/add',
  approve = '/eqbooking/eqBooking/approve',
  checkin = '/eqbooking/eqBooking/checkin',
  finish = '/eqbooking/eqBooking/finish',
  cancel = '/eqbooking/eqBooking/cancel',
  deleteOne = '/eqbooking/eqBooking/delete',
  deleteBatch = '/eqbooking/eqBooking/deleteBatch',
  exportXls = '/eqbooking/eqBooking/exportXls',
  importExcel = '/eqbooking/eqBooking/importExcel',
}

export const getExportUrl = Api.exportXls;
export const getImportUrl = Api.importExcel;

export const list = (params) => defHttp.get({ url: Api.list, params });
export const getStatusCounts = () => defHttp.get({ url: Api.statusCount });
export const getDayPlan = (params) => defHttp.get({ url: Api.dayPlan, params });
export const getAvailableRooms = () => defHttp.get({ url: Api.roomAvailable });

export const submitBooking = (params) => defHttp.post({ url: Api.save, params });
export const approveBooking = (params) => defHttp.post({ url: Api.approve, params });
export const checkinBooking = (params) => defHttp.post({ url: Api.checkin, params });
export const finishBooking = (params) => defHttp.post({ url: Api.finish, params });
export const cancelBooking = (params) => defHttp.post({ url: Api.cancel, params });

export const deleteOne = (params, handleSuccess) =>
  defHttp.delete({ url: Api.deleteOne, params }, { joinParamsToUrl: true }).then(() => handleSuccess());

export const batchDelete = (params, handleSuccess) => {
  createConfirm({
    iconType: 'warning',
    title: '确认删除',
    content: '是否删除选中数据',
    okText: '确认',
    cancelText: '取消',
    onOk: () => {
      return defHttp.delete({ url: Api.deleteBatch, data: params }, { joinParamsToUrl: true }).then(() => handleSuccess());
    },
  });
};
