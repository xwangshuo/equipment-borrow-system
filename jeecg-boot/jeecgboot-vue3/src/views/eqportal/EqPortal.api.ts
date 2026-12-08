import { defHttp } from '/@/utils/http/axios';

enum Api {
  overview = '/eqboard/eqBoard/overview',
  openRooms = '/eqroom/eqRoom/availableList',
  noticeList = '/eqnotice/eqNotice/list',
}

/** 平台聚合概览：设备、场地、耗材、待办、趋势 */
export const getPortalOverview = () => defHttp.get({ url: Api.overview });

/** 当前开放中的场地 */
export const getOpenRooms = () => defHttp.get({ url: Api.openRooms });

/** 最新通知 */
export const getLatestNotices = (params) => defHttp.get({ url: Api.noticeList, params });
