import {defHttp} from '/@/utils/http/axios';
import { useMessage } from "/@/hooks/web/useMessage";

const { createConfirm } = useMessage();

enum Api {
  list = '/eqnotice/eqNotice/list',
  save='/eqnotice/eqNotice/add',
  edit='/eqnotice/eqNotice/edit',
  read='/eqnotice/eqNotice/read',
  readStats='/eqnotice/eqNotice/readStats',
  deleteOne = '/eqnotice/eqNotice/delete',
  deleteBatch = '/eqnotice/eqNotice/deleteBatch',
  importExcel = '/eqnotice/eqNotice/importExcel',
  exportXls = '/eqnotice/eqNotice/exportXls',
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

/** 标记已读（本人通知或通知管理员） */
export const markRead = (params) => {
  return defHttp.post({url: Api.read, params}, {successMessageMode: 'none'});
}

/** 已读统计（通知管理员） */
export const readStats = (params) => {
  return defHttp.get({url: Api.readStats, params}, {successMessageMode: 'none'});
}
