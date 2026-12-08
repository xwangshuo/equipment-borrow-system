<template>
  <div class="eq-home">
    <!-- 页头 -->
    <section class="eq-home__head">
      <div class="eq-home__head-copy">
        <h1 class="eq-home__title">运营工作台</h1>
        <div class="eq-home__head-meta">
          <span class="eq-home__role">当前角色 · {{ roleLabel }}</span>
          <span class="eq-home__range">数据范围：{{ scopeLabel }} · 共 {{ applyTotal }} 条申请</span>
        </div>
      </div>
      <div class="eq-home__head-actions">
        <a-button v-if="canAccess('/borrow-center/eqApplyList')" class="eq-home__btn--default" @click="go('/borrow-center/eqApplyList')">
          查看全部
        </a-button>
        <a-button
          v-if="canAccess('/borrow-center/eqApplyList')"
          type="primary"
          class="eq-home__btn--primary"
          @click="goCreateApply"
        >
          <PlusOutlined />
          新建申请
        </a-button>
      </div>
    </section>

    <!-- 指标带 -->
    <section class="eq-stats">
      <div class="eq-stats__item">
        <span class="eq-stats__label">设备总数</span>
        <strong class="eq-stats__value">{{ stats.equipmentTotal ?? '—' }}</strong>
      </div>
      <div class="eq-stats__item">
        <span class="eq-stats__label">可借设备</span>
        <strong class="eq-stats__value">{{ stats.availableTotal ?? '—' }}</strong>
      </div>
      <div class="eq-stats__item">
        <span class="eq-stats__label">待审批（含二级）</span>
        <strong class="eq-stats__value">{{ stats.pendingApply ?? '—' }}</strong>
      </div>
      <div class="eq-stats__item">
        <span class="eq-stats__label">超期未还</span>
        <strong class="eq-stats__value eq-stats__value--red">{{ stats.overdueApply ?? '—' }}</strong>
      </div>
    </section>

    <!-- 状态胶囊行 -->
    <section class="eq-capsules">
      <button
        v-for="c in statusCapsules"
        :key="c.key"
        type="button"
        class="eq-capsule"
        :aria-pressed="c.key === activeTab"
        :class="{ 'eq-capsule--active': c.key === activeTab }"
        @click="activeTab = c.key"
      >
        {{ c.label }} <span class="eq-capsule__count">{{ c.count }}</span>
      </button>
      <span class="eq-capsules__note">按当前角色动态显示</span>
    </section>

    <!-- 主区：待处理 + 右栏预警 -->
    <div class="eq-home__grid">
      <!-- 左：待处理申请 -->
      <section class="eq-panel">
        <header class="eq-panel__head">
          <h3>{{ panelTitle }}</h3>
        </header>

        <div v-if="loading" class="eq-panel__loading">
          <a-skeleton active :paragraph="{ rows: 4 }" />
        </div>
        <div v-else-if="visibleApplies.length" class="eq-issue-list">
          <div v-for="item in visibleApplies" :key="item.id" class="eq-issue">
            <div class="eq-issue__main">
              <b class="eq-issue__title">{{ item.equipmentName || '未命名设备' }} 借用申请</b>
              <small class="eq-issue__sub"
                >#{{ item.applyNo || '—' }} · {{ item.applicantName || '未填写' }} · {{ formatRange(item.startTime, item.endTime) }}</small
              >
            </div>
            <span class="eq-issue__status" :class="`eq-status eq-status--${applyStatusMeta(item.status).tone}`">
              <i class="eq-status__dot"></i>{{ applyStatusMeta(item.status).label }}
            </span>
            <a class="eq-issue__action" @click="go('/borrow-center/eqApplyList')">{{ actionLabelFor(item.status) }}</a>
          </div>
        </div>
        <a-empty v-else class="eq-panel__empty" :description="`暂无${activeCapsuleLabel}的申请`" />
      </section>

      <!-- 右：预警栏 -->
      <aside class="eq-rail">
        <section class="eq-panel eq-panel--rail">
          <header class="eq-panel__head">
            <h3>时间预警</h3>
          </header>
          <p class="eq-rail__line">每日 08:00 扫描超期、08:30 预提醒，启动时补跑</p>
          <p class="eq-rail__line">
            24 小时内到期 {{ dueSoon.length }} 笔<template v-if="dueSoon.length"
              >：<span class="eq-rail__text--red">{{ dueSoon.map((e) => e.equipmentName).join('、') }}</span></template
            >
          </p>
          <p class="eq-rail__line">通知共 {{ noticeTotal }} 条</p>
          <a class="eq-rail__link" @click="go('/service-center/eqNoticeList')">查看通知</a>
        </section>

        <section class="eq-panel eq-panel--rail">
          <header class="eq-panel__head">
            <h3>库存预警</h3>
          </header>
          <p class="eq-rail__line" v-if="zeroStock.length">
            可借为 0：<span class="eq-rail__text--red">{{ zeroStock.map((e) => e.equipmentName).join('、') }}</span>
          </p>
          <p class="eq-rail__line" v-else>可借为 0：无</p>
          <p class="eq-rail__line">维修中 {{ stats.repairing ?? 0 }} 类设备</p>
          <a class="eq-rail__link" @click="go('/equipment-center/eqEquipmentList')">查看设备台账</a>
          <a class="eq-rail__link" @click="go('/service-center/eqRepairList')">查看维修记录</a>
        </section>

        <section class="eq-panel eq-panel--rail">
          <header class="eq-panel__head">
            <h3>分类库存</h3>
          </header>
          <div class="eq-segment" aria-hidden="true">
            <span
              v-for="cat in categoryStock"
              :key="cat.id"
              class="eq-segment__bar"
              :style="{ width: `${categorySegmentWidth(cat)}%`, background: segmentColor(cat.idx) }"
            ></span>
          </div>
          <ul class="eq-category">
            <li v-for="cat in categoryStock" :key="cat.id">
              <span class="eq-category__name">{{ cat.name }}</span>
              <span class="eq-category__num">{{ cat.available }}/{{ cat.total }}</span>
            </li>
          </ul>
        </section>
      </aside>
    </div>

    <!-- 底部流程条 -->
    <footer class="eq-home__footer">
      <div class="eq-flow">
        <template v-for="(step, index) in processSteps" :key="step">
          <span class="eq-flow__step"><i>{{ String(index + 1).padStart(2, '0') }}</i>{{ step }}</span>
          <span v-if="index < processSteps.length - 1" class="eq-flow__arrow">→</span>
        </template>
      </div>
      <span class="eq-home__footer-note">超 7 天转院系负责人 · 库存由条件更新扣减</span>
    </footer>
  </div>
</template>

<script lang="ts" setup>
  import { computed, onMounted, reactive, ref } from 'vue';
  import { useRouter } from 'vue-router';
  import { PlusOutlined } from '@ant-design/icons-vue';
  import { defHttp } from '/@/utils/http/axios';
  import { getStatusCounts } from '/@/views/eqapply/EqApply.api';
  import { applyStatusMeta } from '/@/views/equipment/applyStatus';
  import { usePermissionStore } from '/@/store/modules/permission';
  import { useUserStore } from '/@/store/modules/user';
  import { usePermission } from '/@/hooks/web/usePermission';

  interface StatState {
    equipmentTotal: number | null;
    availableTotal: number | null;
    pendingApply: number | null;
    overdueApply: number | null;
    repairing: number | null;
  }

  const router = useRouter();
  const userStore = useUserStore();
  const permissionStore = usePermissionStore();
  const { hasPermission } = usePermission();

  /** 超级管理员账号权限是全集，直接显示系统管理员，避免被识别成“分管校领导” */
  const isSuperAdmin = computed(() => userStore.getUserInfo?.username === 'admin');

  /** 与后端 EqApplyController.canSeeAll 保持一致：有审批/借还/导出权限的账号看全量，其余只看本人 */
  const canSeeAll = computed(() =>
    hasPermission([
      'eqapply:eq_apply:approve',
      'eqapply:eq_apply:approve2',
      'eqapply:eq_apply:approveSpecial',
      'eqapply:eq_apply:lend',
      'eqapply:eq_apply:returnBack',
      'eqapply:eq_apply:exportXls',
      'eqapply:eq_apply:manageAll',
    ])
  );
  const scopeLabel = computed(() => (canSeeAll.value ? '全部' : '本人'));

  const accessiblePaths = computed(() => {
    const paths = new Set<string>();
    const walk = (menus: any[]) => {
      (menus || []).forEach((menu) => {
        if (menu.path) paths.add(menu.path);
        if (menu.children?.length) walk(menu.children);
      });
    };
    walk(permissionStore.getBackMenuList);
    return paths;
  });

  function canAccess(path: string) {
    return accessiblePaths.value.has(path);
  }

  const loading = ref(true);
  const applyList = ref<any[]>([]);
  const equipmentList = ref<any[]>([]);
  const categoryMap = reactive<Record<string, string>>({});

  const stats = reactive<StatState>({
    equipmentTotal: null,
    availableTotal: null,
    pendingApply: null,
    overdueApply: null,
    repairing: null,
  });

  const activeTab = ref('0');
  const applyTotalCount = ref(0);
  const noticeTotal = ref(0);
  /** 24 小时内到期的借用单（接口按当前账号数据范围过滤） */
  const dueSoon = ref<any[]>([]);
  const statusCounts = reactive<Record<string, number>>({});

  /** 角色标签按权限位推导：优先特批/二级/一级审批，其次看是否有数据范围权限。
   *  原来的 userStore.getUserInfo.roles 后端并不返回，导致所有人恒显示“系统管理员”。 */
  const roleLabel = computed(() => {
    if (isSuperAdmin.value) return '系统管理员';
    if (hasPermission('eqapply:eq_apply:approveSpecial')) return '分管校领导';
    if (hasPermission('eqapply:eq_apply:approve2')) return '二级审批';
    if (hasPermission('eqapply:eq_apply:approve')) return '一级审批';
    if (canSeeAll.value) return '设备管理员';
    return '普通用户';
  });

  const applyTotal = computed(() => applyTotalCount.value);

  const statusCapsules = computed(() => [
    { key: '0', label: '待审批', count: Number(statusCounts['0'] || 0) },
    { key: '6', label: '待二级审批', count: Number(statusCounts['6'] || 0) },
    { key: '3', label: '已借出', count: Number(statusCounts['3'] || 0) },
    { key: '4', label: '已归还', count: Number(statusCounts['4'] || 0) },
    { key: '5', label: '已超期', count: Number(statusCounts['5'] || 0) },
  ]);

  const visibleApplies = computed(() => {
    if (activeTab.value === 'all') return applyList.value;
    return applyList.value.filter((a) => String(a.status) === activeTab.value);
  });

  const activeCapsuleLabel = computed(() => {
    const hit = statusCapsules.value.find((c) => c.key === activeTab.value);
    return hit ? hit.label : '全部';
  });

  const panelTitle = computed(() =>
    activeTab.value === '0' ? '待处理申请' : `${activeCapsuleLabel.value}的申请`
  );

  const zeroStock = computed(() => equipmentList.value.filter((e) => Number(e.availableNum || 0) === 0));

  const categoryStock = computed(() => {
    const map = new Map<string, { id: string; name: string; available: number; total: number; idx: number }>();
    equipmentList.value.forEach((e) => {
      const catId = e.categoryId || 'unknown';
      if (!map.has(catId)) {
        map.set(catId, { id: catId, name: categoryMap[catId] || '未分类', available: 0, total: 0, idx: map.size });
      }
      const item = map.get(catId)!;
      item.available += Number(e.availableNum || 0);
      item.total += Number(e.totalNum || 0);
    });
    return [...map.values()];
  });

  function categorySegmentWidth(cat: { total: number }) {
    const total = categoryStock.value.reduce((sum, c) => sum + c.total, 0);
    if (!total) return 0;
    return Math.max(8, Math.round(((cat.total / total) * 100)));
  }

  function segmentColor(idx: number) {
    const palette = ['#0969DA', '#1E8E5A', '#5B8DEF', '#8A9199', '#C2760A', '#6E7681'];
    return palette[idx % palette.length];
  }

  const processSteps = ['提交申请', '一级审批', '二级审批', '借出', '归还'];

  function go(path: string) {
    router.push(path);
  }

  /** 直接落到申请页并打开新建弹窗，避免“新建申请”按钮只是跳到列表 */
  function goCreateApply() {
    router.push({ path: '/borrow-center/eqApplyList', query: { action: 'add' } });
  }

  function formatRange(start: string, end: string) {
    if (!start && !end) return '未填写借用时段';
    const formatter = (value: string) => (value ? value.replace('T', ' ').slice(5, 16) : '—');
    return `${formatter(start)} 至 ${formatter(end)}`;
  }

  /** 首页待处理列表的动作文案：没有对应操作权限时统一显示“查看”，避免跳过去却看不到按钮 */
  function actionLabelFor(status?: string | number) {
    const s = String(status ?? '');
    if (s === '0' && hasPermission('eqapply:eq_apply:approve')) return '审批';
    if (s === '6' && hasPermission('eqapply:eq_apply:approve2')) return '二级审批';
    if (s === '3' && hasPermission('eqapply:eq_apply:returnBack')) return '归还';
    if (s === '5' && hasPermission('eqapply:eq_apply:returnBack')) return '催还';
    return '查看';
  }

  async function fetchRecords(url: string, params: Record<string, any> = {}) {
    try {
      const res: any = await defHttp.get(
        { url, params: { pageNo: 1, pageSize: 1000, ...params } },
        { errorMessageMode: 'none' }
      );
      return { records: res?.records || [], total: Number(res?.total ?? 0) };
    } catch {
      return { records: [], total: 0 };
    }
  }

  async function loadDashboard() {
    loading.value = true;

    const [applyRes, equipRes, catRes, noticeRes, countRes] = await Promise.all([
      fetchRecords('/eqapply/eqApply/list'),
      fetchRecords('/eqequipment/eqEquipment/list'),
      fetchRecords('/equipment/eqCategory/list'),
      fetchRecords('/eqnotice/eqNotice/list'),
      getStatusCounts().catch(() => null),
    ]);

    applyList.value = applyRes.records;
    applyTotalCount.value = applyRes.total;
    equipmentList.value = equipRes.records;
    catRes.records.forEach((item: any) => {
      categoryMap[item.id] = item.categoryName;
    });
    noticeTotal.value = noticeRes.total;

    if (countRes && typeof countRes === 'object') {
      Object.keys(countRes).forEach((k) => (statusCounts[k] = Number(countRes[k] || 0)));
    }

    // 指标口径：设备数与可借数都按“台数”汇总（sum(total_num) / sum(available_num)），
    // 申请数统一走 statusCount，维修中按设备状态计数，避免“种类数”和“台数”混用。
    stats.equipmentTotal = equipRes.records.reduce((sum, e) => sum + Number(e.totalNum || 0), 0);
    stats.availableTotal = equipRes.records.reduce((sum, e) => sum + Number(e.availableNum || 0), 0);
    stats.pendingApply = Number(statusCounts['0'] || 0) + Number(statusCounts['6'] || 0);
    stats.overdueApply = Number(statusCounts['5'] || 0);
    stats.repairing = equipRes.records.filter((e) => String(e.status) === '2').length;

    loadDueSoon();

    loading.value = false;
  }

  /** 首页预警：24 小时内到期的已借出单，接口已按当前账号的数据范围过滤 */
  async function loadDueSoon() {
    try {
      const res: any = await defHttp.get(
        { url: '/eqapply/eqApply/dueSoon', params: { hours: 24, limit: 5 } },
        { errorMessageMode: 'none' }
      );
      dueSoon.value = Array.isArray(res) ? res : [];
    } catch {
      dueSoon.value = [];
    }
  }

  onMounted(loadDashboard);
</script>

<style lang="less" scoped>
  .eq-home {
    max-width: 1440px;
    margin: 0 auto;
    color: #2b2f33;
  }

  /* 页头 */
  .eq-home__head {
    display: flex;
    padding: 4px 0 18px;
    align-items: flex-end;
    justify-content: space-between;
    gap: 16px;
  }

  .eq-home__title {
    margin: 0;
    color: #17191c;
    font-size: 24px;
    font-weight: 600;
    letter-spacing: -0.3px;
  }

  .eq-home__head-meta {
    display: flex;
    margin-top: 8px;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
  }

  .eq-home__role {
    display: inline-flex;
    padding: 3px 10px;
    border: 1px solid #e5e8eb;
    border-radius: 4px;
    background: #fff;
    color: #5b6168;
    font-size: 12px;
  }

  .eq-home__range {
    color: #8a9199;
    font-size: 12px;
  }

  .eq-home__head-actions {
    display: flex;
    flex-shrink: 0;
    gap: 10px;
  }

  .eq-home__btn--default.ant-btn {
    color: #2b2f33;
    border-color: #e5e8eb;
    background: #fff;
  }

  .eq-home__btn--default.ant-btn:hover {
    color: #0969da;
    border-color: #0969da;
    background: #f7f8fa;
  }

  .eq-home__btn--primary.ant-btn {
    color: #fff;
    border-color: #17191c;
    background: #17191c;
    box-shadow: none;

    &:hover {
      color: #fff;
      border-color: #2b2f33;
      background: #2b2f33;
    }
  }

  /* 指标带 */
  .eq-stats {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    border: 1px solid #e5e8eb;
    border-radius: 8px;
    background: #fff;
  }

  .eq-stats__item {
    padding: 18px 20px;
    border-right: 1px solid #eef1f3;

    &:last-child {
      border-right: 0;
    }
  }

  .eq-stats__label {
    display: block;
    margin-bottom: 8px;
    color: #5b6168;
    font-size: 12px;
  }

  .eq-stats__value {
    color: #17191c;
    font-size: 24px;
    font-weight: 600;
    letter-spacing: -0.3px;
    font-variant-numeric: tabular-nums;

    &--red {
      color: #cf222e;
    }
  }

  /* 状态胶囊 */
  .eq-capsules {
    display: flex;
    margin: 16px 0;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
  }

  .eq-capsule {
    display: inline-flex;
    padding: 6px 12px;
    border: 1px solid #e5e8eb;
    border-radius: 4px;
    background: #fff;
    color: #2b2f33;
    font-size: 12px;
    cursor: pointer;
    transition: border-color 180ms cubic-bezier(0.215, 0.61, 0.355, 1), background-color 180ms cubic-bezier(0.215, 0.61, 0.355, 1),
      color 180ms cubic-bezier(0.215, 0.61, 0.355, 1);

    .eq-capsule__count {
      margin-left: 6px;
      color: #8a9199;
      font-variant-numeric: tabular-nums;
    }

    &:hover {
      border-color: #c9cfd6;
    }

    &--active {
      border-color: #17191c;
      background: #17191c;
      color: #fff;

      .eq-capsule__count {
        color: rgba(255, 255, 255, 0.72);
      }
    }
  }

  .eq-capsules__note {
    margin-left: auto;
    color: #8a9199;
    font-size: 12px;
  }

  /* 主区 */
  .eq-home__grid {
    display: grid;
    grid-template-columns: minmax(0, 1.65fr) minmax(320px, 1fr);
    gap: 16px;
  }

  .eq-panel {
    min-width: 0;
    padding: 18px;
    border: 1px solid #e5e8eb;
    border-radius: 8px;
    background: #fff;
  }

  .eq-panel__head {
    display: flex;
    margin-bottom: 12px;
    align-items: center;

    h3 {
      margin: 0;
      color: #17191c;
      font-size: 14px;
      font-weight: 600;
    }
  }

  .eq-panel__loading {
    padding-top: 6px;
  }

  .eq-panel__empty {
    margin: 10px 0 8px;
  }

  /* issue 列表 */
  .eq-issue-list {
    display: flex;
    flex-direction: column;
  }

  .eq-issue {
    display: flex;
    padding: 13px 0;
    border-top: 1px solid #eef1f3;
    align-items: center;
    gap: 12px;

    &:first-child {
      border-top: 0;
    }
  }

  .eq-issue__main {
    min-width: 0;
    flex: 1;
  }

  .eq-issue__title {
    display: block;
    overflow: hidden;
    color: #2b2f33;
    font-size: 13px;
    font-weight: 600;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .eq-issue__sub {
    display: block;
    margin-top: 4px;
    overflow: hidden;
    color: #8a9199;
    font-size: 12px;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-variant-numeric: tabular-nums;
  }

  .eq-issue__status {
    flex-shrink: 0;
  }

  .eq-issue__action {
    flex-shrink: 0;
    color: #0969da;
    font-size: 12px;
    cursor: pointer;

    &:hover {
      color: #0860c7;
    }
  }

  /* 右栏 */
  .eq-rail {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .eq-panel--rail {
    padding: 16px 18px;
  }

  .eq-rail__line {
    margin: 0 0 6px;
    color: #5b6168;
    font-size: 12px;
    line-height: 1.7;

    &--red {
      color: #cf222e;
    }
  }

  .eq-rail__link {
    display: inline-flex;
    margin-top: 6px;
    margin-right: 16px;
    color: #0969da;
    font-size: 12px;
    cursor: pointer;

    &:last-child {
      margin-right: 0;
    }

    &:hover {
      color: #0860c7;
    }
  }

  /* 分类库存分段条 */
  .eq-segment {
    display: flex;
    height: 6px;
    margin-bottom: 12px;
    overflow: hidden;
    border-radius: 3px;
    background: #eef1f3;
    gap: 2px;
  }

  .eq-segment__bar {
    display: block;
    height: 100%;
    border-radius: 3px;
  }

  .eq-category {
    display: flex;
    margin: 0;
    padding: 0;
    list-style: none;
    flex-direction: column;
    gap: 9px;
  }

  .eq-category li {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .eq-category__name {
    color: #2b2f33;
    font-size: 12px;
  }

  .eq-category__num {
    color: #5b6168;
    font-size: 12px;
    font-variant-numeric: tabular-nums;
  }

  /* 底部流程条 */
  .eq-home__footer {
    display: flex;
    margin-top: 16px;
    padding: 14px 18px;
    border: 1px solid #e5e8eb;
    border-radius: 8px;
    background: #fff;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    flex-wrap: wrap;
  }

  .eq-flow {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
  }

  .eq-flow__step {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    color: #2b2f33;
    font-size: 12px;

    i {
      color: #8a9199;
      font-style: normal;
      font-family: 'SFMono-Regular', Consolas, 'Liberation Mono', monospace;
      font-size: 12px;
    }
  }

  .eq-flow__arrow {
    color: #c9cfd6;
    font-size: 12px;
  }

  .eq-home__footer-note {
    color: #8a9199;
    font-size: 12px;
  }

  /* 响应式 */
  @media (max-width: 1024px) {
    .eq-home__grid {
      grid-template-columns: 1fr;
    }
  }

  @media (max-width: 768px) {
    .eq-home__head {
      flex-direction: column;
      align-items: flex-start;
    }

    .eq-stats {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .eq-stats__item {
      border-right: 0;
      border-bottom: 1px solid #eef1f3;
    }
  }

  @media (max-width: 480px) {
    .eq-stats {
      grid-template-columns: 1fr;
    }
  }

  /* 暗色模式 */
  html[data-theme='dark'] {
    .eq-home {
      color: rgba(255, 255, 255, 0.85);
    }

    .eq-stats,
    .eq-panel,
    .eq-home__footer {
      border-color: #30363d;
      background: #161b22;
    }

    .eq-home__title,
    .eq-panel__head h3,
    .eq-issue__title,
    .eq-category__name {
      color: #e6edf3;
    }

    .eq-issue {
      border-top-color: #21262d;
    }
  }
</style>
