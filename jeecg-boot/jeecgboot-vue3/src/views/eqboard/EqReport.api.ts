import { defHttp } from '/@/utils/http/axios';

enum Api {
  report = '/eqboard/eqBoard/report',
  exportXls = '/eqboard/eqBoard/export',
}

/** 报表数据 */
export const getReport = () => defHttp.get({ url: Api.report });

/** 导出地址（配合 defHttp blob 下载） */
export const getExportUrl = Api.exportXls;
