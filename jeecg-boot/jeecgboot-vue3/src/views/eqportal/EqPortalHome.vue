<template>
  <div class="eqp">
    <!-- 平台头部：身份 + 搜索 + 今日概览 -->
    <section class="eqp-hero">
      <div class="eqp-hero__main">
        <span class="eqp-hero__eyebrow">LABSHARE PLATFORM</span>
        <h1 class="eqp-hero__title">LabShare Platform</h1>
        <p class="eqp-hero__desc">设备 · 场地 · 耗材一体化资源池，借用、预约、领用、运维全流程在线办理</p>
        <div class="eqp-hero__search">
          <a-input-search
            v-model:value="keyword"
            placeholder="搜设备：示波器 / 交换机 / 树莓派 / 投影仪"
            enter-button="查找设备"
            size="large"
            allow-clear
            @search="goSearch"
          />
        </div>
      </div>

      <aside class="eqp-hero__side">
        <div class="eqp-hero__date">
          <span class="eqp-hero__day">{{ today.day }}</span>
          <span class="eqp-hero__week">{{ today.week }}</span>
        </div>
        <p class="eqp-hero__hello">{{ greeting }}，{{ realname }}</p>
        <div class="eqp-hero__todo">
          <span class="eqp-hero__todo-label">待处理</span>
          <b class="eqp-hero__todo-num">{{ todoCount }}</b>
          <span class="eqp-hero__todo-label">项</span>
        </div>
      </aside>
    </section>

    <!-- 平台指标 -->
    <section class="eqp-kpis">
      <div v-for="k in kpis" :key="k.label" class="eqp-kpi">
        <span class="eqp-kpi__label">{{ k.label }}</span>
        <span class="eqp-kpi__value">
          {{ k.value }}<i v-if="k.unit" class="eqp-kpi__unit">{{ k.unit }}</i>
        </span>
        <span class="eqp-kpi__hint">{{ k.hint }}</span>
      </div>
    </section>

    <!-- 服务入口：按权限展示 -->
    <section class="eqp-block">
      <header class="eqp-block__head">
        <div>
          <h2 class="eqp-block__title">服务入口</h2>
          <p class="eqp-block__sub">当前账号可见的业务入口，点击直接进入</p>
        </div>
        <span class="eqp-block__tag">{{ services.length }} 项可用</span>
      </header>
      <div class="eqp-services">
        <button v-for="s in services" :key="s.path" class="eqp-service" @click="go(s.path)">
          <span class="eqp-service__icon" :style="{ color: s.color, background: s.bg }">
            <Icon :icon="s.icon" :size="20" />
          </span>
          <span class="eqp-service__body">
            <span class="eqp-service__name">{{ s.name }}</span>
            <span class="eqp-service__desc">{{ s.desc }}</span>
          </span>
          <span class="eqp-service__arrow">→</span>
        </button>
      </div>
    </section>

    <!-- 运营概览：借用趋势 + 活跃度 -->
    <section class="eqp-block">
      <header class="eqp-block__head">
        <div>
          <h2 class="eqp-block__title">运营概览</h2>
          <p class="eqp-block__sub">
            {{ updatedAt ? `数据截至 ${updatedAt}` : '正在同步数据' }} · 每 60 秒自动刷新
          </p>
        </div>
        <div class="eqp-ops">
          <span class="eqp-chip">
            <i class="eqp-chip__dot" :class="loadError ? 'is-bad' : 'is-ok'"></i>
            {{ loadError ? '同步失败' : '数据正常' }}
          </span>
          <span class="eqp-chip">在借 <b>{{ num(summary.onLoanCount) }}</b> 单</span>
          <span class="eqp-chip" :class="{ 'is-warn': todoCount > 0 }">待办 <b>{{ todoCount }}</b> 项</span>
          <span class="eqp-chip" :class="{ 'is-danger': num(summary.lowStockCount) > 0 }">
            低库存 <b>{{ num(summary.lowStockCount) }}</b> 项
          </span>
          <span class="eqp-seg">
            <button
              v-for="opt in rangeOptions"
              :key="opt"
              type="button"
              class="eqp-seg__btn"
              :class="{ 'is-active': range === opt }"
              @click="range = opt"
            >
              近 {{ opt }} 天
            </button>
          </span>
          <button type="button" class="eqp-refresh" :class="{ 'is-spin': loading }" title="刷新数据" @click="load">
            <svg viewBox="0 0 16 16" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round">
              <path d="M13.4 8a5.4 5.4 0 1 1-1.7-3.9" />
              <path d="M13.6 2.2v3.1h-3.1" />
            </svg>
          </button>
        </div>
      </header>

      <div class="eqp-ops-grid">
        <!-- 借用申请趋势 -->
        <div class="eqp-panel">
          <header class="eqp-panel__head">
            <h3 class="eqp-panel__title">借用申请趋势</h3>
            <span class="eqp-panel__meta">近 {{ range }} 天 · 共 {{ trendTotal }} 单 · 峰值 {{ trendPeak }} 单</span>
          </header>
          <div class="eqp-chart">
            <div class="eqp-chart__yaxis">
              <span v-for="(tick, i) in axisTicks" :key="i">{{ tick }}</span>
            </div>
            <div class="eqp-chart__body">
              <div class="eqp-chart__lines">
                <i v-for="n in axisTicks.length" :key="n"></i>
              </div>
              <div class="eqp-chart__cols">
                <div
                  v-for="(d, i) in trendSeries"
                  :key="d.day"
                  class="eqp-chart__col"
                  :title="`${d.label} · ${d.cnt} 单`"
                >
                  <span class="eqp-chart__track">
                    <span class="eqp-chart__plot">
                      <i :style="{ height: barHeight(d.cnt) }"></i>
                      <em v-if="d.cnt" class="eqp-chart__val" :style="{ bottom: barHeight(d.cnt) }">{{ d.cnt }}</em>
                    </span>
                  </span>
                  <span class="eqp-chart__x">{{ showDayLabel(i) ? d.day : '' }}</span>
                </div>
              </div>
            </div>
          </div>
          <p v-if="!loading && !trendTotal" class="eqp-empty">该时间段暂无借用申请</p>
        </div>

        <!-- 活跃度 -->
        <div class="eqp-panel">
          <header class="eqp-panel__head">
            <h3 class="eqp-panel__title">活跃度</h3>
            <span class="eqp-panel__meta">近 14 天</span>
          </header>
          <div class="eqp-heat">
            <div v-for="row in heatRows" :key="row.key" class="eqp-heat__row">
              <span class="eqp-heat__label">{{ row.label }}</span>
              <div class="eqp-heat__cells">
                <span
                  v-for="cell in row.cells"
                  :key="cell.day"
                  class="eqp-heat__cell"
                  :style="{ background: heatColor(cell.cnt) }"
                  :title="`${cell.label} · ${cell.cnt} 单`"
                ></span>
              </div>
            </div>
          </div>
          <div class="eqp-heat__stats">
            <div class="eqp-heat__stat"><b>{{ heatStats.total }}</b><span>累计申请</span></div>
            <div class="eqp-heat__stat"><b>{{ heatStats.avg }}</b><span>日均</span></div>
            <div class="eqp-heat__stat"><b>{{ heatStats.peakLabel }}</b><span>峰值日</span></div>
          </div>
          <div class="eqp-heat__foot">
            <span>颜色越深，当天申请越多</span>
            <span class="eqp-heat__scale">少 <i v-for="c in heatScale" :key="c" :style="{ background: c }"></i> 多</span>
          </div>
        </div>
      </div>
    </section>

    <!-- 资源与待办 -->
    <div class="eqp-main">
      <div class="eqp-col">
        <!-- 状态分布：借用申请 + 场地预约 -->
        <section class="eqp-card">
          <header class="eqp-card__head">
            <h3 class="eqp-card__title">状态分布</h3>
            <span class="eqp-card__meta">借用申请 {{ applyTotal }} 单 · 场地预约 {{ bookingTotal }} 单</span>
          </header>
          <div class="eqp-donuts">
            <div class="eqp-donut-block">
              <p class="eqp-donut-block__title">借用申请状态</p>
              <div v-if="applyDist.length" class="eqp-donut-wrap">
                <div class="eqp-donut">
                  <svg viewBox="0 0 140 140">
                    <circle cx="70" cy="70" r="52" fill="none" stroke="#EEF1F3" stroke-width="15" />
                    <circle
                      v-for="seg in applySegs"
                      :key="seg.key"
                      cx="70"
                      cy="70"
                      r="52"
                      fill="none"
                      :stroke="seg.color"
                      stroke-width="15"
                      :stroke-dasharray="seg.dash"
                      :stroke-dashoffset="seg.offset"
                    />
                  </svg>
                  <div class="eqp-donut__center">
                    <b>{{ applyTotal }}</b>
                    <span>申请单</span>
                  </div>
                </div>
                <ul class="eqp-dist">
                  <li v-for="item in applyDist" :key="item.key" class="eqp-dist__item">
                    <i class="eqp-dist__dot" :style="{ background: item.color }"></i>
                    <span class="eqp-dist__label">{{ item.label }}</span>
                    <span class="eqp-dist__value">{{ item.count }}</span>
                    <span class="eqp-dist__pct">{{ item.pct }}%</span>
                  </li>
                </ul>
              </div>
              <p v-else class="eqp-empty">暂无申请数据</p>
            </div>

            <div class="eqp-donut-block">
              <p class="eqp-donut-block__title">场地预约状态</p>
              <div v-if="bookingDist.length" class="eqp-donut-wrap">
                <div class="eqp-donut">
                  <svg viewBox="0 0 140 140">
                    <circle cx="70" cy="70" r="52" fill="none" stroke="#EEF1F3" stroke-width="15" />
                    <circle
                      v-for="seg in bookingSegs"
                      :key="seg.key"
                      cx="70"
                      cy="70"
                      r="52"
                      fill="none"
                      :stroke="seg.color"
                      stroke-width="15"
                      :stroke-dasharray="seg.dash"
                      :stroke-dashoffset="seg.offset"
                    />
                  </svg>
                  <div class="eqp-donut__center">
                    <b>{{ bookingTotal }}</b>
                    <span>预约单</span>
                  </div>
                </div>
                <ul class="eqp-dist">
                  <li v-for="item in bookingDist" :key="item.key" class="eqp-dist__item">
                    <i class="eqp-dist__dot" :style="{ background: item.color }"></i>
                    <span class="eqp-dist__label">{{ item.label }}</span>
                    <span class="eqp-dist__value">{{ item.count }}</span>
                    <span class="eqp-dist__pct">{{ item.pct }}%</span>
                  </li>
                </ul>
              </div>
              <p v-else class="eqp-empty">暂无预约数据</p>
            </div>
          </div>
        </section>

        <!-- 四张排行面板 -->
        <div class="eqp-ranks">
          <section class="eqp-card">
            <header class="eqp-card__head">
              <h3 class="eqp-card__title">场地预约热度</h3>
              <span class="eqp-card__meta">近 30 天 TOP5</span>
            </header>
            <div v-for="(r, i) in roomTop" :key="r.name" class="eqp-rank">
              <span :class="['eqp-rank__no', i < 3 ? 'eqp-rank__no--top' : '']">{{ i + 1 }}</span>
              <span class="eqp-rank__name" :title="r.name">{{ r.name }}</span>
              <span class="eqp-rank__bar"><i :style="{ width: pct(r.cnt, maxRoom) }"></i></span>
              <span class="eqp-rank__val">{{ r.cnt }} 次</span>
            </div>
            <p v-if="!roomTop.length" class="eqp-empty">暂无预约数据，去「场地预约」下第一单</p>
          </section>

          <section class="eqp-card">
            <header class="eqp-card__head">
              <h3 class="eqp-card__title">设备状态分布</h3>
              <span class="eqp-card__meta">共 {{ equipmentCount }} 类 / {{ equipmentTotal }} 台</span>
            </header>
            <div v-for="e in equipmentStatus" :key="e.status" class="eqp-status">
              <span class="eqp-status__dot" :style="{ background: statusColor(e.status) }"></span>
              <span class="eqp-status__label">{{ statusText(e.status) }}</span>
              <span class="eqp-status__bar">
                <i :style="{ width: pct(e.cnt, maxStatus), background: statusColor(e.status) }"></i>
              </span>
              <span class="eqp-status__val">{{ e.cnt }} 类 · {{ e.total }} 台</span>
            </div>
            <p v-if="!equipmentStatus.length" class="eqp-empty">暂无设备数据</p>
          </section>

          <section class="eqp-card">
            <header class="eqp-card__head">
              <h3 class="eqp-card__title">耗材领用 TOP5</h3>
              <span class="eqp-card__meta">按领用数量</span>
            </header>
            <div v-for="(c, i) in consumableTop" :key="c.name" class="eqp-rank">
              <span :class="['eqp-rank__no', i < 3 ? 'eqp-rank__no--top' : '']">{{ i + 1 }}</span>
              <span class="eqp-rank__name" :title="c.name">{{ c.name }}</span>
              <span class="eqp-rank__bar"><i :style="{ width: pct(c.total, maxConsumable), background: '#C3B1E6' }"></i></span>
              <span class="eqp-rank__val">{{ c.total }} 件</span>
            </div>
            <p v-if="!consumableTop.length" class="eqp-empty">暂无领用数据</p>
          </section>

          <section class="eqp-card">
            <header class="eqp-card__head">
              <h3 class="eqp-card__title">近 6 个月维修成本</h3>
              <span class="eqp-card__meta">合计 ¥{{ repairTotal }}</span>
            </header>
            <div v-for="r in repairCost" :key="r.month" class="eqp-rank eqp-rank--plain">
              <span class="eqp-rank__name">{{ r.month }}</span>
              <span class="eqp-rank__bar"><i :style="{ width: pct(r.cost, maxRepair), background: '#EBC68A' }"></i></span>
              <span class="eqp-rank__val">¥{{ money(r.cost) }}</span>
            </div>
            <p v-if="!repairCost.length" class="eqp-empty">暂无维修记录</p>
          </section>
        </div>
      </div>

      <aside class="eqp-col eqp-col--side">
        <section class="eqp-card">
          <header class="eqp-card__head">
            <h3 class="eqp-card__title">我的待办</h3>
            <span class="eqp-card__meta">按角色汇总</span>
          </header>
          <button v-for="t in todos" :key="t.label" class="eqp-todo" @click="go(t.path)">
            <span class="eqp-todo__num" :class="{ 'eqp-todo__num--warn': t.count > 0 }">{{ t.count }}</span>
            <span class="eqp-todo__label">{{ t.label }}</span>
            <span class="eqp-todo__go">处理</span>
          </button>
        </section>

        <section class="eqp-card">
          <header class="eqp-card__head">
            <h3 class="eqp-card__title">最新通知</h3>
            <a class="eqp-card__link" @click="go('/service-center/eqNoticeList')">全部</a>
          </header>
          <div v-if="notices.length" class="eqp-notices">
            <a v-for="n in notices" :key="n.id" class="eqp-notice" @click="go('/service-center/eqNoticeList')">
              <span class="eqp-notice__dot" :class="{ 'eqp-notice__dot--unread': n.isRead !== '1' }"></span>
              <span class="eqp-notice__body">
                <span class="eqp-notice__title">{{ n.title }}</span>
                <span class="eqp-notice__time">{{ shortTime(n.createTime) }}</span>
              </span>
            </a>
          </div>
          <p v-else class="eqp-empty">暂无通知</p>
        </section>

        <section class="eqp-ai" @click="go('/eqai/assistant')">
          <div class="eqp-ai__head">
            <span class="eqp-ai__logo">AI</span>
            <span class="eqp-ai__title">实验室智能助手</span>
          </div>
          <p class="eqp-ai__desc">问库存、找空场地、查规则，一句话给答案</p>
          <span class="eqp-ai__link">去提问 →</span>
        </section>
      </aside>
    </div>
  </div>
</template>

<script lang="ts" name="eqportal-home" setup>
  import { ref, computed, onMounted, onUnmounted } from 'vue';
  import { useRouter } from 'vue-router';
  import { Icon } from '/@/components/Icon';
  import { useUserStore } from '/@/store/modules/user';
  import { usePermissionStore } from '/@/store/modules/permission';
  import { getPortalOverview, getLatestNotices } from './EqPortal.api';
  import { APPLY_STATUS } from '/@/views/equipment/applyStatus';
  import { BOOKING_STATUS } from '/@/views/eqbooking/EqBooking.data';

  const router = useRouter();
  const userStore = useUserStore();
  const permissionStore = usePermissionStore();

  /** 状态配色沿用主题令牌（低饱和状态色），不用看板的深色板 */
  const APPLY_COLOR: Record<string, string> = {
    '0': '#C2760A', // 待审批
    '1': '#1E8E5A', // 已通过
    '2': '#CF222E', // 已驳回
    '3': '#0969DA', // 已借出
    '4': '#8A9199', // 已归还
    '5': '#8C1D24', // 已超期（与已驳回拉开）
    '6': '#7C5CBF', // 待二级审批
    '7': '#C2C8CE', // 已取消
  };
  const BOOKING_COLOR: Record<string, string> = {
    '0': '#C2760A', // 待审核
    '1': '#1E8E5A', // 已通过
    '2': '#CF222E', // 已驳回
    '3': '#0969DA', // 使用中
    '4': '#8A9199', // 已完成
    '5': '#C2C8CE', // 已取消
    '6': '#8C1D24', // 已爽约
  };
  /** 活跃度色阶：白底上由浅到深的品牌蓝 */
  const HEAT_SCALE = ['#EEF1F3', '#D3E3F8', '#A6C6EF', '#5E9BE4', '#0969DA'];

  const keyword = ref('');
  const summary = ref<Record<string, any>>({});
  const equipmentStatus = ref<any[]>([]);
  const roomTop = ref<any[]>([]);
  const applyTrendRaw = ref<any[]>([]);
  const applyStatusRaw = ref<any[]>([]);
  const bookingStatusRaw = ref<any[]>([]);
  const consumableTop = ref<any[]>([]);
  const repairCost = ref<any[]>([]);
  const notices = ref<any[]>([]);
  const loading = ref(true);
  const loadError = ref(false);
  const updatedAt = ref('');

  const rangeOptions = [7, 14];
  const range = ref(14);
  let timer: any = null;

  const realname = computed(() => userStore.getUserInfo?.realname || userStore.getUserInfo?.username || '同学');

  const today = computed(() => {
    const d = new Date();
    const day = `${d.getMonth() + 1} 月 ${d.getDate()} 日`;
    const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    return { day, week };
  });

  const greeting = computed(() => {
    const h = new Date().getHours();
    if (h < 6) return '夜深了';
    if (h < 11) return '早上好';
    if (h < 14) return '中午好';
    if (h < 18) return '下午好';
    return '晚上好';
  });

  const todoCount = computed(() => {
    const s = summary.value;
    return (
      num(s.pendingBookingCount) + num(s.pendingTransferCount) + num(s.pendingDisposalCount) + num(s.lowStockCount)
    );
  });

  const kpis = computed(() => [
    { label: '在册设备', value: num(summary.value.equipmentTotal), unit: '台', hint: `${num(summary.value.equipmentCount)} 种品类` },
    { label: '当前可借', value: num(summary.value.equipmentAvailable), unit: '台', hint: '实时库存口径' },
    { label: '开放场地', value: num(summary.value.roomCount), unit: '个', hint: '实验室 / 机房 / 会议室' },
    { label: '耗材品类', value: num(summary.value.consumableCount), unit: '类', hint: `低于预警 ${num(summary.value.lowStockCount)} 项` },
    { label: '在借设备', value: num(summary.value.onLoanCount), unit: '台', hint: `累计申请 ${num(summary.value.applyCount)} 单` },
    { label: '今日预约', value: num(summary.value.todayBookingCount), unit: '单', hint: `待审核 ${num(summary.value.pendingBookingCount)} 单` },
  ]);

  const equipmentCount = computed(() => num(summary.value.equipmentCount));
  const equipmentTotal = computed(() => num(summary.value.equipmentTotal));

  const todos = computed(() => [
    { label: '场地预约待审核', count: num(summary.value.pendingBookingCount), path: '/equipment-center/eqRoomBooking' },
    { label: '资产调拨待审批', count: num(summary.value.pendingTransferCount), path: '/service-center/eqTransferList' },
    { label: '报废单待鉴定', count: num(summary.value.pendingDisposalCount), path: '/service-center/eqDisposalList' },
    { label: '耗材低于预警线', count: num(summary.value.lowStockCount), path: '/equipment-center/eqConsumableList' },
  ]);

  const SERVICES = [
    { name: '设备大厅', desc: '浏览与申请借用', path: '/equipment-center/eqEquipmentHall', icon: 'ant-design:appstore-outlined', color: '#0969DA', bg: '#EEF4FC' },
    { name: '场地预约', desc: '按时段预约实验室', path: '/equipment-center/eqRoomBooking', icon: 'ant-design:calendar-outlined', color: '#1E8E5A', bg: '#EDF7F1' },
    { name: '耗材领用', desc: '申领并跟踪发放', path: '/borrow-center/eqConsumeRecordList', icon: 'ant-design:inbox-outlined', color: '#C2760A', bg: '#FCF5E8' },
    { name: '借用申请', desc: '查看审批进度', path: '/borrow-center/eqApplyList', icon: 'ant-design:file-text-outlined', color: '#7C5CBF', bg: '#F3EFFA' },
    { name: '维修报修', desc: '故障上报与验收', path: '/service-center/eqRepairList', icon: 'ant-design:tool-outlined', color: '#CF222E', bg: '#FBEDEE' },
    { name: '资产调拨', desc: '跨场地位置变更', path: '/service-center/eqTransferList', icon: 'ant-design:swap-outlined', color: '#0969DA', bg: '#EEF4FC' },
    { name: '统计报表', desc: '利用率与费用导出', path: '/board-center/eqReport', icon: 'ant-design:bar-chart-outlined', color: '#1E8E5A', bg: '#EDF7F1' },
    { name: '智能助手', desc: '一句话查库存规则', path: '/eqai/assistant', icon: 'ant-design:message-outlined', color: '#5B6168', bg: '#F2F4F6' },
  ];

  const accessiblePaths = computed(() => {
    const paths = new Set<string>();
    const walk = (menus: any[]) => {
      (menus || []).forEach((m) => {
        if (m.path) paths.add(m.path);
        if (m.children?.length) walk(m.children);
      });
    };
    walk(permissionStore.getBackMenuList);
    return paths;
  });

  const services = computed(() => SERVICES.filter((s) => accessiblePaths.value.has(s.path)));

  const maxRoom = computed(() => Math.max(...roomTop.value.map((i) => num(i.cnt)), 1));
  const maxStatus = computed(() => Math.max(...equipmentStatus.value.map((i) => num(i.cnt)), 1));
  const maxConsumable = computed(() => Math.max(...consumableTop.value.map((i) => num(i.total)), 1));
  const maxRepair = computed(() => Math.max(...repairCost.value.map((i) => num(i.cost)), 1));
  const repairTotal = computed(() => repairCost.value.reduce((sum, item) => sum + num(item.cost), 0));

  function num(v: any) {
    const n = Number(v);
    return Number.isFinite(n) ? n : 0;
  }
  function money(v: any) {
    return num(v).toLocaleString('zh-CN', { maximumFractionDigits: 2 });
  }
  function pct(v: any, max: number) {
    const n = num(v);
    return `${Math.max(Math.round((n / (max || 1)) * 100), n > 0 ? 4 : 0)}%`;
  }
  function statusText(s: string) {
    return { '1': '正常可用', '2': '维修中', '3': '停用', '4': '已报废' }[s] || '其他';
  }
  function statusColor(s: string) {
    return { '1': '#1E8E5A', '2': '#C2760A', '3': '#8A9199', '4': '#CF222E' }[s] || '#0969DA';
  }
  function shortTime(t: string) {
    if (!t) return '';
    return String(t).slice(5, 16);
  }

  // ---------- 借用趋势（补齐无数据日期，避免 x 轴错位） ----------
  const trendMap = computed(() => {
    const map = new Map<string, number>();
    applyTrendRaw.value.forEach((item) => map.set(String(item.day), num(item.cnt)));
    return map;
  });

  const seriesAll = computed(() => {
    const cells: any[] = [];
    const now = new Date();
    for (let i = 13; i >= 0; i--) {
      const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() - i);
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
      (status) => APPLY_COLOR[status] || '#8A9199'
    )
  );
  const applyDist = computed(() => applyDistData.value.rows);
  const applyTotal = computed(() => applyDistData.value.total);

  const bookingDistData = computed(() =>
    buildDist(
      bookingStatusRaw.value,
      (status) => BOOKING_STATUS[status] || status,
      (status) => BOOKING_COLOR[status] || '#8A9199'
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

  function go(path: string) {
    router.push(path);
  }

  function goSearch(kw: string) {
    const q = (kw || '').trim();
    if (!q) return;
    router.push({ path: '/equipment-center/eqEquipmentHall', query: { keyword: q } });
  }

  async function load() {
    loading.value = true;
    loadError.value = false;
    const results = await Promise.allSettled([
      getPortalOverview(),
      getLatestNotices({ pageNo: 1, pageSize: 5, column: 'createTime', order: 'desc' }),
    ]);
    if (results[0].status === 'fulfilled') {
      const data: any = results[0].value || {};
      summary.value = data.summary || {};
      equipmentStatus.value = data.equipmentStatus || [];
      roomTop.value = data.roomTop || [];
      applyTrendRaw.value = data.applyTrend || [];
      applyStatusRaw.value = data.applyStatus || [];
      bookingStatusRaw.value = data.bookingStatus || [];
      consumableTop.value = data.consumableTop || [];
      repairCost.value = data.repairCost || [];
      updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour12: false });
    } else {
      loadError.value = true;
    }
    if (results[1].status === 'fulfilled') {
      const data: any = results[1].value || {};
      notices.value = data.records || [];
    }
    loading.value = false;
  }

  onMounted(() => {
    load();
    timer = setInterval(load, 60000);
  });
  onUnmounted(() => timer && clearInterval(timer));
</script>

<style lang="less" scoped>
  .eqp {
    max-width: 1440px;
    margin: 0 auto;
  }

  /* ---------- Hero ---------- */
  .eqp-hero {
    display: flex;
    gap: 24px;
    align-items: stretch;
    padding: 26px 28px;
    background: #fff;
    border: 1px solid var(--eq-line);
    border-radius: 10px;
  }
  .eqp-hero__main {
    flex: 1;
    min-width: 0;
  }
  .eqp-hero__eyebrow {
    display: block;
    font-size: 10px;
    letter-spacing: 2px;
    color: var(--eq-muted);
    margin-bottom: 10px;
  }
  .eqp-hero__title {
    margin: 0;
    font-size: 26px;
    line-height: 1.25;
    font-weight: 650;
    letter-spacing: 0.5px;
    color: var(--eq-ink);
  }
  .eqp-hero__desc {
    margin: 8px 0 18px;
    font-size: 13px;
    color: var(--eq-secondary);
  }
  .eqp-hero__search {
    max-width: 460px;
  }

  .eqp-hero__side {
    width: 228px;
    flex: none;
    display: flex;
    flex-direction: column;
    gap: 10px;
    padding-left: 24px;
    border-left: 1px solid var(--eq-line-soft);
  }
  .eqp-hero__date {
    display: flex;
    align-items: baseline;
    gap: 8px;
  }
  .eqp-hero__day {
    font-size: 22px;
    font-weight: 600;
    color: var(--eq-ink);
  }
  .eqp-hero__week {
    font-size: 12px;
    color: var(--eq-muted);
  }
  .eqp-hero__hello {
    margin: 0;
    font-size: 13px;
    color: var(--eq-secondary);
  }
  .eqp-hero__todo {
    display: flex;
    align-items: baseline;
    gap: 6px;
    padding: 8px 0 2px;
  }
  .eqp-hero__todo-label {
    font-size: 12px;
    color: var(--eq-muted);
  }
  .eqp-hero__todo-num {
    font-size: 24px;
    font-weight: 650;
    color: var(--eq-brand);
    line-height: 1;
  }

  /* ---------- KPI ---------- */
  .eqp-kpis {
    display: grid;
    grid-template-columns: repeat(6, minmax(0, 1fr));
    gap: 12px;
    margin: 16px 0;
  }
  .eqp-kpi {
    display: flex;
    flex-direction: column;
    gap: 5px;
    padding: 14px 16px 13px;
    background: #fff;
    border: 1px solid var(--eq-line);
    border-radius: 8px;
  }
  .eqp-kpi__label {
    font-size: 12px;
    color: var(--eq-muted);
  }
  .eqp-kpi__value {
    font-size: 24px;
    font-weight: 650;
    line-height: 1.1;
    color: var(--eq-ink);
    font-variant-numeric: tabular-nums;
  }
  .eqp-kpi__unit {
    font-size: 11px;
    font-weight: 400;
    color: var(--eq-muted);
    font-style: normal;
    margin-left: 3px;
  }
  .eqp-kpi__hint {
    font-size: 11px;
    color: var(--eq-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  /* ---------- 区块 ---------- */
  .eqp-block {
    background: #fff;
    border: 1px solid var(--eq-line);
    border-radius: 10px;
    padding: 20px 24px 22px;
    margin-bottom: 16px;
  }
  .eqp-block__head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 16px;
  }
  .eqp-block__title {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
    color: var(--eq-ink);
  }
  .eqp-block__sub {
    margin: 4px 0 0;
    font-size: 12px;
    color: var(--eq-muted);
  }
  .eqp-block__tag {
    font-size: 11px;
    color: var(--eq-brand);
    background: var(--eq-brand-soft);
    border: 1px solid #D7E3FF;
    border-radius: 999px;
    padding: 4px 10px;
  }
  .eqp-services {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 10px;
  }
  .eqp-service {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 14px;
    text-align: left;
    background: #FBFCFD;
    border: 1px solid var(--eq-line-soft);
    border-radius: 8px;
    cursor: pointer;
    transition: border-color 0.18s ease, background-color 0.18s ease, transform 0.18s ease;
  }
  .eqp-service:hover {
    border-color: #C9D6E4;
    background: #fff;
    transform: translateY(-1px);
  }
  .eqp-service__icon {
    flex: none;
    width: 36px;
    height: 36px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .eqp-service__body {
    display: flex;
    flex-direction: column;
    gap: 3px;
    min-width: 0;
    flex: 1;
  }
  .eqp-service__name {
    font-size: 13px;
    font-weight: 600;
    color: var(--eq-ink);
  }
  .eqp-service__desc {
    font-size: 11px;
    color: var(--eq-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .eqp-service__arrow {
    flex: none;
    font-size: 13px;
    color: #B7C2CE;
  }

  /* ---------- 运营概览：工具条 ---------- */
  .eqp-ops {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-end;
    gap: 8px;
  }
  .eqp-chip {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    height: 26px;
    padding: 0 10px;
    border: 1px solid var(--eq-line);
    border-radius: 999px;
    background: #fff;
    font-size: 11.5px;
    color: var(--eq-secondary);
    white-space: nowrap;

    b {
      font-weight: 600;
      color: var(--eq-ink);
      font-variant-numeric: tabular-nums;
    }
    &.is-warn {
      border-color: #F0D9AE;
      background: #FDF8EF;
      b {
        color: #C2760A;
      }
    }
    &.is-danger {
      border-color: #F1C5C8;
      background: #FDF3F4;
      b {
        color: #CF222E;
      }
    }
  }
  .eqp-chip__dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    &.is-ok {
      background: var(--eq-status-green);
    }
    &.is-bad {
      background: var(--eq-status-red);
    }
  }
  .eqp-seg {
    display: inline-flex;
    padding: 2px;
    border: 1px solid var(--eq-line);
    border-radius: 999px;
    background: #F7F8FA;
  }
  .eqp-seg__btn {
    height: 22px;
    padding: 0 10px;
    border: 0;
    border-radius: 999px;
    background: transparent;
    font-size: 11.5px;
    color: var(--eq-muted);
    cursor: pointer;
    transition: color 0.16s ease, background-color 0.16s ease;

    &:hover {
      color: var(--eq-text);
    }
    &.is-active {
      background: #fff;
      color: var(--eq-brand);
      font-weight: 600;
      box-shadow: 0 1px 2px rgba(23, 25, 28, 0.08);
    }
  }
  .eqp-refresh {
    display: grid;
    place-items: center;
    width: 26px;
    height: 26px;
    border: 1px solid var(--eq-line);
    border-radius: 50%;
    background: #fff;
    color: var(--eq-secondary);
    cursor: pointer;
    transition: border-color 0.16s ease, color 0.16s ease;

    &:hover {
      border-color: #C9D6E4;
      color: var(--eq-brand);
    }
    &.is-spin svg {
      animation: eqp-spin 0.9s linear infinite;
    }
  }
  @keyframes eqp-spin {
    to {
      transform: rotate(360deg);
    }
  }

  /* ---------- 运营概览：面板 ---------- */
  .eqp-ops-grid {
    display: grid;
    grid-template-columns: minmax(0, 1.7fr) minmax(0, 1fr);
    gap: 16px;
  }
  .eqp-panel {
    min-width: 0;
    display: flex;
    flex-direction: column;
    padding: 14px 16px 12px;
    border: 1px solid var(--eq-line-soft);
    border-radius: 8px;
    background: #FBFCFD;
  }
  .eqp-panel__head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 10px;
    margin-bottom: 12px;
  }
  .eqp-panel__title {
    margin: 0;
    font-size: 13px;
    font-weight: 600;
    color: var(--eq-ink);
  }
  .eqp-panel__meta {
    font-size: 11px;
    color: var(--eq-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  /* 借用申请趋势柱状图 */
  .eqp-chart {
    display: flex;
    flex: 1;
    gap: 8px;
    min-height: 196px;
  }
  .eqp-chart__yaxis {
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    width: 22px;
    padding: 16px 0 20px;
    font-size: 10px;
    color: var(--eq-muted);
    text-align: right;
    font-variant-numeric: tabular-nums;
  }
  .eqp-chart__body {
    position: relative;
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }
  .eqp-chart__lines {
    position: absolute;
    inset: 16px 0 20px 0;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    pointer-events: none;

    i {
      height: 1px;
      background: var(--eq-line-soft);
    }
  }
  .eqp-chart__cols {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: stretch;
    gap: 4px;
    height: 100%;
  }
  .eqp-chart__col {
    display: flex;
    flex: 1;
    min-width: 0;
    flex-direction: column;
    align-items: center;
    justify-content: flex-end;
  }
  /* 柱顶留 16px 放数值，柱体高度与 y 轴刻度严格对齐 */
  .eqp-chart__track {
    display: flex;
    flex: 1;
    width: 100%;
    padding-top: 16px;
  }
  .eqp-chart__plot {
    position: relative;
    display: flex;
    flex: 1;
    width: 100%;
    align-items: flex-end;
    justify-content: center;
  }
  .eqp-chart__val {
    position: absolute;
    left: 50%;
    margin-bottom: 3px;
    transform: translateX(-50%);
    font-size: 10px;
    font-style: normal;
    line-height: 1;
    color: var(--eq-muted);
    transition: color 0.15s ease;
  }
  .eqp-chart__plot i {
    display: block;
    width: min(20px, 58%);
    border-radius: 3px 3px 1px 1px;
    background: linear-gradient(180deg, #7FB1EE 0%, #0969DA 100%);
    transition: height 0.45s cubic-bezier(0.4, 0, 0.2, 1), filter 0.15s ease;
  }
  .eqp-chart__col:hover {
    .eqp-chart__val {
      color: var(--eq-ink);
    }
    .eqp-chart__plot i {
      filter: brightness(0.92);
    }
  }
  .eqp-chart__x {
    height: 20px;
    font-size: 9.5px;
    line-height: 20px;
    color: var(--eq-muted);
    white-space: nowrap;
    font-variant-numeric: tabular-nums;
  }

  /* 活跃度热力图 */
  .eqp-heat {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .eqp-heat__row {
    display: flex;
    flex-direction: column;
    gap: 5px;
  }
  .eqp-heat__label {
    font-size: 10px;
    color: var(--eq-muted);
    font-variant-numeric: tabular-nums;
  }
  .eqp-heat__cells {
    display: grid;
    grid-template-columns: repeat(7, 1fr);
    gap: 6px;
  }
  .eqp-heat__cell {
    display: block;
    height: 30px;
    border-radius: 4px;
    background: var(--eq-line-soft);
    transition: transform 0.15s ease, filter 0.15s ease;

    &:hover {
      transform: translateY(-1px);
      filter: brightness(0.94);
    }
  }
  .eqp-heat__stats {
    display: flex;
    justify-content: space-between;
    gap: 6px;
    padding: 12px 0 8px;
    margin-top: auto;
  }
  .eqp-heat__stat {
    display: flex;
    flex-direction: column;
    gap: 2px;

    b {
      font-size: 15px;
      font-weight: 650;
      color: var(--eq-ink);
      font-variant-numeric: tabular-nums;
    }
    span {
      font-size: 10.5px;
      color: var(--eq-muted);
    }
  }
  .eqp-heat__foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding-top: 8px;
    border-top: 1px solid var(--eq-line-soft);
    font-size: 10px;
    color: var(--eq-muted);
  }
  .eqp-heat__scale {
    display: inline-flex;
    align-items: center;
    gap: 3px;

    i {
      width: 10px;
      height: 10px;
      border-radius: 2px;
    }
  }

  /* ---------- 主区 ---------- */
  .eqp-main {
    display: grid;
    grid-template-columns: minmax(0, 1.55fr) minmax(320px, 1fr);
    gap: 16px;
    align-items: start;
    padding-bottom: 8px;
  }
  .eqp-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
    min-width: 0;
  }
  .eqp-card {
    background: #fff;
    border: 1px solid var(--eq-line);
    border-radius: 10px;
    padding: 18px 20px 16px;
  }
  .eqp-card__head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 10px;
    margin-bottom: 14px;
  }
  .eqp-card__title {
    margin: 0;
    font-size: 14px;
    font-weight: 600;
    color: var(--eq-ink);
    white-space: nowrap;
  }
  .eqp-card__meta {
    font-size: 11px;
    color: var(--eq-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .eqp-card__link {
    font-size: 11px;
    color: var(--eq-brand);
    cursor: pointer;
  }

  /* 状态分布环形图 */
  .eqp-donuts {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 20px;
  }
  .eqp-donut-block {
    min-width: 0;
  }
  .eqp-donut-block__title {
    margin: 0 0 10px;
    font-size: 12px;
    font-weight: 600;
    color: var(--eq-secondary);
  }
  .eqp-donut-wrap {
    display: flex;
    align-items: center;
    gap: 18px;
  }
  .eqp-donut {
    position: relative;
    flex: 0 0 auto;
    width: 132px;
    height: 132px;
  }
  .eqp-donut svg {
    width: 100%;
    height: 100%;
    transform: rotate(-90deg);
  }
  .eqp-donut circle {
    transition: stroke-dasharray 0.5s ease;
  }
  .eqp-donut__center {
    position: absolute;
    inset: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 1px;

    b {
      font-size: 20px;
      font-weight: 650;
      color: var(--eq-ink);
      font-variant-numeric: tabular-nums;
    }
    span {
      font-size: 10px;
      color: var(--eq-muted);
    }
  }
  .eqp-dist {
    flex: 1;
    min-width: 0;
    margin: 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }
  .eqp-dist__item {
    display: grid;
    grid-template-columns: 8px minmax(0, 1fr) auto 42px;
    align-items: center;
    gap: 8px;
    font-size: 11.5px;
  }
  .eqp-dist__dot {
    width: 7px;
    height: 7px;
    border-radius: 2px;
  }
  .eqp-dist__label {
    color: var(--eq-text);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .eqp-dist__value {
    color: var(--eq-ink);
    font-weight: 600;
    font-variant-numeric: tabular-nums;
  }
  .eqp-dist__pct {
    color: var(--eq-muted);
    font-size: 10.5px;
    text-align: right;
    font-variant-numeric: tabular-nums;
  }

  /* 排行面板 */
  .eqp-ranks {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 16px;
  }
  .eqp-rank {
    display: grid;
    grid-template-columns: 18px 120px minmax(0, 1fr) 54px;
    align-items: center;
    gap: 10px;
    padding: 7px 0;
  }
  .eqp-rank--plain {
    grid-template-columns: 64px minmax(0, 1fr) 64px;
  }
  .eqp-rank__no {
    font-size: 11px;
    font-weight: 600;
    color: var(--eq-muted);
    text-align: center;
  }
  .eqp-rank__no--top {
    color: var(--eq-brand);
  }
  .eqp-rank__name {
    font-size: 12px;
    color: var(--eq-text);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .eqp-rank__bar {
    height: 4px;
    background: #F0F2F4;
    border-radius: 2px;
    overflow: hidden;
  }
  .eqp-rank__bar i {
    display: block;
    height: 100%;
    background: #9EC0E8;
    border-radius: 2px;
    transition: width 0.45s ease;
  }
  .eqp-rank__val {
    font-size: 11px;
    color: var(--eq-muted);
    text-align: right;
    font-variant-numeric: tabular-nums;
  }

  .eqp-status {
    display: grid;
    grid-template-columns: 8px 64px minmax(0, 1fr) 82px;
    align-items: center;
    gap: 10px;
    padding: 7px 0;
  }
  .eqp-status__dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
  }
  .eqp-status__label {
    font-size: 12px;
    color: var(--eq-text);
  }
  .eqp-status__bar {
    height: 4px;
    background: #F0F2F4;
    border-radius: 2px;
    overflow: hidden;
  }
  .eqp-status__bar i {
    display: block;
    height: 100%;
    border-radius: 2px;
    opacity: 0.75;
  }
  .eqp-status__val {
    font-size: 11px;
    color: var(--eq-muted);
    text-align: right;
    font-variant-numeric: tabular-nums;
  }

  /* ---------- 侧栏 ---------- */
  .eqp-todo {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
    padding: 9px 8px;
    border: none;
    border-radius: 6px;
    background: transparent;
    cursor: pointer;
    transition: background-color 0.16s ease;
  }
  .eqp-todo:hover {
    background: #F7F8FA;
  }
  .eqp-todo__num {
    flex: none;
    width: 34px;
    font-size: 17px;
    font-weight: 650;
    color: var(--eq-muted);
    text-align: center;
    font-variant-numeric: tabular-nums;
  }
  .eqp-todo__num--warn {
    color: #C2760A;
  }
  .eqp-todo__label {
    flex: 1;
    text-align: left;
    font-size: 12px;
    color: var(--eq-text);
  }
  .eqp-todo__go {
    font-size: 11px;
    color: var(--eq-brand);
  }

  .eqp-notices {
    display: flex;
    flex-direction: column;
  }
  .eqp-notice {
    display: flex;
    gap: 8px;
    padding: 8px 0;
    border-bottom: 1px dashed var(--eq-line-soft);
    cursor: pointer;
  }
  .eqp-notice:last-child {
    border-bottom: none;
  }
  .eqp-notice__dot {
    flex: none;
    width: 5px;
    height: 5px;
    margin-top: 5px;
    border-radius: 50%;
    background: #D3D9DF;
  }
  .eqp-notice__dot--unread {
    background: var(--eq-brand);
  }
  .eqp-notice__body {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 10px;
    min-width: 0;
    flex: 1;
  }
  .eqp-notice__title {
    font-size: 12px;
    color: var(--eq-text);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .eqp-notice__time {
    flex: none;
    font-size: 10px;
    color: var(--eq-muted);
  }

  .eqp-ai {
    padding: 16px 18px;
    border-radius: 10px;
    border: 1px solid #D7E3FF;
    background: #F7FAFF;
    cursor: pointer;
    transition: border-color 0.18s ease;
  }
  .eqp-ai:hover {
    border-color: #A9C6F0;
  }
  .eqp-ai__head {
    display: flex;
    align-items: center;
    gap: 8px;
  }
  .eqp-ai__logo {
    width: 24px;
    height: 24px;
    border-radius: 6px;
    background: #0969DA;
    color: #fff;
    font-size: 9px;
    font-weight: 700;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .eqp-ai__title {
    font-size: 13px;
    font-weight: 600;
    color: var(--eq-ink);
  }
  .eqp-ai__desc {
    margin: 8px 0 6px;
    font-size: 11.5px;
    line-height: 1.6;
    color: var(--eq-secondary);
  }
  .eqp-ai__link {
    font-size: 11px;
    color: var(--eq-brand);
  }

  .eqp-empty {
    margin: 8px 0 4px;
    font-size: 12px;
    color: var(--eq-muted);
  }

  @media (max-width: 1200px) {
    .eqp-kpis {
      grid-template-columns: repeat(3, minmax(0, 1fr));
    }
    .eqp-services {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
    .eqp-ops-grid,
    .eqp-main {
      grid-template-columns: 1fr;
    }
  }
  @media (max-width: 760px) {
    .eqp-hero {
      flex-direction: column;
    }
    .eqp-hero__side {
      width: auto;
      padding-left: 0;
      padding-top: 14px;
      border-left: none;
      border-top: 1px solid var(--eq-line-soft);
    }
    .eqp-block__head {
      flex-direction: column;
      gap: 10px;
    }
    .eqp-ops {
      justify-content: flex-start;
    }
    .eqp-donuts,
    .eqp-ranks {
      grid-template-columns: 1fr;
    }
  }
</style>
