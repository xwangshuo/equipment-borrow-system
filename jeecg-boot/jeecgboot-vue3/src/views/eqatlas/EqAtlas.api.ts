import { defHttp } from '/@/utils/http/axios';

enum Api {
  overview = '/eqatlas/eqAtlas/overview',
}

/** 预约记录（今日排程 / 当前占用） */
export interface AtlasBooking {
  id?: string;
  applicantName?: string;
  purpose?: string;
  startTime?: string;
  endTime?: string;
  numPeople?: number | string;
  status?: string;
  bookingDate?: string;
}

/** 房间内 / 馆外设备点位 */
export interface AtlasEquipment {
  id?: string;
  equipmentName?: string;
  equipmentCode?: string;
  categoryId?: string;
  location?: string;
  totalNum?: number | string;
  availableNum?: number | string;
  status?: string;
}

/** 房间节点（含实时态势、今日排程与室内设备） */
export interface AtlasRoom {
  id: string;
  name: string;
  roomCode?: string;
  roomType?: string;
  building?: string;
  floorNo?: string | number;
  capacity?: number | string;
  openStart?: string;
  openEnd?: string;
  status?: string;
  /** busy | soon | free | closed */
  liveState?: string;
  liveLabel?: string;
  liveDetail?: string;
  currentBooking?: AtlasBooking | null;
  nextBooking?: AtlasBooking | null;
  todayBookingCount?: number | string;
  todayBookings?: AtlasBooking[];
  equipment?: AtlasEquipment[];
  equipmentTotal?: number | string;
  equipmentAvailable?: number | string;
  utilization?: number | string;
  heat?: number | string;
}

export interface AtlasBuilding {
  name: string;
  rooms: AtlasRoom[];
}

export interface AtlasSummary {
  roomsTotal?: number | string;
  roomsOpen?: number | string;
  roomsBusy?: number | string;
  roomsFree?: number | string;
  roomsSoon?: number | string;
  roomsClosed?: number | string;
  equipmentKinds?: number | string;
  equipmentUnits?: number | string;
  equipmentAvailable?: number | string;
  todayBookings?: number | string;
  occupancyRate?: number | string;
  busiestRoom?: string;
  [key: string]: any;
}

export interface AtlasOverview {
  generatedAt?: string;
  summary?: AtlasSummary;
  buildings?: AtlasBuilding[];
  unassignedEquipment?: AtlasEquipment[];
}

/** 资源智图总览：建筑 → 楼层 → 房间实时态势 + 馆外设备点位 */
export const getAtlasOverview = () => defHttp.get<AtlasOverview>({ url: Api.overview }, { errorMessageMode: 'none' });