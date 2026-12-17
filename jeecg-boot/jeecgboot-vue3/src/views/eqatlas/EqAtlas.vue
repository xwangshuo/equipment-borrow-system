<template>
  <div class="atlas">
    <!-- 作战图页头：深绿仪表带 + 扫描光带 + 雷达扫描 + 实时读数 -->
    <section class="atlas-hero">
      <i class="atlas-hero__scan" aria-hidden="true"></i>
      <div class="atlas-hero__radar" aria-hidden="true"><i></i><b></b></div>
      <div class="atlas-hero__top">
        <div class="atlas-hero__copy">
          <span class="atlas-hero__eyebrow"><i></i>LABSHARE / 空间态势 · DIGITAL TWIN</span>
          <h1 class="atlas-hero__title">资源智图</h1>
          <p class="atlas-hero__sub">
            <span class="atlas-hero__live"><i></i>实时生成于 {{ data.generatedAt || '—' }}</span>
            <span class="atlas-hero__sep">·</span>
            <span>建筑 → 楼层 → 房间 → 设备，一屏看清每间实验室的实时状态与今日排程</span>
          </p>
        </div>
        <button
          type="button"
          class="atlas-hero__refresh"
          :class="{ 'is-spin': loading }"
          :disabled="loading"
          title="重新扫描空间态势"
          @click="load(true)"
        >
          <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" aria-hidden="true">
            <path d="M13.4 8a5.4 5.4 0 1 1-1.7-3.9" />
            <path d="M13.6 2.2v3.1h-3.1" />
          </svg>
          <span>{{ loading ? '扫描中…' : '刷新态势' }}</span>
        </button>
      </div>

      <div class="atlas-hero__kpis">
        <div v-for="(k, i) in kpis" :key="k.label" class="atlas-kpi" :style="{ '--i': i }">
          <div class="atlas-kpi__top">
            <span class="atlas-kpi__label">{{ k.label }}</span>
            <span class="atlas-kpi__idx">{{ String(i + 1).padStart(2, '0') }}</span>
          </div>
          <div class="atlas-kpi__value" :class="k.tone ? `is-${k.tone}` : ''">
            <b><EqCountUp :value="k.value" :delay="180 + i * 72" :duration="880" /></b>
            <i v-if="k.unit">{{ k.unit }}</i>
          </div>
          <span class="atlas-kpi__hint" :title="k.hint">{{ k.hint }}</span>
        </div>
      </div>
    </section>

    <!-- 刷新失败但保留上次数据时的轻提示 -->
    <div v-if="loadError && loaded" class="atlas-inline-alert" role="alert">
      <span>刷新失败：{{ loadError }}，当前展示为上次扫描结果</span>
      <button type="button" @click="load(true)">重试</button>
    </div>

    <!-- 首次加载 -->
    <div v-if="loading && !loaded" class="atlas-state">
      <span class="atlas-state__pulse" aria-hidden="true"></span>
      <p>正在扫描空间态势…</p>
      <span class="atlas-state__hint">读取房间 / 设备 / 今日排程</span>
    </div>

    <!-- 首次加载失败 -->
    <div v-else-if="loadError && !loaded" class="atlas-state atlas-state--error" role="alert">
      <span class="atlas-state__icon" aria-hidden="true">!</span>
      <p>资源智图加载失败</p>
      <span class="atlas-state__hint">{{ loadError }}</span>
      <a-button size="small" @click="load(true)">重新扫描</a-button>
    </div>

    <template v-else>
      <div class="atlas-grid">
        <!-- 左：空间态势（建筑页签 + 楼层泳道 + 房间卡片） -->
        <section class="atlas-panel atlas-map">
          <header class="atlas-panel__head">
            <div class="atlas-panel__copy">
              <h2 class="atlas-panel__title">空间态势</h2>
              <p class="atlas-panel__sub">
                {{ currentBuilding?.name || '—' }} · {{ (currentBuilding?.rooms || []).length }} 间房 · {{ floorLanes.length }} 个楼层
              </p>
            </div>
            <div class="atlas-tabs" role="tablist" aria-label="建筑切换">
              <button
                v-for="(b, bi) in buildings"
                :key="b.name"
                type="button"
                role="tab"
                :aria-selected="b.name === selectedBuilding"
                :class="['atlas-tab', { 'is-on': b.name === selectedBuilding }]"
                :style="{ '--i': bi }"
                @click="selectBuilding(b.name)"
              >
                <span>{{ b.name }}</span>
                <i>{{ (b.rooms || []).length }}</i>
              </button>
            </div>
          </header>

          <div v-if="floorLanes.length" class="atlas-floors">
            <div v-for="lane in floorLanes" :key="lane.key" class="atlas-floor">
              <div class="atlas-floor__label">
                <b>{{ lane.label }}</b>
                <span>{{ lane.rooms.length }} 间</span>
              </div>
              <div class="atlas-floor__rooms">
                <button
                  v-for="room in lane.rooms"
                  :key="room.id"
                  type="button"
                  :class="[
                    'atlas-room',
                    `is-${liveCls(room)}`,
                    { 'is-on': selectedRoom && room.id === selectedRoom.id, 'is-busy': liveCls(room) === 'busy' },
                  ]"
                  :style="{ '--i': roomStagger[room.id] || 0 }"
                  :aria-pressed="selectedRoom && room.id === selectedRoom.id"
                  @click="selectRoom(room)"
                >
                  <span class="atlas-room__top">
                    <span class="atlas-room__led" aria-hidden="true"></span>
                    <span class="atlas-room__name" :title="room.name">{{ room.name }}</span>
                    <span v-if="room.roomCode" class="atlas-room__code">{{ room.roomCode }}</span>
                  </span>
                  <span class="atlas-room__state">
                    <b>{{ roomLiveLabel(room) }}</b>
                    <em v-if="roomDetail(room)">{{ roomDetail(room) }}</em>
                  </span>
                  <span class="atlas-room__meta">
                    <span>容量 <b>{{ room.capacity ?? '—' }}</b> 人</span>
                    <span>设备 <b>{{ n(room.equipmentAvailable) }}/{{ n(room.equipmentTotal) }}</b></span>
                    <span v-if="isBusiest(room)" class="atlas-room__busy-tag">今日最忙</span>
                  </span>
                  <span class="atlas-room__load">
                    <span class="atlas-room__load-label">负载</span>
                    <span class="atlas-room__load-bar">
                      <i :style="{ width: loadWidth(room), background: heatColor(room.utilization), '--i': roomStagger[room.id] || 0 }"></i>
                    </span>
                    <b class="atlas-room__load-val">{{ n(room.utilization) }}%</b>
                  </span>
                </button>
              </div>
            </div>
          </div>
          <p v-else class="atlas-empty">该建筑暂无房间数据</p>
        </section>

        <!-- 右：房间档案 -->
        <aside class="atlas-panel atlas-profile">
          <template v-if="selectedRoom">
            <div :key="selectedRoom.id" class="atlas-profile__inner">
              <header class="atlas-profile__head">
                <span class="atlas-panel__eyebrow">ROOM PROFILE / 房间档案</span>
                <div class="atlas-profile__title-row">
                  <h2 class="atlas-profile__name">{{ selectedRoom.name }}</h2>
                  <span :class="['atlas-pill', `is-${liveCls(selectedRoom)}`]">
                    <i aria-hidden="true"></i>{{ roomLiveLabel(selectedRoom) }}
                  </span>
                </div>
                <p class="atlas-profile__pos">
                  <span class="atlas-profile__loc">{{ selectedRoom.building || '—' }} · {{ floorLabel(selectedRoom) }}</span>
                  <span v-if="selectedRoom.roomCode" class="atlas-profile__code">{{ selectedRoom.roomCode }}</span>
                  <span v-if="selectedRoom.liveDetail" class="atlas-profile__detail">{{ selectedRoom.liveDetail }}</span>
                </p>
              </header>

              <dl class="atlas-facts">
                <div>
                  <dt>容量</dt>
                  <dd><EqCountUp :value="n(selectedRoom.capacity)" /><i>人</i></dd>
                </div>
                <div>
                  <dt>开放时间</dt>
                  <dd class="is-text">{{ selectedRoom.openStart || '—' }}–{{ selectedRoom.openEnd || '—' }}</dd>
                </div>
                <div>
                  <dt>今日预约</dt>
                  <dd><EqCountUp :value="n(selectedRoom.todayBookingCount)" /><i>单</i></dd>
                </div>
                <div>
                  <dt>今日负载</dt>
                  <dd><EqCountUp :value="n(selectedRoom.utilization)" suffix="%" /></dd>
                </div>
              </dl>

              <!-- 今日排程时间轴 -->
              <section class="atlas-sched">
                <header class="atlas-subhead">
                  <h3>今日排程</h3>
                  <span>{{ timelineBlocks.length }} 项 · {{ fmtMin(openStartMin) }}–{{ fmtMin(openEndMin) }}</span>
                </header>
                <div class="atlas-timeline">
                  <div class="atlas-timeline__axis" aria-hidden="true">
                    <span v-for="t in timeTicks" :key="t.min" :style="{ left: t.pct + '%' }">{{ t.label }}</span>
                  </div>
                  <div class="atlas-timeline__lane">
                    <i v-for="t in timeTicks" :key="t.min" class="atlas-timeline__grid" :style="{ left: t.pct + '%' }" aria-hidden="true"></i>
                    <span
                      v-for="(b, bi) in timelineBlocks"
                      :key="b.id"
                      :class="['atlas-block', `is-s${b.status}`]"
                      :style="{ left: b.left + '%', width: b.width + '%', '--i': bi }"
                      :title="`${b.startLabel}–${b.endLabel} · ${b.purpose}${b.applicant ? ' · ' + b.applicant : ''}`"
                    >
                      <b>{{ b.startLabel }}–{{ b.endLabel }}</b>
                      <em>{{ b.purpose }}</em>
                    </span>
                    <i v-if="nowPct !== null" class="atlas-timeline__now" :style="{ left: nowPct + '%' }" title="当前时刻" aria-hidden="true">
                      <b></b>
                    </i>
                  </div>
                </div>
                <ul v-if="timelineBlocks.length" class="atlas-sched__list">
                  <li v-for="(b, bi) in timelineBlocks" :key="b.id" :style="{ '--i': bi }">
                    <span :class="['atlas-sched__dot', `is-s${b.status}`]" aria-hidden="true"></span>
                    <span class="atlas-sched__time">{{ b.startLabel }}–{{ b.endLabel }}</span>
                    <span class="atlas-sched__purpose" :title="b.purpose">{{ b.purpose }}</span>
                    <span class="atlas-sched__meta">
                      {{ b.statusLabel }}<template v-if="b.people"> · {{ b.people }} 人</template>
                    </span>
                  </li>
                </ul>
                <p v-else class="atlas-empty atlas-empty--sm">今日暂无排程，全时段可预约</p>
              </section>

              <!-- 室内设备清单 -->
              <section class="atlas-gear">
                <header class="atlas-subhead">
                  <h3>室内设备</h3>
                  <span>{{ roomEquipment.length }} 类 · 可借 {{ n(selectedRoom.equipmentAvailable) }} / {{ n(selectedRoom.equipmentTotal) }} 台</span>
                </header>
                <ul v-if="roomEquipment.length" class="atlas-gear__list">
                  <li v-for="(eq, ei) in roomEquipment" :key="eq.id || eq.equipmentCode || ei" :style="{ '--i': ei }">
                    <div class="atlas-gear__main">
                      <span class="atlas-gear__name">{{ eq.equipmentName || '未命名设备' }}</span>
                      <span class="atlas-gear__sub">
                        {{ eq.equipmentCode || '—' }}<template v-if="eq.location"> · {{ eq.location }}</template>
                      </span>
                    </div>
                    <div class="atlas-gear__stock">
                      <span class="atlas-gear__nums"><b>{{ n(eq.availableNum) }}</b> / {{ n(eq.totalNum) }} 台</span>
                      <span class="atlas-gear__bar">
                        <i :style="{ width: stockPct(eq) + '%', '--i': ei }"></i>
                      </span>
                    </div>
                    <span :class="['atlas-gear__status', `is-${equipStatusCls(eq.status)}`]">
                      <i aria-hidden="true"></i>{{ equipStatusText(eq.status) }}
                    </span>
                  </li>
                </ul>
                <p v-else class="atlas-empty atlas-empty--sm">该房间暂无台账设备</p>
              </section>

              <div class="atlas-actions">
                <a-button type="primary" class="atlas-actions__primary" @click="go('/equipment-center/eqRoomBooking')">
                  去场地预约
                </a-button>
                <a-button @click="go('/equipment-center/eqEquipmentHall')">去设备大厅</a-button>
              </div>
            </div>
          </template>
          <div v-else class="atlas-empty atlas-empty--profile">
            <span class="atlas-empty__mark" aria-hidden="true"></span>
            <p>选择左侧任意房间，查看档案与今日排程</p>
          </div>
        </aside>
      </div>

      <!-- 底部：馆外设备点位 -->
      <section class="atlas-panel atlas-outside">
        <header class="atlas-panel__head">
          <div class="atlas-panel__copy">
            <h2 class="atlas-panel__title">馆外设备点位</h2>
            <p class="atlas-panel__sub">
              未匹配到房间编号的设备 · 共 {{ unassigned.length }} 类 / 合计 {{ unassignedTotal }} 台
            </p>
          </div>
          <span class="atlas-panel__tag">OUTSIDE POINTS</span>
        </header>
        <div v-if="unassigned.length" class="atlas-points">
          <article
            v-for="(eq, i) in unassigned"
            :key="eq.id || eq.equipmentCode || i"
            class="atlas-point"
            :style="{ '--i': i }"
          >
            <span class="atlas-point__idx">{{ String(i + 1).padStart(2, '0') }}</span>
            <div class="atlas-point__body">
              <div class="atlas-point__row">
                <b class="atlas-point__name" :title="eq.equipmentName">{{ eq.equipmentName || '未命名设备' }}</b>
                <span :class="['atlas-point__status', `is-${equipStatusCls(eq.status)}`]">{{ equipStatusText(eq.status) }}</span>
              </div>
              <span class="atlas-point__loc">
                <i aria-hidden="true"></i>
                <span>{{ eq.location || '位置未登记' }}</span>
                <em v-if="eq.equipmentCode"> · {{ eq.equipmentCode }}</em>
              </span>
              <div class="atlas-point__stock">
                <span class="atlas-point__bar">
                  <i :style="{ width: stockPct(eq) + '%', '--i': i }"></i>
                </span>
                <b>可借 {{ n(eq.availableNum) }}</b>
                <span>/ {{ n(eq.totalNum) }} 台</span>
              </div>
            </div>
          </article>
        </div>
        <p v-else class="atlas-empty atlas-empty--sm">所有设备均已归位到房间点位</p>
      </section>
    </template>
  </div>
</template>

<script lang="ts" name="eqatlas" setup>
  /**
   * EqAtlas —— 资源智图（v2.0 智慧共享中枢）
   * 一屏看清每栋楼、每层、每间实验室的实时状态、今日排程、室内设备与负载。
   * 数据：GET /eqatlas/eqAtlas/overview（后端按服务器时间计算 liveState / utilization）。
   */
  import { computed, onMounted, ref } from 'vue';
  import { useRouter } from 'vue-router';
  import EqCountUp from '/@/views/equipment/components/EqCountUp.vue';
  import { getAtlasOverview, type AtlasBooking, type AtlasEquipment, type AtlasOverview, type AtlasRoom } from './EqAtlas.api';

  const router = useRouter();

  const loading = ref(false);
  const loaded = ref(false);
  const loadError = ref('');
  const data = ref<AtlasOverview>({});
  const selectedBuilding = ref('');
  const selectedRoomId = ref('');

  /** 预约状态码 */
  const BOOKING_STATUS: Record<string, string> = {
    '0': '待审核',
    '1': '已通过',
    '2': '已驳回',
    '3': '使用中',
    '4': '已完成',
    '5': '已取消',
    '6': '已爽约',
  };

  const LIVE_FALLBACK: Record<string, string> = {
    busy: '使用中',
    soon: '即将开始',
    free: '空闲',
    closed: '维护中',
  };

  const summary = computed(() => data.value.summary || {});
  const buildings = computed(() => (data.value.buildings || []).filter((b) => b && Array.isArray(b.rooms) && b.rooms.length));
  const unassigned = computed<AtlasEquipment[]>(() => data.value.unassignedEquipment || []);
  const allRooms = computed<AtlasRoom[]>(() => buildings.value.flatMap((b) => b.rooms || []));
  const currentBuilding = computed(() => buildings.value.find((b) => b.name === selectedBuilding.value) || buildings.value[0] || null);

  /** 楼层泳道：楼层号从高到低排列，像建筑剖面 */
  const floorLanes = computed(() => {
    const rooms = currentBuilding.value?.rooms || [];
    const map = new Map<string, AtlasRoom[]>();
    rooms.forEach((r) => {
      const raw = String(r.floorNo ?? '').trim();
      const key = raw || '未标楼层';
      if (!map.has(key)) map.set(key, []);
      map.get(key)!.push(r);
    });
    const toNum = (k: string) => {
      const m = k.match(/-?\d+/);
      return m ? Number(m[0]) : NaN;
    };
    const keys = Array.from(map.keys()).sort((a, b) => {
      const na = toNum(a);
      const nb = toNum(b);
      const fa = Number.isFinite(na);
      const fb = Number.isFinite(nb);
      if (fa && fb && na !== nb) return nb - na;
      if (fa !== fb) return fa ? -1 : 1;
      return a.localeCompare(b, 'zh-CN');
    });
    return keys.map((k) => ({ key: k, label: /^\d+$/.test(k) ? `${k}F` : k, rooms: map.get(k) || [] }));
  });

  /** 房间卡错峰入场序号（跨楼层连续计数） */
  const roomStagger = computed<Record<string, number>>(() => {
    const out: Record<string, number> = {};
    let seq = 0;
    floorLanes.value.forEach((lane) => lane.rooms.forEach((r) => (out[r.id] = seq++)));
    return out;
  });

  const selectedRoom = computed<AtlasRoom | null>(() => {
    const rooms = allRooms.value;
    if (!rooms.length) return null;
    return rooms.find((r) => r.id === selectedRoomId.value) || rooms.find((r) => r.liveState === 'busy') || rooms[0] || null;
  });

  const roomEquipment = computed<AtlasEquipment[]>(() => selectedRoom.value?.equipment || []);
  const unassignedTotal = computed(() => unassigned.value.reduce((sum, eq) => sum + n(eq.totalNum), 0));

  const kpis = computed(() => {
    const s = summary.value;
    return [
      {
        label: '开放场地',
        value: n(s.roomsOpen),
        unit: '间',
        hint: `共 ${n(s.roomsTotal)} 间 · 维护 ${n(s.roomsClosed)} 间`,
        tone: '',
      },
      {
        label: '使用中',
        value: n(s.roomsBusy),
        unit: '间',
        hint: `即将开始 ${n(s.roomsSoon)} 间`,
        tone: n(s.roomsBusy) > 0 ? 'hot' : '',
      },
      { label: '空闲', value: n(s.roomsFree), unit: '间', hint: '当前可直接预约', tone: 'ok' },
      { label: '今日预约', value: n(s.todayBookings), unit: '单', hint: '今日全馆有效排程', tone: '' },
      {
        label: '设备点位',
        value: n(s.equipmentUnits),
        unit: '台',
        hint: `${n(s.equipmentKinds)} 类 · 可借 ${n(s.equipmentAvailable)} 台`,
        tone: '',
      },
      {
        label: '当前占用率',
        value: n(s.occupancyRate),
        unit: '%',
        hint: `最忙：${s.busiestRoom || '—'}`,
        tone: n(s.occupancyRate) >= 60 ? 'hot' : '',
      },
    ];
  });

  function n(v: any): number {
    const x = Number(v);
    return Number.isFinite(x) ? x : 0;
  }

  function liveCls(room: AtlasRoom): string {
    const s = String(room.liveState || '');
    return ['busy', 'soon', 'free', 'closed'].includes(s) ? s : 'free';
  }

  function roomLiveLabel(room: AtlasRoom): string {
    return room.liveLabel || LIVE_FALLBACK[liveCls(room)] || '未知';
  }

  function roomDetail(room: AtlasRoom): string {
    if (room.liveDetail) return room.liveDetail;
    if (liveCls(room) === 'free' && (room.openStart || room.openEnd)) {
      return `开放 ${room.openStart || '—'}–${room.openEnd || '—'}`;
    }
    return '';
  }

  function isBusiest(room: AtlasRoom): boolean {
    const b = String(summary.value.busiestRoom || '').trim();
    if (!b || b === '—') return false;
    return b === room.name;
  }

  function floorLabel(room: AtlasRoom): string {
    const raw = String(room.floorNo ?? '').trim();
    if (!raw) return '未标楼层';
    return /^\d+$/.test(raw) ? `${raw}F` : raw;
  }

  function loadWidth(room: AtlasRoom): string {
    return `${Math.max(0, Math.min(100, n(room.utilization)))}%`;
  }

  function heatColor(v: any): string {
    const x = n(v);
    if (x >= 70) return '#C1352B';
    if (x >= 45) return '#A7650B';
    if (x > 0) return 'var(--eq-brand)';
    return 'var(--eq-line)';
  }

  function stockPct(eq: AtlasEquipment): number {
    const total = n(eq.totalNum);
    if (total <= 0) return 0;
    return Math.max(0, Math.min(100, Math.round((n(eq.availableNum) / total) * 100)));
  }

  function equipStatusText(s?: string): string {
    return ({ '1': '正常', '2': '维修中', '3': '停用', '4': '已报废' } as Record<string, string>)[String(s)] || '未知';
  }

  function equipStatusCls(s?: string): string {
    return ({ '1': 'ok', '2': 'warn', '3': 'muted', '4': 'bad' } as Record<string, string>)[String(s)] || 'muted';
  }

  // ---------- 选择逻辑 ----------
  function buildingOf(room: AtlasRoom): string {
    const hit = buildings.value.find((b) => (b.rooms || []).some((r) => r.id === room.id));
    return hit?.name || room.building || buildings.value[0]?.name || '';
  }

  function pickDefaultRoom() {
    const rooms = allRooms.value;
    if (!buildings.value.some((b) => b.name === selectedBuilding.value)) {
      selectedBuilding.value = buildings.value[0]?.name || '';
    }
    if (!rooms.length) {
      selectedRoomId.value = '';
      return;
    }
    const target = rooms.find((r) => r.liveState === 'busy') || rooms.find((r) => r.liveState === 'free') || rooms[0];
    selectedRoomId.value = target.id;
    selectedBuilding.value = buildingOf(target);
  }

  function selectBuilding(name: string) {
    if (name === selectedBuilding.value) return;
    selectedBuilding.value = name;
    const b = buildings.value.find((x) => x.name === name);
    const rooms = b?.rooms || [];
    if (rooms.some((r) => r.id === selectedRoomId.value)) return;
    const target = rooms.find((r) => r.liveState === 'busy') || rooms.find((r) => r.liveState === 'free') || rooms[0];
    if (target) selectedRoomId.value = target.id;
  }

  function selectRoom(room: AtlasRoom) {
    selectedRoomId.value = room.id;
  }

  // ---------- 今日排程时间轴 ----------
  function parseMin(t?: string): number | null {
    if (!t) return null;
    const m = String(t).match(/(\d{1,2}):(\d{2})/);
    if (!m) return null;
    const h = Number(m[1]);
    const mi = Number(m[2]);
    if (!Number.isFinite(h) || !Number.isFinite(mi) || h > 24 || mi > 59) return null;
    return h * 60 + mi;
  }

  function fmtMin(m: number): string {
    const h = Math.floor(m / 60);
    const mm = m % 60;
    return `${String(Math.min(h, 24)).padStart(2, '0')}:${String(mm).padStart(2, '0')}`;
  }

  const openStartMin = computed(() => parseMin(selectedRoom.value?.openStart) ?? 8 * 60);
  const openEndMin = computed(() => {
    const e = parseMin(selectedRoom.value?.openEnd);
    if (e === null || e <= openStartMin.value) return 22 * 60;
    return e;
  });
  const openSpan = computed(() => Math.max(openEndMin.value - openStartMin.value, 60));

  function pctOf(min: number): number {
    return Math.max(0, Math.min(100, ((min - openStartMin.value) / openSpan.value) * 100));
  }

  const timeTicks = computed(() => {
    const s = openStartMin.value;
    const e = openEndMin.value;
    const span = e - s;
    const steps = [60, 120, 180, 240, 360];
    const step = steps.find((st) => span / st <= 5) || 360;
    const raw: number[] = [];
    for (let m = s; m <= e; m += step) raw.push(m);
    if (!raw.length || raw[raw.length - 1] < e) raw.push(e);
    const out: { min: number; label: string; pct: number }[] = [];
    raw.forEach((m, i) => {
      const pct = pctOf(m);
      // 倒数第二个刻度过挤时让位给终点
      if (i > 0 && i < raw.length - 1 && 100 - pct < 12) return;
      if (i === 0) {
        out.push({ min: m, label: fmtMin(m), pct: 0 });
        return;
      }
      out.push({ min: m, label: fmtMin(m), pct: i === raw.length - 1 ? 100 : pct });
    });
    return out;
  });

  interface TimelineBlock {
    id: string;
    left: number;
    width: number;
    startLabel: string;
    endLabel: string;
    purpose: string;
    status: string;
    statusLabel: string;
    people: string;
    applicant: string;
  }

  const timelineBlocks = computed<TimelineBlock[]>(() => {
    const room = selectedRoom.value;
    if (!room) return [];
    const s = openStartMin.value;
    const e = openEndMin.value;
    const span = openSpan.value;
    const list: AtlasBooking[] = room.todayBookings || [];
    const blocks: TimelineBlock[] = [];
    list.forEach((b, idx) => {
      const bs = parseMin(b.startTime);
      const be = parseMin(b.endTime);
      if (bs === null || be === null || be <= bs) return;
      const cs = Math.max(bs, s);
      const ce = Math.min(be, e);
      if (ce <= s || cs >= e || ce <= cs) return;
      const width = Math.min(Math.max(((ce - cs) / span) * 100, 2.4), 100);
      const left = Math.min(Math.max(((cs - s) / span) * 100, 0), 100 - width);
      const st = String(b.status ?? '');
      blocks.push({
        id: b.id || `bk-${idx}`,
        left,
        width,
        startLabel: fmtMin(bs),
        endLabel: fmtMin(be),
        purpose: b.purpose || '未填写用途',
        status: st,
        statusLabel: BOOKING_STATUS[st] || '预约',
        people: b.numPeople !== undefined && b.numPeople !== null && String(b.numPeople) !== '' ? String(b.numPeople) : '',
        applicant: b.applicantName || '',
      });
    });
    return blocks;
  });

  function dateKey(d: Date): string {
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  /** 当前时刻标线：仅当服务器生成时间就是今天时显示 */
  const nowPct = computed<number | null>(() => {
    const genDay = String(data.value.generatedAt || '').slice(0, 10).replace(/\//g, '-');
    if (genDay && genDay !== dateKey(new Date())) return null;
    const now = new Date();
    const m = now.getHours() * 60 + now.getMinutes();
    if (m < openStartMin.value || m > openEndMin.value) return null;
    return ((m - openStartMin.value) / openSpan.value) * 100;
  });

  // ---------- 数据加载 ----------
  async function load(manual = false) {
    if (loading.value) return;
    loading.value = true;
    loadError.value = '';
    try {
      const res: any = await getAtlasOverview();
      const payload: AtlasOverview =
        res && typeof res === 'object' && ('buildings' in res || 'summary' in res) ? res : res?.result || {};
      data.value = payload || {};
      if (loaded.value) {
        // 刷新保留已选房间；若房间已不存在则回落到默认（使用中优先）
        const stillThere = allRooms.value.find((r) => r.id === selectedRoomId.value);
        if (stillThere) {
          selectedBuilding.value = buildingOf(stillThere);
        } else {
          pickDefaultRoom();
        }
      } else {
        pickDefaultRoom();
      }
      loaded.value = true;
    } catch (e: any) {
      const detail = e?.response?.data?.message || e?.message;
      loadError.value = typeof detail === 'string' && detail ? detail : manual ? '网络异常，请稍后重试' : '接口未就绪或网络异常';
    } finally {
      loading.value = false;
    }
  }

  function go(path: string) {
    router.push(path);
  }

  onMounted(() => load());
</script>

<style scoped lang="less">
  .atlas {
    max-width: 1440px;
    margin: 0 auto;
    padding: 0 0 8px;
    min-width: 0;
  }

  /* ============================================================
     页头：深绿作战仪表带
     ============================================================ */
  .atlas-hero {
    position: relative;
    overflow: hidden;
    margin-bottom: 14px;
    padding: 22px 24px 0;
    border-radius: 8px;
    background-color: var(--eq-petrol);
    background-image: linear-gradient(rgba(233, 239, 233, 0.05) 1px, transparent 1px),
      linear-gradient(90deg, rgba(233, 239, 233, 0.05) 1px, transparent 1px);
    background-size: 26px 26px;
    color: #e9efe9;
  }

  .atlas-hero__scan {
    position: absolute;
    top: 0;
    bottom: 0;
    left: 0;
    width: 24%;
    pointer-events: none;
    background: linear-gradient(90deg, transparent, rgba(201, 235, 90, 0.14), transparent);
    animation: eq-scan-band 6.4s var(--eq-ease-io) infinite;
  }

  .atlas-hero__radar {
    position: absolute;
    top: 50%;
    right: 96px;
    width: 190px;
    height: 190px;
    margin-top: -132px;
    border-radius: 50%;
    border: 1px solid rgba(201, 235, 90, 0.2);
    background: repeating-radial-gradient(circle, transparent 0 30px, rgba(201, 235, 90, 0.1) 30px 31px);
    pointer-events: none;
    opacity: 0.9;

    i {
      position: absolute;
      inset: 0;
      border-radius: 50%;
      background: conic-gradient(from 0deg, rgba(201, 235, 90, 0.34), rgba(201, 235, 90, 0) 28%);
      animation: atlas-radar-spin 5.8s linear infinite;
    }

    b {
      position: absolute;
      top: 50%;
      left: 50%;
      width: 7px;
      height: 7px;
      margin: -3.5px 0 0 -3.5px;
      background: var(--eq-lime);
      box-shadow: 0 0 0 4px rgba(201, 235, 90, 0.22);
      animation: eq-breathe 2.4s ease-in-out infinite;
    }
  }

  @keyframes atlas-radar-spin {
    to {
      transform: rotate(360deg);
    }
  }

  .atlas-hero__top {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
  }

  .atlas-hero__copy {
    min-width: 0;
  }

  .atlas-hero__eyebrow {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    margin-bottom: 8px;
    font-family: var(--eq-mono);
    font-size: 10px;
    letter-spacing: 0.16em;
    color: rgba(201, 235, 90, 0.86);

    i {
      width: 6px;
      height: 6px;
      background: var(--eq-lime);
      animation: eq-breathe 2.2s ease-in-out infinite;
    }
  }

  .atlas-hero__title {
    margin: 0;
    font-size: 24px;
    font-weight: 750;
    letter-spacing: -0.4px;
    line-height: 1.25;
    color: #f2f7f2;
  }

  .atlas-hero__sub {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px 8px;
    margin: 8px 0 0;
    font-size: 12.5px;
    line-height: 1.6;
    color: rgba(233, 239, 233, 0.66);
    min-width: 0;
  }

  .atlas-hero__live {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-family: var(--eq-mono);
    font-size: 11px;
    color: rgba(233, 239, 233, 0.86);

    i {
      width: 6px;
      height: 6px;
      border-radius: 1px;
      background: var(--eq-lime);
      animation: eq-breathe 1.8s ease-in-out infinite;
    }
  }

  .atlas-hero__sep {
    color: rgba(233, 239, 233, 0.32);
  }

  .atlas-hero__refresh {
    flex: none;
    display: inline-flex;
    align-items: center;
    gap: 7px;
    height: 34px;
    padding: 0 14px;
    border: 1px solid rgba(233, 239, 233, 0.28);
    border-radius: 4px;
    background: rgba(233, 239, 233, 0.06);
    color: #e9efe9;
    font-size: 12.5px;
    font-weight: 600;
    cursor: pointer;
    transition: background-color 0.18s ease, border-color 0.18s ease, transform 0.14s var(--eq-ease-out);

    &:hover {
      background: rgba(201, 235, 90, 0.14);
      border-color: rgba(201, 235, 90, 0.55);
    }

    &:active {
      transform: scale(0.965);
    }

    &:disabled {
      cursor: default;
      opacity: 0.7;
    }

    &.is-spin svg {
      animation: eq-spin 0.9s linear infinite;
    }

    &:focus-visible {
      outline: 2px solid var(--eq-lime);
      outline-offset: 2px;
    }
  }

  .atlas-hero__kpis {
    position: relative;
    z-index: 1;
    display: grid;
    grid-template-columns: repeat(6, minmax(0, 1fr));
    margin: 18px -24px 0;
    border-top: 1px solid rgba(233, 239, 233, 0.14);
    background: rgba(8, 27, 23, 0.24);
  }

  .atlas-kpi {
    min-width: 0;
    padding: 13px 16px 15px;
    border-left: 1px solid rgba(233, 239, 233, 0.1);
    animation: eq-rise-in 480ms var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 56ms + 110ms);

    &:first-child {
      border-left: 0;
    }
  }

  .atlas-kpi__top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 6px;
  }

  .atlas-kpi__label {
    font-size: 11.5px;
    color: rgba(233, 239, 233, 0.62);
    white-space: nowrap;
  }

  .atlas-kpi__idx {
    font-family: var(--eq-mono);
    font-size: 9.5px;
    color: rgba(233, 239, 233, 0.3);
  }

  .atlas-kpi__value {
    display: flex;
    align-items: baseline;
    gap: 4px;
    margin-top: 5px;
    color: #f2f7f2;

    b {
      font-family: var(--eq-num);
      font-size: 26px;
      font-weight: 650;
      line-height: 1.1;
      font-variant-numeric: tabular-nums;
    }

    i {
      font-style: normal;
      font-size: 11.5px;
      color: rgba(233, 239, 233, 0.56);
    }

    &.is-hot b {
      color: #f3c26b;
    }

    &.is-ok b {
      color: var(--eq-lime);
    }
  }

  .atlas-kpi__hint {
    display: block;
    margin-top: 5px;
    overflow: hidden;
    font-size: 11px;
    color: rgba(233, 239, 233, 0.5);
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  /* ============================================================
     状态占位 / 轻提示
     ============================================================ */
  .atlas-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    min-height: 320px;
    margin-bottom: 14px;
    padding: 32px 16px;
    border: 1px solid var(--eq-line);
    border-radius: 6px;
    background: var(--eq-surface);
    color: var(--eq-secondary);
    font-size: 13px;
    text-align: center;

    p {
      margin: 0;
      color: var(--eq-ink);
      font-weight: 650;
    }
  }

  .atlas-state__hint {
    color: var(--eq-muted);
    font-size: 12px;
  }

  .atlas-state__pulse {
    width: 34px;
    height: 34px;
    border: 2px solid var(--eq-line);
    border-top-color: var(--eq-teal);
    border-radius: 50%;
    animation: eq-spin 0.9s linear infinite;
  }

  .atlas-state__icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 30px;
    height: 30px;
    border-radius: 4px;
    background: var(--eq-danger);
    color: #fff;
    font-family: var(--eq-mono);
    font-weight: 700;
  }

  .atlas-inline-alert {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 12px;
    padding: 10px 14px;
    border: 1px solid #d9ada6;
    border-left: 3px solid var(--eq-danger);
    border-radius: 4px;
    background: #f4e3e0;
    color: #8f251d;
    font-size: 12.5px;

    button {
      padding: 3px 10px;
      border: 1px solid #c98f87;
      border-radius: 3px;
      background: transparent;
      color: #8f251d;
      font-size: 12px;
      cursor: pointer;
    }
  }

  /* ============================================================
     面板骨架
     ============================================================ */
  .atlas-grid {
    display: grid;
    grid-template-columns: minmax(0, 1.58fr) minmax(0, 1fr);
    gap: 14px;
    margin-bottom: 14px;
    align-items: start;
  }

  .atlas-panel {
    min-width: 0;
    border: 1px solid var(--eq-line);
    border-radius: 6px;
    background: var(--eq-surface);
  }

  .atlas-panel__head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    padding: 15px 18px 13px;
    border-bottom: 1px solid var(--eq-line-soft);
  }

  .atlas-panel__copy {
    min-width: 0;
  }

  .atlas-panel__title {
    display: flex;
    align-items: center;
    gap: 10px;
    margin: 0;
    font-size: 15px;
    font-weight: 750;
    color: var(--eq-ink);
    letter-spacing: -0.1px;

    &::before {
      content: '';
      flex: none;
      width: 7px;
      height: 7px;
      background: var(--eq-ink);
      box-shadow: 3px 3px 0 var(--eq-lime);
    }
  }

  .atlas-panel__sub {
    margin: 6px 0 0 20px;
    font-size: 12px;
    color: var(--eq-muted);
  }

  .atlas-panel__tag {
    flex: none;
    padding: 3px 8px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    font-family: var(--eq-mono);
    font-size: 9.5px;
    letter-spacing: 0.12em;
    color: var(--eq-muted);
    background: var(--eq-field);
  }

  .atlas-empty {
    margin: 0;
    padding: 28px 16px;
    color: var(--eq-muted);
    font-size: 12.5px;
    text-align: center;

    &--sm {
      padding: 16px 12px;
    }

    &--profile {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 10px;
      padding: 56px 18px;
    }
  }

  .atlas-empty__mark {
    width: 26px;
    height: 26px;
    border: 1.5px dashed var(--eq-line);
    border-radius: 4px;
    animation: eq-breathe 3s ease-in-out infinite;
  }

  /* ============================================================
     建筑页签
     ============================================================ */
  .atlas-tabs {
    display: flex;
    flex-wrap: wrap;
    gap: 5px;
    justify-content: flex-end;
  }

  .atlas-tab {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    height: 30px;
    padding: 0 11px;
    border: 1px solid var(--eq-line);
    border-radius: 4px;
    background: var(--eq-field);
    color: var(--eq-text);
    font-size: 12.5px;
    font-weight: 600;
    cursor: pointer;
    transition: background-color 0.16s ease, border-color 0.16s ease, color 0.16s ease, transform 0.14s var(--eq-ease-out);
    animation: eq-rise-in 420ms var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 40ms + 60ms);

    i {
      font-family: var(--eq-mono);
      font-size: 10.5px;
      font-style: normal;
      color: var(--eq-muted);
    }

    &:hover {
      border-color: #9aa8a1;
      background: var(--eq-surface-2);
    }

    &:active {
      transform: scale(0.96);
    }

    &.is-on {
      border-color: var(--eq-ink);
      background: var(--eq-ink);
      color: var(--eq-on-dark);

      i {
        color: var(--eq-lime);
      }
    }

    &:focus-visible {
      outline: 2px solid var(--eq-teal);
      outline-offset: 2px;
    }
  }

  /* ============================================================
     楼层泳道 + 房间卡片
     ============================================================ */
  .atlas-floors {
    padding: 6px 14px 14px;
  }

  .atlas-floor {
    display: grid;
    grid-template-columns: 58px minmax(0, 1fr);
    gap: 10px;
    padding: 12px 0 4px;
    border-top: 1px dashed var(--eq-line-soft);

    &:first-child {
      border-top: 0;
    }
  }

  .atlas-floor__label {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: flex-start;
    gap: 3px;
    padding-top: 12px;

    b {
      font-family: var(--eq-num);
      font-size: 17px;
      font-weight: 700;
      color: var(--eq-ink);
      line-height: 1.1;
      letter-spacing: 0.02em;
    }

    span {
      font-size: 10.5px;
      color: var(--eq-muted);
      white-space: nowrap;
    }
  }

  .atlas-floor__rooms {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(min(100%, 212px), 1fr));
    gap: 9px;
    min-width: 0;
  }

  .atlas-room {
    position: relative;
    display: flex;
    flex-direction: column;
    gap: 7px;
    min-width: 0;
    padding: 11px 12px 10px;
    border: 1px solid var(--eq-line);
    border-radius: 5px;
    background: var(--eq-field);
    color: var(--eq-text);
    text-align: left;
    cursor: pointer;
    overflow: hidden;
    transition: border-color 0.16s ease, background-color 0.16s ease, transform 0.16s var(--eq-ease-out);
    animation: eq-rise-in 480ms var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 34ms + 40ms);

    &::before {
      content: '';
      position: absolute;
      top: 0;
      bottom: 0;
      left: 0;
      width: 3px;
      background: var(--eq-line);
    }

    &:hover {
      border-color: #9aa8a1;
      background: var(--eq-surface-2);
      transform: translateY(-1px);
    }

    &:active {
      transform: scale(0.988);
    }

    &:focus-visible {
      outline: 2px solid var(--eq-teal);
      outline-offset: 2px;
    }

    &.is-free::before {
      background: var(--eq-ok);
    }

    &.is-busy::before {
      background: var(--eq-status-blue);
    }

    &.is-soon::before {
      background: var(--eq-warn);
    }

    &.is-closed::before {
      background: var(--eq-status-gray);
    }

    &.is-closed {
      background: var(--eq-surface-2);

      .atlas-room__name {
        color: var(--eq-muted);
      }
    }

    &.is-on {
      border-color: var(--eq-ink);
      background: var(--eq-surface);
      box-shadow: inset 0 0 0 1px var(--eq-ink);

      .atlas-room__name {
        color: var(--eq-ink);
      }
    }

    &.is-busy.is-on {
      box-shadow: inset 0 0 0 1px var(--eq-ink), 0 0 0 2px rgba(28, 100, 200, 0.16);
    }
  }

  .atlas-room__top {
    display: flex;
    align-items: center;
    gap: 7px;
    min-width: 0;
  }

  .atlas-room__led {
    flex: none;
    width: 8px;
    height: 8px;
    border-radius: 2px;
    background: var(--eq-status-gray);

    .is-free & {
      background: var(--eq-ok);
      box-shadow: 0 0 0 2px rgba(23, 122, 85, 0.16);
    }

    .is-busy & {
      background: var(--eq-status-blue);
      animation: eq-led-pulse 1.8s ease-out infinite;
    }

    .is-soon & {
      background: var(--eq-warn);
      animation: eq-breathe 1.4s ease-in-out infinite;
    }

    .is-closed & {
      background: var(--eq-status-gray);
    }
  }

  .atlas-room__name {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    font-size: 13px;
    font-weight: 700;
    color: var(--eq-ink);
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .atlas-room__code {
    flex: none;
    padding: 1px 5px;
    border: 1px solid var(--eq-line);
    border-radius: 2px;
    background: var(--eq-surface);
    font-family: var(--eq-mono);
    font-size: 9.5px;
    color: var(--eq-secondary);
    letter-spacing: 0.03em;
  }

  .atlas-room__state {
    display: flex;
    align-items: baseline;
    gap: 6px;
    min-width: 0;
    font-size: 12px;

    b {
      flex: none;
      font-weight: 650;
      color: var(--eq-text);
    }

    em {
      min-width: 0;
      overflow: hidden;
      font-style: normal;
      color: var(--eq-muted);
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .is-busy & b {
      color: var(--eq-status-blue);
    }

    .is-soon & b {
      color: var(--eq-warn);
    }

    .is-free & b {
      color: var(--eq-ok);
    }

    .is-closed & b {
      color: var(--eq-muted);
    }
  }

  .atlas-room__meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 4px 12px;
    font-size: 11.5px;
    color: var(--eq-muted);

    b {
      font-family: var(--eq-num);
      font-size: 12.5px;
      font-weight: 600;
      color: var(--eq-text);
      font-variant-numeric: tabular-nums;
    }
  }

  .atlas-room__busy-tag {
    padding: 0 5px;
    border-radius: 2px;
    background: var(--eq-lime-soft);
    color: #3d5208;
    font-size: 10px;
    font-weight: 650;
    line-height: 17px;
  }

  .atlas-room__load {
    display: flex;
    align-items: center;
    gap: 7px;
    font-size: 11px;
    color: var(--eq-muted);
  }

  .atlas-room__load-label {
    flex: none;
  }

  .atlas-room__load-bar {
    flex: 1;
    height: 4px;
    min-width: 0;
    overflow: hidden;
    border-radius: 1px;
    background: var(--eq-line-soft);

    i {
      display: block;
      height: 100%;
      border-radius: 1px;
      transform-origin: left center;
      animation: eq-bar-grow-x 640ms var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 34ms + 160ms);
    }
  }

  .atlas-room__load-val {
    flex: none;
    width: 34px;
    font-family: var(--eq-num);
    font-size: 11.5px;
    font-weight: 600;
    color: var(--eq-text);
    text-align: right;
    font-variant-numeric: tabular-nums;
  }

  /* ============================================================
     房间档案
     ============================================================ */
  .atlas-profile {
    overflow: hidden;
  }

  .atlas-profile__inner {
    min-width: 0;
    animation: eq-fade-in 300ms var(--eq-ease-out) backwards;
  }

  .atlas-profile__head {
    padding: 15px 18px 13px;
    border-bottom: 1px solid var(--eq-line-soft);
  }

  .atlas-panel__eyebrow {
    display: block;
    margin-bottom: 6px;
    font-family: var(--eq-mono);
    font-size: 9.5px;
    letter-spacing: 0.14em;
    color: var(--eq-teal);
  }

  .atlas-profile__title-row {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px 10px;
  }

  .atlas-profile__name {
    margin: 0;
    font-size: 17px;
    font-weight: 750;
    color: var(--eq-ink);
    letter-spacing: -0.2px;
    line-height: 1.3;
    word-break: break-word;
  }

  .atlas-pill {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    flex: none;
    padding: 2px 9px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-field);
    font-size: 11.5px;
    font-weight: 650;
    color: var(--eq-secondary);
    white-space: nowrap;

    i {
      width: 7px;
      height: 7px;
      border-radius: 2px;
      background: var(--eq-status-gray);
    }

    &.is-free {
      color: var(--eq-ok);
      border-color: #b7d8c6;
      background: #e6f2ec;

      i {
        background: var(--eq-ok);
      }
    }

    &.is-busy {
      color: var(--eq-status-blue);
      border-color: #b6cdee;
      background: #e6effa;

      i {
        background: var(--eq-status-blue);
        animation: eq-led-pulse 1.8s ease-out infinite;
      }
    }

    &.is-soon {
      color: var(--eq-warn);
      border-color: #ddc69e;
      background: #f3ead7;

      i {
        background: var(--eq-warn);
        animation: eq-breathe 1.4s ease-in-out infinite;
      }
    }

    &.is-closed {
      color: var(--eq-muted);
    }
  }

  .atlas-profile__pos {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 5px 9px;
    margin: 8px 0 0;
    font-size: 12px;
    color: var(--eq-muted);
    min-width: 0;
  }

  .atlas-profile__loc {
    color: var(--eq-secondary);
    font-weight: 600;
  }

  .atlas-profile__code {
    padding: 1px 6px;
    border: 1px solid var(--eq-line);
    border-radius: 2px;
    background: var(--eq-field);
    font-family: var(--eq-mono);
    font-size: 10px;
    color: var(--eq-secondary);
  }

  .atlas-profile__detail {
    color: var(--eq-secondary);
  }

  .atlas-facts {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    margin: 0;
    border-bottom: 1px solid var(--eq-line-soft);
    background: var(--eq-field);

    > div {
      min-width: 0;
      padding: 10px 12px 11px;
      border-left: 1px solid var(--eq-line-soft);
    }

    > div:first-child {
      border-left: 0;
    }

    dt {
      font-size: 11px;
      color: var(--eq-muted);
      white-space: nowrap;
    }

    dd {
      margin: 4px 0 0;
      font-family: var(--eq-num);
      font-size: 18px;
      font-weight: 650;
      color: var(--eq-ink);
      line-height: 1.2;
      font-variant-numeric: tabular-nums;
      white-space: nowrap;

      i {
        margin-left: 3px;
        font-family: var(--eq-sans);
        font-style: normal;
        font-size: 11px;
        font-weight: 500;
        color: var(--eq-muted);
      }

      &.is-text {
        font-family: var(--eq-num);
        font-size: 14px;
        padding-top: 3px;
      }
    }
  }

  .atlas-subhead {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 10px;
    margin-bottom: 9px;

    h3 {
      display: flex;
      align-items: center;
      gap: 8px;
      margin: 0;
      font-size: 12.5px;
      font-weight: 750;
      color: var(--eq-ink);

      &::before {
        content: '';
        width: 5px;
        height: 5px;
        background: var(--eq-teal);
      }
    }

    span {
      font-size: 11px;
      color: var(--eq-muted);
      white-space: nowrap;
    }
  }

  /* ---------- 今日排程时间轴 ---------- */
  .atlas-sched {
    padding: 14px 18px 12px;
    border-bottom: 1px solid var(--eq-line-soft);
    min-width: 0;
  }

  .atlas-timeline {
    min-width: 0;
    overflow: hidden;
  }

  .atlas-timeline__axis {
    position: relative;
    height: 16px;
    margin: 0 0 4px;

    span {
      position: absolute;
      top: 0;
      transform: translateX(-50%);
      font-family: var(--eq-mono);
      font-size: 9.5px;
      color: var(--eq-muted);
      white-space: nowrap;

      &:first-child {
        transform: none;
      }

      &:last-child {
        transform: translateX(-100%);
      }
    }
  }

  .atlas-timeline__lane {
    position: relative;
    height: 42px;
    border: 1px solid var(--eq-line-soft);
    border-radius: 4px;
    background: var(--eq-field);
    overflow: hidden;
  }

  .atlas-timeline__grid {
    position: absolute;
    top: 0;
    bottom: 0;
    width: 1px;
    background: var(--eq-line-soft);
    pointer-events: none;
  }

  .atlas-block {
    position: absolute;
    top: 5px;
    bottom: 5px;
    display: flex;
    flex-direction: column;
    justify-content: center;
    gap: 1px;
    min-width: 6px;
    padding: 0 6px;
    border-radius: 3px;
    border-left: 2px solid var(--eq-brand);
    background: #d3e5e0;
    color: #0f3b37;
    overflow: hidden;
    cursor: default;
    animation: eq-rise-in 420ms var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 60ms + 80ms);

    b {
      font-family: var(--eq-mono);
      font-size: 9.5px;
      font-weight: 700;
      line-height: 1.25;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    em {
      font-style: normal;
      font-size: 10.5px;
      line-height: 1.25;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      opacity: 0.86;
    }

    &.is-s0 {
      border-left-color: var(--eq-warn);
      background: #f1e6cd;
      color: #6b4206;
    }

    &.is-s1 {
      border-left-color: var(--eq-brand);
      background: #d3e5e0;
      color: #0f3b37;
    }

    &.is-s3 {
      border-left-color: #1c64c8;
      background: #d5e4f8;
      color: #123e7d;
    }

    &.is-s4 {
      border-left-color: var(--eq-status-gray);
      background: var(--eq-surface-2);
      color: var(--eq-secondary);
    }
  }

  .atlas-timeline__now {
    position: absolute;
    top: 0;
    bottom: 0;
    width: 2px;
    margin-left: -1px;
    background: var(--eq-danger);
    pointer-events: none;

    b {
      position: absolute;
      top: 0;
      left: 50%;
      width: 7px;
      height: 7px;
      margin-left: -3.5px;
      background: var(--eq-danger);
      transform: rotate(45deg);
    }
  }

  .atlas-sched__list {
    margin: 10px 0 0;
    padding: 0;
    list-style: none;

    li {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 6px 0;
      border-top: 1px dashed var(--eq-line-soft);
      font-size: 12px;
      min-width: 0;
      animation: eq-rise-in 420ms var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 46ms + 120ms);

      &:first-child {
        border-top: 0;
      }
    }
  }

  .atlas-sched__dot {
    flex: none;
    width: 7px;
    height: 7px;
    border-radius: 2px;
    background: var(--eq-brand);

    &.is-s0 {
      background: var(--eq-warn);
    }

    &.is-s3 {
      background: #1c64c8;
    }

    &.is-s4 {
      background: var(--eq-status-gray);
    }
  }

  .atlas-sched__time {
    flex: none;
    font-family: var(--eq-mono);
    font-size: 11px;
    color: var(--eq-ink);
    font-variant-numeric: tabular-nums;
  }

  .atlas-sched__purpose {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    color: var(--eq-text);
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .atlas-sched__meta {
    flex: none;
    font-size: 11px;
    color: var(--eq-muted);
    white-space: nowrap;
  }

  /* ---------- 室内设备 ---------- */
  .atlas-gear {
    padding: 14px 18px 6px;
    min-width: 0;
  }

  .atlas-gear__list {
    margin: 0;
    padding: 0;
    list-style: none;

    li {
      display: grid;
      grid-template-columns: minmax(0, 1fr) 104px auto;
      align-items: center;
      gap: 10px;
      padding: 8px 0;
      border-top: 1px dashed var(--eq-line-soft);
      min-width: 0;
      animation: eq-rise-in 420ms var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 40ms + 100ms);

      &:first-child {
        border-top: 0;
      }
    }
  }

  .atlas-gear__main {
    display: flex;
    flex-direction: column;
    gap: 1px;
    min-width: 0;
  }

  .atlas-gear__name {
    overflow: hidden;
    font-size: 12.5px;
    font-weight: 650;
    color: var(--eq-text);
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .atlas-gear__sub {
    overflow: hidden;
    font-size: 10.5px;
    color: var(--eq-muted);
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .atlas-gear__stock {
    display: flex;
    flex-direction: column;
    gap: 4px;
    min-width: 0;
  }

  .atlas-gear__nums {
    font-size: 10.5px;
    color: var(--eq-muted);
    font-variant-numeric: tabular-nums;
    white-space: nowrap;

    b {
      font-family: var(--eq-num);
      font-size: 13px;
      font-weight: 650;
      color: var(--eq-text);
    }
  }

  .atlas-gear__bar {
    display: block;
    height: 4px;
    border-radius: 1px;
    background: var(--eq-line-soft);
    overflow: hidden;

    i {
      display: block;
      height: 100%;
      border-radius: 1px;
      background: var(--eq-brand);
      transform-origin: left center;
      animation: eq-bar-grow-x 600ms var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 40ms + 180ms);
    }
  }

  .atlas-gear__status {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    flex: none;
    font-size: 11px;
    font-weight: 600;
    color: var(--eq-secondary);
    white-space: nowrap;

    i {
      width: 6px;
      height: 6px;
      border-radius: 1px;
      background: var(--eq-status-gray);
    }

    &.is-ok i {
      background: var(--eq-ok);
    }

    &.is-warn {
      color: var(--eq-warn);

      i {
        background: var(--eq-warn);
      }
    }

    &.is-bad {
      color: var(--eq-danger);

      i {
        background: var(--eq-danger);
      }
    }
  }

  .atlas-actions {
    display: flex;
    gap: 8px;
    padding: 12px 18px 16px;
    border-top: 1px solid var(--eq-line-soft);

    .ant-btn {
      flex: 1;
      min-width: 0;
      height: 36px;
    }
  }

  /* ============================================================
     馆外设备点位
     ============================================================ */
  .atlas-outside {
    padding-bottom: 6px;
  }

  .atlas-points {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(min(100%, 250px), 1fr));
    gap: 10px;
    padding: 14px 18px 12px;
  }

  .atlas-point {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    min-width: 0;
    padding: 12px 12px 11px;
    border: 1px solid var(--eq-line);
    border-radius: 5px;
    background: var(--eq-field);
    animation: eq-rise-in 480ms var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 42ms + 60ms);
    transition: border-color 0.16s ease, background-color 0.16s ease;

    &:hover {
      border-color: #9aa8a1;
      background: var(--eq-surface);
    }
  }

  .atlas-point__idx {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border-radius: 4px;
    background: var(--eq-ink);
    color: var(--eq-lime);
    font-family: var(--eq-mono);
    font-size: 10.5px;
    font-weight: 700;
  }

  .atlas-point__body {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 5px;
  }

  .atlas-point__row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    min-width: 0;
  }

  .atlas-point__name {
    min-width: 0;
    overflow: hidden;
    font-size: 13px;
    font-weight: 700;
    color: var(--eq-ink);
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .atlas-point__status {
    flex: none;
    padding: 1px 6px;
    border: 1px solid var(--eq-line);
    border-radius: 2px;
    font-size: 10px;
    font-weight: 600;
    color: var(--eq-secondary);
    background: var(--eq-surface);

    &.is-ok {
      color: var(--eq-ok);
      border-color: #b7d8c6;
    }

    &.is-warn {
      color: var(--eq-warn);
      border-color: #ddc69e;
    }

    &.is-bad {
      color: var(--eq-danger);
      border-color: #e3b7b2;
    }
  }

  .atlas-point__loc {
    display: flex;
    align-items: center;
    gap: 5px;
    min-width: 0;
    font-size: 11.5px;
    color: var(--eq-secondary);

    i {
      flex: none;
      width: 6px;
      height: 6px;
      border: 1.5px solid var(--eq-teal);
      border-radius: 50%;
    }

    span {
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    em {
      flex: none;
      font-family: var(--eq-mono);
      font-size: 10px;
      font-style: normal;
      color: var(--eq-muted);
    }
  }

  .atlas-point__stock {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 11px;
    color: var(--eq-muted);
    font-variant-numeric: tabular-nums;

    b {
      margin-left: auto;
      font-family: var(--eq-num);
      font-size: 12.5px;
      font-weight: 650;
      color: var(--eq-text);
      white-space: nowrap;
    }

    > span:last-child {
      white-space: nowrap;
    }
  }

  .atlas-point__bar {
    flex: 1;
    height: 4px;
    min-width: 20px;
    border-radius: 1px;
    background: var(--eq-line-soft);
    overflow: hidden;

    i {
      display: block;
      height: 100%;
      border-radius: 1px;
      background: var(--eq-brand);
      transform-origin: left center;
      animation: eq-bar-grow-x 640ms var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 42ms + 180ms);
    }
  }

  .atlas-outside .atlas-empty {
    padding-bottom: 20px;
  }

  /* ============================================================
     响应式：≤1080 单列，≤720 移动端纵向堆叠
     ============================================================ */
  @media (max-width: 1080px) {
    .atlas-grid {
      grid-template-columns: minmax(0, 1fr);
    }
  }

  @media (max-width: 860px) {
    .atlas-hero__radar {
      right: -30px;
      opacity: 0.45;
    }

    .atlas-hero__kpis {
      grid-template-columns: repeat(3, minmax(0, 1fr));
    }

    .atlas-kpi:nth-child(4) {
      border-left: 0;
    }

    .atlas-kpi:nth-child(n + 4) {
      border-top: 1px solid rgba(233, 239, 233, 0.1);
    }
  }

  @media (max-width: 720px) {
    .atlas-hero {
      padding: 16px 14px 0;
    }

    .atlas-hero__top {
      flex-direction: column;
      gap: 12px;
    }

    .atlas-hero__radar {
      display: none;
    }

    .atlas-hero__title {
      font-size: 21px;
    }

    .atlas-hero__kpis {
      margin: 14px -14px 0;
    }

    .atlas-kpi {
      padding: 10px 11px 12px;
    }

    .atlas-kpi__value b {
      font-size: 22px;
    }

    .atlas-panel__head {
      flex-direction: column;
      padding: 13px 13px 11px;
    }

    .atlas-tabs {
      justify-content: flex-start;
      width: 100%;
    }

    .atlas-floors {
      padding: 4px 10px 10px;
    }

    .atlas-floor {
      grid-template-columns: minmax(0, 1fr);
      gap: 6px;
      padding-top: 10px;
    }

    .atlas-floor__label {
      flex-direction: row;
      align-items: baseline;
      justify-content: flex-start;
      gap: 6px;
      padding-top: 2px;
    }

    .atlas-floor__label b {
      font-size: 14px;
    }

    .atlas-floor__rooms {
      grid-template-columns: minmax(0, 1fr);
    }

    .atlas-facts {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .atlas-facts > div:nth-child(3) {
      border-left: 0;
    }

    .atlas-facts > div:nth-child(n + 3) {
      border-top: 1px solid var(--eq-line-soft);
    }

    .atlas-profile__head,
    .atlas-sched,
    .atlas-gear {
      padding-left: 13px;
      padding-right: 13px;
    }

    .atlas-gear__list li {
      grid-template-columns: minmax(0, 1fr) auto;
      row-gap: 6px;
    }

    .atlas-gear__stock {
      grid-column: 1 / -1;
      order: 3;
      flex-direction: row;
      align-items: center;
      gap: 8px;
    }

    .atlas-gear__bar {
      flex: 1;
    }

    .atlas-actions {
      padding: 12px 13px 14px;
    }

    .atlas-points {
      padding: 12px 12px 10px;
      grid-template-columns: minmax(0, 1fr);
    }
  }

  @media (max-width: 420px) {
    .atlas-hero__kpis {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .atlas-kpi:nth-child(n) {
      border-left: 1px solid rgba(233, 239, 233, 0.1);
    }

    .atlas-kpi:nth-child(2n + 1) {
      border-left: 0;
    }

    .atlas-kpi:nth-child(n + 3) {
      border-top: 1px solid rgba(233, 239, 233, 0.1);
    }
  }

  /* 暗色主题：面板保持令牌联动，选中房间仍用主墨色反相 */
  html[data-theme='dark'] {
    .atlas-room.is-on {
      border-color: var(--eq-lime);
      box-shadow: inset 0 0 0 1px var(--eq-lime);
    }

    .atlas-pill.is-free {
      background: #17332d;
      border-color: #24574e;
    }

    .atlas-pill.is-busy {
      background: #1a2c44;
      border-color: #2b4a77;
    }

    .atlas-pill.is-soon {
      background: #33290f;
      border-color: #5c4718;
    }

    .atlas-block.is-s0 {
      background: #3a2e12;
      color: #f0d192;
    }

    .atlas-block.is-s1 {
      background: #17332d;
      color: #bfe3da;
    }

    .atlas-block.is-s3 {
      background: #1a2c44;
      color: #b9d2f5;
    }

    .atlas-room__busy-tag {
      color: var(--eq-lime);
      background: var(--eq-lime-soft);
    }

    .atlas-inline-alert {
      background: #3a1c18;
      border-color: #6a3029;
      color: #f0b2aa;

      button {
        border-color: #8a4a42;
        color: #f0b2aa;
      }
    }
  }
</style>