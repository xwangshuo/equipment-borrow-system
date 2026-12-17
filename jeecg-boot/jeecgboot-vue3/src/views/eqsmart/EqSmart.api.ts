import { defHttp } from '/@/utils/http/axios';

enum Api {
  scenes = '/eqsmart/eqSmart/scenes',
  match = '/eqsmart/eqSmart/match',
}

/** 场景模板里的单项设备需求 */
export interface SmartSceneItem {
  name: string;
  need: number;
}

/** 场景模板 */
export interface SmartScene {
  key: string;
  name: string;
  icon?: string;
  desc?: string;
  items: SmartSceneItem[];
  roomKeywords?: string[];
  tips?: string[];
}

export interface SmartScenesResp {
  defaultDate?: string;
  scenes: SmartScene[];
}

/** 同类替代推荐 */
export interface SmartAlternative {
  id?: string;
  name: string;
  available?: number | string;
  total?: number | string;
  location?: string;
  categoryName?: string;
  reason?: string;
}

/** 设备方案条目 */
export interface SmartEquipmentPlan {
  id?: string;
  name: string;
  categoryId?: string;
  categoryName?: string;
  need?: number | string;
  available?: number | string;
  total?: number | string;
  location?: string;
  status?: string;
  enough?: boolean;
  /** ok | short | empty | maintenance */
  state?: string;
  coverage?: number | string;
  reason?: string;
  alternatives?: SmartAlternative[];
}

/** 场地推荐条目 */
export interface SmartRoomPlan {
  id?: string;
  name: string;
  building?: string;
  floorNo?: string | number;
  capacity?: number | string;
  openStart?: string;
  openEnd?: string;
  score?: number | string;
  /** perfect | good | tight */
  fit?: string;
  available?: boolean;
  conflict?: boolean;
  reasons?: string[];
  todayBookings?: number | string;
  utilization?: number | string;
}

export interface SmartMatchRequest {
  sceneKey?: string;
  sceneName?: string;
  date?: string;
  start?: string;
  end?: string;
  people?: number | string;
  durationHours?: number | string;
}

/** 智配方案匹配结果 */
export interface SmartMatchResult {
  request?: SmartMatchRequest;
  score?: number | string;
  verdict?: string;
  verdictTone?: string;
  summary?: string;
  equipmentPlan?: SmartEquipmentPlan[];
  roomPlan?: SmartRoomPlan[];
  tips?: string[];
  actions?: { hallPath?: string; bookingPath?: string };
}

/** 场景模板列表（含默认日期：明天） */
export const getSmartScenes = () => defHttp.get<SmartScenesResp>({ url: Api.scenes }, { errorMessageMode: 'none' });

/** 按场景 / 日期 / 时段 / 人数生成智配方案 */
export const matchSmart = (params: { scene: string; date: string; start: string; end: string; people: number }) =>
  defHttp.get<SmartMatchResult>({ url: Api.match, params }, { errorMessageMode: 'none' });