import { defHttp } from '/@/utils/http/axios';

enum Api {
  overview = '/eqboard/eqBoard/overview',
}

export const getOverview = () => defHttp.get({ url: Api.overview });
