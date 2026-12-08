import {defHttp} from '/@/utils/http/axios';
import { useMessage } from "/@/hooks/web/useMessage";

const { createConfirm } = useMessage();

enum Api {
  list = '/eqrepair/eqRepair/list',
  save='/eqrepair/eqRepair/add',
  edit='/eqrepair/eqRepair/edit',
  handle='/eqrepair/eqRepair/handle',
  check='/eqrepair/eqRepair/check',
  dispatch='/eqrepair/eqRepair/dispatch',
  deleteOne = '/eqrepair/eqRepair/delete',
  deleteBatch = '/eqrepair/eqRepair/deleteBatch',
  importExcel = '/eqrepair/eqRepair/importExcel',
  exportXls = '/eqrepair/eqRepair/exportXls',
}
/**
 * 导出api
 * @param params
 */
export const getExportUrl = Api.exportXls;
/**
 * 导入api
 */
export const getImportUrl = Api.importExcel;
/**
 * 列表接口
 * @param params
 */
export const list = (params) =>
  defHttp.get({url: Api.list, params});

/**
 * 删除单个
 */
export const deleteOne = (params,handleSuccess) => {
  return defHttp.delete({url: Api.deleteOne, params}, {joinParamsToUrl: true}).then(() => {
    handleSuccess();
  });
}
/**
 * 批量删除
 * @param params
 */
export const batchDelete = (params, handleSuccess) => {
  createConfirm({
    iconType: 'warning',
    title: '确认删除',
    content: '是否删除选中数据',
    okText: '确认',
    cancelText: '取消',
    onOk: () => {
      return defHttp.delete({url: Api.deleteBatch, data: params}, {joinParamsToUrl: true}).then(() => {
        handleSuccess();
      });
    }
  });
}
/**
 * 保存或者更新
 * @param params
 */
export const saveOrUpdate = (params, isUpdate,showTip = true) => {
  let url = isUpdate ? Api.edit : Api.save;
  return defHttp.post({url: url, params},{successMessageMode:showTip?'success':'none'});
}

/** 完成维修（维修技术员专用） */
export const completeRepair = (params) => {
  return defHttp.post({url: Api.handle, params}, {successMessageMode: 'none'});
}

/** 维修验收（维修验收员专用） */
export const checkRepair = (params) => {
  return defHttp.post({url: Api.check, params}, {successMessageMode: 'none'});
}

/** 接单派单（维修受理员专用） */
export const dispatchRepair = (params) => {
  return defHttp.post({url: Api.dispatch, params}, {successMessageMode: 'none'});
}
