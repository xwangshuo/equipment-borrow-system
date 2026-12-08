import { defHttp } from '/@/utils/http/axios';
import { useMessage } from '/@/hooks/web/useMessage';

const { createConfirm } = useMessage();

enum Api {
  list = '/eqroom/eqRoom/list',
  availableList = '/eqroom/eqRoom/availableList',
  save = '/eqroom/eqRoom/add',
  edit = '/eqroom/eqRoom/edit',
  deleteOne = '/eqroom/eqRoom/delete',
  deleteBatch = '/eqroom/eqRoom/deleteBatch',
  importExcel = '/eqroom/eqRoom/importExcel',
  exportXls = '/eqroom/eqRoom/exportXls',
}

export const getExportUrl = Api.exportXls;
export const getImportUrl = Api.importExcel;

export const list = (params) => defHttp.get({ url: Api.list, params });

/** 预约页下拉：开放中的场地 */
export const getAvailableRooms = () => defHttp.get({ url: Api.availableList });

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

export const saveOrUpdate = (params, isUpdate, showTip = true) => {
  const url = isUpdate ? Api.edit : Api.save;
  return defHttp.post({ url, params }, { successMessageMode: showTip ? 'success' : 'none' });
};
