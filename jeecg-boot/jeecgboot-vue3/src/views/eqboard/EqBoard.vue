<template>
  <div class="board" :class="{ 'is-loading': loading && !loaded }">
    <!-- 顶栏 -->
    <header class="board__bar">
      <div class="board__brand">
        <span class="board__mark">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="#fff" stroke-width="2.2" stroke-linecap="round">
            <path d="M4 19V10M10 19V5M16 19v-6M22 19H2" />
          </svg>
        </span>
        <div class="board__brand-text">
          <h1 class="board__title">运营看板</h1>
          <p class="board__sub">LabShare Platform · {{ updatedAt ? `数据截至 ${updatedAt}` : '正在同步数据' }}</p>
        </div>
      </div>

      <div class="board__tools">
        <span class="pill">
          <i class="pill__dot" :class="loadError ? 'is-bad' : 'is-ok'"></i>
          {{ loadError ? '同步失败' : '数据正常' }}
        </span>
        <span class="pill">在借 <b>{{ fmtNum(summary.onLoanCount) }}</b> 单</span>
        <span class="pill" :class="{ 'is-warn': todoTotal > 0 }">待办 <b>{{ fmtNum(todoTotal) }}</b> 项</span>
        <span class="pill" :class="{ 'is-danger': num(summary.lowStockCount) > 0 }">
          低库存 <b>{{ fmtNum(summary.lowStockCount) }}</b> 项
        </span>
        <span class="pill pill--range">
          <svg viewBox="0 0 16 16" width="12" height="12" fill="none" stroke="currentColor" stroke-width="1.5">
            <rect x="2.2" y="3.4" width="11.6" height="10.4" rx="2" />
            <path d="M2.2 6.6h11.6M5.4 2v2.4M10.6 2v2.4" stroke-linecap="round" />
          </svg>
          {{ rangeText }}
        </span>
        <div class="seg">
          <button
            v-for="opt in rangeOptions"
            :key="opt"
            type="button"
            class="seg__btn"
            :class="{ 'is-active': range === opt }"
            @click="range = opt"
          >
            近 {{ opt }} 天
          </button>
        </div>
        <button type="button" class="icon-btn" :class="{ 'is-spin': loading }" title="刷新数据" @click="load">
          <svg viewBox="0 0 16 16" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round">
            <path d="M13.4 8a5.4 5.4 0 1 1-1.7-3.9" />
            <path d="M13.6 2.2v3.1h-3.1" />
          </svg>
        </button>
        <button type="button" class="icon-btn" title="返回平台首页" @click="goHome">
          <svg viewBox="0 0 16 16" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
            <path d="M2.4 7.6 8 2.8l5.6 4.8" />
            <path d="M3.8 6.8v6.4h8.4V6.8M6.6 13.2V9.4h2.8v3.8" />
          </svg>
        </button>
      </div>
    </header>

    <!-- 第一屏：指标 + 趋势 + 活跃度 -->
    <section class="board__hero">
      <div class="kpis">
        <div v-for="(k, i) in kpis" :key="k.label" class="kpi" :style="{ '--i': i }">
          <span class="kpi__label">{{ k.label }}</span>
          <span class="kpi__value">
            <EqCountUp :value="k.value" :decimals="k.decimals || 0" :delay="90 + i * 60" :duration="860" /><em
              v-if="k.unit"
              class="kpi__unit"
              >{{ k.unit }}</em
            >
          </span>
          <span class="kpi__hint">{{ k.hint }}</span>
        </div>
      </div>

      <div class="card card--chart">
        <div class="card__head">
          <h2 class="card__title">
            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
              <path d="M2.4 13.2V3M2.4 13.2h11.2M5.6 13.2V8.6M8.8 13.2V5.4M12 13.2v-3" />
            </svg>
            借用申请趋势
          </h2>
          <span class="card__meta">近 {{ range }} 天 · 共 {{ fmtNum(trendTotal) }} 单</span>
        </div>

        <div class="chart">
          <div class="chart__yaxis">
            <span v-for="(tick, i) in axisTicks" :key="i">{{ tick }}</span>
          </div>
          <div class="chart__body">
            <div class="chart__lines">
              <i v-for="n in axisTicks.length" :key="n"></i>
            </div>
            <div :key="trendKey" class="chart__cols">
              <div v-for="(d, i) in trendSeries" :key="d.day" class="chart__col" :style="{ '--i': i }">
                <span class="chart__val">{{ d.cnt || '' }}</span>
                <span class="chart__track">
                  <i :style="{ height: barHeight(d.cnt), '--i': i }"></i>
                </span>
                <span class="chart__x">{{ showDayLabel(i) ? d.day : '' }}</span>
              </div>
            </div>
          </div>
        </div>

        <div class="chart__legend">
          <span class="legend"><i class="legend__swatch legend__swatch--blue"></i>借用申请（单）</span>
          <span class="legend legend--muted">峰值 {{ fmtNum(trendPeak) }} 单</span>
        </div>
        <p v-if="loaded && !trendTotal" class="empty">该时间段暂无借用申请</p>
      </div>

      <div class="card card--heat">
        <div class="card__head">
          <h2 class="card__title">
            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
              <circle cx="8" cy="8" r="5.6" />
              <path d="M8 2.4V8l3.6 2" />
            </svg>
            活跃度
          </h2>
          <span class="card__meta">近 14 天</span>
        </div>

        <div class="heat">
          <div v-for="(row, ri) in heatRows" :key="row.key" class="heat__block">
            <span class="heat__label">{{ row.label }}</span>
            <div class="heat__cells">
              <span
                v-for="(cell, ci) in row.cells"
                :key="cell.day"
                class="heat__cell"
                :style="{ background: heatColor(cell.cnt), '--i': ri * 7 + ci }"
                :title="`${cell.label} · ${cell.cnt} 单`"
              ></span>
            </div>
          </div>
        </div>

        <div class="heat__stats">
          <div class="heat__stat">
            <b><EqCountUp :value="heatStats.total" :delay="480" :duration="800" /></b><span>累计申请</span>
          </div>
          <div class="heat__stat">
            <b><EqCountUp :value="heatStats.avg" :decimals="1" :delay="540" :duration="800" /></b><span>日均</span>
          </div>
          <div class="heat__stat"><b>{{ heatStats.peakLabel }}</b><span>峰值日</span></div>
        </div>

        <div class="heat__foot">
          <span class="heat__hint">颜色越亮，当天申请越多</span>
          <span class="heat__scale">少 <i v-for="c in heatScale" :key="c" :style="{ background: c }"></i> 多</span>
        </div>
      </div>
    </section>

    <!-- 第二屏：状态分布 -->
    <section class="board__split">
      <div class="card">
        <div class="card__head">
          <h2 class="card__title">
            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
              <path d="M8 1.6v6.4h6.4A6.4 6.4 0 1 1 8 1.6Z" />
            </svg>
            借用申请状态
          </h2>
          <span class="card__meta">共 {{ fmtNum(applyTotal) }} 单 · {{ applyDist.length }} 种状态</span>
        </div>
        <div v-if="applyDist.length" class="donut-wrap">
          <div class="donut">
            <svg viewBox="0 0 140 140">
              <circle cx="70" cy="70" r="52" fill="none" stroke="#1d2127" stroke-width="15" />
              <circle
                v-for="(seg, si) in applySegs"
                :key="seg.key"
                class="donut__seg"
                cx="70"
                cy="70"
                r="52"
                fill="none"
                :stroke="seg.color"
                stroke-width="15"
                :stroke-dasharray="seg.dash"
                :stroke-dashoffset="seg.offset"
                :style="{ '--i': si }"
              />
              <circle class="donut__sweep" cx="70" cy="70" r="62" fill="none" stroke-width="1.5" stroke-linecap="round" />
            </svg>
            <div class="donut__center">
              <b><EqCountUp :value="applyTotal" :delay="240" :duration="800" /></b>
              <span>申请单</span>
            </div>
          </div>
          <ul class="dist">
            <li v-for="(item, i) in applyDist" :key="item.key" class="dist__item" :style="{ '--i': i }">
              <i class="dist__dot" :style="{ background: item.color }"></i>
              <span class="dist__label">{{ item.label }}</span>
              <span class="dist__value">{{ fmtNum(item.count) }}</span>
              <span class="dist__pct">{{ item.pct }}%</span>
            </li>
          </ul>
        </div>
        <p v-else class="empty">暂无申请数据</p>
      </div>

      <div class="card">
        <div class="card__head">
          <h2 class="card__title">
            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
              <rect x="2.2" y="3.4" width="11.6" height="10.4" rx="2" />
              <path d="M2.2 6.6h11.6M5.4 2v2.4M10.6 2v2.4" />
            </svg>
            场地预约状态
          </h2>
          <span class="card__meta">共 {{ fmtNum(bookingTotal) }} 单 · {{ bookingDist.length }} 种状态</span>
        </div>
        <div v-if="bookingDist.length" class="donut-wrap">
          <div class="donut">
            <svg viewBox="0 0 140 140">
              <circle cx="70" cy="70" r="52" fill="none" stroke="#1d2127" stroke-width="15" />
              <circle
                v-for="(seg, si) in bookingSegs"
                :key="seg.key"
                class="donut__seg"
                cx="70"
                cy="70"
                r="52"
                fill="none"
                :stroke="seg.color"
                stroke-width="15"
                :stroke-dasharray="seg.dash"
                :stroke-dashoffset="seg.offset"
                :style="{ '--i': si }"
              />
              <circle class="donut__sweep" cx="70" cy="70" r="62" fill="none" stroke-width="1.5" stroke-linecap="round" />
            </svg>
            <div class="donut__center">
              <b><EqCountUp :value="bookingTotal" :delay="300" :duration="800" /></b>
              <span>预约单</span>
            </div>
          </div>
          <ul class="dist">
            <li v-for="(item, i) in bookingDist" :key="item.key" class="dist__item" :style="{ '--i': i }">
              <i class="dist__dot" :style="{ background: item.color }"></i>
              <span class="dist__label">{{ item.label }}</span>
              <span class="dist__value">{{ fmtNum(item.count) }}</span>
              <span class="dist__pct">{{ item.pct }}%</span>
            </li>
          </ul>
        </div>
        <p v-else class="empty">暂无预约数据</p>
      </div>

      <div class="card card--todo">
        <div class="card__head">
          <h2 class="card__title">
            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
              <path d="M8 2a3 3 0 0 0-3 3v2.6L3.8 10h8.4L11 7.6V5a3 3 0 0 0-3-3ZM6.4 12.2a1.7 1.7 0 0 0 3.2 0" />
            </svg>
            待办提醒
          </h2>
          <span class="card__meta">{{ todoTotal }} 项待处理</span>
        </div>
        <div class="todos">
          <div v-for="(t, i) in todos" :key="t.label" class="todo" :style="{ '--i': i }">
            <span class="todo__num" :class="{ 'is-warn': t.warn && t.value > 0 }">
              <EqCountUp :value="t.value" :delay="420 + i * 50" :duration="700" />
            </span>
            <span class="todo__label">{{ t.label }}</span>
          </div>
        </div>
      </div>
    </section>

    <!-- 第三屏：四张排行面板 -->
    <section class="board__quads">
      <div v-for="(panel, pi) in rankPanels" :key="panel.key" class="card card--rank" :style="{ '--i': pi }">
        <div class="card__head">
          <h2 class="card__title">{{ panel.title }}</h2>
          <span class="card__meta">{{ panel.meta }}</span>
        </div>
        <div v-if="panel.rows.length" class="rank">
          <div v-for="(row, i) in panel.rows" :key="row.name + i" class="rank__row" :style="{ '--i': i }">
            <div class="rank__line">
              <i class="rank__dot" :style="{ background: row.color }"></i>
              <span class="rank__name" :title="row.name">{{ row.name }}</span>
              <span class="rank__value">{{ row.display }}</span>
            </div>
            <span class="rank__bar">
              <i :style="{ width: row.width, background: row.color, '--i': i }"></i>
            </span>
          </div>
        </div>
        <p v-else class="empty">暂无数据</p>
      </div>
    </section>

    <footer class="board__foot">
      <span>数据来源：设备台账 / 借用申请 / 场地预约 / 耗材领用 / 维修工单</span>
      <span>每 60 秒自动刷新</span>
    </footer>
  </div>
</template>

<script lang="ts" name="eqboard-index" setup>
  import { computed, onMounted, onUnmounted, ref, watch } from 'vue';
  import { useRouter } from 'vue-router';
  import EqCountUp from '/@/views/equipment/components/EqCountUp.vue';
  import { getOverview } from './EqBoard.api';
  import { APPLY_STATUS } from '/@/views/equipment/applyStatus';
  import { BOOKING_STATUS } from '/@/views/eqbooking/EqBooking.data';

  const router = useRouter();
  /** 大屏是首页运营概览的沉浸视图：右上角一键回首页 */
  function goHome() {
    router.push('/portal');
  }

  const EQUIPMENT_STATUS: Record<string, string> = { '1': '正常', '2': '维修中', '3': '停用', '4': '报废' };
  const EQUIPMENT_COLOR: Record<string, string> = { '1': '#2ea043', '2': '#f0883e', '3': '#8b949e', '4': '#f85149' };
  const BOOKING_COLOR: Record<string, string> = {
    '0': '#f0883e',
    '1': '#2ea043',
    '2': '#e5534b',
    '3': '#3b82f6',
    '4': '#39c5cf',
    '5': '#5c636e',
    '6': '#db61a2',
  };
  /** 同一状态族里相邻颜色要拉开，否则环形图上两段红分不清 */
  const APPLY_COLOR: Record<string, string> = {
    '0': '#f0883e',
    '1': '#2ea043',
    '2': '#a4303a',
    '3': '#3b82f6',
    '4': '#8b949e',
    '5': '#f85149',
    '6': '#a371f7',
    '7': '#5c636e',
  };
  const HEAT_SCALE = ['#1c2025', '#0e4429', '#006d32', '#26a641', '#3fb950'];

  const loading = ref(false);
  const loaded = ref(false);
  const loadError = ref(false);
  const updatedAt = ref('');
  const summary = ref<Record<string, any>>({});
  const equipmentStatus = ref<any[]>([]);
  const applyTrendRaw = ref<any[]>([]);
  const roomTop = ref<any[]>([]);
  const repairCostRaw = ref<any[]>([]);
  const consumableTop = ref<any[]>([]);
  const applyStatusRaw = ref<any[]>([]);
  const bookingStatusRaw = ref<any[]>([]);

  const rangeOptions = [7, 14];
  const range = ref(14);
  let timer: any = null;
  /** 趋势柱图重挂载的钥匙：首次拿到数据 / 切换时间范围时 +1 → 柱子重新生长（v1.6 动效） */
  const trendKey = ref(0);
  let firstLoaded = false;

  watch(range, () => {
    trendKey.value += 1;
  });

  function num(value: any): number {
    const n = Number(value);
    return Number.isFinite(n) ? n : 0;
  }
  function fmtNum(value: any): string {
    return num(value).toLocaleString('zh-CN');
  }
  function money(value: any): string {
    return num(value).toLocaleString('zh-CN', { maximumFractionDigits: 2 });
  }
  function pct(value: any, max: number): number {
    const n = num(value);
    if (!n) return 0;
    return Math.max(Math.round((n / (max || 1)) * 100), 5);
  }

  // ---------- 指标卡 ----------
  const kpis = computed(() => {
    const s = summary.value;
    return [
      { label: '在册设备', value: num(s.equipmentTotal), unit: '台', hint: `${fmtNum(s.equipmentCount)} 种在管` },
      { label: '开放场地', value: num(s.roomCount), unit: '间', hint: '实验室 / 机房 / 会议室' },
      { label: '耗材品类', value: num(s.consumableCount), unit: '类', hint: `低库存 ${fmtNum(s.lowStockCount)} 项` },
      { label: '在借申请', value: num(s.onLoanCount), unit: '单', hint: `累计申请 ${fmtNum(s.applyCount)} 单` },
      { label: '今日预约', value: num(s.todayBookingCount), unit: '场', hint: `待审核 ${fmtNum(s.pendingBookingCount)} 单` },
      { label: '本月维修', value: num(s.monthRepairCost), unit: '元', decimals: 2, hint: '按维修完成日期归集' },
    ];
  });

  const todoTotal = computed(
    () =>
      num(summary.value.pendingBookingCount) +
      num(summary.value.pendingTransferCount) +
      num(summary.value.pendingDisposalCount)
  );

  const todos = computed(() => {
    const s = summary.value;
    return [
      { label: '场地预约待审核', value: num(s.pendingBookingCount) },
      { label: '资产调拨待审批', value: num(s.pendingTransferCount) },
      { label: '报废单待鉴定', value: num(s.pendingDisposalCount) },
      { label: '耗材低于预警线', value: num(s.lowStockCount), warn: true },
    ];
  });

  // ---------- 趋势（补齐无数据日期，避免 x 轴错位） ----------
  const trendMap = computed(() => {
    const map = new Map<string, number>();
    applyTrendRaw.value.forEach((item) => map.set(String(item.day), num(item.cnt)));
    return map;
  });

  const seriesAll = computed(() => {
    const cells: any[] = [];
    const today = new Date();
    for (let i = 13; i >= 0; i--) {
      const d = new Date(today.getFullYear(), today.getMonth(), today.getDate() - i);
      const key = `${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
      cells.push({
        day: key,
        label: `${d.getMonth() + 1}/${d.getDate()}`,
        cnt: trendMap.value.get(key) || 0,
      });
    }
    return cells;
  });

  const trendSeries = computed(() => seriesAll.value.slice(14 - range.value));
  const trendTotal = computed(() => trendSeries.value.reduce((sum, d) => sum + d.cnt, 0));
  const trendPeak = computed(() => Math.max(...trendSeries.value.map((d) => d.cnt), 0));
  const rangeText = computed(() => {
    const list = seriesAll.value;
    if (!list.length) return '—';
    return `${list[0].day} → ${list[list.length - 1].day}`;
  });

  function niceStep(raw: number): number {
    const exp = Math.floor(Math.log10(Math.max(raw, 1)));
    const base = Math.pow(10, exp);
    const n = raw / base;
    const step = n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10;
    return Math.max(step * base, 1);
  }

  const axisStep = computed(() => niceStep(Math.max(trendPeak.value, 1) / 4));
  const axisTicks = computed(() => {
    const step = axisStep.value;
    const top = Math.max(Math.ceil(Math.max(trendPeak.value, 1) / step) * step, step * 4);
    const ticks: number[] = [];
    for (let v = top; v >= 0; v -= step) ticks.push(v);
    return ticks;
  });
  const axisMax = computed(() => axisTicks.value[0] || 4);
  function barHeight(cnt: number): string {
    if (!cnt) return '0%';
    return `${Math.max((cnt / axisMax.value) * 100, 3)}%`;
  }
  function showDayLabel(index: number): boolean {
    if (trendSeries.value.length <= 7) return true;
    return index % 2 === 0 || index === trendSeries.value.length - 1;
  }

  // ---------- 活跃度 ----------
  const heatRows = computed(() => {
    const rows: any[] = [];
    for (let i = 0; i < seriesAll.value.length; i += 7) {
      const chunk = seriesAll.value.slice(i, i + 7);
      rows.push({
        key: chunk[0].day,
        label: `${chunk[0].day} – ${chunk[chunk.length - 1].day}`,
        cells: chunk,
      });
    }
    return rows;
  });
  const heatMax = computed(() => Math.max(...seriesAll.value.map((d) => d.cnt), 1));
  function heatColor(cnt: number): string {
    if (!cnt) return HEAT_SCALE[0];
    const ratio = cnt / heatMax.value;
    if (ratio <= 0.25) return HEAT_SCALE[1];
    if (ratio <= 0.5) return HEAT_SCALE[2];
    if (ratio <= 0.8) return HEAT_SCALE[3];
    return HEAT_SCALE[4];
  }
  const heatStats = computed(() => {
    const cells = seriesAll.value;
    const total = cells.reduce((sum, d) => sum + d.cnt, 0);
    const peak = cells.reduce((best, d) => (d.cnt > best.cnt ? d : best), { cnt: 0, day: '—' });
    return {
      total,
      avg: (total / (cells.length || 1)).toFixed(1),
      peakLabel: peak.cnt ? peak.day : '—',
    };
  });
  const heatScale = HEAT_SCALE;

  // ---------- 状态分布 ----------
  function buildDist(list: any[], labelOf: (status: string) => string, colorOf: (status: string) => string) {
    const total = list.reduce((sum, item) => sum + num(item.cnt), 0);
    const rows = list
      .map((item) => {
        const status = String(item.status);
        return { key: status, label: labelOf(status), color: colorOf(status), count: num(item.cnt) };
      })
      .filter((item) => item.count > 0)
      .sort((a, b) => b.count - a.count)
      .map((item) => ({ ...item, pct: total ? ((item.count / total) * 100).toFixed(1) : '0.0' }));
    return { rows, total };
  }

  const applyDistData = computed(() =>
    buildDist(
      applyStatusRaw.value,
      (status) => APPLY_STATUS[status]?.label || status,
      (status) => APPLY_COLOR[status] || '#8b949e'
    )
  );
  const applyDist = computed(() => applyDistData.value.rows);
  const applyTotal = computed(() => applyDistData.value.total);

  const bookingDistData = computed(() =>
    buildDist(
      bookingStatusRaw.value,
      (status) => BOOKING_STATUS[status] || status,
      (status) => BOOKING_COLOR[status] || '#8b949e'
    )
  );
  const bookingDist = computed(() => bookingDistData.value.rows);
  const bookingTotal = computed(() => bookingDistData.value.total);

  function buildSegs(rows: any[], total: number) {
    const circumference = 2 * Math.PI * 52;
    let acc = 0;
    return rows.map((row) => {
      const raw = total ? (row.count / total) * circumference : 0;
      const len = Math.max(raw - (raw > 8 ? 3 : 0), 0);
      const seg = { ...row, dash: `${len} ${circumference - len}`, offset: -acc };
      acc += raw;
      return seg;
    });
  }
  const applySegs = computed(() => buildSegs(applyDist.value, applyTotal.value));
  const bookingSegs = computed(() => buildSegs(bookingDist.value, bookingTotal.value));

  // ---------- 排行面板 ----------
  const rankPanels = computed(() => {
    const eqTotal = equipmentStatus.value.reduce((sum, item) => sum + num(item.total), 0);
    const eqMax = Math.max(...equipmentStatus.value.map((item) => num(item.total)), 1);
    const roomMax = Math.max(...roomTop.value.map((item) => num(item.cnt)), 1);
    const consMax = Math.max(...consumableTop.value.map((item) => num(item.total)), 1);
    const repMax = Math.max(...repairCostRaw.value.map((item) => num(item.cost)), 1);
    const repTotal = repairCostRaw.value.reduce((sum, item) => sum + num(item.cost), 0);

    return [
      {
        key: 'equipment',
        title: '设备状态分布',
        meta: `共 ${fmtNum(eqTotal)} 台`,
        rows: equipmentStatus.value.map((item) => {
          const status = String(item.status);
          return {
            name: EQUIPMENT_STATUS[status] || status,
            display: `${fmtNum(item.total)} 台`,
            width: `${pct(item.total, eqMax)}%`,
            color: EQUIPMENT_COLOR[status] || '#3b82f6',
          };
        }),
      },
      {
        key: 'room',
        title: '场地预约热度 TOP5',
        meta: '按预约单数',
        rows: roomTop.value.map((item) => ({
          name: item.name,
          display: `${fmtNum(item.cnt)} 次`,
          width: `${pct(item.cnt, roomMax)}%`,
          color: '#39c5cf',
        })),
      },
      {
        key: 'consumable',
        title: '耗材领用 TOP5',
        meta: '按领用数量',
        rows: consumableTop.value.map((item) => ({
          name: item.name,
          display: `${fmtNum(item.total)} 件`,
          width: `${pct(item.total, consMax)}%`,
          color: '#a371f7',
        })),
      },
      {
        key: 'repair',
        title: '近 6 个月维修成本',
        meta: `合计 ¥${money(repTotal)}`,
        rows: repairCostRaw.value.map((item) => ({
          name: item.month,
          display: `¥${money(item.cost)}`,
          width: `${pct(item.cost, repMax)}%`,
          color: '#f0883e',
        })),
      },
    ];
  });

  // ---------- 数据加载 ----------
  function load() {
    loading.value = true;
    loadError.value = false;
    getOverview()
      .then((res: any) => {
        const data = res || {};
        summary.value = data.summary || {};
        equipmentStatus.value = data.equipmentStatus || [];
        applyTrendRaw.value = data.applyTrend || [];
        roomTop.value = data.roomTop || [];
        repairCostRaw.value = data.repairCost || [];
        consumableTop.value = data.consumableTop || [];
        applyStatusRaw.value = data.applyStatus || [];
        bookingStatusRaw.value = data.bookingStatus || [];
        updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour12: false });
        loaded.value = true;
        if (!firstLoaded) {
          firstLoaded = true;
          trendKey.value += 1;
        }
      })
      .catch(() => {
        loadError.value = true;
      })
      .finally(() => {
        loading.value = false;
      });
  }

  onMounted(() => {
    load();
    timer = setInterval(load, 60000);
  });
  onUnmounted(() => timer && clearInterval(timer));
</script>

<style lang="less" scoped>
  .board {
    --bg: #0a0c0f;
    --card: #131619;
    --card-2: #0e1114;
    --line: #23272d;
    --line-soft: #1b1f24;
    --text: #e8edf3;
    --text-2: #a7aeb9;
    --muted: #6b7280;
    --blue: #3b82f6;
    --green: #3fb950;
    --orange: #f0883e;
    --danger: #f85149;

    min-height: calc(100vh - 120px);
    padding: 20px 22px 18px;
    border-radius: 14px;
    background:
      radial-gradient(920px 320px at 12% -12%, rgba(59, 130, 246, 0.1), transparent 62%),
      var(--bg);
    color: var(--text);
    font-variant-numeric: tabular-nums;
    transition: opacity 0.25s ease;

    &.is-loading {
      opacity: 0.7;
    }
  }

  /* ---------- 顶栏 ---------- */
  .board__bar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 16px;
  }
  .board__brand {
    display: flex;
    align-items: center;
    gap: 10px;
  }
  .board__mark {
    display: grid;
    place-items: center;
    width: 26px;
    height: 26px;
    border-radius: 8px;
    background: linear-gradient(145deg, #3b82f6, #1d4ed8);
    box-shadow: 0 2px 8px rgba(37, 99, 235, 0.35);
  }
  .board__title {
    margin: 0;
    font-size: 19px;
    font-weight: 650;
    letter-spacing: 0.4px;
    color: #fff;
  }
  .board__sub {
    margin: 3px 0 0;
    font-size: 11px;
    color: var(--muted);
  }
  .board__tools {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }
  .pill {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 28px;
    padding: 0 11px;
    border: 1px solid var(--line);
    border-radius: 999px;
    background: var(--card);
    color: #9aa2ad;
    font-size: 11.5px;
    white-space: nowrap;

    b {
      color: var(--text);
      font-weight: 600;
    }
    &.is-warn {
      border-color: rgba(240, 136, 62, 0.4);
      b {
        color: var(--orange);
      }
    }
    &.is-danger {
      border-color: rgba(248, 81, 73, 0.4);
      b {
        color: var(--danger);
      }
    }
  }
  .pill__dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    &.is-ok {
      background: var(--green);
      box-shadow: 0 0 6px rgba(63, 185, 80, 0.8);
    }
    &.is-bad {
      background: var(--danger);
      box-shadow: 0 0 6px rgba(248, 81, 73, 0.8);
    }
  }
  .pill--range {
    color: #8b949e;
    letter-spacing: 0.2px;
  }
  .seg {
    display: inline-flex;
    gap: 2px;
    padding: 2px;
    border: 1px solid var(--line);
    border-radius: 999px;
    background: var(--card);
  }
  .seg__btn {
    height: 24px;
    padding: 0 11px;
    border: 0;
    border-radius: 999px;
    background: transparent;
    color: #8b949e;
    font-size: 11.5px;
    cursor: pointer;
    transition: all 0.18s ease;

    &:hover {
      color: var(--text);
    }
    &.is-active {
      background: #eef1f5;
      color: #0d1013;
      font-weight: 600;
    }
  }
  .icon-btn {
    display: grid;
    place-items: center;
    width: 28px;
    height: 28px;
    border: 1px solid var(--line);
    border-radius: 50%;
    background: var(--card);
    color: #8b949e;
    cursor: pointer;
    transition: all 0.18s ease;

    &:hover {
      color: var(--text);
      border-color: #333941;
    }
    &.is-spin svg {
      animation: board-spin 0.9s linear infinite;
    }
  }
  @keyframes board-spin {
    to {
      transform: rotate(360deg);
    }
  }

  /* ---------- 卡片通用 ---------- */
  .card {
    display: flex;
    flex-direction: column;
    padding: 15px 17px 16px;
    border: 1px solid var(--line);
    border-radius: 13px;
    background: var(--card);
    transition: border-color 0.2s ease;

    &:hover {
      border-color: #2e343b;
    }
  }
  .card__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    margin-bottom: 12px;
    min-height: 20px;
  }
  .card__title {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    margin: 0;
    color: #dfe5ec;
    font-size: 13px;
    font-weight: 600;
    white-space: nowrap;

    svg {
      color: #8b949e;
      flex: 0 0 auto;
    }
  }
  .card__meta {
    color: var(--muted);
    font-size: 10.5px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .empty {
    margin: auto;
    padding: 18px 0;
    color: var(--muted);
    font-size: 11.5px;
    text-align: center;
  }

  /* ---------- 第一屏 ---------- */
  .board__hero {
    display: grid;
    grid-template-columns: 328px minmax(0, 1fr) 356px;
    gap: 12px;
    margin-bottom: 12px;
  }
  .kpis {
    display: grid;
    grid-template-columns: 1fr 1fr;
    grid-template-rows: repeat(3, 1fr);
    gap: 10px;
  }
  .kpi {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 4px;
    padding: 12px 8px;
    border: 1px solid var(--line);
    border-radius: 12px;
    background: var(--card);
    transition: border-color 0.2s ease;

    &:hover {
      border-color: #2e343b;
    }
  }
  .kpi__label {
    color: #8b949e;
    font-size: 11.5px;
    letter-spacing: 0.2px;
  }
  .kpi__value {
    color: #fff;
    font-size: 27px;
    font-weight: 650;
    line-height: 1.1;
    letter-spacing: -0.6px;
  }
  .kpi__unit {
    margin-left: 3px;
    color: #7d8590;
    font-size: 11px;
    font-style: normal;
    font-weight: 500;
    letter-spacing: 0;
  }
  .kpi__hint {
    color: var(--muted);
    font-size: 10.5px;
    text-align: center;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    max-width: 100%;
  }

  /* ---------- 柱状图 ---------- */
  .card--chart {
    min-width: 0;
  }
  .chart {
    display: flex;
    flex: 1;
    min-height: 214px;
    gap: 8px;
  }
  .chart__yaxis {
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    width: 26px;
    padding-bottom: 20px;
    color: #5f6672;
    font-size: 10px;
    text-align: right;
  }
  .chart__body {
    position: relative;
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }
  .chart__lines {
    position: absolute;
    inset: 0 0 20px 0;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    pointer-events: none;

    i {
      height: 1px;
      background: var(--line-soft);
    }
  }
  .chart__cols {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: stretch;
    gap: 5px;
    height: 100%;
  }
  .chart__col {
    display: flex;
    flex: 1;
    min-width: 0;
    flex-direction: column;
    align-items: center;
    justify-content: flex-end;
  }
  .chart__val {
    height: 15px;
    color: #7d8590;
    font-size: 10px;
    line-height: 15px;
    transition: color 0.15s ease;
  }
  .chart__track {
    display: flex;
    flex: 1;
    width: 100%;
    align-items: flex-end;
    justify-content: center;
  }
  .chart__track i {
    display: block;
    width: min(22px, 56%);
    border-radius: 4px 4px 2px 2px;
    background: linear-gradient(180deg, #5b9bff 0%, #2f6fed 100%);
    box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.12);
    transition: height 0.45s cubic-bezier(0.4, 0, 0.2, 1);
  }
  .chart__col:hover {
    .chart__val {
      color: #fff;
    }
    .chart__track i {
      background: linear-gradient(180deg, #7db2ff 0%, #3b82f6 100%);
    }
  }
  .chart__x {
    height: 20px;
    color: #5f6672;
    font-size: 9.5px;
    line-height: 20px;
    white-space: nowrap;
  }
  .chart__legend {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 6px;
    font-size: 10.5px;
  }
  .legend {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    color: #8b949e;
  }
  .legend--muted {
    color: #5f6672;
  }
  .legend__swatch {
    width: 7px;
    height: 7px;
    border-radius: 2px;
    &.legend__swatch--blue {
      background: var(--blue);
    }
  }

  /* ---------- 活跃度 ---------- */
  .card--heat {
    justify-content: space-between;
  }
  .heat {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .heat__block {
    display: flex;
    flex-direction: column;
    gap: 5px;
  }
  .heat__label {
    color: #5f6672;
    font-size: 9.5px;
    letter-spacing: 0.2px;
  }
  .heat__cells {
    display: grid;
    grid-template-columns: repeat(7, 1fr);
    gap: 6px;
  }
  .heat__cell {
    display: block;
    height: 34px;
    border-radius: 6px;
    background: #1c2025;
    transition: transform 0.15s ease, filter 0.15s ease;

    &:hover {
      transform: translateY(-1px);
      filter: brightness(1.25);
    }
  }
  .heat__stats {
    display: flex;
    justify-content: space-between;
    gap: 6px;
    padding: 9px 0 2px;
  }
  .heat__stat {
    display: flex;
    flex-direction: column;
    gap: 2px;

    b {
      color: #e8edf3;
      font-size: 14px;
      font-weight: 600;
    }
    span {
      color: var(--muted);
      font-size: 9.5px;
    }
  }
  .heat__foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding-top: 8px;
    border-top: 1px solid var(--line-soft);
    color: #5f6672;
    font-size: 9.5px;
  }
  .heat__scale {
    display: inline-flex;
    align-items: center;
    gap: 3px;

    i {
      width: 10px;
      height: 10px;
      border-radius: 3px;
    }
  }

  /* ---------- 第二屏 ---------- */
  .board__split {
    display: grid;
    grid-template-columns: minmax(0, 1.15fr) minmax(0, 1.15fr) minmax(0, 0.9fr);
    gap: 12px;
    margin-bottom: 12px;
  }
  .donut-wrap {
    display: flex;
    align-items: center;
    gap: 22px;
    flex: 1;
  }
  .donut {
    position: relative;
    flex: 0 0 auto;
    width: 148px;
    height: 148px;
  }
  .donut svg {
    width: 100%;
    height: 100%;
    transform: rotate(-90deg);
  }
  .donut circle {
    transition: stroke-dasharray 0.5s ease;
  }
  .donut__center {
    position: absolute;
    inset: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 1px;

    b {
      color: #fff;
      font-size: 22px;
      font-weight: 650;
      letter-spacing: -0.5px;
    }
    span {
      color: var(--muted);
      font-size: 10px;
    }
  }
  .dist {
    flex: 1;
    min-width: 0;
    margin: 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }
  .dist__item {
    display: grid;
    grid-template-columns: 8px minmax(0, 1fr) auto 44px;
    align-items: center;
    gap: 8px;
    font-size: 11.5px;
  }
  .dist__dot {
    width: 7px;
    height: 7px;
    border-radius: 2px;
  }
  .dist__label {
    color: #b6bdc7;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .dist__value {
    color: #e8edf3;
    font-weight: 600;
  }
  .dist__pct {
    color: var(--muted);
    font-size: 10.5px;
    text-align: right;
  }

  .todos {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
    flex: 1;
  }
  .todo {
    display: flex;
    flex-direction: column;
    justify-content: center;
    gap: 3px;
    padding: 12px 13px;
    border: 1px solid var(--line-soft);
    border-radius: 10px;
    background: var(--card-2);
  }
  .todo__num {
    color: #fff;
    font-size: 24px;
    font-weight: 650;
    line-height: 1.15;
    letter-spacing: -0.4px;

    &.is-warn {
      color: var(--orange);
    }
  }
  .todo__label {
    color: #8b949e;
    font-size: 10.5px;
  }

  /* ---------- 第三屏 ---------- */
  .board__quads {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 12px;
  }
  .card--rank {
    min-height: 232px;
  }
  .rank {
    display: flex;
    flex: 1;
    flex-direction: column;
    justify-content: space-between;
    gap: 10px;
  }
  .rank__row {
    margin: 0;
  }
  .rank__line {
    display: flex;
    align-items: center;
    gap: 7px;
    font-size: 11.5px;
  }
  .rank__dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    flex: 0 0 auto;
  }
  .rank__name {
    flex: 1;
    min-width: 0;
    color: #c2c9d3;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .rank__value {
    color: #8b949e;
    font-size: 10.5px;
    white-space: nowrap;
  }
  .rank__bar {
    display: block;
    height: 2px;
    margin: 6px 0 0 13px;
    border-radius: 2px;
    background: #1d2127;
    overflow: hidden;

    i {
      display: block;
      height: 100%;
      border-radius: 2px;
      opacity: 0.9;
      transition: width 0.45s ease;
    }
  }

  /* ---------- 页脚 ---------- */
  .board__foot {
    display: flex;
    justify-content: space-between;
    gap: 12px;
    margin-top: 14px;
    color: #5a616b;
    font-size: 10px;
  }

  @media (max-width: 1500px) {
    .board__hero {
      grid-template-columns: 300px minmax(0, 1fr);
    }
    .card--heat {
      grid-column: 1 / -1;
    }
    .heat__cells {
      grid-template-columns: repeat(7, 1fr);
    }
    .heat__cell {
      height: 30px;
    }
    .board__split {
      grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
    }
    .card--todo {
      grid-column: 1 / -1;
    }
    .todos {
      grid-template-columns: repeat(4, 1fr);
    }
  }

  @media (max-width: 1180px) {
    .board {
      padding: 16px 14px;
    }
    .board__hero,
    .board__split,
    .board__quads {
      grid-template-columns: minmax(0, 1fr);
    }
    .kpis {
      grid-template-columns: repeat(3, 1fr);
      grid-template-rows: repeat(2, 1fr);
    }
    .donut-wrap {
      gap: 16px;
    }
    .todos {
      grid-template-columns: 1fr 1fr;
    }
  }

  /* ================================================================
     v1.6 台面动效（深色看板）：读数滚动、发光柱帽、信号沿顶边跑动、LED 点亮、环形扫描
     ================================================================ */
  .board__mark {
    animation: board-mark-glow 3.6s ease-in-out infinite;
  }
  @keyframes board-mark-glow {
    0%,
    100% {
      box-shadow: 0 2px 8px rgba(37, 99, 235, 0.35);
    }
    50% {
      box-shadow: 0 2px 16px 2px rgba(59, 130, 246, 0.65);
    }
  }
  .pill__dot.is-ok {
    animation: eq-led-pulse-blue 2.2s ease-out infinite;
  }
  .pill__dot.is-bad {
    animation: eq-breathe 1.1s ease-in-out infinite;
  }
  .seg__btn:active {
    transform: scale(0.95);
  }

  /* 卡片：上浮入场；顶边一条 1px 蓝色信号线循环跑过 */
  .card {
    position: relative;
    animation: eq-rise-in 0.55s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 55ms + 60ms);

    &::before {
      content: '';
      position: absolute;
      top: 0;
      left: 14px;
      right: 14px;
      height: 1px;
      pointer-events: none;
      background: linear-gradient(90deg, transparent, rgba(96, 165, 250, 0.9), transparent) no-repeat;
      background-size: 34% 100%;
      background-position: -40% 0;
      animation: board-edge-run 5.6s linear infinite;
      opacity: 0.85;
    }
  }
  @keyframes board-edge-run {
    to {
      background-position: 140% 0;
    }
  }
  .board__hero .card:nth-child(2)::before {
    animation-delay: 0.6s;
  }
  .board__hero .card:nth-child(3)::before {
    animation-delay: 1.4s;
  }
  .board__split .card:nth-child(2)::before {
    animation-delay: 0.8s;
  }
  .board__split .card:nth-child(3)::before {
    animation-delay: 1.6s;
  }
  .board__quads .card:nth-child(2)::before {
    animation-delay: 0.5s;
  }
  .board__quads .card:nth-child(3)::before {
    animation-delay: 1s;
  }
  .board__quads .card:nth-child(4)::before {
    animation-delay: 1.5s;
  }

  /* KPI 读数卡：交错上浮，悬停轻抬 */
  .kpi {
    animation: eq-rise-in 0.55s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 55ms + 80ms);
    transition: border-color 0.2s ease, transform 0.2s var(--eq-ease-out), box-shadow 0.2s ease;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 10px 24px -16px rgba(59, 130, 246, 0.45);
    }
  }

  /* 柱状图：柱体生长 + 顶部发光柱帽 + 数值延迟浮现 */
  .chart__track i {
    position: relative;
    transform-origin: 50% 100%;
    animation: eq-bar-grow 0.8s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 30ms + 90ms);

    &::after {
      content: '';
      position: absolute;
      left: 0;
      right: 0;
      top: 0;
      height: 3px;
      border-radius: 2px;
      background: #cfe1ff;
      box-shadow: 0 0 9px rgba(91, 155, 255, 0.9);
    }
  }
  .chart__val {
    animation: eq-fade-in 0.4s ease backwards;
    animation-delay: calc(var(--i, 0) * 30ms + 520ms);
  }

  /* 活跃度：LED 点阵点亮 */
  .heat__cell {
    animation: eq-led-on 0.5s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 24ms + 220ms);
  }

  /* 环形图：分段长出 + 外圈扫描弧 */
  .donut__seg {
    animation: eq-donut-grow 0.95s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 110ms + 240ms);
  }
  .donut__sweep {
    stroke: #3b82f6;
    opacity: 0.65;
    stroke-dasharray: 22 368;
    transform-origin: 70px 70px;
    animation: eq-spin 6s linear infinite;
    filter: drop-shadow(0 0 3px rgba(59, 130, 246, 0.8));
  }
  .dist__item {
    animation: eq-rise-in 0.45s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 40ms + 280ms);
  }

  /* 待办卡：格子逐张上浮，警示读数心跳 */
  .todo {
    animation: eq-rise-in 0.5s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 55ms + 320ms);
  }
  .todo__num.is-warn {
    transform-origin: 50% 50%;
    animation: eq-beat 2.8s var(--eq-ease-io) infinite;
  }

  /* 排行条：行上浮 + 条生长 + 高光扫过 */
  .rank__row {
    animation: eq-rise-in 0.45s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 44ms + 340ms);
  }
  .rank__bar i {
    position: relative;
    overflow: hidden;
    transform-origin: 0 50%;
    animation: eq-bar-grow-x 0.85s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 44ms + 440ms);

    &::after {
      content: '';
      position: absolute;
      top: 0;
      bottom: 0;
      left: 0;
      width: 50%;
      background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.75), transparent);
      transform: translateX(-130%);
      animation: eq-sheen-x 3.4s var(--eq-ease-io) infinite;
      animation-delay: calc(var(--i, 0) * 160ms + 1.6s);
    }
  }
</style>