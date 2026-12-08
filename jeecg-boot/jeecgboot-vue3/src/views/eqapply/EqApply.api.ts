import {defHttp} from '/@/utils/http/axios';
import { useMessage } from "/@/hooks/web/useMessage";

const { createConfirm } = useMessage();

enum Api {
  list = '/eqapply/eqApply/list',
  statusCount = '/eqapply/eqApply/statusCount',
  save='/eqapply/eqApply/add',
  edit='/eqapply/eqApply/edit',
  deleteOne = '/eqapply/eqApply/delete',
  deleteBatch = '/eqapply/eqApply/deleteBatch',
  importExcel = '/eqapply/eqApply/importExcel',
  exportXls = '/eqapply/eqApply/exportXls',
  approve = '/eqapply/eqApply/approve',
  approve2 = '/eqapply/eqApply/approve2',
  approveSpecial = '/eqapply/eqApply/approveSpecial',
  remark = '/eqapply/eqApply/remark',
  lend = '/eqapply/eqApply/lend',
  returnBack = '/eqapply/eqApply/returnBack',
  cancel = '/eqapply/eqApply/cancel',
  renew = '/eqapply/eqApply/renew',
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

/** 状态胶囊计数：一次返回 8 种状态数量 */
export const getStatusCounts = () => defHttp.get({url: Api.statusCount});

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

/** 一级审批 pass=true 通过，false 驳回 */
export const approveApply = (params) => defHttp.post({url: Api.approve, params});

/** 二级审批 */
export const approveApply2 = (params) => defHttp.post({url: Api.approve2, params});

/** 分管校领导特批 */
export const approveSpecialApply = (params) => defHttp.post({url: Api.approveSpecial, params});

/** 审批秘书代录意见（不改变状态） */
export const remarkApply = (params) => defHttp.post({url: Api.remark, params});

/** 登记借出 */
export const lendApply = (params) => defHttp.post({url: Api.lend, params});

/** 登记归还 */
export const returnApply = (params) => defHttp.post({url: Api.returnBack, params});

/** 取消申请 */
export const cancelApply = (params) => defHttp.post({url: Api.cancel, params});

/** 续借 */
export const renewApply = (params) => defHttp.post({url: Api.renew, params});
