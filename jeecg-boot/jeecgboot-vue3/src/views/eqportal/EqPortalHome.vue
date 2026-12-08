<template>
  <div class="eqp">
    <!-- 平台头部：身份 + 搜索 + 今日概览 -->
    <section class="eqp-hero">
      <div class="eqp-hero__main">
        <span class="eqp-hero__eyebrow">LABORATORY SHARED RESOURCE PLATFORM</span>
        <h1 class="eqp-hero__title">实验室资源共建共享平台</h1>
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
        <a-button class="eqp-hero__board" @click="go('/board-center/eqBoard')">查看运营看板</a-button>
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

    <!-- 资源与待办 -->
    <div class="eqp-main">
      <div class="eqp-col">
        <section class="eqp-card">
          <header class="eqp-card__head">
            <h3 class="eqp-card__title">场地预约热度</h3>
            <span class="eqp-card__meta">近 30 天 TOP5</span>
          </header>
          <div v-for="(r, i) in roomTop" :key="r.name" class="eqp-rank">
            <span :class="['eqp-rank__no', i < 3 ? 'eqp-rank__no--top' : '']">{{ i + 1 }}</span>
            <span class="eqp-rank__name">{{ r.name }}</span>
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
  import { ref, computed, onMounted } from 'vue';
  import { useRouter } from 'vue-router';
  import { Icon } from '/@/components/Icon';
  import { useUserStore } from '/@/store/modules/user';
  import { usePermissionStore } from '/@/store/modules/permission';
  import { getPortalOverview, getLatestNotices } from './EqPortal.api';

  const router = useRouter();
  const userStore = useUserStore();
  const permissionStore = usePermissionStore();

  const keyword = ref('');
  const summary = ref<Record<string, any>>({});
  const equipmentStatus = ref<any[]>([]);
  const roomTop = ref<any[]>([]);
  const notices = ref<any[]>([]);
  const loading = ref(true);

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
    { name: '运营看板', desc: '指标、趋势与热度', path: '/board-center/eqBoard', icon: 'ant-design:bar-chart-outlined', color: '#1E8E5A', bg: '#EDF7F1' },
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

  function num(v: any) {
    const n = Number(v);
    return Number.isFinite(n) ? n : 0;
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
    const results = await Promise.allSettled([
      getPortalOverview(),
      getLatestNotices({ pageNo: 1, pageSize: 5, column: 'createTime', order: 'desc' }),
    ]);
    if (results[0].status === 'fulfilled') {
      const data: any = results[0].value || {};
      summary.value = data.summary || {};
      equipmentStatus.value = data.equipmentStatus || [];
      roomTop.value = data.roomTop || [];
    }
    if (results[1].status === 'fulfilled') {
      const data: any = results[1].value || {};
      notices.value = data.records || [];
    }
    loading.value = false;
  }

  onMounted(load);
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
  .eqp-hero__board {
    margin-top: auto;
    border-radius: 6px;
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

  /* ---------- 服务入口 ---------- */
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
    margin-bottom: 14px;
  }
  .eqp-card__title {
    margin: 0;
    font-size: 14px;
    font-weight: 600;
    color: var(--eq-ink);
  }
  .eqp-card__meta {
    font-size: 11px;
    color: var(--eq-muted);
  }
  .eqp-card__link {
    font-size: 11px;
    color: var(--eq-brand);
  }

  .eqp-rank {
    display: grid;
    grid-template-columns: 18px 96px minmax(0, 1fr) 54px;
    align-items: center;
    gap: 10px;
    padding: 7px 0;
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
    .eqp-hero__board {
      width: 100%;
    }
  }
</style>
